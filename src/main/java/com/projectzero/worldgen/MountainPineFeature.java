package com.projectzero.worldgen;

import com.projectzero.worldgen.civ.TownZones;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A mountain pine (DESIGN-DOCUMENT §36e): a trunk the wind has bent, and its needles in flat pads one above the other
 * with air between them. It roots in bare rock as well as in grass, leans out over the drop when it stands at an edge,
 * and is shorter and flatter the higher it grows.
 */
public class MountainPineFeature extends Feature<NoneFeatureConfiguration> {
    public MountainPineFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        BlockState under = level.getBlockState(o.below());
        if (!(under.is(BlockTags.DIRT) || under.is(BlockTags.BASE_STONE_OVERWORLD) || under.is(Blocks.CALCITE)
                || under.is(Blocks.GRAVEL) || under.is(Blocks.SNOW_BLOCK))) return false;
        if (!level.getFluidState(o).isEmpty() || TownZones.touchesTown(ctx, o, 8)) return false;

        double thin = Math.max(0.0, Math.min(1.0, (o.getY() - 150) / 150.0));
        int tall = (int) Math.round(9 + r.nextInt(7) - thin * 5);
        // lean toward the lowest ground nearby, or any way on the flat
        double lx = 0, lz = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int drop = o.getY() - level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG,
                    o.getX() + d.getStepX() * 4, o.getZ() + d.getStepZ() * 4);
            lx += d.getStepX() * Math.max(-6, Math.min(6, drop));
            lz += d.getStepZ() * Math.max(-6, Math.min(6, drop));
        }
        double len = Math.sqrt(lx * lx + lz * lz);
        if (len < 2) {
            double a = r.nextDouble() * Math.PI * 2;
            lx = Math.cos(a);
            lz = Math.sin(a);
            len = 1;
        }
        double lean = (0.18 + r.nextDouble() * 0.3) * tall / len;
        lx *= lean;
        lz *= lean;

        BlockState log = Blocks.SPRUCE_LOG.defaultBlockState();
        int px = o.getX(), pz = o.getZ();
        level.setBlock(o.below(), under.is(BlockTags.DIRT) ? Blocks.DIRT.defaultBlockState() : under, 2);
        for (int y = 0; y < tall; y++) {
            double t = y / (double) tall, bend = t * t * (3 - 2 * t);      // an S: straight out of the rock, then away, then up
            int x = o.getX() + (int) Math.round(lx * bend), z = o.getZ() + (int) Math.round(lz * bend);
            if (x != px || z != pz) {                                       // keep the trunk joined where it steps sideways
                Direction.Axis axis = x != px ? Direction.Axis.X : Direction.Axis.Z;
                put(level, new BlockPos(x, o.getY() + y - 1, z), log.setValue(RotatedPillarBlock.AXIS, axis));
                if (x != px && z != pz) put(level, new BlockPos(x, o.getY() + y - 1, pz), log.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            }
            put(level, new BlockPos(x, o.getY() + y, z), log);
            px = x;
            pz = z;
        }
        int pads = 2 + r.nextInt(2) + (tall > 11 ? 1 : 0);
        double turn = r.nextDouble() * Math.PI * 2;
        for (int i = 0; i < pads; i++) {
            double t = pads == 1 ? 1 : 0.42 + 0.58 * i / (pads - 1.0);
            int y = o.getY() + (int) Math.round((tall - 1) * t);
            double b = t * t * (3 - 2 * t);
            int cx = o.getX() + (int) Math.round(lx * b), cz = o.getZ() + (int) Math.round(lz * b);
            boolean top = i == pads - 1;
            double radius = top ? 2.4 + r.nextDouble() * 1.2 : 2.0 + r.nextDouble() * 1.4;
            if (!top) {                                                      // lower pads sit out on a branch
                turn += 1.9 + r.nextDouble() * 0.8;
                int reach = 2 + r.nextInt(2);
                for (int k = 1; k <= reach; k++) {
                    BlockPos at = new BlockPos(cx + (int) Math.round(Math.cos(turn) * k), y, cz + (int) Math.round(Math.sin(turn) * k));
                    put(level, at, log.setValue(RotatedPillarBlock.AXIS,
                            Math.abs(Math.cos(turn)) > Math.abs(Math.sin(turn)) ? Direction.Axis.X : Direction.Axis.Z));
                }
                cx += (int) Math.round(Math.cos(turn) * reach);
                cz += (int) Math.round(Math.sin(turn) * reach);
            }
            pad(level, r, cx, y, cz, radius, top);
        }
        return true;
    }

    /** One flat pad of needles: a wide disc with a smaller one on top. */
    private static void pad(WorldGenLevel level, RandomSource r, int cx, int y, int cz, double radius, boolean top) {
        int ri = (int) Math.ceil(radius);
        for (int layer = 0; layer < (top ? 3 : 2); layer++) {
            double rad = layer == 0 ? radius : layer == 1 ? radius * 0.68 : 0.9;
            for (int dx = -ri; dx <= ri; dx++) for (int dz = -ri; dz <= ri; dz++) {
                if (dx * dx + dz * dz > rad * rad + r.nextDouble() * 1.2 - 0.3) continue;
                BlockPos p = new BlockPos(cx + dx, y + layer, cz + dz);
                if (level.getBlockState(p).isAir()) {
                    level.setBlock(p, Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), 2);
                }
            }
        }
    }

    private static void put(WorldGenLevel level, BlockPos p, BlockState s) {
        BlockState cur = level.getBlockState(p);
        if (cur.isAir() || cur.canBeReplaced() || cur.is(BlockTags.LEAVES)) level.setBlock(p, s, 2);
    }
}
