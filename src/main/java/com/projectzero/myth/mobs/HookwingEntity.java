package com.projectzero.myth.mobs;

import com.projectzero.myth.LiftGrab;
import com.projectzero.myth.MythRules;
import com.projectzero.wave.base.WaveFlyer;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Hookwing (Rank B, Beast, wild only — DESIGN-DOCUMENT.md §33e).
 * Dives in pairs; grabs and lifts a target ~6 blocks into the air via {@link LiftGrab}, then drops them.
 * Taming comes later, not in this build.
 *
 * <p>Parts for Claude's model: {@code body, chest_eagle, head, hooked_beak, crest, wing_l, wing_r, hind_lynx, leg_fl, leg_fr, leg_bl, leg_br, tail}.
 * Synced state: {@code lifting} (boolean), action byte from {@link WaveFlyer}.
 * TODO(claude-sound): replace vanilla phantom/wolf sounds with griffin screech and heavy wingbeat.
 */
public class HookwingEntity extends WaveFlyer {
    private static final EntityDataAccessor<Boolean> DATA_LIFTING =
            SynchedEntityData.defineId(HookwingEntity.class, EntityDataSerializers.BOOLEAN);

    private int diveCooldown = 30;

    public HookwingEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 48;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return flyerAttributes(88.0, 0.60)
                .add(Attributes.ATTACK_DAMAGE, 9.0)
                .add(Attributes.FOLLOW_RANGE, 36.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LIFTING, false);
    }

    public boolean isLifting() {
        return entityData.get(DATA_LIFTING);
    }

    public void setLifting(boolean lifting) {
        entityData.set(DATA_LIFTING, lifting);
    }

    @Override
    protected void addOwnGoals() {
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                p -> true));
    }

    @Override
    protected void waveServerTick() {
        if (isLifting()) return;
        if (diveCooldown > 0) diveCooldown--;

        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) return;

        if (diveCooldown > 0) {
            double ang = tickCount * 0.06 + (getId() & 7);
            Vec3 circle = target.position().add(Math.cos(ang) * 8.0, 5.5, Math.sin(ang) * 8.0);
            getMoveControl().setWantedPosition(circle.x, circle.y, circle.z, 1.15);
            return;
        }

        getMoveControl().setWantedPosition(target.getX(), target.getY() + 0.6, target.getZ(), 1.55);
        getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (distanceToSqr(target) <= 7.84) {
            boolean lifted = LiftGrab.tryLift(this, target,
                    MythRules.HOOKWING_LIFT_HEIGHT,
                    MythRules.HOOKWING_LIFT_MAX_TICKS,
                    MythRules.HOOKWING_REGRAB_COOLDOWN);
            if (!lifted) {
                doHurtTarget(target);
            }
            diveCooldown = 80;
            playAction(ACT_STRIKE, 10);
        }
    }

    @Override
    public void die(DamageSource source) {
        LiftGrab.releaseGrabber(this);
        super.die(source);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PHANTOM_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOLF_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOLF_DEATH;
    }
}
