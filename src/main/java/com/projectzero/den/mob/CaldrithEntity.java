package com.projectzero.den.mob;

import com.projectzero.combat.PoiseService;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Caldrith, the Crimson Vigil (C to A rank, the Vacant Throne). Sworn sword of an empty seat. Salutes before the fight and
 * calls nobody to help. In the first half the guard turns every blow from the front into a riposte, so it has to be waited
 * out or walked around; in the second half the guard is gone and the sword crosses the hall four times in one breath.
 */
public class CaldrithEntity extends DenBossEntity {
    public static final String MOB_KEY = "caldrith";
    private static final int SALUTE_TICKS = 40;
    private boolean saluted;

    public CaldrithEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 320, BossEvent.BossBarColor.RED);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return bossAttributes(DenRules.CALDRITH_HEALTH, DenRules.CALDRITH_ATTACK, DenRules.CALDRITH_SPEED, DenRules.CALDRITH_ARMOR);
    }

    @Override protected void registerGoals() { standardGoals(1.1, 4.2, true); }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "sworn_cut" -> "claw";
            case "sworn_fall", "planted_vow", "red_storm_4" -> "slam";
            case "closed_guard" -> "guard";
            case "riposte" -> "thrust";
            case "standing_vigil" -> "invoke";
            default -> "dash";
        };
    }

    @Override
    public boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return switch (attack.id()) {
            case "closed_guard" -> bossPhase() == 1;
            case "standing_vigil" -> !shooting();
            default -> true;
        };
    }

    @Override
    protected void fightTick(ServerLevel level) {
        if (saluted || getTarget() == null || isShade()) return;
        saluted = true;
        attackController.startTransition(SALUTE_TICKS);
        playAction(ACT_SALUTE, SALUTE_TICKS);
        playSound(SoundEvents.TRIDENT_RETURN, 1.6F, 0.5F);
        Component line = Component.translatable("message.projectzero.caldrith.salute").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
        for (ServerPlayer p : fighters(level)) p.displayClientMessage(line, true);
    }

    @Override
    public void resetFight() {
        super.resetFight();
        saluted = false;
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (!(level() instanceof ServerLevel sl)) return;
        if (phase == EnemyAttackPhase.STRIKE && (id.startsWith("red_storm") || id.equals("crescent_dash"))) {
            Vec3 d = facing();
            for (int i = 0; i < 14; i++) sl.sendParticles(ParticleTypes.CRIMSON_SPORE, getX() + d.x * i * 0.6, getY() + 1.6, getZ() + d.z * i * 0.6, 3, 0.2, 0.7, 0.2, 0.01);
        }
        if (phase != EnemyAttackPhase.STRIKE || t == null) return;
        switch (id) {
            case "planted_vow" -> {
                Vec3 at = position().add(facing().scale(2.2));
                for (int ring = 0; ring < (bossPhase() >= 2 ? 4 : 3); ring++) for (int i = 0; i < 6 + ring * 5; i++) {
                    double a = i * Math.PI * 2 / (6 + ring * 5) + ring * 0.3, r = 2.2 + ring * 3;
                    mark(at.add(Math.cos(a) * r, 0, Math.sin(a) * r), 1.5, 5 + ring * 9, 1.15, ParticleTypes.CRIMSON_SPORE, e -> e.push(0, 0.45, 0), null);
                }
                puff(DUST, 14, 1.2);
            }
            case "standing_vigil" -> {
                // Swords close a ring round the two of them. What happens inside it is a duel.
                int n = 16;
                for (int i = 0; i < n; i++) {
                    double a = i * Math.PI * 2 / n;
                    shot(i * 2, a, t.position().add(Math.cos(a) * 7, 0, Math.sin(a) * 7), GlyphShardEntity.Kind.SWORD, 220);
                }
                if (bossPhase() >= 2) for (int i = 0; i < 6; i++) shot(50 + i * 9, i * 1.9, null, GlyphShardEntity.Kind.SWORD, 40);
            }
            default -> { }
        }
    }

    private boolean guarding() {
        EnemyAttack a = attackController.currentAttack();
        return a != null && a.id().equals("closed_guard") && attackController.phase() == EnemyAttackPhase.STRIKE;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity from = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
        if (level().isClientSide || from == null || !guarding()) return super.hurt(source, amount);
        Vec3 to = from.position().subtract(position()).multiply(1, 0, 1);
        if (to.lengthSqr() > 0.01 && to.normalize().dot(facing()) < Math.cos(Math.toRadians(DenRules.GUARD_HALF_ANGLE))) {
            // Somebody walked round the guard: it opens, and so does the knight.
            boolean hit = super.hurt(source, amount * DenRules.GUARD_BACK_BONUS);
            if (hit) PoiseService.forceStagger(this, source.getEntity() instanceof ServerPlayer p ? p : null, DenRules.BELL_STAGGER_TICKS);
            return hit;
        }
        level().playSound(null, blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.4F, 0.6F);
        level().playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.5F, 1.7F);
        if (level() instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.CRIT, getX() + facing().x * 1.2, getY() + 2.4, getZ() + facing().z * 1.2, 16, 0.3, 0.4, 0.3, 0.3);
        if (source.getEntity() instanceof LivingEntity e && e.distanceTo(this) < 12 && !sameSide(this, e)) {
            if (getTarget() != e && !(e instanceof ServerPlayer p && p.isCreative())) setTarget(e);
            attackController.cancelCurrentAttack();
            attackController.putCooldown("closed_guard", 170);
            attackController.forceNextAttack("riposte");
        }
        return false;
    }

    @Override protected SoundEvent roar() { return SoundEvents.TRIDENT_THUNDER.value(); }
    @Override public String debugLabel() { return "Caldrith"; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.ARMOR_EQUIP_NETHERITE.value(); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.NETHERITE_BLOCK_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.NETHERITE_BLOCK_BREAK; }
    @Override public float getVoicePitch() { return 0.55F; }
}
