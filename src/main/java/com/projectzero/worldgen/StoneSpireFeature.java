package com.projectzero.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;

/**
 * A sheer stone pillar 40 to 170 blocks tall (Sky Pillars biome, after the sandstone pillars of
 * Zhangjiajie): beds of rock of uneven width that leave mossy shelves and overhangs, cracks down the
 * face, now and then a broken head, rubble at the foot, pines and shrubs clinging to the cliff, a forested cap, and vines hanging from the rim. They stand
 * in groves, two to a chunk, with open valley between (§47): where every chunk had its three, no pillar stood out.
 */
public class StoneSpireFeature extends Feature<NoneFeatureConfiguration> {
    private static final int REACH = 14, WIDE = REACH * 2 + 1;

    public StoneSpireFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        // Stay out of towns (owner playtest 2026-12-18: tsingy needles grew up through Alderbrook).
        if (com.projectzero.worldgen.civ.TownZones.touchesTown(ctx, ctx.origin(), 16)) return false;
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos base = ctx.origin().below(3);
        int height = 40 + r.nextInt(70) + (r.nextFloat() < 0.3F ? r.nextInt(60) : 0);
        if (base.getY() + height + 10 >= level.getMaxBuildHeight()) height = level.getMaxBuildHeight() - base.getY() - 12;
        if (height < 30) return false;
        // Mostly slender columns, some broad ones.
        double r0 = r.nextFloat() < 0.6F ? 2.5 + r.nextDouble() * 2.5 : 5 + r.nextDouble() * 3, r1 = r0 * (0.7 + r.nextDouble() * 0.25);
        List<BlockPos> ledges = new ArrayList<>();
        double p1 = r.nextDouble() * 10, p2 = r.nextDouble() * 10;
        double tiltX = (r.nextDouble() - 0.5) * 0.3, tiltZ = (r.nextDouble() - 0.5) * 0.3;
        int bandSeed = r.nextInt(99);
        double[][] beds = beds(height, r0, r), cracks = cracks(height, r0, r);
        // Some broad ones have broken in two at the top, and one half stands lower.
        int split = r0 > 3.6 && r.nextFloat() < 0.45F ? (int) (height * (0.62 + r.nextDouble() * 0.2)) : height + 1;
        int lowHead = split > height ? height : split + 4 + r.nextInt(Math.max(1, (height - split) / 2));
        double splitAt = r.nextDouble() * Math.PI * 2, splitX = Math.cos(splitAt), splitZ = Math.sin(splitAt);

        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BitSet solid = new BitSet(WIDE * WIDE * (height + 2));
        int[] topY = new int[WIDE * WIDE];
        Arrays.fill(topY, Integer.MIN_VALUE);
        double[] at = new double[cracks.length];
        for (int y = 0; y <= height; y++) {
            double t = y / (double) height;
            double[] bed = beds[y];
            double rad = r0 + (r1 - r0) * t + (t > 0.92 ? -(t - 0.92) * 20 : 0) + bed[2] + 1.8 * Math.exp(-y / 5.0);
            // Sway the centre a little so it isn't a perfect column.
            double cx = Math.sin(t * 3 + p1) * 1.2 + bed[0], cz = Math.cos(t * 2.6 + p2) * 1.2 + bed[1];
            for (int c = 0; c < cracks.length; c++) at[c] = cracks[c][0] + Math.sin(y * 0.05 + cracks[c][1]) * 0.3;
            int ri = Math.min(REACH, (int) Math.ceil(rad) + 4);
            for (int dx = -ri; dx <= ri; dx++) for (int dz = -ri; dz <= ri; dz++) {
                double fx = dx - cx, fz = dz - cz, d2 = fx * fx + fz * fz;
                if (d2 > (rad + 1.4) * (rad + 1.4)) continue;
                double ang = Math.atan2(fz, fx);
                // Weathered outline: ridges that change slowly with height.
                double edge = rad + Math.sin(ang * 3 + y * 0.07 + p1) * 0.9 + Math.sin(ang * 7 + p2 - y * 0.05) * 0.45;
                boolean cracked = false;
                for (int c = 0; c < cracks.length && !cracked; c++) {
                    if (y < cracks[c][3] || y > cracks[c][4]) continue;
                    double off = Math.abs(Mth.wrapDegrees(Math.toDegrees(ang - at[c]))) * Math.PI / 180;
                    if (off * Math.max(edge, 1) < 0.85) {
                        edge -= cracks[c][2];
                        cracked = true;
                    }
                }
                edge = Math.min(edge, REACH - 0.6);
                if (edge <= 0 || d2 > edge * edge) continue;
                if (y >= split) {
                    double side = fx * splitX + fz * splitZ;
                    if (Math.abs(side) < 0.8 || side < 0 && y > lowHead) continue;
                }
                p.set(base.getX() + dx, base.getY() + y, base.getZ() + dz);
                BlockState cur = level.getBlockState(p);
                if (!(cur.isAir() || cur.canBeReplaced() || cur.is(BlockTags.DIRT) || cur.is(BlockTags.LEAVES) || cur.is(BlockTags.BASE_STONE_OVERWORLD))) continue;
                boolean outer = d2 > (edge - 1.2) * (edge - 1.2);
                BlockState s = band((int) Math.floor(y + bandSeed + dx * tiltX + dz * tiltZ));
                // The back of a crack lies in shadow and stays damp.
                if (outer && cracked) s = (r.nextFloat() < 0.6F ? Blocks.TUFF : Blocks.COBBLED_DEEPSLATE).defaultBlockState();
                else if (outer && r.nextFloat() < 0.1F) s = Blocks.MOSSY_COBBLESTONE.defaultBlockState();
                level.setBlock(p, s, 2);
                int i = (dx + REACH) * WIDE + dz + REACH;
                solid.set(y * WIDE * WIDE + i);
                topY[i] = Math.max(topY[i], y);
                if (outer && y > 10 && y < height - 8 && r.nextFloat() < (rad < 4 ? 0.004F : 0.003F)) ledges.add(p.immutable());
            }
        }
        shelves(level, base, solid, lowHead - 6, r);
        cap(level, base, topY, solid, lowHead - 6, r);
        // A crowded cap: wind-bent pines with leafy shrubs between them.
        double cx = Math.sin(3 + p1) * 1.2 + beds[height][0], cz = Math.cos(2.6 + p2) * 1.2 + beds[height][1];
        int plants = 2 + (int) (r1 * r1 * 0.5) + r.nextInt(3);
        for (int i = 0; i < plants; i++) {
            int dx = (int) Math.round(cx + (r.nextDouble() - 0.5) * r1 * 1.6), dz = (int) Math.round(cz + (r.nextDouble() - 0.5) * r1 * 1.6);
            if (Math.abs(dx) > REACH - 3 || Math.abs(dz) > REACH - 3) continue;
            int ty = topY[(dx + REACH) * WIDE + dz + REACH];
            if (ty < lowHead - 6) continue;
            if (i % 3 == 2) shrub(level, base.offset(dx, ty + 1, dz), r);
            else pine(level, base.offset(dx, ty + 1, dz), r);
        }
        // Pines and shrubs growing straight out of cracks in the cliff.
        for (BlockPos l : ledges) {
            int dx = l.getX() - base.getX(), dz = l.getZ() - base.getZ();
            Direction out = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
            BlockPos next = l.relative(out);
            if (Math.abs(next.getX() - base.getX()) > REACH - 3 || Math.abs(next.getZ() - base.getZ()) > REACH - 3) continue;
            if (!level.getBlockState(next).isAir()) continue;
            if (r.nextFloat() < 0.55F) cliffPine(level, next, out, r);
            else shrub(level, next, r);
        }
        rubble(level, base, r0, r);
        return true;
    }

    /**
     * The rock lies in beds 5 to 17 blocks thick, each pushed a little to one side and wider or narrower than the one
     * under it, with a worn seam between them: that is what makes shelves and overhangs. For every height the shift in x
     * and z and what it adds to the radius.
     */
    private static double[][] beds(int height, double r0, RandomSource r) {
        double[][] out = new double[height + 1][];
        double most = Math.min(1.5, r0 * 0.32), wide = 0;
        for (int y = 0; y <= height; ) {
            int thick = 5 + r.nextInt(13);
            // Never twice about the same: a step smaller than a block shows nowhere.
            double next = (r.nextDouble() * 2 - 1) * most;
            if (Math.abs(next - wide) < 0.8) next = wide > 0 ? wide - 1.1 : wide + 1.1;
            wide = next;
            double[] bed = {(r.nextDouble() - 0.5) * most * 1.4, (r.nextDouble() - 0.5) * most * 1.4, wide};
            double[] seam = {bed[0], bed[1], wide - Math.min(1.1, r0 * 0.25)};
            for (int k = 0; k < thick && y <= height; k++, y++) out[y] = k == 0 && y > 4 ? seam : bed;
        }
        return out;
    }

    /** Cracks that run down the face: angle, how they wander, depth, where they start and end. */
    private static double[][] cracks(int height, double r0, RandomSource r) {
        double[][] out = new double[2 + (int) (r0 / 2) + r.nextInt(2)][];
        for (int i = 0; i < out.length; i++) {
            double from = r.nextDouble() * 0.5 * height, reach = (0.3 + r.nextDouble() * 0.6) * height;
            out[i] = new double[]{(i + r.nextDouble() * 0.7) * Math.PI * 2 / out.length, r.nextDouble() * 10, Math.min(r0 * 0.45, 1.3 + r.nextDouble() * 1.4), from, from + reach};
        }
        return out;
    }

    /** What sticks out under the head gathers soil: moss, ferns, now and then a shrub or a pine. */
    private static void shelves(WorldGenLevel level, BlockPos base, BitSet solid, int head, RandomSource r) {
        int layer = WIDE * WIDE;
        for (int n = solid.nextSetBit(6 * layer); n >= 0 && n < head * layer; n = solid.nextSetBit(n + 1)) {
            if (solid.get(n + layer) || r.nextFloat() > 0.6F) continue;
            int dx = n % layer / WIDE - REACH, dz = n % WIDE - REACH;
            BlockPos at = base.offset(dx, n / layer, dz), up = at.above();
            if (!level.getBlockState(up).isAir()) continue;
            level.setBlock(at, (r.nextFloat() < 0.6F ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK).defaultBlockState(), 2);
            float f = r.nextFloat();
            if (f < 0.05F && Math.abs(dx) <= REACH - 3 && Math.abs(dz) <= REACH - 3) {
                if (r.nextBoolean()) shrub(level, up, r);
                else pine(level, up, r);
            } else if (f < 0.4F) level.setBlock(up, (r.nextBoolean() ? Blocks.FERN : Blocks.SHORT_GRASS).defaultBlockState(), 2);
        }
    }

    /** Grass on the head and vines hanging from its rim. */
    private static void cap(WorldGenLevel level, BlockPos base, int[] topY, BitSet solid, int head, RandomSource r) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -REACH; dx <= REACH; dx++) for (int dz = -REACH; dz <= REACH; dz++) {
            int ty = topY[(dx + REACH) * WIDE + dz + REACH];
            if (ty < head) continue;
            p.set(base.getX() + dx, base.getY() + ty, base.getZ() + dz);
            level.setBlock(p, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            if (ty > 0 && solid.get((ty - 1) * WIDE * WIDE + (dx + REACH) * WIDE + dz + REACH)) level.setBlock(p.below(), Blocks.DIRT.defaultBlockState(), 2);
            BlockPos up = p.above();
            if (level.getBlockState(up).isAir() && r.nextFloat() < 0.4F)
                level.setBlock(up, (r.nextFloat() < 0.8F ? Blocks.SHORT_GRASS : Blocks.FERN).defaultBlockState(), 2);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos side = p.relative(d);
                if (!level.getBlockState(side).isAir() || r.nextFloat() > 0.4F) continue;
                int len = 4 + r.nextInt(18);
                BlockState vine = Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(d.getOpposite()), true);
                BlockPos.MutableBlockPos v = side.mutable();
                for (int k = 0; k < len && level.getBlockState(v).isAir() && !level.getBlockState(v.relative(d.getOpposite())).isAir(); k++) {
                    level.setBlock(v, vine, 2);
                    v.move(Direction.DOWN);
                }
            }
        }
    }

    /** Blocks that broke off lie round the foot. */
    private static void rubble(WorldGenLevel level, BlockPos base, double r0, RandomSource r) {
        int heaps = 4 + r.nextInt(5);
        for (int i = 0; i < heaps; i++) {
            double ang = r.nextDouble() * Math.PI * 2, far = r0 + 2.5 + r.nextDouble() * 3.5, size = 0.7 + r.nextDouble() * 1.3;
            int x = (int) Math.round(Math.cos(ang) * far), z = (int) Math.round(Math.sin(ang) * far);
            if (Math.abs(x) > REACH - 2 || Math.abs(z) > REACH - 2) continue;
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, base.getX() + x, base.getZ() + z);
            // Not on another pillar, nor down a cliff.
            if (Math.abs(y - base.getY() - 3) > 8) continue;
            BlockState s = (r.nextFloat() < 0.4F ? Blocks.MOSSY_COBBLESTONE : r.nextBoolean() ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState();
            for (int dx = -2; dx <= 2; dx++) for (int dy = -1; dy <= 2; dy++) for (int dz = -2; dz <= 2; dz++) {
                if (dx * dx + dy * dy * 1.5 + dz * dz > size * size + r.nextDouble() * 0.6) continue;
                BlockPos at = new BlockPos(base.getX() + x + dx, y + dy, base.getZ() + z + dz);
                if (level.getBlockState(at).isAir() || level.getBlockState(at).canBeReplaced()) level.setBlock(at, s, 2);
            }
        }
    }

    /** A small pine that starts sideways out of the rock and turns up toward the light. */
    private static void cliffPine(WorldGenLevel level, BlockPos at, Direction out, RandomSource r) {
        BlockState side = Blocks.SPRUCE_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, out.getAxis());
        level.setBlock(at, side, 2);
        BlockPos next = at.relative(out);
        if (r.nextBoolean() && level.getBlockState(next).isAir()) { level.setBlock(next, side, 2); at = next; }
        pine(level, at.above(), r);
    }

    /** A low clump of leaves around a stub of trunk. */
    private static void shrub(WorldGenLevel level, BlockPos at, RandomSource r) {
        BlockState leaves = (r.nextFloat() < 0.3F ? Blocks.AZALEA_LEAVES : Blocks.OAK_LEAVES).defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        if (level.getBlockState(at).isAir() || level.getBlockState(at).canBeReplaced()) level.setBlock(at, Blocks.OAK_LOG.defaultBlockState(), 2);
        int rad = 1 + r.nextInt(2);
        for (int dx = -rad; dx <= rad; dx++) for (int dy = 0; dy <= rad; dy++) for (int dz = -rad; dz <= rad; dz++) {
            if (dx * dx + dy * dy * 2 + dz * dz > rad * rad + 1 || r.nextFloat() < 0.15F) continue;
            BlockPos lp = at.offset(dx, dy, dz);
            if (level.getBlockState(lp).isAir()) level.setBlock(lp, leaves, 2);
        }
    }

    /** Beds of uneven thickness; the pale ones are thin. */
    private static BlockState band(int y) {
        int k = Math.floorMod(y, 41);
        return (k == 7 || k == 8 || k == 29 ? Blocks.CALCITE
                : k < 4 || k > 17 && k < 23 || k == 36 ? Blocks.ANDESITE
                : k > 12 && k < 16 || k > 31 && k < 34 ? Blocks.TUFF : Blocks.STONE).defaultBlockState();
    }

    private static void pine(WorldGenLevel level, BlockPos at, RandomSource r) {
        int h = 5 + r.nextInt(4);
        Direction bend = Direction.Plane.HORIZONTAL.getRandomDirection(r);
        BlockState log = Blocks.SPRUCE_LOG.defaultBlockState();
        BlockState leaves = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        BlockPos.MutableBlockPos p = at.mutable();
        for (int y = 0; y < h; y++) {
            if (y == h / 2 + 1) p.move(bend);
            if (level.getBlockState(p).isAir() || level.getBlockState(p).canBeReplaced()) level.setBlock(p, log, 2);
            int lr = y < 2 ? 0 : Math.max(0, (h - y) / 2);
            for (int dx = -lr; dx <= lr; dx++) for (int dz = -lr; dz <= lr; dz++) {
                if (dx == 0 && dz == 0 || Math.abs(dx) + Math.abs(dz) > lr + 1) continue;
                BlockPos lp = p.offset(dx, 0, dz);
                if (level.getBlockState(lp).isAir()) level.setBlock(lp, leaves, 2);
            }
            p.move(Direction.UP);
        }
        if (level.getBlockState(p).isAir()) level.setBlock(p, leaves, 2);
    }
}
