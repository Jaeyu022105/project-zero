package com.projectzero.wave.hostile;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Rotspinner (dungeon): a bloated spider. Its bite poisons; it spits a glob of web that pins its prey where it
 * stands (a cobweb that rots away after four seconds) and then closes in. It climbs walls.
 */
public class RotspinnerEntity extends WaveHostile {
    public static final String MOB_KEY = "rotspinner";
    private BlockPos web;
    private int webTicks;

    public RotspinnerEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 9);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(24, 5, 0.3, 20);
    }

    @Override
    protected void registerGoals() {
        standardGoals(1.15, 2.0, true);
    }

    @Override
    protected String styleFor(String attackId) {
        return attackId.equals("web_spit") ? "spit" : "bite";
    }

    @Override
    protected void onWavePhase(String attackId, EnemyAttackPhase phase) {
        LivingEntity t = getTarget();
        if (phase == EnemyAttackPhase.STRIKE && attackId.equals("web_spit") && t != null && web == null) {
            BlockPos at = t.blockPosition();
            if (level().getBlockState(at).isAir()) {
                level().setBlockAndUpdate(at, Blocks.COBWEB.defaultBlockState());
                web = at;
                webTicks = 80;
                playSound(SoundEvents.SPIDER_AMBIENT, 1.0F, 0.6F);
            }
        }
    }

    @Override
    protected void waveServerTick() {
        if (web != null && --webTicks <= 0) clearWeb();
    }

    private void clearWeb() {
        if (web != null && level().getBlockState(web).is(Blocks.COBWEB)) level().removeBlock(web, false);
        web = null;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) clearWeb();
        super.remove(reason);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity l) l.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), this);
        return hit;
    }

    @Override
    public boolean onClimbable() {
        return horizontalCollision || super.onClimbable();
    }

    @Override
    public void makeStuckInBlock(BlockState state, Vec3 motion) {
        if (!state.is(Blocks.COBWEB)) super.makeStuckInBlock(state, motion);
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.SPIDER_AMBIENT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source) {
        return SoundEvents.SPIDER_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.SPIDER_DEATH;
    }
}
