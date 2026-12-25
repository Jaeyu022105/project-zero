package com.projectzero.worldgen.civ;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Fills the open lava pools on a town's site before a live build, whole and up to the level of the land around them,
 * so no street or house ends up beside open lava (DESIGN-DOCUMENT.md §16a).
 */
final class LavaPools {
    private LavaPools() {}

    /** How far under the land's own surface an open pool is looked for. */
    private static final int DEPTH = 12;
    /** Blocks beyond the town's own ground that are cleared of lava too: fire catches wood this far away. */
    private static final int MARGIN = 4;
    /** A vanilla lake holds at most about 800 lava blocks. Anything larger is part of the landscape and stays. */
    private static final int MAX_LAVA = 1200;
    /** How far past the lava a lake hollows out its banks. */
    private static final int BANK = 3;

    /** Returns the number of pools filled. */
    static int fill(ServerLevel level, SettlementPlan plan, int flags) {
        var full = plan.fullBounds();
        List<int[]> margins = SettlementVegetationGuard.lotMargins(plan);
        Set<Long> seen = new HashSet<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int filled = 0;
        for (int wz = full.minZ(); wz <= full.maxZ(); wz++) {
            for (int wx = full.minX(); wx <= full.maxX(); wx++) {
                int ground = plan.heightAt(wx, wz);
                for (int y = ground + 2; y >= ground - DEPTH; y--) {
                    BlockState st = level.getBlockState(m.set(wx, y, wz));
                    if (st.getFluidState().is(FluidTags.LAVA)) {
                        if (!seen.contains(m.asLong()) && nearTown(plan, margins, wx, wz)
                                && fillPool(level, plan, m.immutable(), seen, flags)) filled++;
                        break;
                    }
                    if (!st.canBeReplaced()) break;
                }
            }
        }
        return filled;
    }

    private static boolean nearTown(SettlementPlan plan, List<int[]> margins, int wx, int wz) {
        for (int dz = -MARGIN; dz <= MARGIN; dz += 2) {
            for (int dx = -MARGIN; dx <= MARGIN; dx += 2) {
                if (SettlementVegetationGuard.isProtected(plan, margins, wx + dx, wz + dz)) return true;
            }
        }
        return false;
    }

    private static boolean fillPool(ServerLevel level, SettlementPlan plan, BlockPos start, Set<Long> seen, int flags) {
        List<BlockPos> lava = new ArrayList<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start.asLong());
        int bottom = start.getY();
        while (!queue.isEmpty()) {
            BlockPos p = queue.poll();
            lava.add(p);
            bottom = Math.min(bottom, p.getY());
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (level.getFluidState(n).is(FluidTags.LAVA) && seen.add(n.asLong())) queue.add(n);
            }
        }
        if (lava.size() > MAX_LAVA) return false;

        Set<BlockPos> columns = new LinkedHashSet<>();
        for (BlockPos p : lava) {
            level.setBlock(p, Blocks.DIRT.defaultBlockState(), flags);
            for (int dz = -BANK; dz <= BANK; dz++) {
                for (int dx = -BANK; dx <= BANK; dx++) columns.add(new BlockPos(p.getX() + dx, 0, p.getZ() + dz));
            }
        }
        // The hollow above the lava (a lake carves cave air), up to the land's own surface.
        List<BlockPos> bare = new ArrayList<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (BlockPos c : columns) {
            int ground = plan.heightAt(c.getX(), c.getZ());
            for (int y = bottom; y <= ground + 2; y++) {
                BlockState st = level.getBlockState(m.set(c.getX(), y, c.getZ()));
                if (st.is(BlockTags.FIRE)) level.setBlock(m, Blocks.AIR.defaultBlockState(), flags);
                else if (y <= ground && st.is(Blocks.CAVE_AIR)) level.setBlock(m, Blocks.DIRT.defaultBlockState(), flags);
            }
            for (int y = ground + 2; y >= bottom; y--) {
                BlockState st = level.getBlockState(m.set(c.getX(), y, c.getZ()));
                if (st.canBeReplaced() && st.getFluidState().isEmpty()) continue;
                if (st.is(Blocks.DIRT) || st.is(Blocks.STONE)) bare.add(m.immutable()); // Our fill, or the lake's stone rim.
                break;
            }
        }
        cover(level, bare, flags);
        return true;
    }

    /** Spreads the ground cover around the pool over the bare spots, from the banks inward. */
    private static void cover(ServerLevel level, List<BlockPos> bare, int flags) {
        boolean changed = true;
        while (changed && !bare.isEmpty()) {
            changed = false;
            for (var it = bare.iterator(); it.hasNext(); ) {
                BlockPos p = it.next();
                BlockState cover = TreeGround.coverAround(level, p, q -> true);
                if (cover == null) continue;
                level.setBlock(p, cover, flags);
                it.remove();
                changed = true;
            }
        }
    }
}
