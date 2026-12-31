package com.projectzero.mobs.drake.habits;

import com.projectzero.mobs.drake.AbstractWyrmEntity;
import com.projectzero.mobs.drake.WyrmKind;
import com.projectzero.mobs.drake.WyrmRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/**
 * Idle and reactive animal habits goal for all {@link AbstractWyrmEntity} kinds
 * (DESIGN-DOCUMENT.md §26d Task 4).
 *
 * <p>Runs when idle (no combat target, not ridden), sets synced {@link WyrmHabit} + {@code habitTick}
 * + look target so Claude's models can pose each habit, respects {@code wildOk}, avoids repeating
 * the same habit twice in a row, and uses a 30–90 s cooldown between random idle habits.
 */
public final class WyrmHabitGoal extends Goal {
    private final AbstractWyrmEntity wyrm;

    private WyrmHabit active = WyrmHabit.NONE;
    private WyrmHabit lastRandomHabit = WyrmHabit.NONE;
    private int ticksLeft = 0;
    private int randomCooldown = 200;

    private @Nullable BlockPos targetPos = null;
    private @Nullable Entity targetEntity = null;
    private ItemStack carriedShiny = ItemStack.EMPTY;
    private BlockPos restSpot = null;

    // Reactive triggers (queued from events or owner interaction).
    private @Nullable BlockPos pendingStartlePos = null;
    private long ownerLastSeenTick = -1L;
    private boolean pendingPlayBow = false;
    private @Nullable Entity pendingLoom = null;
    private int loomCooldown = 0;
    private int loomScan = 0;

    public WyrmHabitGoal(AbstractWyrmEntity wyrm) {
        this.wyrm = wyrm;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** Queues a {@link WyrmHabit#STARTLE} reaction to a loud nearby event (explosion, thunder, bell). */
    public void triggerStartle(BlockPos sourcePos) {
        if (wyrm.isVehicle() || wyrm.getTarget() != null) return;
        this.pendingStartlePos = sourcePos.immutable();
    }

    /**
     * Queues the menace loom ({@link WyrmHabit#THREAT_LOOM}) at {@code threat}. Returns false when the wyrm
     * cannot loom now (ridden, tamed, sitting, already fighting), so the caller attacks without a warning.
     */
    public boolean triggerLoom(Entity threat) {
        if (wyrm.isVehicle() || wyrm.isTamed() || wyrm.isSitting() || wyrm.getTarget() != null) return false;
        if (active == WyrmHabit.THREAT_LOOM && ticksLeft > 0) return true;
        pendingLoom = threat;
        return true;
    }

    /** Triggers {@link WyrmHabit#PURR} immediately when the owner sneaks and touches with empty hand. */
    public void triggerPurr(Player owner) {
        if (wyrm.isVehicle() || wyrm.getTarget() != null) return;
        startSpecific(WyrmHabit.PURR, WyrmHabit.PURR.defaultDurationTicks, owner, BlockPos.ZERO);
        if (wyrm.level() instanceof ServerLevel sl) {
            sl.playSound(null, wyrm.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL,
                    SoundSource.NEUTRAL, 0.45F, 0.48F);
            sl.sendParticles(ParticleTypes.HEART,
                    wyrm.getX(), wyrm.getY() + wyrm.getBbHeight() * 0.7, wyrm.getZ(),
                    5, 0.4, 0.3, 0.4, 0.02);
        }
        wyrm.setTrust(Math.min(WyrmRules.TRUST_MAX, wyrm.trust() + 1));
    }

    /** Starts a habit where it stands (/pz wyvern habit), whether or not the place is right for it. */
    public void force(WyrmHabit habit) {
        pendingStartlePos = null;
        startSpecific(habit, habit.defaultDurationTicks, null, BlockPos.ZERO);
    }

    private void updateOwnerAbsenceTracking() {
        if (!wyrm.isTamed()) return;
        Player owner = wyrm.owner();
        long now = wyrm.level().getGameTime();
        if (owner != null && owner.isAlive() && wyrm.distanceToSqr(owner) <= 196.0) {
            if (ownerLastSeenTick > 0L && (now - ownerLastSeenTick) >= WyrmRules.PLAY_BOW_ABSENCE_TICKS) {
                pendingPlayBow = true;
            }
            ownerLastSeenTick = now;
        } else if (ownerLastSeenTick < 0L) {
            ownerLastSeenTick = now;
        }
    }

    @Override
    public boolean canUse() {
        if (wyrm.level().isClientSide()) return false;
        if (wyrm.isVehicle() || wyrm.getTarget() != null) return false;
        if (wyrm.isSitting()) return false;   // holding position: habits wait (SitGoal owns movement)
        if (wyrm.habit() == WyrmHabit.TRUST_BOW) return false;

        updateOwnerAbsenceTracking();
        if (loomCooldown > 0) loomCooldown--;

        // 0. Reactive: the menace loom, queued by the attack check or seen here (an armed or sprinting
        //    player close to a wild adult).
        if (pendingLoom == null && wyrm.isWildAdult() && loomCooldown <= 0 && ++loomScan >= 20) {
            loomScan = 0;
            pendingLoom = findLoomThreat();
        }
        if (pendingLoom != null) {
            Entity threat = pendingLoom;
            pendingLoom = null;
            if (threat.isAlive() && wyrm.onGround()) {
                startLoom(threat);
                return true;
            }
        }

        // 1. Reactive: STARTLE from loud nearby event.
        if (pendingStartlePos != null) {
            BlockPos pos = pendingStartlePos;
            pendingStartlePos = null;
            startSpecific(WyrmHabit.STARTLE, WyrmHabit.STARTLE.defaultDurationTicks, null, pos);
            return true;
        }

        // 2. Reactive: PLAY_BOW when owner returns after 5+ minutes away.
        if (pendingPlayBow && wyrm.isTamed()) {
            pendingPlayBow = false;
            Player owner = wyrm.owner();
            if (owner != null && owner.isAlive()) {
                startSpecific(WyrmHabit.PLAY_BOW, WyrmHabit.PLAY_BOW.defaultDurationTicks, owner, BlockPos.ZERO);
                return true;
            }
        }

        // 3. Reactive: CHASE_LIGHT when owner holds a lantern/torch/glowstone and looks at ground within 8 blocks.
        if (wyrm.isTamed()) {
            BlockPos lightSpot = findOwnerLightSpot();
            if (lightSpot != null) {
                startSpecific(WyrmHabit.CHASE_LIGHT, WyrmHabit.CHASE_LIGHT.defaultDurationTicks, wyrm.owner(), lightSpot);
                return true;
            }
        }

        // Already running a direct reactive habit (e.g. PURR).
        if (active != WyrmHabit.NONE && ticksLeft > 0) return true;

        // 4. Weighted random idle habit on 30–90 s cooldown, with the ground under its feet.
        if (wyrm.wyrmKind().bodyPlan() != WyrmKind.BodyPlan.SERPENT && !wyrm.canIdleHabit()) return false;
        if (--randomCooldown > 0) return false;
        randomCooldown = WyrmRules.HABIT_COOLDOWN_MIN_TICKS
                + wyrm.getRandom().nextInt(WyrmRules.HABIT_COOLDOWN_MAX_TICKS - WyrmRules.HABIT_COOLDOWN_MIN_TICKS + 1);

        return pickAndStartRandomHabit();
    }

    @Override
    public boolean canContinueToUse() {
        if (wyrm.isVehicle() || wyrm.getTarget() != null || wyrm.isSitting()) return false;
        if (active == WyrmHabit.NONE || ticksLeft <= 0) return false;
        if (pendingLoom != null && active != WyrmHabit.THREAT_LOOM) return false;   // a threat cuts any idle habit short
        if (active == WyrmHabit.CHASE_LIGHT && findOwnerLightSpot() == null) return false;
        return true;
    }

    @Override
    public void start() {
        if (restSpot == null) restSpot = wyrm.blockPosition().immutable();
        if (active == WyrmHabit.STARTLE && targetPos != null) {
            Vec3 away = wyrm.position().subtract(Vec3.atCenterOf(targetPos));
            double h = Math.max(0.1, Math.hypot(away.x, away.z));
            wyrm.setDeltaMovement(away.x / h * 0.45, 0.34, away.z / h * 0.45);
        }
    }

    @Override
    public void tick() {
        if (ticksLeft > 0) ticksLeft--;
        int elapsed = wyrm.habitTick();

        switch (active) {
            case CURIOUS_SNIFF -> tickCuriousSniff();
            case SHINY_GRAB -> tickShinyGrab();
            case SUN_BASK -> tickSunBask();
            case PREEN -> wyrm.getNavigation().stop();
            case NEST_CIRCLE -> tickNestCircle(elapsed);
            case WARM_THE_BED -> tickWarmTheBed(elapsed);
            case CHASE_LIGHT -> tickChaseLight();
            case PURR -> {
                wyrm.getNavigation().stop();
                if (targetEntity != null) wyrm.getLookControl().setLookAt(targetEntity, 16.0F, 16.0F);
            }
            case PLAY_BOW -> tickPlayBow(elapsed);
            case STARTLE -> tickStartle(elapsed);
            case SHADE_SHUFFLE -> tickShadeShuffle();
            case FISHING -> tickFishing(elapsed);
            case SNOW_ROLL -> tickSnowRoll(elapsed);
            case BACK_SCRATCH -> tickBackScratch(elapsed);
            case EMBER_SIT -> tickEmberSit();
            case STORM_DANCE -> tickStormDance(elapsed);
            case THREAT_LOOM -> tickLoom(elapsed);
            case REST -> tickRest();
            case DUST_BATH -> tickDustBath(elapsed);
            case STATUE -> wyrm.getNavigation().stop();
            case SPLASH_PLAY -> tickSplash(elapsed);
            default -> {}
        }
    }

    @Override
    public void stop() {
        if (!carriedShiny.isEmpty() && wyrm.level() instanceof ServerLevel sl) {
            sl.addFreshEntity(new ItemEntity(sl, wyrm.getX(), wyrm.getY() + 0.3, wyrm.getZ(), carriedShiny.copy()));
            carriedShiny = ItemStack.EMPTY;
        }
        active = WyrmHabit.NONE;
        ticksLeft = 0;
        targetPos = null;
        targetEntity = null;
        wyrm.clearHabit();
    }

    private void startSpecific(WyrmHabit habit, int duration, @Nullable Entity ent, BlockPos pos) {
        this.active = habit;
        this.ticksLeft = duration;
        this.targetEntity = ent;
        this.targetPos = pos.equals(BlockPos.ZERO) ? null : pos.immutable();
        wyrm.startHabit(habit, duration, ent != null ? ent.getId() : -1, pos);
    }

    private void startLoom(Entity threat) {
        loomCooldown = WyrmRules.LOOM_COOLDOWN_TICKS;
        startSpecific(WyrmHabit.THREAT_LOOM, WyrmRules.LOOM_TICKS, threat, BlockPos.ZERO);
        wyrm.getNavigation().stop();
    }

    /** Nearest visible survival player inside the loom range who is sprinting or holding a weapon. */
    private @Nullable Player findLoomThreat() {
        Player best = null;
        double bestSq = WyrmRules.LOOM_RANGE * WyrmRules.LOOM_RANGE;
        for (Player p : wyrm.level().getEntitiesOfClass(Player.class,
                wyrm.getBoundingBox().inflate(WyrmRules.LOOM_RANGE),
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator())) {
            if (!p.isSprinting() && !com.projectzero.mobs.drake.WyrmTrust.isHoldingWeapon(p.getMainHandItem())) continue;
            double d = wyrm.distanceToSqr(p);
            if (d < bestSq && wyrm.hasLineOfSight(p)) {
                best = p;
                bestSq = d;
            }
        }
        return best;
    }

    /** Rear up and hold still, glaring at the threat; a low growl as it rises and a hiss at the top. */
    private void tickLoom(int elapsed) {
        wyrm.getNavigation().stop();
        if (targetEntity == null || !targetEntity.isAlive()) {
            ticksLeft = Math.min(ticksLeft, 8);
            return;
        }
        wyrm.getLookControl().setLookAt(targetEntity, 30.0F, 30.0F);
        if (!(wyrm.level() instanceof ServerLevel sl)) return;
        float pitch = 0.55F + 0.35F / Math.max(0.5F, wyrm.getScale());
        if (elapsed == 2) {
            sl.playSound(null, wyrm.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 0.8F, pitch);
        } else if (elapsed == 16) {
            sl.playSound(null, wyrm.blockPosition(), SoundEvents.CAT_HISS, SoundSource.HOSTILE, 1.4F, pitch * 0.6F);
            Vec3 mouth = wyrm.position().add(wyrm.getLookAngle().scale(wyrm.getBbWidth() * 0.9))
                    .add(0, wyrm.getBbHeight() * 1.1, 0);
            sl.sendParticles(ParticleTypes.SMOKE, mouth.x, mouth.y, mouth.z, 8, 0.25, 0.15, 0.25, 0.02);
        }
    }

    // ---- Habit behaviors ----

    private void tickCuriousSniff() {
        if (targetEntity == null || !targetEntity.isAlive()) {
            ticksLeft = 0;
            return;
        }
        // Back off if a player moves fast!
        if (targetEntity instanceof Player p && (p.isSprinting() || p.getDeltaMovement().horizontalDistanceSqr() > 0.06)) {
            Vec3 away = wyrm.position().subtract(p.position());
            double h = Math.max(0.1, Math.hypot(away.x, away.z));
            wyrm.getNavigation().moveTo(wyrm.getX() + away.x / h * 4.0, wyrm.getY(), wyrm.getZ() + away.z / h * 4.0, 1.1);
            ticksLeft = Math.min(ticksLeft, 15);
            return;
        }
        double distSq = wyrm.distanceToSqr(targetEntity);
        wyrm.getLookControl().setLookAt(targetEntity, 20.0F, 20.0F);
        if (distSq > 6.25) {
            wyrm.getNavigation().moveTo(targetEntity, 0.85);
        } else {
            wyrm.getNavigation().stop();
        }
    }

    private void tickShinyGrab() {
        if (carriedShiny.isEmpty()) {
            if (targetEntity instanceof ItemEntity item && item.isAlive()) {
                wyrm.getLookControl().setLookAt(item, 20.0F, 20.0F);
                if (wyrm.distanceToSqr(item) > 4.0) {
                    wyrm.getNavigation().moveTo(item, 1.0);
                } else {
                    carriedShiny = item.getItem().split(1);
                    if (item.getItem().isEmpty()) item.discard();
                    wyrm.level().playSound(null, wyrm.blockPosition(), SoundEvents.ITEM_PICKUP,
                            SoundSource.NEUTRAL, 0.7F, 1.2F);
                }
            } else {
                ticksLeft = 0;
            }
        } else if (restSpot != null) {
            if (wyrm.blockPosition().distSqr(restSpot) > 4.0) {
                wyrm.getNavigation().moveTo(restSpot.getX() + 0.5, restSpot.getY(), restSpot.getZ() + 0.5, 0.95);
            } else {
                wyrm.getNavigation().stop();
                if (wyrm.level() instanceof ServerLevel sl) {
                    sl.addFreshEntity(new ItemEntity(sl, restSpot.getX() + 0.5, restSpot.getY() + 0.3, restSpot.getZ() + 0.5, carriedShiny.copy()));
                }
                carriedShiny = ItemStack.EMPTY;
                ticksLeft = 0;
            }
        }
    }

    private void tickSunBask() {
        if (!wyrm.level().isDay() || wyrm.level().isRaining()) {
            ticksLeft = 0;
            return;
        }
        if (targetPos != null && wyrm.blockPosition().distSqr(targetPos) > 4.0) {
            wyrm.getNavigation().moveTo(targetPos.getX() + 0.5, targetPos.getY(), targetPos.getZ() + 0.5, 0.85);
        } else {
            wyrm.getNavigation().stop();
        }
    }

    private void tickNestCircle(int elapsed) {
        BlockPos center = restSpot != null ? restSpot : wyrm.blockPosition();
        if (elapsed < 70) {
            // Circle the rest spot twice before lying curled.
            float angle = elapsed * 0.18F;
            double rx = center.getX() + 0.5 + Math.cos(angle) * 2.2;
            double rz = center.getZ() + 0.5 + Math.sin(angle) * 2.2;
            wyrm.getNavigation().moveTo(rx, center.getY(), rz, 0.85);
        } else {
            wyrm.getNavigation().stop();
        }
    }

    private void tickWarmTheBed(int elapsed) {
        wyrm.getNavigation().stop();
        if (elapsed >= 10 && elapsed <= 45 && elapsed % 5 == 0 && wyrm.level() instanceof ServerLevel sl) {
            // Short low flame puff onto the ground (zero fire blocks left behind).
            Vec3 ahead = wyrm.position().add(wyrm.getLookAngle().scale(1.8));
            sl.sendParticles(ParticleTypes.FLAME, ahead.x, wyrm.getY() + 0.15, ahead.z, 5, 0.35, 0.05, 0.35, 0.02);
            if (elapsed == 10) {
                sl.playSound(null, wyrm.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.NEUTRAL, 0.5F, 0.7F);
            }
        }
    }

    private void tickChaseLight() {
        BlockPos spot = findOwnerLightSpot();
        if (spot == null) {
            ticksLeft = 0;
            return;
        }
        targetPos = spot;
        wyrm.setHabitLookPos(spot);
        wyrm.getLookControl().setLookAt(spot.getX() + 0.5, spot.getY() + 0.2, spot.getZ() + 0.5, 28.0F, 28.0F);
        double dSq = wyrm.distanceToSqr(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
        if (dSq > 3.5) {
            wyrm.getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 1.2);
            if (wyrm.onGround() && wyrm.tickCount % 22 == 0) {
                Vec3 to = Vec3.atCenterOf(spot).subtract(wyrm.position());
                double h = Math.max(0.1, Math.hypot(to.x, to.z));
                wyrm.setDeltaMovement(to.x / h * 0.45, 0.32, to.z / h * 0.45);
            }
        } else {
            wyrm.getNavigation().stop();
        }
    }

    private void tickPlayBow(int elapsed) {
        if (!(targetEntity instanceof Player owner) || !owner.isAlive()) {
            ticksLeft = 0;
            return;
        }
        wyrm.getLookControl().setLookAt(owner, 25.0F, 25.0F);
        if (elapsed >= 30 && elapsed < 80) {
            // Bound joyfully once around the returning owner.
            float angle = (elapsed - 30) * 0.13F;
            double rx = owner.getX() + Math.cos(angle) * 3.8;
            double rz = owner.getZ() + Math.sin(angle) * 3.8;
            wyrm.getNavigation().moveTo(rx, owner.getY(), rz, 1.25);
        } else {
            wyrm.getNavigation().stop();
        }
    }

    private void tickStartle(int elapsed) {
        if (targetPos != null && elapsed > 20) {
            wyrm.getLookControl().setLookAt(targetPos.getX() + 0.5, targetPos.getY() + 0.5, targetPos.getZ() + 0.5, 24.0F, 24.0F);
        }
    }

    private void tickShadeShuffle() {
        if (targetPos != null && wyrm.blockPosition().distSqr(targetPos) > 2.25) {
            wyrm.getNavigation().moveTo(targetPos.getX() + 0.5, targetPos.getY(), targetPos.getZ() + 0.5, 1.0);
        } else {
            wyrm.getNavigation().stop();
        }
    }

    private void tickFishing(int elapsed) {
        if (targetPos != null && elapsed < 80) {
            if (wyrm.blockPosition().distSqr(targetPos) > 3.0) {
                wyrm.getNavigation().moveTo(targetPos.getX() + 0.5, targetPos.getY(), targetPos.getZ() + 0.5, 0.95);
            } else {
                wyrm.getNavigation().stop();
                if (elapsed == 75 && wyrm.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.SPLASH, targetPos.getX() + 0.5, targetPos.getY() + 0.8, targetPos.getZ() + 0.5,
                            10, 0.3, 0.2, 0.3, 0.05);
                    if (wyrm.isTamed() && wyrm.owner() != null) {
                        carriedShiny = new ItemStack(Items.COD);
                    }
                }
            }
        } else if (!carriedShiny.isEmpty() && wyrm.owner() != null) {
            Player owner = wyrm.owner();
            if (wyrm.distanceToSqr(owner) > 6.25) {
                wyrm.getNavigation().moveTo(owner, 1.05);
            } else {
                if (wyrm.level() instanceof ServerLevel sl) {
                    sl.addFreshEntity(new ItemEntity(sl, owner.getX(), owner.getY() + 0.4, owner.getZ(), carriedShiny.copy()));
                }
                carriedShiny = ItemStack.EMPTY;
                ticksLeft = 0;
            }
        }
    }

    private void tickSnowRoll(int elapsed) {
        if (targetPos != null && wyrm.blockPosition().distSqr(targetPos) > 4.0) {
            wyrm.getNavigation().moveTo(targetPos.getX() + 0.5, targetPos.getY(), targetPos.getZ() + 0.5, 0.95);
        } else {
            wyrm.getNavigation().stop();
            if (elapsed % 12 == 0 && wyrm.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SNOWFLAKE, wyrm.getX(), wyrm.getY() + 0.5, wyrm.getZ(),
                        6, 0.6, 0.3, 0.6, 0.04);
            }
        }
    }

    private void tickBackScratch(int elapsed) {
        if (targetPos != null && wyrm.blockPosition().distSqr(targetPos) > 4.0) {
            wyrm.getNavigation().moveTo(targetPos.getX() + 0.5, targetPos.getY(), targetPos.getZ() + 0.5, 0.9);
        } else {
            wyrm.getNavigation().stop();
            if (targetPos != null) {
                wyrm.getLookControl().setLookAt(targetPos.getX() + 0.5, targetPos.getY() + 0.5, targetPos.getZ() + 0.5, 18.0F, 18.0F);
            }
        }
    }

    /** Sleeps where it lies; a step close by wakes it. */
    private void tickRest() {
        wyrm.getNavigation().stop();
        if (wyrm.isTamed() || wyrm.tickCount % 10 != 0) return;
        Player near = wyrm.level().getNearestPlayer(wyrm, 9.0);
        if (near != null && !near.isSpectator() && !near.isCreative() && !near.isShiftKeyDown()) ticksLeft = 0;
    }

    private void tickDustBath(int elapsed) {
        if (targetPos != null && wyrm.blockPosition().distSqr(targetPos) > 6.0) {
            wyrm.getNavigation().moveTo(targetPos.getX() + 0.5, targetPos.getY(), targetPos.getZ() + 0.5, 0.95);
            return;
        }
        wyrm.getNavigation().stop();
        BlockState under = wyrm.level().getBlockState(wyrm.blockPosition().below());
        if (elapsed % 5 == 0 && !under.isAir() && wyrm.level() instanceof ServerLevel sl) {
            sl.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, under),
                    wyrm.getX(), wyrm.getY() + 0.3, wyrm.getZ(), 10, 1.2, 0.2, 1.2, 0.1);
            if (elapsed % 20 == 0) sl.playSound(null, wyrm.blockPosition(), SoundEvents.SAND_BREAK, SoundSource.NEUTRAL, 0.8F, 0.7F);
        }
    }

    private void tickSplash(int elapsed) {
        wyrm.getNavigation().stop();
        if (!wyrm.isInWater()) {
            ticksLeft = 0;
            return;
        }
        if (elapsed % 24 == 12 && wyrm.level() instanceof ServerLevel sl) {
            Vec3 back = wyrm.position().subtract(Vec3.directionFromRotation(0F, wyrm.yBodyRot).scale(wyrm.getBbWidth() * 1.1));
            sl.sendParticles(ParticleTypes.SPLASH, back.x, wyrm.getY() + wyrm.getBbHeight() * 0.6, back.z, 40, 0.9, 0.3, 0.9, 0.2);
            sl.playSound(null, wyrm.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.NEUTRAL, 0.9F, 0.7F);
        }
    }

    private void tickEmberSit() {
        if (targetPos != null && wyrm.blockPosition().distSqr(targetPos) > 4.0) {
            wyrm.getNavigation().moveTo(targetPos.getX() + 0.5, targetPos.getY(), targetPos.getZ() + 0.5, 0.9);
        } else {
            wyrm.getNavigation().stop();
        }
    }

    private void tickStormDance(int elapsed) {
        if (!wyrm.level().isRaining() && !wyrm.level().isThundering()) {
            ticksLeft = 0;
            return;
        }
        Vec3 anchor = wyrm.isTamed() && wyrm.owner() != null ? wyrm.owner().position() : wyrm.position();
        float angle = elapsed * 0.08F;
        double rx = anchor.x + Math.cos(angle) * 14.0;
        double rz = anchor.z + Math.sin(angle) * 14.0;
        double ry = anchor.y + 14.0 + Math.sin(elapsed * 0.14F) * 2.5;
        Vec3 diff = new Vec3(rx, ry, rz).subtract(wyrm.position());
        double len = Math.max(0.1, diff.length());
        wyrm.setDeltaMovement(wyrm.getDeltaMovement().lerp(diff.scale(0.45 / len), 0.18));
    }

    // ---- Weighted random selection ----

    private boolean pickAndStartRandomHabit() {
        boolean tamed = wyrm.isTamed();
        WyrmKind k = wyrm.wyrmKind();
        List<WyrmHabit> pool = new ArrayList<>();

        addWeighted(pool, WyrmHabit.CURIOUS_SNIFF, 3, tamed);
        addWeighted(pool, WyrmHabit.SUN_BASK, k == WyrmKind.GLOOMHOLLOW_WYVERN ? 0 : 2, tamed);
        addWeighted(pool, WyrmHabit.PREEN, 3, tamed);
        addWeighted(pool, WyrmHabit.SHINY_GRAB, 2, tamed);
        addWeighted(pool, WyrmHabit.NEST_CIRCLE, 2, tamed);
        boolean dark = wyrm.level().isNight() && !wyrm.level().isThundering();
        if (k.bodyPlan() != WyrmKind.BodyPlan.SERPENT) addWeighted(pool, WyrmHabit.REST, dark ? 16 : 2, tamed);
        if (k == WyrmKind.CINDERHORN_DRAKE || k == WyrmKind.KILNHEART_DRAKE) addWeighted(pool, WyrmHabit.WARM_THE_BED, 3, tamed);

        // Per-kind quirks get higher weight so each species feels distinct.
        switch (k) {
            case GLOOMHOLLOW_WYVERN -> addWeighted(pool, WyrmHabit.SHADE_SHUFFLE, 4, tamed);
            case REEDMIRE_WYVERN -> addWeighted(pool, WyrmHabit.FISHING, 4, tamed);
            case RIMECREST_WYVERN -> addWeighted(pool, WyrmHabit.SNOW_ROLL, 4, tamed);
            case CRAGBACK_DRAKE -> addWeighted(pool, WyrmHabit.BACK_SCRATCH, 4, tamed);
            case CINDERHORN_DRAKE -> addWeighted(pool, WyrmHabit.EMBER_SIT, 4, tamed);
            case STORMTHREAD_SERPENT -> addWeighted(pool, WyrmHabit.STORM_DANCE, 5, tamed);
            case HAILWING -> addWeighted(pool, WyrmHabit.SNOW_ROLL, 4, tamed);
            case SUNCOWL_DRAKE -> addWeighted(pool, WyrmHabit.DUST_BATH, 4, tamed);
            case BELLMANE_DRAKE -> addWeighted(pool, WyrmHabit.STATUE, 6, tamed);
            case SKERRYFIN_DRAKE -> {
                addWeighted(pool, WyrmHabit.SPLASH_PLAY, 6, tamed);
                addWeighted(pool, WyrmHabit.FISHING, 3, tamed);
            }
            case KILNHEART_DRAKE -> addWeighted(pool, WyrmHabit.EMBER_SIT, 6, tamed);
        }

        if (pool.isEmpty()) return false;
        for (int tries = 0; tries < 6; tries++) {
            WyrmHabit pick = pool.get(wyrm.getRandom().nextInt(pool.size()));
            if (pick == lastRandomHabit && pool.size() > 1) continue;
            if (tryStartHabit(pick)) {
                lastRandomHabit = pick;
                return true;
            }
        }
        return false;
    }

    private void addWeighted(List<WyrmHabit> pool, WyrmHabit h, int weight, boolean tamed) {
        if (weight <= 0) return;
        if (!tamed && !h.wildOk) return;
        for (int i = 0; i < weight; i++) pool.add(h);
    }

    private boolean tryStartHabit(WyrmHabit h) {
        return switch (h) {
            case CURIOUS_SNIFF -> {
                Entity interesting = findCuriousTarget();
                if (interesting == null) yield false;
                startSpecific(h, h.defaultDurationTicks, interesting, BlockPos.ZERO);
                yield true;
            }
            case SHINY_GRAB -> {
                ItemEntity shiny = findShinyItem();
                if (shiny == null) yield false;
                startSpecific(h, h.defaultDurationTicks, shiny, BlockPos.ZERO);
                yield true;
            }
            case SUN_BASK -> {
                if (!wyrm.level().isDay() || wyrm.level().isRaining()) yield false;
                BlockPos sun = findSunlitBlock();
                if (sun == null) yield false;
                int dur = 400 + wyrm.getRandom().nextInt(401); // 20-40 s
                startSpecific(h, dur, null, sun);
                yield true;
            }
            case PREEN -> {
                startSpecific(h, h.defaultDurationTicks, null, BlockPos.ZERO);
                yield true;
            }
            case NEST_CIRCLE -> {
                restSpot = wyrm.blockPosition().immutable();
                startSpecific(h, h.defaultDurationTicks, null, restSpot);
                yield true;
            }
            case WARM_THE_BED -> {
                startSpecific(h, h.defaultDurationTicks, null, wyrm.blockPosition());
                yield true;
            }
            case SHADE_SHUFFLE -> {
                if (wyrm.level().getMaxLocalRawBrightness(wyrm.blockPosition()) <= 5) yield false;
                BlockPos shade = findNearbyBlock(8, p -> wyrm.level().getMaxLocalRawBrightness(p) <= 5
                        && wyrm.level().getBlockState(p).isAir());
                if (shade == null) yield false;
                startSpecific(h, h.defaultDurationTicks, null, shade);
                yield true;
            }
            case FISHING -> {
                BlockPos water = findNearbyBlock(10, p -> wyrm.level().getFluidState(p).is(FluidTags.WATER));
                if (water == null) yield false;
                startSpecific(h, h.defaultDurationTicks, null, water);
                yield true;
            }
            case SNOW_ROLL -> {
                BlockPos snow = findNearbyBlock(8, p -> wyrm.level().getBlockState(p).is(BlockTags.SNOW)
                        || wyrm.level().getBlockState(p.below()).is(BlockTags.SNOW)
                        || wyrm.level().getBlockState(p.below()).is(BlockTags.ICE));
                if (snow == null) yield false;
                startSpecific(h, h.defaultDurationTicks, null, snow);
                yield true;
            }
            case BACK_SCRATCH -> {
                BlockPos stone = findNearbyBlock(8, p -> wyrm.level().getBlockState(p).is(BlockTags.BASE_STONE_OVERWORLD));
                if (stone == null) yield false;
                startSpecific(h, h.defaultDurationTicks, null, stone);
                yield true;
            }
            case EMBER_SIT -> {
                BlockPos ember = findNearbyBlock(10, p -> {
                    BlockState st = wyrm.level().getBlockState(p);
                    return st.getFluidState().is(FluidTags.LAVA) || st.is(BlockTags.FIRE) || st.is(Blocks.MAGMA_BLOCK);
                });
                if (ember == null) yield false;
                startSpecific(h, h.defaultDurationTicks, null, ember);
                yield true;
            }
            case REST -> {
                if (wyrm.isInWater()) yield false;
                boolean night = wyrm.level().isNight();
                startSpecific(h, (night ? 1600 : 500) + wyrm.getRandom().nextInt(600), null, BlockPos.ZERO);
                yield true;
            }
            case DUST_BATH -> {
                BlockPos sand = findNearbyBlock(8, p -> wyrm.level().getBlockState(p).isAir()
                        && (wyrm.level().getBlockState(p.below()).is(BlockTags.SAND) || wyrm.level().getBlockState(p.below()).is(BlockTags.TERRACOTTA)
                        || wyrm.level().getBlockState(p.below()).is(BlockTags.DIRT)));
                if (sand == null) yield false;
                startSpecific(h, h.defaultDurationTicks, null, sand);
                yield true;
            }
            case STATUE -> {
                startSpecific(h, 400 + wyrm.getRandom().nextInt(500), null, BlockPos.ZERO);
                yield true;
            }
            case SPLASH_PLAY -> {
                if (!wyrm.isInWater()) yield false;
                startSpecific(h, h.defaultDurationTicks, null, BlockPos.ZERO);
                yield true;
            }
            case STORM_DANCE -> {
                if (!wyrm.level().isRaining() && !wyrm.level().isThundering()) yield false;
                startSpecific(h, h.defaultDurationTicks, wyrm.owner(), BlockPos.ZERO);
                yield true;
            }
            default -> false;
        };
    }

    private @Nullable Entity findCuriousTarget() {
        List<Player> players = wyrm.level().getEntitiesOfClass(Player.class,
                wyrm.getBoundingBox().inflate(10.0),
                p -> p.isAlive() && !p.isSpectator() && !p.isSprinting());
        if (!players.isEmpty()) return players.get(0);
        List<ItemEntity> items = wyrm.level().getEntitiesOfClass(ItemEntity.class,
                wyrm.getBoundingBox().inflate(10.0), ItemEntity::isAlive);
        return items.isEmpty() ? null : items.get(0);
    }

    private @Nullable ItemEntity findShinyItem() {
        List<ItemEntity> items = wyrm.level().getEntitiesOfClass(ItemEntity.class,
                wyrm.getBoundingBox().inflate(10.0),
                it -> it.isAlive() && isShiny(it.getItem()));
        return items.isEmpty() ? null : items.get(0);
    }

    private static boolean isShiny(ItemStack st) {
        return st.is(Items.GOLD_INGOT) || st.is(Items.GOLD_NUGGET) || st.is(Items.RAW_GOLD)
                || st.is(Items.DIAMOND) || st.is(Items.EMERALD) || st.is(Items.AMETHYST_SHARD)
                || st.is(Items.QUARTZ);
    }

    private @Nullable BlockPos findSunlitBlock() {
        return findNearbyBlock(8, p -> wyrm.level().canSeeSky(p)
                && wyrm.level().getBlockState(p).isAir()
                && wyrm.level().getBlockState(p.below()).isSolidRender(wyrm.level(), p.below()));
    }

    private @Nullable BlockPos findNearbyBlock(int r, java.util.function.Predicate<BlockPos> pred) {
        BlockPos o = wyrm.blockPosition();
        for (int tries = 0; tries < 18; tries++) {
            BlockPos cand = o.offset(
                    wyrm.getRandom().nextInt(r * 2 + 1) - r,
                    wyrm.getRandom().nextInt(5) - 2,
                    wyrm.getRandom().nextInt(r * 2 + 1) - r);
            if (wyrm.level().isLoaded(cand) && pred.test(cand)) return cand.immutable();
        }
        return null;
    }

    private @Nullable BlockPos findOwnerLightSpot() {
        Player owner = wyrm.owner();
        if (owner == null || !owner.isAlive() || wyrm.distanceToSqr(owner) > 144.0) return null;
        if (!isPlayLight(owner.getMainHandItem()) && !isPlayLight(owner.getOffhandItem())) return null;
        if (owner.getXRot() < 12.0F) return null; // Owner must be looking down toward the ground.
        Vec3 eye = owner.getEyePosition();
        Vec3 end = eye.add(owner.getLookAngle().scale(8.0));
        BlockHitResult hit = wyrm.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, owner));
        if (hit.getType() != HitResult.Type.BLOCK) return null;
        return hit.getBlockPos().above();
    }

    private static boolean isPlayLight(ItemStack st) {
        return st.is(Items.LANTERN) || st.is(Items.SOUL_LANTERN)
                || st.is(Items.TORCH) || st.is(Items.SOUL_TORCH)
                || st.is(Items.GLOWSTONE) || st.is(Items.GLOWSTONE_DUST);
    }
}
