package com.projectzero.magic;

import com.projectzero.combat.PoiseService;
import com.projectzero.skills.HitJuice;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/** Applies a player's spell hit: damage, poise, hit juice (MAGIC-COMBAT-PLAN §9d, §12a). */
public final class MagicDamage {
    private MagicDamage() {}

    /** Element of the spell hit being applied right now, read by the affinity hook (M5 reactions). */
    private static @Nullable MagicElement activeElement;

    public static @Nullable MagicElement activeElement() {
        return activeElement;
    }

    /** Upgrade tier of the spell firing right now (0 outside a cast); projectiles made meanwhile keep it. */
    private static int castTier;

    public static int castTier() {
        return castTier;
    }

    /** Marks a spell firing at {@code tier}; returns the previous value for {@link #endCastTier}. */
    public static int beginCastTier(int tier) {
        int prev = castTier;
        castTier = tier;
        return prev;
    }

    public static void endCastTier(int prev) {
        castTier = prev;
    }

    /** True when {@code target} is something a player's spell should hurt (not the caster, pets or allies). */
    public static boolean canHit(ServerPlayer caster, Entity target) {
        if (!(target instanceof LivingEntity living) || !living.isAlive() || target == caster) return false;
        if (target instanceof TamableAnimal pet && caster.getUUID().equals(pet.getOwnerUUID())) return false;
        if (caster.isAlliedTo(target)) return false;
        if (target instanceof Player other) return caster.canHarmPlayer(other);
        return true;
    }

    /**
     * Deals a spell hit. Spells run their own cadence, so the target's vanilla hurt cooldown is
     * cleared first (a split shot's three bolts all land). Returns true if the hit landed.
     */
    public static boolean hit(ServerPlayer caster, LivingEntity target, double amount, double poise,
                              MagicElement element, @Nullable Entity direct, HitJuice.Weight weight) {
        if (!canHit(caster, target) || amount <= 0) return false;
        target.invulnerableTime = 0;
        int tier = Math.max(castTier, direct instanceof SpellProjectileEntity sp ? sp.upgradeTier() : 0);
        boolean rider = tier >= MagicRules.TIER_RIDER;
        amount += MagicReactions.beforeHit(caster, target, element, amount) * (rider ? MagicRules.TIER_RIDER_REACTION_MULT : 1.0);
        if (rider) poise *= MagicRules.TIER_RIDER_POISE_MULT;
        if (!target.isAlive()) return false;
        target.invulnerableTime = 0;
        activeElement = element;
        boolean landed;
        try {
            landed = target.hurt(caster.damageSources().indirectMagic(direct != null ? direct : caster, caster), (float) amount);
        } finally {
            activeElement = null;
        }
        if (landed) {
            PoiseService.damagePoise(target, poise * ManaControl.poiseMult(caster), caster);
            if (target instanceof net.minecraft.world.entity.monster.Enemy) {
                MageProgress.spellLanded(caster);
                MagicLessons.spellLanded(caster);
            }
            com.projectzero.magic.armor.MageArmor.onSpellHit(caster, target, element, amount);
            HitJuice.impact(caster, target, element.edge, weight);
            // The element bursts off whatever it hits (owner, 2026-12-06: fire with fire effects etc).
            com.projectzero.fx.ElementParticles.burst(com.projectzero.fx.ElementParticles.server(caster.serverLevel()), element,
                    target.getX(), target.getY(0.6), target.getZ(), caster.getRandom(),
                    weight == HitJuice.Weight.LIGHT ? 3 : 7, target.getBbWidth() * 0.8 * MagicRules.SPELL_VISUAL_SCALE, 0.08);
        }
        return landed;
    }
}
