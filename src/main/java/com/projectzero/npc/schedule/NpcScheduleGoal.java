package com.projectzero.npc.schedule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;

/**
 * Shared clock-driven routine goal (DESIGN-DOCUMENT.md §22i).
 * Walks an NPC naturally to the right place for the current {@link ScheduleBlock} (never leashed,
 * never teleported) and performs a small physical activity once there: sleeping in a bed, standing
 * behind a counter, sweeping/tending a workplace, sitting/drinking/gossiping at the tavern, or running drills.
 */
public final class NpcScheduleGoal<T extends PathfinderMob & ScheduledNpc> extends Goal {
    private final T npc;
    private int recheckCooldown = 0;
    private int activityAnimTimer = 0;
    private @Nullable ScheduleBlock lastBlock = null;
    /** Cached personal spot near a shared anchor, so NPCs that share a place don't stack on one block. */
    private @Nullable BlockPos spreadAnchor = null;
    private @Nullable BlockPos spreadSpot = null;

    public NpcScheduleGoal(T npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (npc.level().isClientSide()) return false;
        if (npc.pauseSchedule()) return false;
        if (!npc.npcPlaces().hasAny()) return false;
        if (recheckCooldown > 0) {
            recheckCooldown--;
            return false;
        }
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (npc.pauseSchedule()) return false;
        return !npc.getNavigation().isDone();
    }

    @Override
    public void start() {
        recheckCooldown = ScheduleRules.RECHECK_INTERVAL_TICKS + npc.getRandom().nextInt(30);
        long dayTime = npc.level().getDayTime();
        ScheduleBlock block = npc.npcSchedule().blockAt(dayTime);
        NpcActivity activity = npc.resolveActivity(block, dayTime);
        npc.updateScheduleState(block, activity);

        if (lastBlock != block) {
            if (npc.isSleeping() && block != ScheduleBlock.SLEEP) {
                npc.stopSleeping();
            }
            lastBlock = block;
        }

        BlockPos target = npc.resolveDestination(block, dayTime);
        if (target == null) return;
        // Places like the tavern room are shared by many NPCs: each one takes its own free spot
        // around the anchor instead of everyone walking onto the same block (owner playtest 2026-12-11).
        // Workplaces are shared too (two guards on one tower, several shopkeeps in one market), and a marker can sit
        // in a wall or counter: everyone at work also takes their own standable spot, the exact one when it is free.
        if (!(block == ScheduleBlock.SLEEP && findNearestBed(target) != null)) {
            target = personalSpot(target);
        }

        double distSqr = npc.blockPosition().distSqr(target);
        if (distSqr > ScheduleRules.ARRIVAL_DISTANCE_SQR) {
            if (npc.isSleeping()) {
                npc.stopSleeping();
            }
            double speed = switch (block) {
                case SLEEP -> ScheduleRules.WALK_SPEED_SLEEP;
                case WORK -> ScheduleRules.WALK_SPEED_WORK;
                default -> ScheduleRules.WALK_SPEED_LEISURE;
            };
            npc.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, speed);
            return;
        }

        // Arrived at the scheduled place — perform the small activity.
        performActivity(block, activity, target);
    }

    private void performActivity(ScheduleBlock block, NpcActivity activity, BlockPos anchor) {
        switch (activity) {
            case SLEEP_BED -> {
                if (!npc.isSleeping()) {
                    BlockPos bed = findNearestBed(anchor);
                    if (bed != null) {
                        npc.startSleeping(bed);
                    }
                }
            }
            case STAND_COUNTER -> {
                float yaw = npc.npcPlaces().workYaw();
                npc.setYRot(yaw);
                npc.setYHeadRot(yaw);
                npc.setYBodyRot(yaw);
            }
            case SWEEP, TEND_WORKPLACE -> {
                BlockPos anvil = activity == NpcActivity.TEND_WORKPLACE ? findNearby(anchor, 2, Blocks.ANVIL) : null;
                if (anvil != null) {
                    hammerAtAnvil(anvil);
                    return;
                }
                if (npc.getRandom().nextFloat() < 0.45F) {
                    strollNear(anchor, ScheduleRules.WORK_STROLL_RADIUS, ScheduleRules.WALK_SPEED_WORK * 0.85);
                }
                if (activityAnimTimer <= 0) {
                    npc.swing(InteractionHand.MAIN_HAND);
                    activityAnimTimer = ScheduleRules.ACTIVITY_ANIM_INTERVAL_TICKS;
                } else {
                    activityAnimTimer -= ScheduleRules.RECHECK_INTERVAL_TICKS;
                }
            }
            case DRILL_YARD -> {
                if (npc.getRandom().nextFloat() < 0.35F) {
                    strollNear(anchor, 2.5, ScheduleRules.WALK_SPEED_WORK * 0.85);
                }
                npc.swing(InteractionHand.MAIN_HAND);
            }
            case SIT_TAVERN -> {
                if (npc.getRandom().nextFloat() < 0.25F) {
                    strollNear(anchor, ScheduleRules.LEISURE_STROLL_RADIUS, ScheduleRules.WALK_SPEED_LEISURE * 0.8);
                } else {
                    faceNearbyNpc();
                    if (npc.getRandom().nextFloat() < 0.30F) {
                        npc.swing(InteractionHand.MAIN_HAND);
                        if (npc.level() instanceof ServerLevel sl) {
                            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                                    npc.getX(), npc.getY() + 1.85, npc.getZ(), 1, 0.15, 0.05, 0.15, 0.0);
                        }
                    }
                }
            }
            case CHAT_NEIGHBOR -> {
                if (!faceNearbyNpc() && npc.getRandom().nextFloat() < 0.30F) {
                    strollNear(anchor, 2.5, ScheduleRules.WALK_SPEED_LEISURE * 0.8);
                }
            }
            case NONE -> {
                // Rest calmly at anchor
            }
        }
    }

    /**
     * A smith at the forge stays put at the anvil: faces it, swings the hammer, and the anvil rings with a few
     * sparks now and then (owner playtest 2026-12-13: smiths should hammer a blade during work hours).
     */
    private void hammerAtAnvil(BlockPos anvil) {
        npc.getNavigation().stop();
        double dx = anvil.getX() + 0.5 - npc.getX();
        double dz = anvil.getZ() + 0.5 - npc.getZ();
        float yaw = (float) (Math.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        npc.setYRot(yaw);
        npc.setYBodyRot(yaw);
        npc.setYHeadRot(yaw);
        npc.getLookControl().setLookAt(anvil.getX() + 0.5, anvil.getY() + 1.0, anvil.getZ() + 0.5);
        npc.swing(InteractionHand.MAIN_HAND);
        if (npc.level() instanceof ServerLevel sl && npc.getRandom().nextFloat() < 0.7F) {
            sl.playSound(null, anvil, SoundEvents.ANVIL_USE, SoundSource.NEUTRAL,
                    0.25F, 0.9F + npc.getRandom().nextFloat() * 0.25F);
            sl.sendParticles(ParticleTypes.SMALL_FLAME, anvil.getX() + 0.5, anvil.getY() + 1.05, anvil.getZ() + 0.5,
                    3, 0.12, 0.04, 0.12, 0.02);
            sl.sendParticles(ParticleTypes.CRIT, anvil.getX() + 0.5, anvil.getY() + 1.05, anvil.getZ() + 0.5,
                    4, 0.1, 0.05, 0.1, 0.15);
        }
    }

    private @Nullable BlockPos findNearby(BlockPos around, int r, net.minecraft.world.level.block.Block block) {
        for (BlockPos p : BlockPos.betweenClosed(around.offset(-r, -1, -r), around.offset(r, 1, r))) {
            if (npc.level().getBlockState(p).is(block)) return p.immutable();
        }
        return null;
    }

    private void strollNear(BlockPos anchor, double radius, double speed) {
        double angle = npc.getRandom().nextDouble() * Math.PI * 2.0;
        double r = 1.0 + npc.getRandom().nextDouble() * radius;
        double tx = anchor.getX() + 0.5 + Math.cos(angle) * r;
        double tz = anchor.getZ() + 0.5 + Math.sin(angle) * r;
        npc.getNavigation().moveTo(tx, anchor.getY(), tz, speed);
    }

    private BlockPos personalSpot(BlockPos anchor) {
        if (anchor.equals(spreadAnchor) && spreadSpot != null && !crowded(spreadSpot)) return spreadSpot;
        spreadAnchor = anchor.immutable();
        spreadSpot = anchor.immutable();
        if (standable(anchor) && !crowded(anchor)) return spreadSpot;
        int seed = npc.getUUID().hashCode();
        int r = ScheduleRules.SPREAD_RADIUS;
        // Walk outward in rings, starting at a per-NPC angle so the same NPC tends to keep the same spot.
        for (int ring = 1; ring <= r; ring++) {
            int steps = ring * 8;
            int start = Math.floorMod(seed, steps);
            for (int i = 0; i < steps; i++) {
                double a = (start + i) * (Math.PI * 2.0 / steps);
                int dx = (int) Math.round(Math.cos(a) * ring);
                int dz = (int) Math.round(Math.sin(a) * ring);
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos c = anchor.offset(dx, dy, dz);
                    if (standable(c) && !crowded(c)) {
                        spreadSpot = c.immutable();
                        return spreadSpot;
                    }
                }
            }
        }
        return spreadSpot;
    }

    private boolean standable(BlockPos feet) {
        var level = npc.level();
        return level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), net.minecraft.core.Direction.UP)
                && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty();
    }

    private boolean crowded(BlockPos spot) {
        AABB box = new AABB(spot).inflate(ScheduleRules.SPREAD_MIN_GAP, 0.5, ScheduleRules.SPREAD_MIN_GAP);
        return !npc.level().getEntitiesOfClass(PathfinderMob.class, box,
                m -> m != npc && m.isAlive() && m instanceof ScheduledNpc).isEmpty();
    }

    private boolean faceNearbyNpc() {
        AABB box = npc.getBoundingBox().inflate(ScheduleRules.GOSSIP_NEIGHBOR_RADIUS);
        List<PathfinderMob> peers = npc.level().getEntitiesOfClass(PathfinderMob.class, box,
                m -> m != npc && m.isAlive() && m instanceof ScheduledNpc);
        if (peers.isEmpty()) return false;
        PathfinderMob peer = peers.get(npc.getRandom().nextInt(peers.size()));
        npc.getLookControl().setLookAt(peer, 25.0F, 25.0F);
        return true;
    }

    private @Nullable BlockPos findNearestBed(BlockPos around) {
        int r = ScheduleRules.BED_SEARCH_RADIUS;
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(around.offset(-r, -1, -r), around.offset(r, 2, r))) {
            BlockState st = npc.level().getBlockState(p);
            if (st.getBlock() instanceof BedBlock && st.getValue(BedBlock.PART) == BedPart.HEAD
                    && !st.getValue(BedBlock.OCCUPIED)) {
                double d = p.distSqr(around);
                if (d < bestDist) {
                    bestDist = d;
                    best = p.immutable();
                }
            }
        }
        return best;
    }
}
