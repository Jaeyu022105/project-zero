package com.projectzero.reach.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.mob.DenGlobEntity;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** The flyers of the hidden realms: the Watchwheel, which hangs off and looks at you until light comes of it, and the Cinderwing, which circles, spits and stoops. */
public class ReachFlyerEntity extends WaveHostile {
    public ReachFlyerEntity(EntityType<? extends Monster> type, Level level, String key, int xp) {
        super(type, level, key, xp);
        this.moveControl = new FlyingMoveControl(this, 20, true);
    }

    private boolean wheel() { return "watchwheel".equals(enemyMobKey()); }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new CircleGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, 0.7));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected String styleFor(String id) {
        return switch (id) {
            case "gaze_lance" -> "shoot";
            case "rim_charge" -> "charge";
            case "cinder_spit" -> "spit";
            default -> "dive";
        };
    }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (t == null || !(level() instanceof ServerLevel sl)) return;
        if (phase == EnemyAttackPhase.SIGNAL && id.equals("gaze_lance")) sl.sendParticles(ParticleTypes.END_ROD, getX(), getEyeY(), getZ(), 14, 0.4, 0.4, 0.4, 0.04);
        if (phase != EnemyAttackPhase.STRIKE) return;
        float hit = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        Vec3 from = position().add(0, getBbHeight() * 0.5, 0).add(t.position().subtract(position()).normalize());
        if (id.equals("gaze_lance")) for (int i = -1; i <= 1; i++) DenGlobEntity.shootAt(this, t, DenGlobEntity.Kind.STAR, from, i * 7F, hit * 0.7F, 1.7F);
        if (id.equals("cinder_spit")) for (int i = -1; i <= 1; i += 2) DenGlobEntity.shootAt(this, t, DenGlobEntity.Kind.EMBER, from, i * 4F, hit * 0.6F, 1.2F);
    }

    private class CircleGoal extends Goal {
        CircleGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            return t != null && t.isAlive() && attackController.isIdle();
        }

        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            LivingEntity t = getTarget();
            if (t == null) return;
            double a = tickCount * (wheel() ? 0.02 : 0.05) + getId(), r = wheel() ? 7.5 : 5;
            Vec3 spot = t.position().add(Math.cos(a) * r, (wheel() ? 2.2 : 3.4) + Math.sin(tickCount * 0.08) * 0.6, Math.sin(a) * r);
            getMoveControl().setWantedPosition(spot.x, spot.y, spot.z, 1.0);
            getLookControl().setLookAt(t, 30F, 30F);
        }
    }

    @Override public boolean removeWhenFarAway(double d) { return d > 110 * 110; }
    @Override public boolean causeFallDamage(float d, float m, DamageSource s) { return false; }
    @Override protected void checkFallDamage(double y, boolean ground, BlockState state, BlockPos pos) {}
    @Override public boolean isFlapping() { return !onGround(); }
    @Override protected SoundEvent getAmbientSound() { return wheel() ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.PHANTOM_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return wheel() ? SoundEvents.AMETHYST_CLUSTER_HIT : SoundEvents.PHANTOM_HURT; }
    @Override protected SoundEvent getDeathSound() { return wheel() ? SoundEvents.AMETHYST_CLUSTER_BREAK : SoundEvents.PHANTOM_DEATH; }
    @Override public float getVoicePitch() { return wheel() ? 0.6F : 0.7F; }
}
