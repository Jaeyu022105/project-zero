package com.projectzero.worldgen.civ;

import com.projectzero.registry.ModNature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * The ground a tree stands in. {@link com.projectzero.worldgen.RootsDecorator} lays root logs in place of the top soil
 * around every trunk, so taking a tree away left a pit wherever a root had been, and roots that touch tied a whole
 * forest together into one "tree" (owner playtest 2026-12-24: holes all over the town and the woods beside it, trunks
 * cut off flat). This tells roots from trunks and puts the soil back.
 */
public final class TreeGround {
    private TreeGround() {}

    /** Longest root {@code RootsDecorator} grows, plus one for its sideways drift. */
    static final int ROOT_REACH = 9;

    public static boolean isNaturalGround(BlockState st) {
        return st.is(BlockTags.DIRT) || st.is(BlockTags.SAND) || st.is(BlockTags.BASE_STONE_OVERWORLD)
                || st.is(BlockTags.TERRACOTTA) || st.is(Blocks.GRAVEL) || st.is(Blocks.CLAY)
                || st.is(Blocks.SNOW_BLOCK) || st.is(Blocks.CALCITE) || st.is(Blocks.SANDSTONE)
                || st.is(Blocks.RED_SANDSTONE) || st.is(ModNature.LIMESTONE.get());
    }

    /** A log lying in the soil: on its side, on solid ground, with soil or more roots on at least two sides. */
    public static boolean isRoot(LevelAccessor level, BlockPos p, BlockState st, Predicate<BlockPos> canTouch) {
        if (!isLyingLog(st)) return false;
        int sides = 0;
        boolean soil = false;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos q = p.relative(d);
            if (!canTouch.test(q)) continue;
            BlockState side = level.getBlockState(q);
            boolean ground = isNaturalGround(side);
            if (ground || isLyingLog(side)) sides++;
            soil |= ground;
        }
        if (!soil || sides < 2) return false;
        BlockState below = level.getBlockState(p.below());
        return isNaturalGround(below) || isLyingLog(below);
    }

    private static boolean isLyingLog(BlockState st) {
        return st.is(BlockTags.LOGS) && st.hasProperty(RotatedPillarBlock.AXIS)
                && st.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Y;
    }

    /**
     * Closes the ground over blocks of a tree that were just removed: a spot with ground under it and on two or more
     * sides was a root, so it becomes soil again, and bare dirt left under a trunk gets the cover that grows around it.
     */
    public static void heal(LevelAccessor level, List<BlockPos> removed, Predicate<BlockPos> canTouch, int flags) {
        List<BlockPos> open = new ArrayList<>(removed);
        open.sort(Comparator.comparingInt(BlockPos::getY));
        List<BlockPos> tops = new ArrayList<>();
        // Wide roots close from their edges inward, so go over what is left until nothing more closes.
        boolean changed = true;
        while (changed) {
            changed = false;
            for (var it = open.iterator(); it.hasNext(); ) {
                BlockPos p = it.next();
                if (!canTouch.test(p) || !level.getBlockState(p).isAir()) { it.remove(); continue; }
                if (!isNaturalGround(level.getBlockState(p.below())) || groundSides(level, p, canTouch) < 2) continue;
                level.setBlock(p, Blocks.DIRT.defaultBlockState(), flags);
                tops.add(p);
                it.remove();
                changed = true;
            }
        }
        for (BlockPos p : open) {
            if (canTouch.test(p.below()) && level.getBlockState(p.below()).is(Blocks.DIRT)) tops.add(p.below());
        }
        for (BlockPos p : tops) {
            BlockState above = level.getBlockState(p.above());
            if (above.canOcclude() || !above.getFluidState().isEmpty()) continue;
            BlockState cover = coverAround(level, p, canTouch);
            if (cover != null) level.setBlock(p, cover, flags);
        }
    }

    private static int groundSides(LevelAccessor level, BlockPos p, Predicate<BlockPos> canTouch) {
        int n = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos q = p.relative(d);
            if (canTouch.test(q) && isNaturalGround(level.getBlockState(q))) n++;
        }
        return n;
    }

    /** The ground cover most common on the open ground within three blocks; null if there is none to copy. */
    static BlockState coverAround(LevelAccessor level, BlockPos p, Predicate<BlockPos> canTouch) {
        Map<Block, Integer> count = new HashMap<>();
        Block best = null;
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-3, -1, -3), p.offset(3, 1, 3))) {
            if (!canTouch.test(q)) continue;
            Block b = level.getBlockState(q).getBlock();
            if (b != Blocks.GRASS_BLOCK && b != Blocks.PODZOL && b != Blocks.MYCELIUM && b != Blocks.MOSS_BLOCK
                    && b != Blocks.SAND && b != Blocks.RED_SAND && b != Blocks.COARSE_DIRT && b != Blocks.MUD) continue;
            int n = count.merge(b, 1, Integer::sum);
            if (best == null || n > count.get(best)) best = b;
        }
        return best == null ? null : best.defaultBlockState();
    }
}
