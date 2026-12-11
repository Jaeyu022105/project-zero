package com.projectzero.npc.schedule;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.BedBlock;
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

    private void strollNear(BlockPos anchor, double radius, double speed) {
        double angle = npc.getRandom().nextDouble() * Math.PI * 2.0;
        double r = 1.0 + npc.getRandom().nextDouble() * radius;
        double tx = anchor.getX() + 0.5 + Math.cos(angle) * r;
        double tz = anchor.getZ() + 0.5 + Math.sin(angle) * r;
        npc.getNavigation().moveTo(tx, anchor.getY(), tz, speed);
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
