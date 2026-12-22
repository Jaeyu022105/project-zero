package com.projectzero.myth.mobs;

import com.projectzero.ProjectZero;
import com.projectzero.myth.MythRules;
import com.projectzero.wave.base.WaveHostile;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Onestilt (Rank B, Infernal — DESIGN-DOCUMENT.md §33e).
 * Hops on one leg. Its cry (40-tick tell) ignites fire strictly on grass, tall grass, ferns and leaves
 * in a 6-block cone. Rain, water bucket splashes, or Frost damage ground it for 20 s (no cries, slower).
 *
 * <p>Parts for Claude's model: {@code body, neck, head, bone_beak, wing_l, wing_r, single_leg, foot, tail_plume}.
 * Synced state: {@code crying} (boolean), {@code grounded} (boolean), action byte from {@link WaveHostile}.
 * TODO(claude-sound): replace vanilla blaze/parrot sounds with sharp crane shriek and wing rustle.
 */
public class OnestiltEntity extends WaveHostile {
    public static final String MOB_KEY = "onestilt";

    private static final ResourceLocation GROUNDED_SLOW_ID = ProjectZero.id("onestilt_grounded");
    private static final EntityDataAccessor<Boolean> DATA_CRYING =
            SynchedEntityData.defineId(OnestiltEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_GROUNDED =
            SynchedEntityData.defineId(OnestiltEntity.class, EntityDataSerializers.BOOLEAN);

    private int cryCooldown = 80;
    private int cryTellTicks = 0;
    private int groundedTicks = 0;
    private int hopCooldown = 0;

    public OnestiltEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, MOB_KEY, 45);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return hostileAttributes(78.0, 9.0, 0.27, 26.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CRYING, false);
        builder.define(DATA_GROUNDED, false);
    }

    public boolean isCrying() {
        return entityData.get(DATA_CRYING);
    }

    public boolean isGrounded() {
        return entityData.get(DATA_GROUNDED);
    }

    public void groundFor(int ticks) {
        groundedTicks = Math.max(groundedTicks, ticks);
        cryTellTicks = 0;
        entityData.set(DATA_CRYING, false);
        entityData.set(DATA_GROUNDED, true);
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.getModifier(GROUNDED_SLOW_ID) == null) {
            speed.addTransientModifier(new AttributeModifier(GROUNDED_SLOW_ID, -0.35, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private void clearGrounded() {
        entityData.set(DATA_GROUNDED, false);
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(GROUNDED_SLOW_ID);
        }
    }

    @Override
    protected void registerGoals() {
        standardGoals(1.1, 3.0, true);
    }

    @Override
    protected boolean canFightNow() {
        return !isCrying();
    }

    @Override
    protected void waveServerTick() {
        if (isInWaterOrRain()) {
            groundFor(MythRules.ONESTILT_GROUNDED_TICKS);
        }
        if (groundedTicks > 0) {
            groundedTicks--;
            if (groundedTicks <= 0) {
                clearGrounded();
            }
        }

        // Single-leg hop movement toward target.
        LivingEntity target = getTarget();
        if (hopCooldown > 0) hopCooldown--;
        if (!isCrying() && onGround() && hopCooldown <= 0 && target != null) {
            Vec3 d = target.position().subtract(position());
            double h = Math.hypot(d.x, d.z);
            if (h > 2.0) {
                hopCooldown = isGrounded() ? 28 : 18;
                double push = isGrounded() ? 0.20 : 0.36;
                setDeltaMovement((d.x / h) * push, isGrounded() ? 0.30 : 0.48, (d.z / h) * push);
                hasImpulse = true;
            }
        }

        if (isGrounded()) return;

        if (cryTellTicks > 0) {
            cryTellTicks--;
            getNavigation().stop();
            if (target != null) getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (cryTellTicks == 0) {
                entityData.set(DATA_CRYING, false);
                ignitePlantsCone();
                cryCooldown = MythRules.ONESTILT_CRY_COOLDOWN;
            }
            return;
        }

        if (cryCooldown > 0) {
            cryCooldown--;
        } else if (target != null && target.isAlive() && distanceToSqr(target) <= 10.0 * 10.0) {
            cryTellTicks = MythRules.ONESTILT_CRY_TELL_TICKS;
            entityData.set(DATA_CRYING, true);
            playSound(SoundEvents.BLAZE_AMBIENT, 1.3F, 1.5F);
            playAction(ACT_ALERT, MythRules.ONESTILT_CRY_TELL_TICKS);
        }
    }

    /** Sets fire ONLY on grass, tall grass, ferns, and leaves in a 6-block forward cone. */
    private void ignitePlantsCone() {
        if (!(level() instanceof ServerLevel sl)) return;
        Vec3 forward = Vec3.directionFromRotation(0.0F, getYRot()).normalize();
        BlockPos origin = blockPosition();
        int range = (int) Math.ceil(MythRules.ONESTILT_CRY_RANGE);
        for (int dx = -range; dx <= range; dx++) {
            for (int dz = -range; dz <= range; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist < 1.0 || dist > MythRules.ONESTILT_CRY_RANGE) continue;
                Vec3 dir = new Vec3(dx / dist, 0, dz / dist);
                if (dir.dot(forward) < 0.65) continue;
                for (int dy = -2; dy <= 3; dy++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    BlockState state = sl.getBlockState(p);
                    if (!isBurnablePlant(state) || !safeToBurn(sl, p)) continue;
                    if (state.is(Blocks.GRASS_BLOCK)) {
                        if (sl.isEmptyBlock(p.above())) sl.setBlock(p.above(), Blocks.FIRE.defaultBlockState(), 3);
                    } else {
                        sl.setBlock(p, Blocks.FIRE.defaultBlockState(), 3);   // the plant burns away
                    }
                }
            }
        }
        playSound(SoundEvents.FIRECHARGE_USE, 1.2F, 0.9F);
        playAction(ACT_STRIKE, 10);
    }

    private static boolean isBurnablePlant(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.SHORT_GRASS)
                || state.is(Blocks.TALL_GRASS)
                || state.is(Blocks.FERN)
                || state.is(Blocks.LARGE_FERN);
    }

    /**
     * Grass fires only (§33e: "no block loss beyond grass and leaves"). Vanilla fire spreads to anything flammable,
     * so a spot is skipped inside a town and wherever a flammable block that isn't grass sits within 3 blocks
     * (logs, planks, leaves, wool, hay...). Leaves are never lit for the same reason: they touch the trunk
     * (Claude 2026-12-22 review).
     */
    private static boolean safeToBurn(ServerLevel sl, BlockPos p) {
        if (!com.projectzero.myth.MythSpawns.isOutsideTown(sl, p)) return false;
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-3, -1, -3), p.offset(3, 3, 3))) {
            BlockState s = sl.getBlockState(q);
            if (s.isAir() || isBurnablePlant(s)) continue;
            if (s.ignitedByLava() || s.is(BlockTags.LEAVES)) return false;
        }
        return true;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PARROT_IMITATE_BLAZE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BLAZE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BLAZE_DEATH;
    }
}
