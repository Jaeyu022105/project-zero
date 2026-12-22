package com.projectzero.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * A lumpy boulder half sunk into the ground: two or three overlapping squashed blobs of the
 * configured block, with one to three smaller rocks broken off beside it. Mottled, then dressed for its biome by
 * {@link NatureDressing}. Works on grass, sand, snow or stone, unlike vanilla's forest rock.
 */
public class BoulderFeature extends Feature<BlockStateConfiguration> {
    public BoulderFeature() {
        super(BlockStateConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<BlockStateConfiguration> ctx) {
        // Stay out of towns (owner playtest 2026-12-18: tsingy needles grew up through Alderbrook).
        if (com.projectzero.worldgen.civ.TownZones.touchesTown(ctx, ctx.origin(), 16)) return false;
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos origin = ctx.origin();
        BlockState below = level.getBlockState(origin.below());
        if (below.isAir() || !below.getFluidState().isEmpty() || below.is(BlockTags.LEAVES) || below.is(BlockTags.LOGS)) return false;
        BlockState rock = ctx.config().state;
        NatureDressing.Climate climate = NatureDressing.climateAt(level, origin);
        List<BlockPos> placed = new ArrayList<>();
        // The main rock: two or three overlapping lumps.
        int blobs = 2 + r.nextInt(2);
        for (int b = 0; b < blobs; b++) {
            blob(level, origin, rock, climate, 1.2 + r.nextDouble() * 1.3, 1.2 + r.nextDouble() * 1.3,
                    (r.nextDouble() - 0.5) * 2.0, -0.4 + r.nextDouble() * 0.6, (r.nextDouble() - 0.5) * 2.0, placed, r);
        }
        // Smaller rocks that broke off it, half sunk beside it, so it never sits alone on a lawn.
        int chips = 1 + r.nextInt(3);
        for (int c = 0; c < chips; c++) {
            double ang = r.nextDouble() * Math.PI * 2, d = 3.2 + r.nextDouble() * 1.8;
            int dx = (int) Math.round(Math.cos(ang) * d), dz = (int) Math.round(Math.sin(ang) * d);
            BlockPos at = ground(level, origin.offset(dx, 0, dz));
            if (at != null) blob(level, at, rock, climate, 0.8 + r.nextDouble() * 0.6, 0.8 + r.nextDouble() * 0.6, 0, -0.2, 0, placed, r);
        }
        NatureDressing.dress(level, placed, climate, r);
        return true;
    }

    /** The first free block over the ground within 3 of {@code at}, or null over water, trees or a drop. */
    private static BlockPos ground(WorldGenLevel level, BlockPos at) {
        BlockPos.MutableBlockPos p = at.above(3).mutable();
        for (int k = 0; k < 7; k++) {
            BlockState below = level.getBlockState(p.below());
            if (level.getBlockState(p).canBeReplaced() && !below.canBeReplaced()) {
                boolean ok = below.getFluidState().isEmpty() && !below.is(BlockTags.LEAVES) && !below.is(BlockTags.LOGS);
                return ok ? p.immutable() : null;
            }
            p.move(0, -1, 0);
        }
        return null;
    }

    private static void blob(WorldGenLevel level, BlockPos origin, BlockState rock, NatureDressing.Climate climate, double rx, double rz,
                             double cx, double cy, double cz, List<BlockPos> placed, RandomSource r) {
        double ry = rx * (0.6 + r.nextDouble() * 0.3);
        int ix = (int) Math.ceil(rx), iy = (int) Math.ceil(ry), iz = (int) Math.ceil(rz);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -ix - 1; dx <= ix + 1; dx++) for (int dy = -iy; dy <= iy; dy++) for (int dz = -iz - 1; dz <= iz + 1; dz++) {
            double fx = (dx - cx) / rx, fy = (dy - cy) / ry, fz = (dz - cz) / rz;
            if (fx * fx + fy * fy + fz * fz > 1.0) continue;
            p.setWithOffset(origin, dx, dy, dz);
            BlockState cur = level.getBlockState(p);
            if (!(cur.isAir() || cur.canBeReplaced() || cur.is(BlockTags.DIRT) || cur.is(BlockTags.SAND))) continue;
            level.setBlock(p, NatureDressing.rock(rock, climate, p), 2);
            placed.add(p.immutable());
        }
    }
}
