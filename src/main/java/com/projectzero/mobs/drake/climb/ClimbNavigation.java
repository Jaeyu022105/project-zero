package com.projectzero.mobs.drake.climb;

import com.projectzero.mobs.drake.AbstractWyrmEntity;
import com.projectzero.mobs.drake.WyrmRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * High-level climbing navigator for climbing wyverns and drakes (DESIGN-DOCUMENT.md §26d, Task 2).
 *
 * <p>Re-paths at most once every {@value WyrmRules#CLIMB_REPATH_TICKS} ticks using
 * {@link ClimbPathNodeEvaluator} (capped at {@value WyrmRules#CLIMB_MAX_NODES} nodes). Falls back
 * to vanilla ground navigation (or flight for flyers) whenever no surface path exists.
 */
public final class ClimbNavigation {
    private final AbstractWyrmEntity mob;
    private List<ClimbPathNodeEvaluator.FaceNode> path = List.of();
    private int index = 0;
    private int repathCooldown = 0;
    private double speedModifier = 1.0;
    private @Nullable BlockPos goalPos = null;

    public ClimbNavigation(AbstractWyrmEntity mob) {
        this.mob = mob;
    }

    public boolean hasActiveClimbPath() {
        return !path.isEmpty() && index < path.size();
    }

    public double speedModifier() {
        return speedModifier;
    }

    public @Nullable ClimbPathNodeEvaluator.FaceNode currentNode() {
        return hasActiveClimbPath() ? path.get(index) : null;
    }

    public void stop() {
        path = List.of();
        index = 0;
        goalPos = null;
    }

    /**
     * Requests a climb path toward {@code target}. Throttled to at most once every 20 ticks.
     *
     * @return true if a climbing surface path is active, false if caller should fall back to ground/flight.
     */
    public boolean moveToSurface(BlockPos target, double speed) {
        this.speedModifier = speed;
        this.goalPos = target.immutable();

        if (repathCooldown > 0 && hasActiveClimbPath()) {
            return true;
        }
        repathCooldown = WyrmRules.CLIMB_REPATH_TICKS;

        BlockPos startAir = mob.blockPosition();
        Direction support = mob.surfaceFrame().isAttached()
                ? mob.surfaceFrame().supportDirection()
                : SurfaceFrame.findSupportFace(mob.level(), startAir, Direction.DOWN);
        if (support == null) {
            // Try one block above if feet are slightly embedded in slope.
            startAir = startAir.above();
            support = SurfaceFrame.findSupportFace(mob.level(), startAir, Direction.DOWN);
        }
        if (support == null) {
            stop();
            return false;
        }

        ClimbPathNodeEvaluator.FaceNode start = new ClimbPathNodeEvaluator.FaceNode(startAir, support);
        List<ClimbPathNodeEvaluator.FaceNode> found = ClimbPathNodeEvaluator.findPath(mob.level(), start, target);
        if (found.size() <= 1) {
            stop();
            return false;
        }
        this.path = found;
        this.index = 1; // skip start node
        return true;
    }

    /** Advances waypoint index as the creature reaches each face node. */
    public void tick() {
        if (repathCooldown > 0) repathCooldown--;
        if (!hasActiveClimbPath()) return;

        ClimbPathNodeEvaluator.FaceNode node = path.get(index);
        Vec3 wp = waypointCenter(node);
        if (mob.position().distanceToSqr(wp) <= 1.35) {
            index++;
            if (index >= path.size()) {
                stop();
            }
        }
    }

    /** World target point for a face node, offset slightly away from the support block face. */
    public static Vec3 waypointCenter(ClimbPathNodeEvaluator.FaceNode node) {
        Direction out = node.supportDir().getOpposite();
        return new Vec3(
                node.airPos().getX() + 0.5 - out.getStepX() * 0.20,
                node.airPos().getY() + 0.5 - out.getStepY() * 0.20,
                node.airPos().getZ() + 0.5 - out.getStepZ() * 0.20
        );
    }

    public @Nullable BlockPos goalPos() {
        return goalPos;
    }
}
