package com.projectzero.den.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.den.DenRules;
import com.projectzero.den.block.SpikeTrapBlock;
import com.projectzero.den.block.TripTileBlock;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Plinthguard (the Drafted Halls): a slow golem of leftover masonry. Its stomp sets off every trap around it, so
 * where it stands matters more than how hard it hits.
 */
public class PlinthguardEntity extends WaveHostile {
    public static final String MOB_KEY = "plinthguard";

    public PlinthguardEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 14);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(DenRules.PLINTH_HEALTH, DenRules.PLINTH_ATTACK, DenRules.PLINTH_SPEED, 24)
                .add(Attributes.ARMOR, DenRules.PLINTH_ARMOR).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected void registerGoals() { standardGoals(1.0, 2.6, true); }
    @Override protected String styleFor(String id) { return id.equals("foundation_stomp") ? "quake" : "slam"; }

    @Override
    protected void onWavePhase(String id, EnemyAttackPhase phase) {
        if (phase != EnemyAttackPhase.STRIKE || !id.equals("foundation_stomp") || !(level() instanceof ServerLevel sl)) return;
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn()), getX(), getY() + 0.1, getZ(), 60, 1.6, 0.1, 1.6, 0.15);
        int r = DenRules.STOMP_TRAP_RANGE;
        for (BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-r, -2, -r), blockPosition().offset(r, 0, r))) {
            BlockState s = sl.getBlockState(p);
            if (s.getBlock() instanceof SpikeTrapBlock) SpikeTrapBlock.prime(sl, p.immutable(), s, 4 + (int) Math.sqrt(p.distSqr(blockPosition())));
            else if (s.getBlock() instanceof TripTileBlock t) t.trip(sl, p.immutable());
        }
    }

    @Override protected SoundEvent getAmbientSound() { return null; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.IRON_GOLEM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.IRON_GOLEM_DEATH; }
    @Override public float getVoicePitch() { return 0.7F; }
}
