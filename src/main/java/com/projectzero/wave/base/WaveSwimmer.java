package com.projectzero.wave.base;

import com.projectzero.sea.SeaRules;
import com.projectzero.sea.SeaZone;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Shared 3D swimming base built on top of {@link WaveHostile}'s five-phase attack framework
 * (DESIGN-DOCUMENT.md §33a, §33b).
 *
 * <p>Provides: {@link WaterBoundPathNavigation}, smooth 3D swimming control, no drowning, slow land drying
 * (unless amphibious), synced glow-layer flag for dark zones, long-range positional call sound hook,
 * and shared {@link SeaZone} spawn predicate.
 */
public abstract class WaveSwimmer extends WaveHostile {
    private static final EntityDataAccessor<Boolean> DATA_GLOW =
            SynchedEntityData.defineId(WaveSwimmer.class, EntityDataSerializers.BOOLEAN);

    private int callTimer = 80;
    private int zoneCheckTimer = 0;

    protected WaveSwimmer(EntityType<? extends Monster> type, Level level, String mobKey, int xp) {
        super(type, level, mobKey, xp);
        this.moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.02F, 0.1F, true);
        this.lookControl = new SmoothSwimmingLookControl(this, 10);
        this.setPathfindingMalus(PathType.WATER, 0.0F);
        this.callTimer = 60 + this.random.nextInt(120);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WaterBoundPathNavigation(this, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_GLOW, false);
    }

    /** True when the creature should render its full-bright bioluminescent glow layer (Blue and below). */
    public boolean hasGlowLayer() {
        return this.entityData.get(DATA_GLOW);
    }

    public void setGlowLayer(boolean glow) {
        this.entityData.set(DATA_GLOW, glow);
    }

    protected boolean alwaysGlows() {
        return false;
    }

    protected boolean isAmphibious() {
        return false;
    }

    /** Optional long-range leviathan call sound event (audible up to ~128 blocks). */
    protected @Nullable SoundEvent callSound() {
        return null;
    }

    protected int roamCallInterval() {
        return SeaRules.HOLLOWCRY_ROAM_CALL_TICKS;
    }

    protected int huntCallInterval() {
        return SeaRules.HOLLOWCRY_HUNT_CALL_TICKS;
    }

    protected void onCallSoundPlayed() {}

    @Override
    protected void waveServerTick() {
        // Update glow flag based on sea zone every 20 ticks.
        if (++zoneCheckTimer >= 20) {
            zoneCheckTimer = 0;
            SeaZone zone = SeaZone.of(this.level(), this.blockPosition());
            boolean wantGlow = alwaysGlows() || zone.isDarkZone();
            if (hasGlowLayer() != wantGlow) {
                setGlowLayer(wantGlow);
            }
        }

        // Long-range positional call sound hook for leviathans.
        SoundEvent call = callSound();
        if (call != null) {
            callTimer--;
            if (callTimer <= 0) {
                boolean hunting = this.getTarget() != null && this.getTarget().isAlive();
                int base = hunting ? huntCallInterval() : roamCallInterval();
                callTimer = Math.max(40, base + this.random.nextInt(Math.max(20, base / 3)));
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        call, SoundSource.HOSTILE, SeaRules.LEVIATHAN_CALL_VOLUME,
                        0.92F + this.random.nextFloat() * 0.16F);
                onCallSoundPlayed();
            }
        }
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    protected boolean isAffectedByFluids() {
        return false;
    }

    @Override
    public void baseTick() {
        int air = this.getAirSupply();
        super.baseTick();
        handleWaterAirSupply(air);
    }

    protected void handleWaterAirSupply(int previousAir) {
        if (this.isAlive() && !this.isInWaterOrBubble() && !this.isAmphibious()) {
            this.setAirSupply(previousAir - 1);
            if (this.getAirSupply() == -20) {
                this.setAirSupply(0);
                this.hurt(this.damageSources().drown(), 2.0F);
            }
        } else {
            this.setAirSupply(300);
        }
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isControlledByLocalInstance() && this.isInWater()) {
            this.moveRelative(this.getSpeed(), travelVector);
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.9D));
            if (this.getTarget() == null) {
                this.setDeltaMovement(this.getDeltaMovement().add(0.0D, -0.002D, 0.0D));
            }
        } else {
            super.travel(travelVector);
        }
    }

    /** Gentle 3D steering helper for swimming creatures with custom patrol/chase motion. */
    protected void swimToward(Vec3 target, double speed, float turnRateDeg) {
        Vec3 diff = target.subtract(this.position());
        double len = diff.length();
        if (len < 0.2) return;
        Vec3 want = diff.scale(speed / len);
        this.setDeltaMovement(this.getDeltaMovement().lerp(want, 0.16));
        float targetYaw = (float) (Mth.atan2(diff.z, diff.x) * Mth.RAD_TO_DEG) - 90.0F;
        this.setYRot(Mth.approachDegrees(this.getYRot(), targetYaw, turnRateDeg));
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();
    }

    @Override
    public boolean checkSpawnObstruction(net.minecraft.world.level.LevelReader level) {
        return level.isUnobstructed(this);
    }

    /** Shared natural spawn check: verifies water, allowed {@link SeaZone}s, and water depth band. */
    public static boolean canSpawnInSeaZone(EntityType<? extends Monster> type, ServerLevelAccessor level,
                                            MobSpawnType spawnType, BlockPos pos, RandomSource random,
                                            EnumSet<SeaZone> allowedZones, int minDepthAbove, int maxDepthAbove) {
        if (spawnType == MobSpawnType.SPAWN_EGG || spawnType == MobSpawnType.COMMAND || spawnType == MobSpawnType.SPAWNER) {
            return true;
        }
        if (!level.getFluidState(pos).is(FluidTags.WATER)) return false;
        if (!(level.getLevel() instanceof Level lvl)) return false;
        SeaZone zone = SeaZone.of(lvl, pos);
        if (!allowedZones.contains(zone)) return false;
        int depth = SeaZone.waterDepthAbove(lvl, pos);
        return depth >= minDepthAbove && depth <= maxDepthAbove;
    }
}
