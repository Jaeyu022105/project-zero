package com.projectzero.wave.hostile;

import com.projectzero.wave.base.WaveHostile;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Hushfang (dungeon): an eyeless hound that hunts by sound. It hears a sprinting or fighting hunter from far off,
 * a walking one from close by, and a sneaking one only when nearly touching. When it loses the sound it stops
 * and listens (ALERT) before moving on.
 */
public class HushfangEntity extends WaveHostile {
    public static final String MOB_KEY = "hushfang";

    public HushfangEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 10);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(28, 6, 0.33, 24);
    }

    @Override
    protected void registerGoals() {
        standardGoals(1.25, 1.6, true);
    }

    @Override
    protected String styleFor(String attackId) {
        return attackId.equals("screech_pounce") ? "pounce" : "bite";
    }

    /** How far this hunter can be heard right now. */
    public static double heardFrom(LivingEntity e) {
        if (e.isShiftKeyDown()) return 2.5;
        if (e.isSprinting() || e.swinging) return 22;
        if (e.getDeltaMovement().horizontalDistanceSqr() > 0.002) return 10;
        return 4;
    }

    @Override
    protected boolean wantsToHunt(LivingEntity target) {
        double r = heardFrom(target);
        return target.distanceToSqr(this) < r * r;
    }

    @Override
    protected void waveServerTick() {
        LivingEntity t = getTarget();
        if (t instanceof Player p && !p.isCreative() && getLastHurtByMob() != p) {
            double r = heardFrom(p) * 1.4;
            if (p.distanceToSqr(this) > r * r) {
                setTarget(null);
                getNavigation().stop();
                playAction(ACT_ALERT, 40);
            }
        }
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.WOLF_GROWL;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOLF_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.WOLF_DEATH;
    }
}
