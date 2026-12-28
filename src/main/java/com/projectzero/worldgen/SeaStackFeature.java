package com.projectzero.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * What the waves have left of a cool coast (DESIGN-DOCUMENT §15b, §47). The shore decides what stands off it, as it does in
 * nature: a stack is a piece of the cliff behind it that the sea has cut off, so stacks only stand close under high
 * land, are never higher than it, and go down in size away from it; now and then the last bridge of rock between two still
 * holds. Off a low shore lie skerries instead: long, bald backs of rock hardly out of the water, on a shelf of the same
 * rock. Far from any shore there is nothing.
 * Stays inside 3x3 chunks: everything reaches at most 13 blocks from the origin; the shore is asked of the generator.
 */
public class SeaStackFeature extends Feature<NoneFeatureConfiguration> {
    private static final int REACH = 12;
    /** Deeper than this a low skerry would stand on the bottom like a plug. */
    private static final int SHALLOW = 9;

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
        Shore shore = shore(ctx, o, sea);
        if (shore == null) return false;
        if (shore.high < CLIFF) {
            if (sea - floor <= SHALLOW) skerry(level, r, o, shore.away, sea);
            return sea - floor <= SHALLOW;
        }
        // the main stack, then smaller ones in line with it, away from the land
        int high = Mth.clamp((int) (shore.high * (0.95 - shore.far / 180.0)) - r.nextInt(5), 9, 40);
        double cos = Math.cos(shore.away), sin = Math.sin(shore.away);
        int mx = o.getX() - (int) Math.round(cos * 5), mz = o.getZ() - (int) Math.round(sin * 5);
        stack(level, r, mx, mz, floor, sea, 3.2 + r.nextDouble() * 2.2, sea + high, true);
        if (r.nextFloat() < 0.75F) {
            boolean arch = high >= 16 && r.nextFloat() < 0.35F;
            double a = shore.away + (r.nextDouble() - 0.5) * 0.7;
            int sx = o.getX() + (int) Math.round(Math.cos(a) * 6), sz = o.getZ() + (int) Math.round(Math.sin(a) * 6);
            int top = sea + (arch ? high - 2 - r.nextInt(3) : 3 + r.nextInt(Math.max(1, high / 2)));
            stack(level, r, sx, sz, floor - 1, sea, arch ? 2.6 : 1.5 + r.nextDouble() * 1.3, top, arch || r.nextBoolean());
            if (arch) lintel(level, r, mx, mz, sx, sz, top - 2, floor);
        }
        return true;
    }

    /** The land behind: how high it rises over the sea, how far off it begins and which way leads away from it. */
    private record Shore(int high, int far, double away) {}

    /** A shore this high over the sea is a cliff for the waves to cut. */
    private static final int CLIFF = 12;

    private static @org.jetbrains.annotations.Nullable Shore shore(FeaturePlaceContext<?> ctx, BlockPos o, int sea) {
        var rs = ctx.level().getLevel().getChunkSource().randomState();
        for (int far = 20; far <= 68; far += 16) {
            int best = 0;
            double toward = 0;
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                int h = 0;
                for (int back = 0; back <= 20 && (back == 0 || h > 0); back += 20) {
                    h = Math.max(h, GroundHeights.top(ctx.chunkGenerator(), o.getX() + (int) (Math.cos(a) * (far + back)), o.getZ() + (int) (Math.sin(a) * (far + back)),
                            Heightmap.Types.OCEAN_FLOOR_WG, ctx.level(), rs) - sea);
                }
                if (h > best) {
                    best = h;
                    toward = a;
                }
            }
            if (best > 0) return new Shore(best, far, toward + Math.PI);
        }
        return null;
    }

    /** The bridge of rock left between two stacks, thinnest in the middle. */
    private static void lintel(WorldGenLevel level, RandomSource r, int ax, int az, int bx, int bz, int top, int floor) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int steps = (int) Math.ceil(Math.hypot(bx - ax, bz - az) * 2);
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps, mid = 1 - Math.abs(t - 0.5) * 2;
            int x = (int) Math.round(Mth.lerp(t, ax, bx)), z = (int) Math.round(Mth.lerp(t, az, bz));
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                for (int y = top - (int) Math.round(5 - 2.5 * mid); y <= top; y++) {
                    p.set(x + dx, y, z + dz);
                    if (level.getBlockState(p).isAir()) level.setBlock(p, band(y, floor, r), 2);
                }
            }
        }
    }

    /** A long low back of rock pointing out to sea, with turf along its spine and its shelf showing pale under the water. */
    private static void skerry(WorldGenLevel level, RandomSource r, BlockPos o, double away, int sea) {
        double turn = away + (r.nextDouble() - 0.5) * 0.6, cos = Math.cos(turn), sin = Math.sin(turn);
        double half = 7 + r.nextDouble() * 4, wide = 3 + r.nextDouble() * 2.2, phase = r.nextDouble() * 6;
        int top = 1 + r.nextInt(3);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -13; dx <= 13; dx++) for (int dz = -13; dz <= 13; dz++) {
            double along = dx * cos + dz * sin, across = -dx * sin + dz * cos;
            // blunt toward the land, drawn out to a tail where the current has carried its stones
            double u = along / (along < 0 ? half * 0.75 : half), v = across / (wide * (1 - 0.35 * Math.max(0, u)));
            double d = Math.sqrt(u * u + v * v) + 0.1 * Math.sin(Math.atan2(across, along) * 5 + phase);
            if (d > 1.75) continue;
            int x = o.getX() + dx, z = o.getZ() + dz;
            int y0 = sea - 1 + (int) Math.round(d < 1 ? top * (1 - d * d) + 0.3 : -(d - 1) * 7);
            for (int y = y0; y > sea - 26; y--) {
                p.set(x, y, z);
                BlockState cur = level.getBlockState(p);
                if (!cur.isAir() && cur.getFluidState().isEmpty() && !cur.canBeReplaced()) break;
                boolean turf = y == y0 && y >= sea && d < 0.62;
                level.setBlock(p, turf ? Blocks.GRASS_BLOCK.defaultBlockState() : skerryRock(x, y, z), 2);
            }
            if (y0 >= sea && d < 0.62 && r.nextFloat() < 0.3F && level.getBlockState(p.set(x, y0 + 1, z)).isAir() && level.getBlockState(p.below()).is(Blocks.GRASS_BLOCK)) {
                level.setBlock(p, Blocks.SHORT_GRASS.defaultBlockState(), 2);
            }
        }
    }

    /** In slanting beds, so that it reads as worn rock and not as a heap; cobble keeps the ore step from turning it into dirt. */
    private static BlockState skerryRock(int x, int y, int z) {
        return switch (Math.floorMod(x + 2 * y + (z >> 1), 7)) {
            case 0, 1 -> Blocks.COBBLESTONE.defaultBlockState();
            case 2 -> Blocks.CALCITE.defaultBlockState();
            case 3, 4 -> Blocks.ANDESITE.defaultBlockState();
            default -> Blocks.STONE.defaultBlockState();
        };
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
