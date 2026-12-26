package com.projectzero.combat;

import com.projectzero.combat.forged.ForgedWeaponTraits;
import com.projectzero.combat.hit.HitstopService;
import com.projectzero.combat.moves.MoveDef;
import com.projectzero.combat.sound.HitSounds;
import com.projectzero.combat.sound.Strike;
import com.projectzero.skills.HitJuice;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Custom Souls-style melee damage resolver replacing vanilla {@code Player#attack}
 * (DESIGN-DOCUMENT.md §26a, Task 2).
 *
 * <p>Computes weapon ATTACK_DAMAGE (including STR modifiers) x move multiplier x combo multiplier x
 * back-attack bonus (x1.3 within 60 deg of target back) x plunge/charge bonuses, applies vanilla
 * enchantment damage &amp; post-attack item/enchantment hooks, bypasses vanilla 0.5 s melee
 * invulnerability while restoring {@code invulnerableTime} afterwards, applies weight-based
 * knockback, deals move poise damage, and triggers layered {@link HitJuice} hit feel.
 *
 * <p>Affinity 2.0 scaling ({@code AffinityService.handleLivingHurt}) runs naturally on the
 * {@code LivingHurtEvent} fired by {@code target.hurt(playerAttack, damage)}, so affinity
 * multipliers, [WEAK]/[RESIST] tags, and weapon-oil ailments apply exactly once.
 */
public final class MeleeDamage {
    private MeleeDamage() {}

    public static final float BACK_ATTACK_MULT = 1.3F;
    public static final double BACK_ATTACK_COS = Math.cos(Math.toRadians(60.0));
    public static final float CHARGED_MULT = 1.5F;
    public static final float PLUNGE_MULT = 1.5F;
    public static final float SWING_EXHAUSTION = 0.1F;

    /** Tracks entities currently inside our custom melee hurt call so PoiseEvents skips its fallback poise damage. */
    private static final Map<UUID, Long> CUSTOM_MELEE_TICK = new ConcurrentHashMap<>();

    public static boolean isCustomMeleeHitThisTick(LivingEntity target) {
        Long t = CUSTOM_MELEE_TICK.get(target.getUUID());
        return t != null && t == target.level().getGameTime();
    }

    public static void clearAll() {
        CUSTOM_MELEE_TICK.clear();
    }

    public record HitOutcome(boolean landed, boolean guarded, HitJuice.Weight weight) {}

    /**
     * Resolves a single melee hit from {@code attacker} on {@code target} using {@code move}. {@code struck} is the
     * hitbox the blow lands on: the target itself, or one of a boss's parts, which passes the damage on to it.
     */
    public static HitOutcome applyHit(ServerPlayer attacker, LivingEntity target, Entity struck, ItemStack weapon,
                                      WeaponClass wc, MoveDef move, float comboMult,
                                      boolean charged, boolean plunge) {
        ServerLevel level = attacker.serverLevel();
        DamageSource source = level.damageSources().playerAttack(attacker);

        // 1. Base damage from ATTACK_DAMAGE attribute (weapon stats + STR attribute bonuses). The attribute holds the
        // main hand's weapon, so a cut from the other dagger swaps that part for its own.
        float base = (float) attacker.getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (move.hand() == MoveDef.Hand.OFF) {
            base = Math.max(1.0F, base - weaponDamage(attacker.getMainHandItem()) + weaponDamage(weapon));
        }
        float damage = base * move.damage() * comboMult;
        if (charged && !move.charged()) {
            damage *= CHARGED_MULT;
        }
        if (plunge && !move.plunge()) {
            damage *= PLUNGE_MULT;
        }
        if (isBackAttack(attacker, target)) {
            damage *= BACK_ATTACK_MULT;
        }
        ForgedWeaponTraits.Strike strike = ForgedWeaponTraits.strike(attacker, target, struck, weapon, move);
        damage *= strike.multiplier();

        // 2. Vanilla enchantment damage bonuses (Sharpness, Smite, Bane of Arthropods, etc.).
        damage = EnchantmentHelper.modifyDamage(level, weapon, target, source, damage);
        damage = Math.max(0.5F, damage);

        // 3. Determine hit weight for Task 5 hit feel.
        boolean riposte = ParryService.canRiposte(attacker, target);
        HitJuice.Weight weight = hitWeight(wc, move, charged, plunge, riposte);

        // 4. Bypass vanilla 0.5 s melee i-frames while preserving/restoring invulnerableTime for fire/mobs.
        Vec3 preVel = target.getDeltaMovement();
        long now = level.getGameTime();
        CUSTOM_MELEE_TICK.put(target.getUUID(), now);

        int savedInvuln = target.invulnerableTime;
        target.invulnerableTime = 0;
        float healthBefore = target.getHealth();
        boolean hurt;
        HitSounds.begin(ShieldRules.isBashHitThisTick(target) ? Strike.BLUNT : Strike.of(wc, weapon, move));
        try {
            hurt = struck.hurt(source, damage);
        } finally {
            HitSounds.end();
            target.invulnerableTime = savedInvuln;
            CUSTOM_MELEE_TICK.remove(target.getUUID(), now);
        }

        boolean guarded = ParryService.wasBlockedThisTick(target)
                || (target.isBlocking() && !hurt);

        if (!hurt) {
            if (guarded) {
                HitJuice.meleeImpact(attacker, target, weight, true);
            }
            return new HitOutcome(false, guarded, weight);
        }

        if (!guarded) {
            strike.landed(attacker, target, struck, Math.max(0.0F, healthBefore - target.getHealth()));
        }

        // 5. Post-attack enchantment & item durability hooks (Fire Aspect, durability, item hurtEnemy).
        // From the weapon that struck, not simply the main hand: a fist or the other dagger has its own edge.
        EnchantmentHelper.doPostAttackEffectsWithItemSource(level, target, source, weapon);
        wear(weapon, target, attacker);
        if (move.hand() == MoveDef.Hand.BOTH) wear(attacker.getOffhandItem(), target, attacker);
        attacker.setLastHurtMob(target);

        // 6. Knockback by weight: push = move.knockback - target poise resistance, never negative.
        // Undo vanilla LivingEntity#hurt's flat 0.4 knockback so light daggers barely move mobs and heavy weapons shove.
        double enchantKb = EnchantmentHelper.modifyKnockback(level, weapon, target, source, 0.0F);
        double targetRes = target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)
                + (BossAffinity.isBoss(target) ? 0.35 : 0.0);
        double push = Math.max(0.0, move.knockback() + enchantKb * 0.45 - targetRes);
        if (guarded) {
            push *= 0.35;
        }
        Vec3 postKnockbackVel = computeKnockbackVelocity(attacker, target, preVel, push);
        target.setDeltaMovement(preVel);

        // 7. Move poise damage (skip on riposte finisher which ends stagger itself).
        if (!ParryService.isRiposteStrikeThisTick(target) && !guarded) {
            double poiseDmg = move.poise() * (charged && !move.charged() ? CHARGED_MULT : 1.0) + strike.extraPoise();
            if (WeaponClassRules.breaksGuards(wc) && (target.isBlocking()
                    || (target instanceof ServerPlayer sp && ParryService.isGuarding(sp)))) {
                poiseDmg *= 3.0;
            }
            PoiseService.damagePoise(target, poiseDmg, attacker);
        }

        // 8. Layered hit feel (Task 5, §29b heavy hit recipe): flinch + hitstop freeze, flash and rim,
        // blood, sparks with the edge smear. Each layer can be switched off with /pz feel layers.
        boolean reaction = com.projectzero.combat.hit.HitFeelLayers.on(attacker,
                com.projectzero.combat.hit.HitFeelLayers.REACTION);
        if (guarded || !reaction) {
            HitJuice.meleeImpact(attacker, target, weight, guarded, weapon, wc, move);
            target.setDeltaMovement(postKnockbackVel);
            target.hasImpulse = true;
            target.hurtMarked = true;
        } else {
            HitJuice.meleeImpact(attacker, target, weight, false, weapon, wc, move);
            HitstopService.freeze(target, weight.stop, postKnockbackVel);
        }

        return new HitOutcome(true, guarded, weight);
    }

    private static void wear(ItemStack weapon, LivingEntity target, ServerPlayer attacker) {
        if (!weapon.isEmpty() && weapon.hurtEnemy(target, attacker)) weapon.postHurtEnemy(target, attacker);
    }

    /** Flat ATTACK_DAMAGE {@code stack} gives when held in the main hand. */
    private static float weaponDamage(ItemStack stack) {
        double[] sum = {0.0};
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.is(Attributes.ATTACK_DAMAGE) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
                sum[0] += modifier.amount();
            }
        });
        return (float) sum[0];
    }

    /** True when attacker strikes within 60 degrees of the target's back. */
    public static boolean isBackAttack(ServerPlayer attacker, LivingEntity target) {
        float rad = target.getYRot() * ((float) Math.PI / 180.0F);
        double targetFwdX = -Mth.sin(rad);
        double targetFwdZ = Mth.cos(rad);
        double dx = target.getX() - attacker.getX();
        double dz = target.getZ() - attacker.getZ();
        double len = Math.hypot(dx, dz);
        if (len < 1.0E-4) return false;
        double dot = (dx * targetFwdX + dz * targetFwdZ) / len;
        return dot >= BACK_ATTACK_COS;
    }

    private static Vec3 computeKnockbackVelocity(ServerPlayer attacker, LivingEntity target,
                                                 Vec3 baseVel, double push) {
        if (push <= 0.01) return baseVel;
        double dx = target.getX() - attacker.getX();
        double dz = target.getZ() - attacker.getZ();
        double len = Math.hypot(dx, dz);
        if (len < 1.0E-4) {
            float rad = attacker.getYRot() * ((float) Math.PI / 180.0F);
            dx = -Mth.sin(rad);
            dz = Mth.cos(rad);
            len = 1.0;
        }
        double nx = dx / len;
        double nz = dz / len;
        double vx = baseVel.x * 0.45 + nx * push;
        double vz = baseVel.z * 0.45 + nz * push;
        double vy = target.onGround()
                ? Math.min(0.42, baseVel.y * 0.5 + push * 0.32)
                : baseVel.y;
        return new Vec3(vx, vy, vz);
    }

    public static HitJuice.Weight hitWeight(WeaponClass wc, MoveDef move,
                                            boolean charged, boolean plunge, boolean riposte) {
        if (riposte || plunge || charged || move.charged() || move.plunge()) {
            return HitJuice.Weight.FINISHER;
        }
        if (WeaponClassRules.isHeavyBlade(wc) || wc == WeaponClass.AXE || wc == WeaponClass.MACE || move.poise() >= 11.0) {
            return HitJuice.Weight.HEAVY;
        }
        return HitJuice.Weight.LIGHT;
    }
}
