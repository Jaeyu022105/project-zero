package com.projectzero.worldgen.civ;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Keeps natural trees out of a settlement (DESIGN-DOCUMENT.md §16a).
 *
 * <p>Worldgen places structures in {@code surface_structures}, BEFORE {@code vegetal_decoration}, so
 * vanilla trees grow afterwards: trunks root in gardens and yards and leaves fill the air inside and
 * over houses. Live builds ({@code /pz town build}, the spawn town) land on terrain that already has
 * its trees. This guard removes natural vegetation from the protected area of a planned town:
 * every planned tile (roads, square, farms, edges) plus one block, and every building lot with its
 * overhang margin.
 *
 * <p>What it removes: non-persistent leaves, vines, cocoa, bee nests, huge-mushroom blocks, and whole
 * natural trees whose trunk stands in the protected area. A tree counts as natural only when its log
 * cluster touches non-persistent leaves and no persistent ones, so the town's own orchard trees and
 * hedges (always persistent) stay. Logs inside building footprints, palisades, bridges, roads and the
 * square are never walked, so timber frames can't be mistaken for a tree that leans against them.
 */
public final class SettlementVegetationGuard {
    private SettlementVegetationGuard() {}

    private static final int TILE_MARGIN = 1;
    private static final int BELOW_GROUND = 3;
    private static final int ABOVE_GROUND = 38;
    private static final int MAX_TREE_LOGS = 1500;
    private static final int FRAME_GUARD = 2;

    /** Clears every protected column of {@code plan} inside {@code area} (null = whole town). */
    public static int clearNatural(LevelAccessor level, SettlementPlan plan, @Nullable BoundingBox area,
                                   Predicate<BlockPos> canTouch, int flags) {
        BoundingBox full = plan.fullBounds();
        int minX = area == null ? full.minX() : Math.max(full.minX(), area.minX());
        int maxX = area == null ? full.maxX() : Math.min(full.maxX(), area.maxX());
        int minZ = area == null ? full.minZ() : Math.max(full.minZ(), area.minZ());
        int maxZ = area == null ? full.maxZ() : Math.min(full.maxZ(), area.maxZ());
        if (minX > maxX || minZ > maxZ) return 0;

        List<int[]> frames = new ArrayList<>();
        List<int[]> margins = new ArrayList<>();
        for (SettlementPlan.BuildingLot lot : plan.lots) {
            int[] fp = footprint(lot);
            frames.add(new int[]{fp[0] - FRAME_GUARD, fp[1] - FRAME_GUARD, fp[2] + FRAME_GUARD, fp[3] + FRAME_GUARD});
            BoundingBox wb = lot.worldBounds();
            margins.add(new int[]{wb.minX(), wb.minZ(), wb.maxX(), wb.maxZ()});
        }

        int removed = 0;
        Set<Long> visitedLogs = new HashSet<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int levelMin = level.getMinBuildHeight();
        int levelMax = level.getMaxBuildHeight() - 1;

        // Pass 1: whole natural trees whose logs stand in the protected area.
        for (int wz = minZ; wz <= maxZ; wz++) {
            for (int wx = minX; wx <= maxX; wx++) {
                if (!isProtected(plan, margins, wx, wz)) continue;
                int ground = plan.heightAt(wx, wz);
                int y0 = Math.max(levelMin, ground - BELOW_GROUND);
                int y1 = Math.min(levelMax, ground + ABOVE_GROUND);
                for (int y = y0; y <= y1; y++) {
                    m.set(wx, y, wz);
                    if (!canTouch.test(m)) break;
                    BlockState st = level.getBlockState(m);
                    if (!st.is(BlockTags.LOGS) || visitedLogs.contains(m.asLong())) continue;
                    if (!walkable(plan, frames, wx, wz)) continue;
                    removed += removeTreeIfNatural(level, plan, frames, m.immutable(), visitedLogs, canTouch, flags);
                }
            }
        }

        // Pass 2: loose natural foliage (leaves from trees rooted outside, vines, cocoa, nests, mushrooms).
        for (int wz = minZ; wz <= maxZ; wz++) {
            for (int wx = minX; wx <= maxX; wx++) {
                if (!isProtected(plan, margins, wx, wz)) continue;
                int ground = plan.heightAt(wx, wz);
                int y0 = Math.max(levelMin, ground - BELOW_GROUND);
                int y1 = Math.min(levelMax, ground + ABOVE_GROUND);
                for (int y = y0; y <= y1; y++) {
                    m.set(wx, y, wz);
                    if (!canTouch.test(m)) break;
                    BlockState st = level.getBlockState(m);
                    if (isLooseFoliage(st)) {
                        level.setBlock(m, Blocks.AIR.defaultBlockState(), flags);
                        removed++;
                    }
                }
            }
        }
        return removed;
    }

    /** World-space building rectangle {minX, minZ, maxX, maxZ} of a lot (walls only, no overhang). */
    public static int[] footprint(SettlementPlan.BuildingLot lot) {
        BlockPos a = lot.toWorld(0, 0, 0);
        BlockPos b = lot.toWorld(lot.width() - 1, 0, lot.depth() - 1);
        return new int[]{Math.min(a.getX(), b.getX()), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()), Math.max(a.getZ(), b.getZ())};
    }

    static boolean isProtected(SettlementPlan plan, List<int[]> margins, int wx, int wz) {
        for (int dz = -TILE_MARGIN; dz <= TILE_MARGIN; dz++) {
            for (int dx = -TILE_MARGIN; dx <= TILE_MARGIN; dx++) {
                if (plan.tileAt(wx + dx, wz + dz) != SettlementPlan.TILE_NONE) return true;
            }
        }
        for (int[] r : margins) {
            if (wx >= r[0] && wx <= r[2] && wz >= r[1] && wz <= r[3]) return true;
        }
        return false;
    }

    /** Columns where a log can belong to a natural tree (never building frames or built props). */
    private static boolean walkable(SettlementPlan plan, List<int[]> frames, int wx, int wz) {
        for (int[] r : frames) {
            if (wx >= r[0] && wx <= r[2] && wz >= r[1] && wz <= r[3]) return false;
        }
        byte t = plan.tileAt(wx, wz);
        if (t == SettlementPlan.TILE_PALISADE || t == SettlementPlan.TILE_BRIDGE || t == SettlementPlan.TILE_SQUARE
                || t == SettlementPlan.TILE_MAIN_ROAD || t == SettlementPlan.TILE_LANE
                || t == SettlementPlan.TILE_APPROACH_ROAD || t == SettlementPlan.TILE_PEN) {
            return false;
        }
        // The town's own orchard trees stand on a fixed 5-block grid.
        return !(t == SettlementPlan.TILE_ORCHARD && Math.floorMod(wx, 5) == 2 && Math.floorMod(wz, 5) == 2);
    }

    private static int removeTreeIfNatural(LevelAccessor level, SettlementPlan plan, List<int[]> frames,
                                           BlockPos start, Set<Long> visitedLogs,
                                           Predicate<BlockPos> canTouch, int flags) {
        List<BlockPos> logs = new ArrayList<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        visitedLogs.add(start.asLong());
        boolean naturalLeaves = false;
        boolean persistentLeaves = false;
        boolean blockedBase = false;
        BlockPos.MutableBlockPos n = new BlockPos.MutableBlockPos();

        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            logs.add(p);
            if (logs.size() > MAX_TREE_LOGS) return 0; // Not a tree (or far too big to judge): leave it.

            // What does this log stand on? A natural trunk roots in soil (or floats if already cut).
            BlockState below = level.getBlockState(p.below());
            if (!below.is(BlockTags.LOGS) && !below.is(BlockTags.LEAVES) && !below.canBeReplaced()
                    && !below.is(BlockTags.DIRT) && !below.is(Blocks.SAND) && !below.is(Blocks.MUD)
                    && !below.is(Blocks.MUDDY_MANGROVE_ROOTS) && !below.is(Blocks.MANGROVE_ROOTS)
                    && isUprightLog(level.getBlockState(p))) {
                blockedBase = true; // An upright log on stone/planks is a built post, not a tree.
            }

            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        n.set(p.getX() + dx, p.getY() + dy, p.getZ() + dz);
                        if (!canTouch.test(n)) continue;
                        BlockState st = level.getBlockState(n);
                        if (st.getBlock() instanceof LeavesBlock && st.hasProperty(LeavesBlock.PERSISTENT)) {
                            if (st.getValue(LeavesBlock.PERSISTENT)) persistentLeaves = true;
                            else naturalLeaves = true;
                        } else if (st.is(BlockTags.LOGS) && !visitedLogs.contains(n.asLong())
                                && walkable(plan, frames, n.getX(), n.getZ())) {
                            visitedLogs.add(n.asLong());
                            queue.add(n.immutable());
                        }
                    }
                }
            }
        }
        if (!naturalLeaves || persistentLeaves || blockedBase) return 0;

        for (BlockPos p : logs) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), flags);
        }
        // Take the canopy with it so no leaves are left floating just outside the protected area.
        int leaves = removeCanopy(level, logs, canTouch, flags);
        return logs.size() + leaves;
    }

    private static int removeCanopy(LevelAccessor level, List<BlockPos> logs, Predicate<BlockPos> canTouch, int flags) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<Long> seen = new HashSet<>();
        java.util.Map<Long, Integer> dist = new java.util.HashMap<>();
        for (BlockPos p : logs) {
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                if (seen.add(q.asLong())) {
                    queue.add(q);
                    dist.put(q.asLong(), 1);
                }
            }
        }
        int removed = 0;
        while (!queue.isEmpty() && removed < 4000) {
            BlockPos q = queue.poll();
            if (!canTouch.test(q)) continue;
            BlockState st = level.getBlockState(q);
            if (!(st.getBlock() instanceof LeavesBlock) || !st.hasProperty(LeavesBlock.PERSISTENT)
                    || st.getValue(LeavesBlock.PERSISTENT)) {
                if (st.is(Blocks.VINE) || st.is(Blocks.COCOA) || st.is(Blocks.BEE_NEST)) {
                    level.setBlock(q, Blocks.AIR.defaultBlockState(), flags);
                    removed++;
                }
                continue;
            }
            level.setBlock(q, Blocks.AIR.defaultBlockState(), flags);
            removed++;
            int d0 = dist.getOrDefault(q.asLong(), 1);
            if (d0 >= 6) continue;
            for (Direction d : Direction.values()) {
                BlockPos r = q.relative(d);
                if (seen.add(r.asLong())) {
                    queue.add(r);
                    dist.put(r.asLong(), d0 + 1);
                }
            }
        }
        return removed;
    }

    private static boolean isUprightLog(BlockState st) {
        return !st.hasProperty(RotatedPillarBlock.AXIS) || st.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y;
    }

    private static boolean isLooseFoliage(BlockState st) {
        if (st.getBlock() instanceof LeavesBlock) {
            return st.hasProperty(LeavesBlock.PERSISTENT) && !st.getValue(LeavesBlock.PERSISTENT);
        }
        return st.is(Blocks.VINE) || st.is(Blocks.COCOA) || st.is(Blocks.BEE_NEST)
                || st.is(Blocks.BROWN_MUSHROOM_BLOCK) || st.is(Blocks.RED_MUSHROOM_BLOCK)
                || st.is(Blocks.MUSHROOM_STEM);
    }

    /** Flags for post-generation cleanup: tell clients, but don't cascade shape updates into neighbours. */
    public static final int POST_GEN_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
}
