package com.projectzero.giants;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.mob.DenBossEntity;
import com.projectzero.fx.GroundRipple;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What the frost giant, the fire giant and the Cyclops share: heavy steps, a boulder in the raised hand, a bar only while they fight. */
public abstract class GiantEntity extends DenBossEntity {
    private int calm = GiantRules.CALM_TICKS;
    private @Nullable GiantBoulderEntity boulder;
    private double strode;

    protected GiantEntity(EntityType<? extends Monster> type, Level level, String key, int xp, BossEvent.BossBarColor color) {
        super(type, level, key, xp, color);
        getPersistentData().putString("pz_boss_kind", com.projectzero.combat.BossAffinity.Kind.BEAST.name());
    }

    @Override protected boolean leavesBody() { return false; }
    @Override protected boolean canWanderNow() { return getTarget() == null; }
    /** Not worth a fight and no fight: no bar, and its health comes back. */
    @Override protected boolean resting() { return !isShade() && calm >= GiantRules.CALM_TICKS; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.RAVAGER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.RAVAGER_DEATH; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.RAVAGER_AMBIENT; }
    @Override public float getVoicePitch() { return 0.45F + random.nextFloat() * 0.08F; }
    @Override protected float getSoundVolume() { return 2.0F; }
    @Override public boolean causeFallDamage(float distance, float mult, DamageSource source) { return false; }

    @Override
    protected void restTick(ServerLevel level) {
        if (getTarget() != null) calm = 0;
        else if (tickCount % 40 == 0 && getHealth() < getMaxHealth()) heal(getMaxHealth() * 0.02F);
        steps(level);
    }

    @Override
    protected void fightTick(ServerLevel level) {
        calm = getTarget() == null ? calm + 1 : 0;
        steps(level);
        if (boulder != null) {
            if (boulder.isRemoved() || !boulder.held() || !attackController.isAttacking()) {
                if (!boulder.isRemoved() && boulder.held()) boulder.hurl(position().add(facing().scale(5)), Vec3.ZERO);   // knocked out of the throw: it drops
                boulder = null;
            } else boulder.setPos(overHead());
        }
    }

    private Vec3 overHead() { return position().add(facing().scale(getBbWidth() * 0.25)).add(0, getBbHeight() * 1.12, 0); }

    /** The ground feels every second stride. */
    private void steps(ServerLevel level) {
        strode += Math.hypot(getX() - xOld, getZ() - zOld);
        if (strode < getBbWidth() * 0.8 || !onGround()) return;
        strode = 0;
        GroundRipple.send(level, position(), 2.2);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_STEP, getSoundSource(), 2.0F, 0.6F);
    }

    @Override protected void playStepSound(BlockPos pos, BlockState state) {}

    /** Call for the wind-up of a throw; the strike lets go. */
    protected void takeUp(GiantBoulderEntity.Kind kind, double damage) {
        boulder = GiantBoulderEntity.lift(this, kind, attackPower(damage), overHead());
    }

    protected void throwAt(EnemyAttackPhase phase, GiantBoulderEntity.Kind kind, double damage) {
        if (phase == EnemyAttackPhase.WINDUP) takeUp(kind, damage);
        if (phase != EnemyAttackPhase.STRIKE || boulder == null) return;
        LivingEntity t = getTarget();
        Vec3 to = t != null ? t.position().add(0, 0.4, 0) : position().add(facing().scale(14));
        Vec3 drift = t == null ? Vec3.ZERO : t.getRootVehicle().position().subtract(t.getRootVehicle().xOld, t.getRootVehicle().yOld, t.getRootVehicle().zOld);
        boulder.hurl(to, drift.lengthSqr() > 1.5 ? Vec3.ZERO : drift);
        boulder = null;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        calm = GiantRules.CALM_TICKS;
    }
}
