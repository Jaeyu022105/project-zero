package com.projectzero.mobs.ape;

import com.projectzero.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Translucent mist copy shared by Houzhan's Phase 2 {@code Mist Doubles} and the player's
 * Elder's Chosen {@code Mist Mirror} technique (§22c).
 * Bursts into blinding fog when hit or when its lifetime expires.
 */
public class MistDoubleEntity extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> DATA_PLAYER_OWNED =
            SynchedEntityData.defineId(MistDoubleEntity.class, EntityDataSerializers.BOOLEAN);

    private int lifeTicks = ApeRules.MIST_DOUBLE_LIFETIME_TICKS;

    public MistDoubleEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28);
    }

    public static MistDoubleEntity spawnForHouzhan(ServerLevel level, HouzhanEntity boss, double x, double y, double z) {
        MistDoubleEntity copy = new MistDoubleEntity(ModEntities.MIST_DOUBLE.get(), level);
        copy.entityData.set(DATA_PLAYER_OWNED, false);
        copy.lifeTicks = ApeRules.MIST_DOUBLE_LIFETIME_TICKS;
        copy.moveTo(x, y, z, boss.getYRot(), 0.0F);
        copy.setTarget(boss.getTarget());
        level.addFreshEntity(copy);
        return copy;
    }

    public static MistDoubleEntity spawnForPlayer(ServerLevel level, Player owner) {
        MistDoubleEntity copy = new MistDoubleEntity(ModEntities.MIST_DOUBLE.get(), level);
        copy.entityData.set(DATA_PLAYER_OWNED, true);
        copy.lifeTicks = ApeRules.PLAYER_MIST_MIRROR_TICKS;
        copy.moveTo(owner.getX(), owner.getY(), owner.getZ(), owner.getYRot(), 0.0F);
        level.addFreshEntity(copy);

        // Draw aggro from nearby hostile mobs.
        AABB box = owner.getBoundingBox().inflate(ApeRules.PLAYER_MIST_MIRROR_AGGRO_RADIUS);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, box, m -> m instanceof Enemy && m.isAlive())) {
            mob.setTarget(copy);
        }
        return copy;
    }

    public boolean isPlayerOwned() {
        return this.entityData.get(DATA_PLAYER_OWNED);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PLAYER_OWNED, false);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) return;
        if (--lifeTicks <= 0) {
            burstIntoFog();
            return;
        }
        if (!isPlayerOwned() && this.getTarget() != null && this.tickCount % 10 == 0) {
            this.getNavigation().moveTo(this.getTarget(), 1.0);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide()) {
            burstIntoFog();
        }
        return true;
    }

    private void burstIntoFog() {
        if (this.isRemoved()) return;
        if (this.level() instanceof ServerLevel sLevel) {
            sLevel.playSound(null, this.getX(), this.getY() + 1.0, this.getZ(),
                    SoundEvents.BREEZE_DEFLECT, SoundSource.HOSTILE, 0.9F, 0.7F);
            sLevel.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 1.1, this.getZ(),
                    28, 1.4, 0.9, 1.4, 0.06);

            AABB box = this.getBoundingBox().inflate(ApeRules.MIST_FOG_RADIUS);
            boolean playerOwned = isPlayerOwned();
            List<LivingEntity> victims = sLevel.getEntitiesOfClass(LivingEntity.class, box, e ->
                    e != this && e.isAlive() && (playerOwned ? e instanceof Enemy : e instanceof Player));
            for (LivingEntity v : victims) {
                v.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ApeRules.MIST_FOG_BLIND_TICKS, 0));
            }
        }
        this.discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("PlayerOwned", isPlayerOwned());
        tag.putInt("LifeTicks", lifeTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_PLAYER_OWNED, tag.getBoolean("PlayerOwned"));
        lifeTicks = tag.getInt("LifeTicks");
    }
}
