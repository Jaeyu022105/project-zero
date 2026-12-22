package com.projectzero.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * The finishing layers every natural rock and log gets (DESIGN-DOCUMENT §35, owner clip 2026-12-22: one jungle gorge
 * built up a layer at a time). Rock is mottled in patches instead of being one block; moss lies on the parts that
 * face up; vines hang down the sides in strands; plants gather at the foot, spaced so none crowd each other.
 *
 * <p>What a rock wears comes from the biome it stands in ({@link Climate}), so the same boulder is green and
 * hung with vines in a jungle, tufted in a meadow, bare with dead bushes in a desert and ferny in a taiga.
 * Patches come from position noise, so two chunks drawing one rock agree.
 */
public final class NatureDressing {
    private NatureDressing() {}

    public enum Climate { LUSH, TEMPERATE, DRY, COLD }

    /** The biome's own climate. Only call this for a spot inside the feature's 3x3 chunks. */
    public static Climate climateAt(WorldGenLevel level, BlockPos pos) {
        Biome biome = level.getBiome(pos).value();
        return climate(biome.getBaseTemperature(), biome.getModifiedClimateSettings().downfall());
    }

    static Climate climate(float temperature, float downfall) {
        if (temperature < 0.2F) return Climate.COLD;
        if (downfall < 0.25F || temperature >= 1.5F) return Climate.DRY;
        return downfall >= 0.75F ? Climate.LUSH : Climate.TEMPERATE;
    }

    // ------------------------------------------------------------------ patches

    /** Smooth 3D value noise, 0 to 1, with features about {@code scale} blocks across. */
    public static double patch(int x, int y, int z, double scale, int salt) {
        double gx = x / scale, gy = y / scale, gz = z / scale;
        int x0 = Mth.floor(gx), y0 = Mth.floor(gy), z0 = Mth.floor(gz);
        double fx = Mth.smoothstep(gx - x0), fy = Mth.smoothstep(gy - y0), fz = Mth.smoothstep(gz - z0);
        return Mth.lerp3(fx, fy, fz,
                hash(x0, y0, z0, salt), hash(x0 + 1, y0, z0, salt), hash(x0, y0 + 1, z0, salt), hash(x0 + 1, y0 + 1, z0, salt),
                hash(x0, y0, z0 + 1, salt), hash(x0 + 1, y0, z0 + 1, salt), hash(x0, y0 + 1, z0 + 1, salt), hash(x0 + 1, y0 + 1, z0 + 1, salt));
    }

    /** A fixed random number from 0 to 1 for one block position. */
    public static double hash(int x, int y, int z, int salt) {
        long h = x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L ^ salt * 0x27D4EB2F165667C5L;
        h = (h ^ h >>> 32) * 0xD6E8FEB86659FD93L;
        h = (h ^ h >>> 32) * 0xD6E8FEB86659FD93L;
        return ((h ^ h >>> 32) >>> 11) * 0x1.0p-53;
    }

    /** {@code base} mottled with close relatives of the same stone, in patches a few blocks wide. */
    public static BlockState rock(BlockState base, Climate climate, BlockPos p) {
        double n = patch(p.getX(), p.getY(), p.getZ(), 2.6, 11);
        boolean damp = climate == Climate.LUSH;
        Block low, high;
        if (base.is(Blocks.MOSSY_COBBLESTONE)) { low = Blocks.COBBLESTONE; high = damp ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE; }
        else if (base.is(Blocks.STONE)) { low = Blocks.ANDESITE; high = damp ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE; }
        else if (base.is(Blocks.ANDESITE)) { low = Blocks.STONE; high = damp ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE; }
        else if (base.is(Blocks.GRANITE)) { low = Blocks.DRIPSTONE_BLOCK; high = Blocks.GRANITE; }
        else if (base.is(Blocks.SANDSTONE)) { low = Blocks.SMOOTH_SANDSTONE; high = Blocks.SANDSTONE; }
        else if (base.is(Blocks.RED_SANDSTONE)) { low = Blocks.SMOOTH_RED_SANDSTONE; high = Blocks.RED_SANDSTONE; }
        else return base;
        return n < 0.36 ? low.defaultBlockState() : n > 0.64 ? high.defaultBlockState() : base;
    }

    // ------------------------------------------------------------------ the layers on top

    /** Adds moss, vines and foot plants to a rock already placed. {@code rock} is every block of it. */
    public static void dress(WorldGenLevel level, Collection<BlockPos> rock, Climate climate, RandomSource r) {
        List<BlockPos> plants = new ArrayList<>();
        for (BlockPos p : rock) {
            if (climate == Climate.LUSH) {
                if (level.getBlockState(p.above()).isAir()) mossTop(level, p, plants, r);
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    // Strands, not a sheet: only some columns of a face carry a vine.
                    BlockPos side = p.relative(d);
                    if (hash(side.getX(), 0, side.getZ(), 23) < 0.3 && level.getBlockState(side.above()).isAir()) {
                        hangVine(level, side, d.getOpposite(), 2 + r.nextInt(4));
                    }
                }
            }
        }
        for (BlockPos p : rock) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (r.nextFloat() < 0.45F) footPlant(level, p.relative(d), climate, plants, r);
            }
        }
    }

    /** A top face in a damp biome: moss in patches, with a fern here and there where the moss is thick. */
    private static void mossTop(WorldGenLevel level, BlockPos p, List<BlockPos> plants, RandomSource r) {
        double n = patch(p.getX(), p.getY(), p.getZ(), 3.2, 37);
        if (n > 0.52) {
            level.setBlock(p, Blocks.MOSS_BLOCK.defaultBlockState(), 2);
            if (n > 0.6 && r.nextFloat() < 0.5F && spaced(plants, p, 2)) {
                level.setBlock(p.above(), Blocks.FERN.defaultBlockState(), 2);
                plants.add(p.immutable());
            }
        } else if (n > 0.42) {
            level.setBlock(p.above(), Blocks.MOSS_CARPET.defaultBlockState(), 2);
        }
    }

    /** A strand of vine down a face, from {@code from} until it runs out of rock, air or length. */
    public static void hangVine(WorldGenLevel level, BlockPos from, Direction toRock, int length) {
        BlockState vine = Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(toRock), true);
        BlockPos.MutableBlockPos v = from.mutable();
        for (int k = 0; k < length; k++) {
            if (!level.getBlockState(v).isAir()) return;
            BlockPos behind = v.relative(toRock);
            if (!level.getBlockState(behind).isFaceSturdy(level, behind, toRock.getOpposite())) return;
            level.setBlock(v, vine, 2);
            v.move(Direction.DOWN);
        }
    }

    /** One plant on the ground at the foot of something, if the spot is free, natural and not crowded. */
    public static void footPlant(WorldGenLevel level, BlockPos at, Climate climate, List<BlockPos> plants, RandomSource r) {
        BlockState cur = level.getBlockState(at);
        if (!cur.isAir() || !naturalGround(level.getBlockState(at.below()))) return;
        boolean big = r.nextFloat() < 0.3F;
        if (!spaced(plants, at, big ? 3 : 1)) return;
        BlockState plant = switch (climate) {
            case LUSH -> big ? (r.nextBoolean() ? leaves(Blocks.AZALEA_LEAVES) : Blocks.LARGE_FERN.defaultBlockState()) : Blocks.FERN.defaultBlockState();
            case TEMPERATE -> big ? leaves(Blocks.OAK_LEAVES) : Blocks.SHORT_GRASS.defaultBlockState();
            case DRY -> Blocks.DEAD_BUSH.defaultBlockState();
            case COLD -> big ? leaves(Blocks.SPRUCE_LEAVES) : Blocks.FERN.defaultBlockState();
        };
        if (climate == Climate.DRY && !big) return;   // dry ground stays mostly bare
        if (!plant.canSurvive(level, at)) return;
        if (plant.getBlock() instanceof DoublePlantBlock) {
            if (!level.getBlockState(at.above()).isAir()) return;
            DoublePlantBlock.placeAt(level, plant, at, 2);
        } else {
            level.setBlock(at, plant, 2);
        }
        plants.add(at.immutable());
    }

    private static BlockState leaves(Block b) {
        return b.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    private static boolean naturalGround(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.TERRACOTTA);
    }

    /** True if nothing in {@code taken} is closer than {@code gap} columns. */
    static boolean spaced(List<BlockPos> taken, BlockPos p, int gap) {
        for (BlockPos t : taken) {
            int dx = t.getX() - p.getX(), dz = t.getZ() - p.getZ();
            if (dx * dx + dz * dz < gap * gap) return false;
        }
        return true;
    }
}
