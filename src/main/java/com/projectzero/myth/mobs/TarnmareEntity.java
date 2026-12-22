package com.projectzero.myth.mobs;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.myth.MythRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Tarnmare (Rank C, Aquatic — DESIGN-DOCUMENT.md §33e).
 * Stands calmly in shallows wearing a reed saddle. When a player tries to mount it,
 * it bolts into the nearest deep water and holds the rider submerged for 4 s unless hit.
 * Then it fights with kicks and lunging bites.
 *
 * <p>Parts for Claude's model: {@code body, neck, head, jaw, mane_weed, leg_fl, leg_fr, leg_bl, leg_br, tail, reed_saddle}.
 * Synced state: {@code lure} (boolean), {@code bolting} (boolean), action byte from {@link WaveHostile}.
 * TODO(claude-sound): replace vanilla horse/drowned sounds with wet kelpie whinny and drag sounds.
 */
public class TarnmareEntity extends WaveHostile {
    public static final String MOB_KEY = "tarnmare";

    private static final EntityDataAccessor<Boolean> DATA_LURE =
            SynchedEntityData.defineId(TarnmareEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_BOLTING =
            SynchedEntityData.defineId(TarnmareEntity.class, EntityDataSerializers.BOOLEAN);

    private int boltTicks = 0;
    private @Nullable BlockPos deepTarget = null;
    private @Nullable Entity trappedRider = null;

    public TarnmareEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 25);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(55.0, 7.0, 0.28, 24.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LURE, true);
        builder.define(DATA_BOLTING, false);
    }

    /** Model form: 2 wears the reed saddle (f2_saddle) while it waits as a lure. */
    @Override
    public int waveForm() {
        return isLure() ? 2 : 1;
    }

    public boolean isLure() {
        return entityData.get(DATA_LURE);
    }

    public void setLure(boolean lure) {
        entityData.set(DATA_LURE, lure);
    }

    public boolean isBolting() {
        return entityData.get(DATA_BOLTING);
    }

    public void setBolting(boolean bolting) {
        entityData.set(DATA_BOLTING, bolting);
    }

    @Override
    protected void registerGoals() {
        standardGoals(1.25, 2.2, true);
    }

    @Override
    protected boolean canFightNow() {
        return !isLure() && !isBolting();
    }

    @Override
    protected boolean wantsToHunt(LivingEntity target) {
        return !isLure() && !isBolting();
    }

    @Override
    protected String styleFor(String attackId) {
        return "kick".equals(attackId) ? "kick" : "bite";
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isLure() && !isBolting()) {
            return super.mobInteract(player, hand);
        }
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (isLure()) {
            setLure(false);
            setBolting(true);
            boltTicks = MythRules.TARNMARE_BOLT_TICKS;
            trappedRider = player;
            player.startRiding(this, true);
            deepTarget = findDeepestWater(MythRules.TARNMARE_DEEP_WATER_SEARCH);
            playSound(SoundEvents.HORSE_ANGRY, 1.1F, 0.7F);
            setTarget(player);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    /** Called when any hit lands on the Tarnmare during a bolt: breaks the hold immediately. */
    public void onHitBreakHold() {
        if (isLure()) {
            setLure(false);
        }
        if (isBolting()) {
            releaseRider();
        }
    }

    private void releaseRider() {
        setBolting(false);
        boltTicks = 0;
        deepTarget = null;
        if (trappedRider != null) {
            if (trappedRider.getVehicle() == this) {
                trappedRider.stopRiding();
            }
            trappedRider = null;
        } else {
            ejectPassengers();
        }
    }

    @Override
    protected void waveServerTick() {
        if (!isBolting()) return;
        boltTicks--;

        // Keep trapped rider locked on until timer expires or a hit breaks the hold.
        if (trappedRider != null && trappedRider.isAlive()) {
            if (trappedRider.getVehicle() != this) {
                trappedRider.startRiding(this, true);
            }
        }

        if (deepTarget == null || blockPosition().distSqr(deepTarget) < 2.5) {
            deepTarget = findDeepestWater(MythRules.TARNMARE_DEEP_WATER_SEARCH);
        }
        if (deepTarget != null) {
            getNavigation().moveTo(deepTarget.getX() + 0.5, deepTarget.getY(), deepTarget.getZ() + 0.5, 1.6);
            Vec3 to = Vec3.atCenterOf(deepTarget).subtract(position());
            double hLen = Math.hypot(to.x, to.z);
            if (hLen > 0.2) {
                double sinkY = isInWater() ? -0.18 : 0.0;
                setDeltaMovement((to.x / hLen) * 0.34, sinkY, (to.z / hLen) * 0.34);
                hurtMarked = true;
            }
        } else if (isInWater()) {
            setDeltaMovement(getDeltaMovement().x * 0.85, -0.22, getDeltaMovement().z * 0.85);
            hurtMarked = true;
        }

        if (boltTicks <= 0 || (trappedRider != null && !trappedRider.isAlive())) {
            releaseRider();
        }
    }

    @Override
    protected void onWavePhase(String attackId, EnemyAttackPhase phase) {
        if ("lunge_bite".equals(attackId) && phase == EnemyAttackPhase.STRIKE && getTarget() != null) {
            Vec3 d = getTarget().position().subtract(position()).normalize();
            setDeltaMovement(d.x * 0.55, 0.2, d.z * 0.55);
            hasImpulse = true;
        }
    }

    @Override
    public boolean canDrownInFluidType(net.minecraftforge.fluids.FluidType type) {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean canRiderInteract() {
        return true;
    }

    private @Nullable BlockPos findDeepestWater(int radius) {
        BlockPos origin = blockPosition();
        BlockPos best = null;
        int bestDepth = 0;
        for (int dx = -radius; dx <= radius; dx += 2) {
            for (int dz = -radius; dz <= radius; dz += 2) {
                BlockPos top = origin.offset(dx, 0, dz);
                // Probe downward from slightly above current position for water column depth.
                BlockPos p = top.above(2);
                while (p.getY() > origin.getY() - 8 && !level().getFluidState(p).is(FluidTags.WATER)) {
                    p = p.below();
                }
                if (!level().getFluidState(p).is(FluidTags.WATER)) continue;
                int depth = 0;
                BlockPos dPos = p;
                while (depth < 10 && level().getFluidState(dPos).is(FluidTags.WATER)) {
                    depth++;
                    dPos = dPos.below();
                }
                if (depth > bestDepth) {
                    bestDepth = depth;
                    best = p.below(Math.max(0, depth - 1));
                }
            }
        }
        return best;
    }

    @Override
    public void die(DamageSource source) {
        releaseRider();
        super.die(source);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Lure", isLure());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Lure")) setLure(tag.getBoolean("Lure"));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.HORSE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.HORSE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.HORSE_DEATH;
    }
}
