package com.projectzero.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Sea stacks on cool coasts (DESIGN-DOCUMENT §15b, from the owner's 2026-12-18 terrain references): a cluster of
 * one tall stack and a few small ones, cut from layered dark rock in flat ledges (not the round limestone domes of
 * the Karst Bay), with a grassy cap, a wind-bent spruce or two and a sea-cut notch at the waterline.
 * Stays inside 3x3 chunks: every stack reaches at most 12 blocks from the origin.
 */
public class SeaStackFeature extends Feature<NoneFeatureConfiguration> {
    private static final int REACH = 12;

    public SeaStackFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        if (com.projectzero.worldgen.civ.TownZones.touchesTown(ctx, ctx.origin(), 16)) return false;
        WorldGenLevel level = ctx.level();
        // never where a railway bridge crosses: cut stacks were left standing on and over the deck (owner playtest 2026-12-24)
        if (!com.projectzero.worldgen.rail.RailNetwork.clearOfLines(level.getLevel(), ctx.origin(), 22)) return false;
        RandomSource r = ctx.random();
        BlockPos o = ctx.origin();
        int sea = level.getSeaLevel();
        int floor = o.getY() - 1;
        if (sea - floor < 2 || sea - floor > 24) return false;   // only in shallow to middling water
        // the main stack, then up to three small ones around it
        stack(level, r, o.getX(), o.getZ(), floor, sea, 3.5 + r.nextDouble() * 2.5, sea + 14 + r.nextInt(22), true);
        int extra = r.nextInt(4);
        for (int i = 0; i < extra; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            double d = 5 + r.nextDouble() * 2;   // small stacks reach <= 5 more: all within 12 of the origin
            int sx = o.getX() + (int) Math.round(Math.cos(a) * d), sz = o.getZ() + (int) Math.round(Math.sin(a) * d);
            stack(level, r, sx, sz, floor - 1, sea, 1.4 + r.nextDouble() * 1.6, sea + 3 + r.nextInt(12), r.nextBoolean());
        }
        return true;
    }

    /** One stack: stepped ledges every few blocks, banded rock, a notch at the waterline, a green cap on top. */
    private static void stack(WorldGenLevel level, RandomSource r, int cx, int cz, int floor, int sea, double radius, int top, boolean cap) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        double p1 = r.nextDouble() * 10, p2 = r.nextDouble() * 10;
        int sides = 5 + r.nextInt(3);              // an angular outline: a rough polygon, not a circle
        double lean = (r.nextDouble() - 0.5) * 0.08, leanA = r.nextDouble() * Math.PI * 2;
        int ri = (int) Math.ceil(radius) + 2;
        int[] capY = new int[(2 * ri + 1) * (2 * ri + 1)];
        java.util.Arrays.fill(capY, Integer.MIN_VALUE);
        for (int y = floor - 2; y <= top; y++) {
            double t = (y - floor) / (double) Math.max(1, top - floor);
            int ledge = (y - floor) / 4;
            double rad = radius * (1 - 0.18 * t) - (ledge % 2) * 0.35;   // ledges step in and out
            if (y >= sea - 1 && y <= sea + 1) rad -= 0.7;                // the waves' notch
            if (y > top - 2) rad -= (y - (top - 2)) * 0.6;              // a slightly rounded shoulder
            double ox = Math.cos(leanA) * lean * (y - floor), oz = Math.sin(leanA) * lean * (y - floor);
            for (int dx = -ri; dx <= ri; dx++) for (int dz = -ri; dz <= ri; dz++) {
                double fx = dx - ox, fz = dz - oz;
                double ang = Math.atan2(fz, fx);
                double seg = Math.PI * 2 / sides;
                double poly = Math.cos(seg / 2) / Math.cos((((ang + p1) % seg) + seg) % seg - seg / 2);   // polygon edge distance
                double edge = rad * poly + Math.sin(ang * 3 + p2 + ledge) * 0.4;
                if (fx * fx + fz * fz > edge * edge) continue;
                int wx = cx + dx, wz = cz + dz;
                if (Math.abs(dx) > REACH || Math.abs(dz) > REACH) continue;
                p.set(wx, y, wz);
                BlockState cur = level.getBlockState(p);
                if (!(cur.isAir() || cur.canBeReplaced() || !cur.getFluidState().isEmpty() || cur.is(BlockTags.SAND)
                        || cur.is(BlockTags.DIRT) || cur.is(Blocks.GRAVEL) || cur.is(BlockTags.BASE_STONE_OVERWORLD))) continue;
                level.setBlock(p, band(y, floor, r), 2);
                capY[(dx + ri) * (2 * ri + 1) + dz + ri] = y;
            }
        }
        if (!cap || top < sea + 4) return;
        // grass cap on the top layer, ferns, sometimes a small wind-bent spruce
        int trees = 0;
        for (int dx = -ri; dx <= ri; dx++) for (int dz = -ri; dz <= ri; dz++) {
            int y = capY[(dx + ri) * (2 * ri + 1) + dz + ri];
            if (y < top - 2) continue;
            p.set(cx + dx, y, cz + dz);
            if (!level.getBlockState(p.above()).isAir()) continue;
            level.setBlock(p, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            level.setBlock(p.below(), Blocks.DIRT.defaultBlockState(), 2);
            float roll = r.nextFloat();
            if (roll < 0.06F && trees < 2 && Math.abs(dx) + Math.abs(dz) <= ri - 2) {
                spruce(level, r, p.above().immutable());
                trees++;
            } else if (roll < 0.45F) {
                level.setBlock(p.above(), (r.nextFloat() < 0.3F ? Blocks.FERN : Blocks.SHORT_GRASS).defaultBlockState(), 2);
            }
        }
    }

    /** Horizontal strata: dark deepslate low down, grey stone and andesite above, a pale calcite band now and then. */
    private static BlockState band(int y, int floor, RandomSource r) {
        int layer = Math.floorMod((y - floor) / 3 + (y * 7 >> 4), 7);
        if (r.nextFloat() < 0.08F) return Blocks.COBBLESTONE.defaultBlockState();
        return switch (layer) {
            case 0 -> Blocks.DEEPSLATE.defaultBlockState();
            case 1, 4 -> Blocks.ANDESITE.defaultBlockState();
            case 3 -> Blocks.TUFF.defaultBlockState();
            case 5 -> (y - floor) > 6 ? Blocks.CALCITE.defaultBlockState() : Blocks.STONE.defaultBlockState();
            default -> Blocks.STONE.defaultBlockState();
        };
    }

    /** A short spruce leaning away from the sea wind: trunk 3-5, a lopsided cone of leaves. */
    private static void spruce(WorldGenLevel level, RandomSource r, BlockPos base) {
        int h = 3 + r.nextInt(3);
        int bx = r.nextBoolean() ? 1 : -1;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockState leaf = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int k = 0; k < h; k++) level.setBlock(p.set(base.getX() + (k == h - 1 ? bx : 0), base.getY() + k, base.getZ()),
                Blocks.SPRUCE_LOG.defaultBlockState(), 2);
        for (int k = 1; k <= h + 1; k++) {
            int rr = k >= h ? 0 : (h - k) / 2 + 1;
            for (int dx = -rr; dx <= rr + 1; dx++) for (int dz = -rr; dz <= rr; dz++) {
                if (Math.abs(dx) + Math.abs(dz) > rr + (dx > 0 ? 1 : 0)) continue;
                p.set(base.getX() + dx * bx, base.getY() + k, base.getZ() + dz);
                if (level.getBlockState(p).isAir()) level.setBlock(p, leaf, 2);
            }
        }
    }
}
