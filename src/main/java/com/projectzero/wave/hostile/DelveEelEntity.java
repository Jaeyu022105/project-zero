package com.projectzero.wave.hostile;

import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Delve Eel (dungeon): a burrowing eel. It swims through the floor out of sight (HIDE: sunk into the ground,
 * takes little damage, leaves a trail of grit) and bursts up beside its prey to bite.
 */
public class DelveEelEntity extends WaveHostile {
    public static final String MOB_KEY = "delve_eel";
    private int surfaced;

    public DelveEelEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 10);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(26, 6, 0.3, 20);
    }

    @Override
    protected void registerGoals() {
        standardGoals(1.2, 1.5, true);
    }

    @Override
    protected String styleFor(String attackId) {
        return attackId.equals("burst_strike") ? "charge" : "bite";
    }

    private boolean buried() {
        return actions.action() == ACT_HIDE;
    }

    @Override
    protected void waveServerTick() {
        LivingEntity t = getTarget();
        boolean wantUp = t != null && distanceToSqr(t) < 5 * 5 || isInWater();
        if (wantUp) {
            if (buried()) {
                playAction(ACT_SPAWN, 14);
                playSound(SoundEvents.ROOTED_DIRT_BREAK, 1.0F, 0.6F);
                grit(20);
            }
            surfaced = 100;
        } else if (surfaced > 0) {
            surfaced--;
        } else if (!buried() && onGround()) {
            playAction(ACT_HIDE, 0);
            grit(14);
        }
        if (buried() && tickCount % 4 == 0 && getDeltaMovement().horizontalDistanceSqr() > 0.001) grit(2);
    }

    private void grit(int n) {
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn()), getX(), getY() + 0.1, getZ(),
                    n, 0.4, 0.05, 0.4, 0.05);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, buried() ? amount * 0.35F : amount);
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SILVERFISH_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.SILVERFISH_DEATH;
    }
}
