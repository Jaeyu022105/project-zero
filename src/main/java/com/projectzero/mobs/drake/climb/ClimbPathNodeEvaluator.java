package com.projectzero.mobs.drake.climb;

import com.projectzero.mobs.drake.WyrmRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Lightweight face-graph A* pathfinder for climbing wyverns and drakes (DESIGN-DOCUMENT.md §26d, Task 2).
 *
 * <p>Each node is an {@code (airPos, supportDir)} pair representing a creature standing on the
 * climbable face of {@code airPos.relative(supportDir)}. Handles flat steps, inner corners
 * (turning onto an adjoining wall/ceiling), and outer corners (wrapping around a cliff ledge or pillar)
 * within a strict budget of {@value WyrmRules#CLIMB_MAX_NODES} path nodes and
 * {@value WyrmRules#CLIMB_MAX_SEARCH_EXPANSIONS} expansions so server TPS stays at 20.
 */
public final class ClimbPathNodeEvaluator {
    private ClimbPathNodeEvaluator() {}

    public record FaceNode(BlockPos airPos, Direction supportDir) {
        public BlockPos supportPos() {
            return airPos.relative(supportDir);
        }
    }

    private static final class SearchEntry {
        final FaceNode node;
        final double g;
        final double f;
        final @Nullable SearchEntry parent;
        final int depth;

        SearchEntry(FaceNode node, double g, double f, @Nullable SearchEntry parent, int depth) {
            this.node = node;
            this.g = g;
            this.f = f;
            this.parent = parent;
            this.depth = depth;
        }
    }

    /**
     * Computes a climbable surface path of at most {@link WyrmRules#CLIMB_MAX_NODES} steps from
     * {@code start} toward {@code goalPos}. Returns an empty list if no climbable route exists.
     */
    public static List<FaceNode> findPath(Level level, FaceNode start, BlockPos goalPos) {
        if (!isPassableAir(level, start.airPos())
                || !SurfaceFrame.isClimbableFace(level, start.supportPos(), start.supportDir().getOpposite())) {
            return List.of();
        }

        PriorityQueue<SearchEntry> open = new PriorityQueue<>(Comparator.comparingDouble(e -> e.f));
        Map<FaceNode, Double> bestG = new HashMap<>();

        double startH = heuristic(start.airPos(), goalPos);
        SearchEntry root = new SearchEntry(start, 0.0, startH, null, 0);
        open.add(root);
        bestG.put(start, 0.0);

        SearchEntry closest = root;
        double closestDist = startH;
        int expansions = 0;

        while (!open.isEmpty() && expansions < WyrmRules.CLIMB_MAX_SEARCH_EXPANSIONS) {
            SearchEntry cur = open.poll();
            expansions++;

            double h = heuristic(cur.node.airPos(), goalPos);
            if (h < closestDist) {
                closestDist = h;
                closest = cur;
            }
            if (h <= 1.8) {
                return reconstruct(cur);
            }
            if (cur.depth >= WyrmRules.CLIMB_MAX_NODES) {
                continue;
            }

            for (FaceNode next : neighbors(level, cur.node)) {
                double stepCost = cur.node.supportDir() == next.supportDir() ? 1.0 : 1.15;
                double ng = cur.g + stepCost;
                Double prev = bestG.get(next);
                if (prev != null && prev <= ng) continue;
                bestG.put(next, ng);
                open.add(new SearchEntry(next, ng, ng + heuristic(next.airPos(), goalPos), cur, cur.depth + 1));
            }
        }

        // Return partial progress only if it genuinely moves meaningfully closer to the goal.
        if (closest != root && closestDist < startH - 1.5) {
            return reconstruct(closest);
        }
        return List.of();
    }

    /** Enumerates flat steps, inner-corner transitions, and outer-corner wraps from {@code cur}. */
    private static List<FaceNode> neighbors(Level level, FaceNode cur) {
        List<FaceNode> out = new ArrayList<>(6);
        Direction sup = cur.supportDir();
        Direction normal = sup.getOpposite();

        for (Direction move : Direction.values()) {
            if (move == sup || move == normal) continue;

            BlockPos stepAir = cur.airPos().relative(move);
            if (!level.isLoaded(stepAir)) continue;

            if (!isPassableAir(level, stepAir)) {
                // 1. Inner corner: solid block directly ahead along tangent -> turn onto its face!
                if (SurfaceFrame.isClimbableFace(level, stepAir, move.getOpposite())) {
                    out.add(new FaceNode(cur.airPos(), move));
                }
                continue;
            }

            // 2. Flat surface continuation: same support direction at stepAir.
            BlockPos nextSupport = stepAir.relative(sup);
            if (SurfaceFrame.isClimbableFace(level, nextSupport, normal)) {
                out.add(new FaceNode(stepAir, sup));
                continue;
            }

            // 3. Outer corner wrap: air past edge -> wrap around cur.supportPos() onto its side face!
            if (isPassableAir(level, nextSupport)
                    && SurfaceFrame.isClimbableFace(level, cur.supportPos(), move)) {
                out.add(new FaceNode(nextSupport, move.getOpposite()));
            }
        }
        return out;
    }

    public static boolean isPassableAir(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) return false;
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getFluidState(pos).isEmpty();
    }

    private static double heuristic(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dy = a.getY() - b.getY();
        double dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static List<FaceNode> reconstruct(SearchEntry end) {
        List<FaceNode> list = new ArrayList<>();
        SearchEntry cur = end;
        while (cur != null) {
            list.add(cur.node);
            cur = cur.parent;
        }
        Collections.reverse(list);
        if (list.size() > WyrmRules.CLIMB_MAX_NODES) {
            return List.copyOf(list.subList(0, WyrmRules.CLIMB_MAX_NODES));
        }
        return list;
    }
}
