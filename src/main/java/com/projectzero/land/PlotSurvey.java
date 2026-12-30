package com.projectzero.land;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Finds land for sale by looking at the town as it stands, so towns built before there were realtors get plots too:
 * open natural ground, gently sloped, with a road or house beside it. Reads loaded chunks only.
 */
public final class PlotSurvey {
    private PlotSurvey() {}

    /** Top of the ground in a column, below plants, snow and trees; {@code Integer.MIN_VALUE} over water. */
    public static int ground(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
        while (p.getY() > level.getMinBuildHeight()) {
            BlockState s = level.getBlockState(p);
            if (!s.getFluidState().isEmpty()) return Integer.MIN_VALUE;
            if (!s.isAir() && !grown(s)) return p.getY();
            p.move(0, -1, 0);
        }
        return Integer.MIN_VALUE;
    }

    /** Something that grew here and may be cleared for a house: trees, plants, snow. */
    public static boolean grown(BlockState s) {
        return s.is(BlockTags.LOGS) && !BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().startsWith("stripped") || s.is(BlockTags.LEAVES) || s.is(Blocks.SNOW)
                || s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS) || s.is(Blocks.BAMBOO) || s.is(Blocks.CACTUS)
                || s.is(Blocks.SUGAR_CANE) || s.is(Blocks.MANGROVE_ROOTS) || s.is(Blocks.BROWN_MUSHROOM_BLOCK) || s.is(Blocks.RED_MUSHROOM_BLOCK) || s.is(Blocks.MUSHROOM_STEM)
                || s.canBeReplaced() && s.getFluidState().isEmpty()
                || s.getBlock() instanceof net.minecraft.world.level.block.BushBlock || s.getBlock() instanceof net.minecraft.world.level.block.VineBlock;
    }

    /** Ground as nature left it. */
    public static boolean natural(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.TERRACOTTA)
                || s.is(Blocks.GRAVEL) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.CLAY) || s.is(Blocks.SANDSTONE) || s.is(Blocks.RED_SANDSTONE)
                || s.is(Blocks.POWDER_SNOW) || s.is(Blocks.CALCITE) || s.is(BlockTags.COAL_ORES) || s.is(BlockTags.COPPER_ORES) || s.is(BlockTags.IRON_ORES);
    }

    /** Whether a spot is out of reach for now, no good, or fit for a plot with its ground at the height given. */
    public static final int UNLOADED = Integer.MIN_VALUE, UNFIT = Integer.MIN_VALUE + 1;

    /** Looks at a square of {@code size} blocks from (x0, z0). Returns the height of its ground, or one of the above. */
    public static int look(ServerLevel level, LandData data, int x0, int z0, int size) {
        int x1 = x0 + size - 1, z1 = z0 + size - 1, r = LandRules.ROAD_REACH;
        if (!level.hasChunksAt(x0 - r, z0 - r, x1 + r, z1 + r)) return UNLOADED;
        int gap = LandRules.PLOT_GAP;
        if (data.touches(x0 - gap, z0 - gap, x1 + gap, z1 + gap, false)) return UNFIT;
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        long sum = 0;
        // corners and middle first: most squares fail there
        int[][] first = {{x0, z0}, {x1, z1}, {x0, z1}, {x1, z0}, {x0 + size / 2, z0 + size / 2}};
        for (int[] c : first) if (!fits(level, c[0], c[1])) return UNFIT;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                if (!fits(level, x, z)) return UNFIT;
                int y = ground(level, x, z);
                low = Math.min(low, y);
                high = Math.max(high, y);
                sum += y;
                if (high - low > LandRules.MAX_SLOPE) return UNFIT;
            }
        }
        int y = Math.round((float) sum / (size * size));
        return beside(level, x0, z0, x1, z1, y) ? y : UNFIT;
    }

    private static boolean fits(ServerLevel level, int x, int z) {
        int y = ground(level, x, z);
        return y != Integer.MIN_VALUE && natural(level.getBlockState(new BlockPos(x, y, z)));
    }

    /** Whether something built, a road or a house, comes near the square at about its height. */
    private static boolean beside(ServerLevel level, int x0, int z0, int x1, int z1, int y) {
        int found = 0;
        for (int d = 1; d <= LandRules.ROAD_REACH; d += 2) {
            for (int t = 0; t <= x1 - x0; t += 3) {
                found += built(level, x0 + t, z0 - d, y) + built(level, x0 + t, z1 + d, y) + built(level, x0 - d, z0 + t, y) + built(level, x1 + d, z0 + t, y);
                if (found >= 4) return true;
            }
        }
        return false;
    }

    private static int built(ServerLevel level, int x, int z, int y) {
        int g = ground(level, x, z);
        return g != Integer.MIN_VALUE && Math.abs(g - y) <= 4 && !natural(level.getBlockState(new BlockPos(x, g, z))) ? 1 : 0;
    }

    /** The survey's n-th spot in a town: squares of steps from the middle outward; null when past its outskirts. */
    public static int[] spot(int n) {
        // ring k has 8k spots
        int k = 1, left = n;
        while (left >= 8 * k) {
            left -= 8 * k;
            k++;
        }
        int side = left / (2 * k), at = left % (2 * k);
        return switch (side) {
            case 0 -> new int[]{-k + at, -k, k};
            case 1 -> new int[]{k, -k + at, k};
            case 2 -> new int[]{k - at, k, k};
            default -> new int[]{-k, k - at, k};
        };
    }

    /** A full block to stand on, whatever it is made of. */
    static boolean firm(ServerLevel level, BlockPos p) {
        return Block.isShapeFullBlock(level.getBlockState(p).getCollisionShape(level, p)) || level.getBlockState(p).is(Blocks.DIRT_PATH);
    }
}
