package com.projectzero.sea.mobs;

import com.projectzero.affinity.AffinityService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.enemy.EnemyAttack;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.sea.SeaRules;
import com.projectzero.sea.SeaZone;
import com.projectzero.wave.base.WaveSwimmer;
import com.projectzero.combat.sound.HitSounds;
import com.projectzero.combat.sound.Surface;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Platehead (Rank C, The Blue): heavy armored fish with an overlapping bone helmet.
 * Rams from 10+ blocks; turns slowly; frontal non-Blunt hits deal 0.2x damage (same arc check as
 * {@code ScalekinWarriorEntity.fromFront}).
 *
 * <p>Parts for Claude's model: {@code bone_helm, body, pectoral_left, pectoral_right, tail_fan}.
 * Synced state: {@code charging} ({@link #isCharging()}).
 */
public class PlateheadEntity extends WaveSwimmer {
    public static final String MOB_KEY = "platehead";
    private static final EntityDataAccessor<Boolean> DATA_CHARGING =
            SynchedEntityData.defineId(PlateheadEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EnumSet<SeaZone> SPAWN_ZONES = EnumSet.of(SeaZone.THE_BLUE);

    public PlateheadEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 28);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(SeaRules.PLATEHEAD_HP, SeaRules.PLATEHEAD_ATTACK, SeaRules.PLATEHEAD_SPEED, 28.0)
                .add(Attributes.ARMOR, SeaRules.PLATEHEAD_ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CHARGING, false);
    }

    public boolean isCharging() {
        return this.entityData.get(DATA_CHARGING);
    }

    @Override
    public int getMaxHeadYRot() {
        return SeaRules.PLATEHEAD_TURN_DEG;
    }

    @Override
    protected void registerGoals() {
        standardGoals(1.0, 2.8, true);
    }

    @Override
    protected String styleFor(String attackId) {
        return "bone_ram".equals(attackId) ? "charge" : "tail";
    }

    @Override
    protected void onWavePhase(String attackId, EnemyAttackPhase phase) {
        if ("bone_ram".equals(attackId)) {
            if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) {
                this.entityData.set(DATA_CHARGING, true);
            } else if (phase == EnemyAttackPhase.STRIKE) {
                LivingEntity t = this.getTarget();
                if (t != null) {
                    Vec3 dir = t.position().subtract(this.position()).normalize();
                    this.setDeltaMovement(dir.scale(1.15));
                    this.hurtMarked = true;
                }
            } else if (phase == EnemyAttackPhase.RECOVER || phase == EnemyAttackPhase.IDLE) {
                this.entityData.set(DATA_CHARGING, false);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && fromFront(source)
                && !AffinityService.incomingTags(source, this).contains(DamageTag.BLUNT)) {
            HitSounds.guard(this, source, Surface.BONE);
            return super.hurt(source, amount * SeaRules.PLATEHEAD_FRONT_MULT);
        }
        return super.hurt(source, amount);
    }

    private boolean fromFront(DamageSource source) {
        Entity src = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
        if (src == null) return false;
        Vec3 to = src.position().subtract(this.position());
        double yaw = Math.toDegrees(Math.atan2(-to.x, to.z));
        return Math.abs(Mth.wrapDegrees(yaw - this.yBodyRot)) <= SeaRules.PLATEHEAD_FRONT_ARC_DEG;
    }

    public static boolean canSpawnPlatehead(EntityType<PlateheadEntity> type, ServerLevelAccessor level,
                                            MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return canSpawnInSeaZone(type, level, spawnType, pos, random, SPAWN_ZONES, 4, 64);
    }
}
