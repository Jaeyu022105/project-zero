package com.projectzero.sea.mobs;

import com.projectzero.sea.SeaRules;
import com.projectzero.sea.SeaZone;
import com.projectzero.wave.base.WaveSwimmer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Puffbell (peaceful, Shallows/Kelp/Frozen): glassy bell-jelly carrying a trapped air bubble.
 * Swim into it to receive +6 bubbles of air, then it refills over 60 s. Harming it pops the bubble.
 *
 * <p>Parts for Claude's model: {@code bell, bubble_core, rim_lights, tendrils}.
 * Synced state: {@code full} ({@link #isFull()}).
 */
public class PuffbellEntity extends WaveSwimmer {
    public static final String MOB_KEY = "puffbell";
    private static final EntityDataAccessor<Boolean> DATA_FULL =
            SynchedEntityData.defineId(PuffbellEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EnumSet<SeaZone> SPAWN_ZONES = EnumSet.of(
            SeaZone.SUNLIT_SHALLOWS, SeaZone.KELP_REACHES, SeaZone.FROZEN_REACHES);

    private int refillTicks = 0;

    public PuffbellEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 4);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(SeaRules.PUFFBELL_HP, 0.0, SeaRules.PUFFBELL_SPEED, 12.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FULL, true);
    }

    public boolean isFull() {
        return this.entityData.get(DATA_FULL);
    }

    public void setFull(boolean full) {
        this.entityData.set(DATA_FULL, full);
    }

    @Override
    protected boolean isPeacefulSea() {
        return true;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new RandomSwimmingGoal(this, 0.75, 40));
    }

    @Override
    protected boolean wantsToHunt(net.minecraft.world.entity.LivingEntity target) {
        return false;
    }

    @Override
    public boolean canStartAttack(net.minecraft.world.entity.LivingEntity target) {
        return false;
    }

    @Override
    protected void waveServerTick() {
        super.waveServerTick();
        if (!isFull()) {
            refillTicks++;
            if (refillTicks >= SeaRules.PUFFBELL_REFILL_TICKS) {
                refillTicks = 0;
                setFull(true);
            }
            return;
        }
        Player near = this.level().getNearestPlayer(this, SeaRules.PUFFBELL_TOUCH_RADIUS);
        if (near != null && near.isAlive() && !near.isSpectator()) {
            int maxAir = near.getMaxAirSupply();
            near.setAirSupply(Math.min(maxAir, near.getAirSupply() + SeaRules.PUFFBELL_AIR_RESTORE));
            popBubble(near.position());
        }
    }

    private void popBubble(Vec3 pushFrom) {
        setFull(false);
        refillTicks = 0;
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.BUBBLE_POP, this.getX(), this.getY() + 0.45, this.getZ(),
                    14, 0.35, 0.35, 0.35, 0.08);
            sl.playSound(null, this.blockPosition(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP,
                    SoundSource.NEUTRAL, 1.0F, 0.9F);
        }
        Vec3 away = this.position().subtract(pushFrom).normalize();
        if (Double.isFinite(away.x)) {
            this.setDeltaMovement(this.getDeltaMovement().add(away.x * 0.35, 0.12, away.z * 0.35));
            this.hurtMarked = true;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && !this.level().isClientSide && isFull()) {
            setFull(false);
            refillTicks = 0;
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.BUBBLE_POP, this.getX(), this.getY() + 0.45, this.getZ(),
                        10, 0.3, 0.3, 0.3, 0.05);
            }
        }
        return hit;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Full", isFull());
        tag.putInt("RefillTicks", refillTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Full")) setFull(tag.getBoolean("Full"));
        refillTicks = tag.getInt("RefillTicks");
    }

    public static boolean canSpawnPuffbell(EntityType<PuffbellEntity> type, ServerLevelAccessor level,
                                           MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return canSpawnInSeaZone(type, level, spawnType, pos, random, SPAWN_ZONES, 1, 24);
    }
}
