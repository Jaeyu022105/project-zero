package com.projectzero.sea.mobs;

import com.projectzero.sea.SeaRules;
import com.projectzero.sea.SeaZone;
import com.projectzero.wave.base.WaveSwimmer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Lanternray (peaceful, The Blue / The Drop): glowing manta-like ray that follows a swimming player
 * for 30–60 s. 25% of them gently lead the player toward a nearby underwater air pocket or chest-bearing
 * ruin within 48 blocks (never a HUD marker).
 *
 * <p>Parts for Claude's model: {@code body, wing_left, wing_right, tail, amber_lights}.
 * Synced state: {@code following} ({@link #isFollowing()}).
 */
public class LanternrayEntity extends WaveSwimmer {
    public static final String MOB_KEY = "lanternray";
    private static final EntityDataAccessor<Boolean> DATA_FOLLOWING =
            SynchedEntityData.defineId(LanternrayEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EnumSet<SeaZone> SPAWN_ZONES = EnumSet.of(SeaZone.THE_BLUE, SeaZone.THE_DROP);

    private boolean guideRay = false;
    private int followTicksLeft = 0;
    private @Nullable BlockPos guideTarget = null;
    private int scanCooldown = 0;

    public LanternrayEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 6);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(SeaRules.LANTERNRAY_HP, 0.0, SeaRules.LANTERNRAY_SPEED, 20.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FOLLOWING, false);
    }

    public boolean isFollowing() {
        return this.entityData.get(DATA_FOLLOWING);
    }

    public void setFollowing(boolean following) {
        this.entityData.set(DATA_FOLLOWING, following);
    }

    @Override
    protected boolean alwaysGlows() {
        return true;
    }

    @Override
    protected boolean isPeacefulSea() {
        return true;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new RandomSwimmingGoal(this, 0.85, 35));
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
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                                  MobSpawnType reason, @Nullable SpawnGroupData data) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, data);
        this.guideRay = this.random.nextFloat() < SeaRules.LANTERNRAY_GUIDE_CHANCE;
        return out;
    }

    @Override
    protected void waveServerTick() {
        super.waveServerTick();
        Player near = this.level().getNearestPlayer(this, 18.0);
        if (followTicksLeft <= 0 && near != null && near.isInWater()) {
            int range = SeaRules.LANTERNRAY_FOLLOW_MAX_TICKS - SeaRules.LANTERNRAY_FOLLOW_MIN_TICKS;
            followTicksLeft = SeaRules.LANTERNRAY_FOLLOW_MIN_TICKS + this.random.nextInt(range + 1);
            setFollowing(true);
            if (guideRay) guideTarget = null;
        }

        if (followTicksLeft > 0) {
            followTicksLeft--;
            if (followTicksLeft == 0 || near == null || !near.isAlive()) {
                followTicksLeft = 0;
                setFollowing(false);
                guideTarget = null;
                return;
            }
            if (guideRay) {
                if (scanCooldown > 0) scanCooldown--;
                if (guideTarget == null && scanCooldown <= 0) {
                    guideTarget = findInterestingUnderwaterSpot(this.blockPosition());
                    scanCooldown = 120;
                }
                if (guideTarget != null) {
                    Vec3 toTarget = Vec3.atCenterOf(guideTarget);
                    // Stay ahead of player while drifting toward the ruin/air pocket.
                    if (this.distanceTo(near) < 12.0) {
                        swimToward(toTarget, SeaRules.LANTERNRAY_SPEED * 1.15, 10.0F);
                    } else {
                        swimToward(near.position().add(0.0, 1.5, 0.0), SeaRules.LANTERNRAY_SPEED, 10.0F);
                    }
                    return;
                }
            }
            Vec3 followPos = near.position().add(0.0, 1.6, 0.0).add(near.getLookAngle().scale(3.0));
            swimToward(followPos, SeaRules.LANTERNRAY_SPEED, 10.0F);
        }
    }

    /** Sample-scans within 48 blocks (loaded chunks only) for a chest-bearing ruin or submerged air pocket. */
    private @Nullable BlockPos findInterestingUnderwaterSpot(BlockPos origin) {
        int r = SeaRules.LANTERNRAY_GUIDE_SCAN_RADIUS;
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dx = -r; dx <= r; dx += 6) {
            for (int dz = -r; dz <= r; dz += 6) {
                for (int dy = -20; dy <= 8; dy += 4) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    if (!this.level().isLoaded(p)) continue;
                    double d = p.distSqr(origin);
                    if (d >= bestDist || d < 36.0) continue;
                    if (this.level().getBlockEntity(p) instanceof ChestBlockEntity) {
                        bestDist = d;
                        best = p.immutable();
                    } else if (best == null && this.level().getBlockState(p).isAir()
                            && this.level().getBlockState(p.above(2)).isSolid()
                            && p.getY() < this.level().getSeaLevel() - 5) {
                        bestDist = d;
                        best = p.immutable();
                    }
                }
            }
        }
        return best;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("GuideRay", guideRay);
        tag.putInt("FollowTicks", followTicksLeft);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        guideRay = tag.getBoolean("GuideRay");
        followTicksLeft = tag.getInt("FollowTicks");
        setFollowing(followTicksLeft > 0);
    }

    public static boolean canSpawnLanternray(EntityType<LanternrayEntity> type, ServerLevelAccessor level,
                                             MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return canSpawnInSeaZone(type, level, spawnType, pos, random, SPAWN_ZONES, 8, 64);
    }
}
