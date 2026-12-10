package com.projectzero.gates.hidden;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Stone statue hazard for the Hall of Turned Faces and the Hidden Dungeon Trial Room
 * (DESIGN-DOCUMENT.md §9). Moves swiftly and strikes hard ONLY while no living player in the room
 * is looking at it (view cone + line of sight).
 */
public class StoneStatueEntity extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> DATA_FROZEN =
            SynchedEntityData.defineId(StoneStatueEntity.class, EntityDataSerializers.BOOLEAN);

    private int hiddenSlot = -1;
    private int strikeCooldown = 0;
    private boolean ruleActive = true;

    public StoneStatueEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setNoAi(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.MOVEMENT_SPEED, HiddenDungeonRules.STATUE_MOVE_SPEED)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, 20.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FROZEN, true);
    }

    public boolean isWatchedFrozen() {
        return this.entityData.get(DATA_FROZEN);
    }

    public void setHiddenSlot(int slot) {
        this.hiddenSlot = slot;
    }

    public int hiddenSlot() {
        return hiddenSlot;
    }

    public void setRuleActive(boolean active) {
        this.ruleActive = active;
    }

    /**
     * Evaluates whether any player in {@code observers} is currently looking at this statue
     * with unobstructed line of sight, then freezes or advances accordingly.
     */
    public void tickTurnedFaceRule(ServerLevel level, List<ServerPlayer> observers, @Nullable LivingEntity fallbackTarget) {
        if (!ruleActive) {
            this.entityData.set(DATA_FROZEN, true);
            this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
            this.getNavigation().stop();
            return;
        }
        if (strikeCooldown > 0) strikeCooldown--;

        boolean watched = isBeingWatched(observers);
        this.entityData.set(DATA_FROZEN, watched);

        if (watched) {
            this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
            this.getNavigation().stop();
            return;
        }

        // Unwatched: glide rapidly toward the closest living player (or scripted party target).
        LivingEntity prey = null;
        double bestDist = Double.MAX_VALUE;
        for (ServerPlayer sp : observers) {
            if (!sp.isAlive() || sp.isCreative() || sp.isSpectator()) continue;
            double d = sp.distanceToSqr(this);
            if (d < bestDist) {
                bestDist = d;
                prey = sp;
            }
        }
        if (prey == null) prey = fallbackTarget;
        if (prey == null || !prey.isAlive()) return;

        Vec3 delta = prey.position().subtract(this.position());
        double horiz = Math.hypot(delta.x, delta.z);
        if (horiz > 0.2) {
            float yaw = (float) (Mth.atan2(delta.z, delta.x) * (180.0 / Math.PI)) - 90.0F;
            this.setYRot(yaw);
            this.yBodyRot = yaw;
            this.yHeadRot = yaw;
        }

        if (horiz <= 2.3 && Math.abs(delta.y) <= 2.5) {
            if (strikeCooldown <= 0) {
                strikeCooldown = HiddenDungeonRules.STATUE_STRIKE_COOLDOWN;
                prey.hurt(level.damageSources().mobAttack(this), HiddenDungeonRules.STATUE_STRIKE_DAMAGE);
                prey.knockback(0.85, this.getX() - prey.getX(), this.getZ() - prey.getZ());
                level.playSound(null, this.getX(), this.getY() + 1.4, this.getZ(),
                        SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 1.3F, 0.55F);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                        prey.getX(), prey.getY() + 1.0, prey.getZ(), 14, 0.4, 0.4, 0.4, 0.12);
            }
        } else if (horiz > 0.1) {
            double speed = HiddenDungeonRules.STATUE_MOVE_SPEED;
            this.setDeltaMovement((delta.x / horiz) * speed, this.getDeltaMovement().y, (delta.z / horiz) * speed);
            this.hasImpulse = true;
            if (this.tickCount % 6 == 0) {
                level.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.GRINDSTONE_USE, SoundSource.HOSTILE, 0.55F, 0.55F);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                        this.getX(), this.getY() + 0.15, this.getZ(), 4, 0.3, 0.05, 0.3, 0.04);
            }
        }
    }

    public boolean isBeingWatched(List<ServerPlayer> observers) {
        Vec3 statueCenter = this.position().add(0.0, this.getBbHeight() * 0.55, 0.0);
        for (ServerPlayer sp : observers) {
            if (!sp.isAlive() || sp.isSpectator()) continue;
            Vec3 eye = sp.getEyePosition();
            Vec3 toStatue = statueCenter.subtract(eye);
            if (toStatue.lengthSqr() < 0.01) return true;
            double dot = sp.getLookAngle().normalize().dot(toStatue.normalize());
            if (dot >= HiddenDungeonRules.STATUE_WATCH_DOT && sp.hasLineOfSight(this)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Rule-room stone statues cannot be brute-forced with swords; survive by watching them.
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (!this.level().isClientSide()) {
            this.level().playSound(null, this.getX(), this.getY() + 1.2, this.getZ(),
                    SoundEvents.STONE_HIT, SoundSource.HOSTILE, 0.9F, 0.7F);
        }
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("HiddenSlot", hiddenSlot);
        tag.putBoolean("RuleActive", ruleActive);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.hiddenSlot = tag.contains("HiddenSlot") ? tag.getInt("HiddenSlot") : -1;
        this.ruleActive = !tag.contains("RuleActive") || tag.getBoolean("RuleActive");
    }
}
