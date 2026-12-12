package com.projectzero.worldgen.civ;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Keeps natural trees out of settlements across all tiers 1–4 (DESIGN-DOCUMENT.md §16a, §16i).
 *
 * <p>Counts every planned tile (roads, squares, walls, inner walls, farms, orchards, pens, hedges,
 * palisades) plus every building lot (including gate towers, quays, station lots, and the Tier 4
 * airport strip) as protected. Any natural tree — including big trees (mega oaks, giant bamboo,
 * elder trees, canopy wider than 5 blocks) — whose trunk <b>or canopy</b> reaches into a protected
 * column is removed <b>whole</b> (trunk and all leaves), leaving no half-trees, floating leaves, or
 * stumps inside the town. The town's own orchard trees and hedges (persistent leaves) and natural
 * trees completely outside the footprint stay untouched.
 */
public final class SettlementVegetationGuard {
    private SettlementVegetationGuard() {}

    private static final int TILE_MARGIN = 1;
    private static final int BELOW_GROUND = 4;
    private static final int ABOVE_GROUND = 56;
    private static final int MAX_TREE_LOGS = 3500;
    private static final int MAX_CANOPY_RADIUS = 11;
    private static final int MAX_CANOPY_BLOCKS = 12000;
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

        // Pass 1: whole natural trees (and giant bamboo stalks) whose logs/culms stand in the protected area.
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
                    if (isBambooCulm(st)) {
                        removed += removeBambooColumn(level, wx, y, wz, levelMin, levelMax, canTouch, flags);
                        continue;
                    }
                    if (!st.is(BlockTags.LOGS) || visitedLogs.contains(m.asLong())) continue;
                    if (!walkable(plan, frames, wx, wz)) continue;
                    removed += removeTreeIfNatural(level, plan, frames, m.immutable(), visitedLogs, canTouch, flags);
                }
            }
        }

        // Pass 2: natural canopy reaching into the protected area -> trace back to its trunk so big trees
        // rooted just outside (mega oaks, elder trees, wide canopies) are removed WHOLE, never half-cut!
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
                    if (isNaturalLeaves(st)) {
                        BlockPos trunk = traceCanopyToTrunk(level, plan, frames, m.immutable(), visitedLogs, canTouch);
                        if (trunk != null) {
                            removed += removeTreeIfNatural(level, plan, frames, trunk, visitedLogs, canTouch, flags);
                        }
                        // If still present (orphan leaf cluster), remove it directly
                        if (isLooseFoliage(level.getBlockState(m))) {
                            level.setBlock(m, Blocks.AIR.defaultBlockState(), flags);
                            removed++;
                        }
                    } else if (isLooseFoliage(st)) {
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
                || t == SettlementPlan.TILE_CRAFT_SQUARE || t == SettlementPlan.TILE_MAIN_ROAD
                || t == SettlementPlan.TILE_LANE || t == SettlementPlan.TILE_APPROACH_ROAD
                || t == SettlementPlan.TILE_PEN || t == SettlementPlan.TILE_STONE_WALL
                || t == SettlementPlan.TILE_INNER_WALL) {
            return false;
        }
        // The town's own orchard trees stand on a fixed 5-block grid.
        return !(t == SettlementPlan.TILE_ORCHARD && Math.floorMod(wx, 5) == 2 && Math.floorMod(wz, 5) == 2);
    }

    /**
     * Walks outward through connected non-persistent leaves (up to {@link #MAX_CANOPY_RADIUS} steps)
     * to find the natural trunk of a tree whose canopy overhangs the settlement.
     */
    private static @Nullable BlockPos traceCanopyToTrunk(LevelAccessor level, SettlementPlan plan,
                                                         List<int[]> frames, BlockPos startLeaf,
                                                         Set<Long> visitedLogs, Predicate<BlockPos> canTouch) {
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        Map<Long, Integer> dist = new HashMap<>();
        q.add(startLeaf);
        dist.put(startLeaf.asLong(), 0);
        int checked = 0;

        while (!q.isEmpty() && checked++ < 600) {
            BlockPos p = q.poll();
            int d = dist.getOrDefault(p.asLong(), 0);
            if (d >= MAX_CANOPY_RADIUS) continue;
            for (Direction dir : Direction.values()) {
                BlockPos nb = p.relative(dir);
                if (!canTouch.test(nb)) continue;
                long key = nb.asLong();
                if (dist.containsKey(key)) continue;
                BlockState st = level.getBlockState(nb);
                if (st.is(BlockTags.LOGS) && !visitedLogs.contains(key) && walkable(plan, frames, nb.getX(), nb.getZ())) {
                    return nb.immutable();
                }
                if (isNaturalLeaves(st)) {
                    dist.put(key, d + 1);
                    q.add(nb.immutable());
                }
            }
        }
        return null;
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
            if (logs.size() > MAX_TREE_LOGS) return 0; // Far too big to be a normal/big tree: leave it.

            BlockState below = level.getBlockState(p.below());
            if (!below.is(BlockTags.LOGS) && !below.is(BlockTags.LEAVES) && !below.canBeReplaced()
                    && !below.is(BlockTags.DIRT) && !below.is(Blocks.SAND) && !below.is(Blocks.MUD)
                    && !below.is(Blocks.MUDDY_MANGROVE_ROOTS) && !below.is(Blocks.MANGROVE_ROOTS)
                    && !below.is(Blocks.MOSS_BLOCK) && !below.is(Blocks.STONE)
                    && isUprightLog(level.getBlockState(p))) {
                blockedBase = true; // Upright log on planks/bricks is a built post, not a tree.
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
        int leaves = removeCanopy(level, logs, canTouch, flags);
        return logs.size() + leaves;
    }

    private static int removeCanopy(LevelAccessor level, List<BlockPos> logs, Predicate<BlockPos> canTouch, int flags) {
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        Set<Long> seen = new HashSet<>();
        Map<Long, Integer> dist = new HashMap<>();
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
        while (!queue.isEmpty() && removed < MAX_CANOPY_BLOCKS) {
            BlockPos q = queue.poll();
            if (!canTouch.test(q)) continue;
            BlockState st = level.getBlockState(q);
            if (!isNaturalLeaves(st)) {
                if (st.is(Blocks.VINE) || st.is(Blocks.COCOA) || st.is(Blocks.BEE_NEST)) {
                    level.setBlock(q, Blocks.AIR.defaultBlockState(), flags);
                    removed++;
                }
                continue;
            }
            level.setBlock(q, Blocks.AIR.defaultBlockState(), flags);
            removed++;
            int d0 = dist.getOrDefault(q.asLong(), 1);
            if (d0 >= MAX_CANOPY_RADIUS) continue;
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

    /** Clears an entire bamboo / giant-bamboo culm column from base to tip so no half-stalks remain. */
    private static int removeBambooColumn(LevelAccessor level, int wx, int startY, int wz,
                                          int levelMin, int levelMax, Predicate<BlockPos> canTouch, int flags) {
        int removed = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(wx, startY, wz);
        int bot = startY;
        while (bot > levelMin && isBambooCulm(level.getBlockState(m.set(wx, bot - 1, wz)))) bot--;
        int top = startY;
        while (top < levelMax && isBambooCulm(level.getBlockState(m.set(wx, top + 1, wz)))) top++;
        for (int y = bot; y <= top; y++) {
            m.set(wx, y, wz);
            if (!canTouch.test(m)) continue;
            level.setBlock(m, Blocks.AIR.defaultBlockState(), flags);
            removed++;
        }
        return removed;
    }

    private static boolean isBambooCulm(BlockState st) {
        if (st.is(Blocks.BAMBOO) || st.is(Blocks.BAMBOO_SAPLING)) return true;
        var key = BuiltInRegistries.BLOCK.getKey(st.getBlock());
        return key != null && "projectzero".equals(key.getNamespace()) && key.getPath().contains("bamboo_culm");
    }

    private static boolean isNaturalLeaves(BlockState st) {
        return st.getBlock() instanceof LeavesBlock
                && st.hasProperty(LeavesBlock.PERSISTENT)
                && !st.getValue(LeavesBlock.PERSISTENT);
    }

    private static boolean isUprightLog(BlockState st) {
        return !st.hasProperty(RotatedPillarBlock.AXIS) || st.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y;
    }

    private static boolean isLooseFoliage(BlockState st) {
        if (isNaturalLeaves(st)) return true;
        return st.is(Blocks.VINE) || st.is(Blocks.COCOA) || st.is(Blocks.BEE_NEST)
                || st.is(Blocks.BROWN_MUSHROOM_BLOCK) || st.is(Blocks.RED_MUSHROOM_BLOCK)
                || st.is(Blocks.MUSHROOM_STEM);
    }

    /** Flags for post-generation cleanup: tell clients, but don't cascade shape updates into neighbours. */
    public static final int POST_GEN_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
}
