package com.projectzero.farview;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/**
 * Turns a real chunk into the far view's columns (DESIGN-DOCUMENT §43), one for every block: from the chunk in memory, or
 * from its saved form where a world was explored before the far view existed.
 */
interface FarColumns {
    int STEP = 1, SIDE = 16 / STEP;

    int minY();
    BlockState at(int x, int y, int z);
    /** y of the highest block counted by the height map, x and z 0..15. */
    int height(Heightmap.Types type, int x, int z);
    int biome(int x, int y, int z);

    /** Reads the chunk into columns, z * SIDE + x. */
    @SuppressWarnings("deprecation")
    static FarCells read(FarColumns c) {
        FarCells out = new FarCells(SIDE * SIDE);
        int min = c.minY();
        int[] tops = new int[SIDE * SIDE];
        for (int i = 0; i < tops.length; i++) tops[i] = c.height(Heightmap.Types.WORLD_SURFACE, i % SIDE * STEP, i / SIDE * STEP);
        for (int i = 0; i < tops.length; i++) {
            int gx = i % SIDE, gz = i / SIDE, x = gx * STEP, z = gz * STEP, y = tops[i];
            out.flags[i] = FarCells.REAL;
            if (y < min) {
                out.ground[i] = (short) min;
                continue;
            }
            // grass, flowers, thin snow and the like are no surface of their own
            BlockState s = c.at(x, y, z);
            int stop = Math.max(min, y - 12);
            while (y > stop && s.getFluidState().isEmpty() && !s.blocksMotion() && !tree(s)) {
                if (s.is(Blocks.SNOW)) out.flags[i] |= FarCells.SNOW;
                s = c.at(x, --y, z);
            }
            out.biome[i] = c.biome(x, y, z);
            if (tree(s)) {
                int base = y, gap = 0, g = y;
                BlockState under = s;
                for (int k = 0; k < 70 && g > min; k++) {
                    under = c.at(x, --g, z);
                    if (tree(under)) {
                        if (gap < 3) base = g;
                    } else if (under.blocksMotion() || !under.getFluidState().isEmpty()) break;
                    else gap++;
                }
                upper(out, i, c, x, z, y, gap < 3 ? g : base, s);
                floor(out, i, c, x, z, g, under);
                continue;
            }
            if (cliff(tops, gx, gz) && s.getFluidState().isEmpty()) {
                // something may hang in the air here: a bridge, a balcony, a sky island
                int g = y, gap = 0;
                BlockState under = s;
                for (int k = 0; k < 160 && g > min && gap < 5; k++) {
                    under = c.at(x, --g, z);
                    gap = under.isAir() ? gap + 1 : 0;
                }
                if (gap == 5) {
                    int base = g + 5;
                    while (g > min && !under.blocksMotion() && under.getFluidState().isEmpty()) under = c.at(x, --g, z);
                    if (g > min) {
                        upper(out, i, c, x, z, y, base, s);
                        floor(out, i, c, x, z, g, under);
                        continue;
                    }
                }
            }
            floor(out, i, c, x, z, y, s);
            BlockState under = c.at(x, Math.max(min, y - 3), z);
            if (out.depth[i] == 0 && under.blocksMotion()) out.side[i] = Block.getId(under);
        }
        return out;
    }

    private static void upper(FarCells out, int i, FarColumns c, int x, int z, int y, int base, BlockState s) {
        out.top[i] = (short) y;
        out.base[i] = (short) base;
        out.topBlock[i] = Block.getId(s);
        BlockState side = c.at(x, Math.max(base, y - 3), z);
        out.side[i] = Block.getId(side.blocksMotion() ? side : s);
    }

    private static void floor(FarCells out, int i, FarColumns c, int x, int z, int y, BlockState s) {
        out.ground[i] = (short) y;
        if (!s.getFluidState().isEmpty()) {
            boolean water = s.getFluidState().is(net.minecraft.tags.FluidTags.WATER);
            out.groundBlock[i] = Block.getId((water ? Blocks.WATER : Blocks.LAVA).defaultBlockState());
            if (water) out.depth[i] = (byte) Mth.clamp(y - c.height(Heightmap.Types.OCEAN_FLOOR, x, z), 1, 100);
        } else out.groundBlock[i] = Block.getId(s);
    }

    private static boolean tree(BlockState s) {
        return s.getBlock() instanceof LeavesBlock || s.is(BlockTags.LOGS) || s.getBlock() instanceof HugeMushroomBlock || s.is(Blocks.VINE);
    }

    private static boolean cliff(int[] tops, int x, int z) {
        int y = tops[z * SIDE + x] - 10;
        for (int d = 1; d <= 2; d++) {
            if (x >= d && tops[z * SIDE + x - d] < y || x < SIDE - d && tops[z * SIDE + x + d] < y
                    || z >= d && tops[(z - d) * SIDE + x] < y || z < SIDE - d && tops[(z + d) * SIDE + x] < y) return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- a chunk in memory

    record Loaded(LevelChunk chunk, Registry<Biome> biomes, BlockPos.MutableBlockPos pos) implements FarColumns {
        @Override public int minY() { return chunk.getMinBuildHeight(); }
        @Override public BlockState at(int x, int y, int z) { return chunk.getBlockState(pos.set(x, y, z)); }
        @Override public int height(Heightmap.Types type, int x, int z) { return chunk.getHeight(type, x, z); }

        @Override
        public int biome(int x, int y, int z) {
            return biomes.getId(chunk.getNoiseBiome(QuartPos.fromBlock(chunk.getPos().getBlockX(x)), QuartPos.fromBlock(y),
                    QuartPos.fromBlock(chunk.getPos().getBlockZ(z))).value());
        }
    }

    // ---------------------------------------------------------------- a saved chunk

    /** Null unless the saved chunk is a finished one. */
    static @Nullable FarColumns saved(CompoundTag tag, int minY, int height, HolderGetter<Block> blocks, Registry<Biome> biomes) {
        if (!tag.getString("Status").endsWith("full")) return null;
        CompoundTag maps = tag.getCompound("Heightmaps");
        long[] surface = maps.getLongArray("WORLD_SURFACE"), floor = maps.getLongArray("OCEAN_FLOOR");
        if (surface.length == 0 || floor.length == 0) return null;
        return new Saved(tag, minY, height, blocks, biomes, surface, floor);
    }

    final class Saved implements FarColumns {
        private final int minY, bits;
        private final long[] surface, floor;
        private final Section[] sections;
        private final Registry<Biome> biomes;

        private static final class Section {
            BlockState[] blocks;
            int[] biomes;
            long[] blockData, biomeData;
            int blockBits, biomeBits;
        }

        Saved(CompoundTag tag, int minY, int height, HolderGetter<Block> blocks, Registry<Biome> biomes, long[] surface, long[] floor) {
            this.minY = minY;
            this.bits = Mth.ceillog2(height + 1);
            this.surface = surface;
            this.floor = floor;
            this.biomes = biomes;
            sections = new Section[height >> 4];
            for (Tag t : tag.getList("sections", Tag.TAG_COMPOUND)) {
                CompoundTag s = (CompoundTag) t;
                int i = s.getByte("Y") - (minY >> 4);
                if (i < 0 || i >= sections.length) continue;
                Section out = new Section();
                CompoundTag b = s.getCompound("block_states");
                ListTag palette = b.getList("palette", Tag.TAG_COMPOUND);
                out.blocks = new BlockState[palette.size()];
                for (int k = 0; k < out.blocks.length; k++) out.blocks[k] = NbtUtils.readBlockState(blocks, palette.getCompound(k));
                out.blockData = b.getLongArray("data");
                out.blockBits = Math.max(4, Mth.ceillog2(out.blocks.length));
                CompoundTag m = s.getCompound("biomes");
                ListTag names = m.getList("palette", Tag.TAG_STRING);
                out.biomes = new int[names.size()];
                for (int k = 0; k < out.biomes.length; k++) {
                    Biome biome = biomes.get(ResourceLocation.tryParse(names.getString(k)));
                    out.biomes[k] = biome == null ? 0 : biomes.getId(biome);
                }
                out.biomeData = m.getLongArray("data");
                out.biomeBits = Mth.ceillog2(Math.max(1, out.biomes.length));
                sections[i] = out;
            }
        }

        private static int packed(long[] data, int bits, int index) {
            int per = 64 / bits, at = index / per;
            return at >= data.length ? 0 : (int) (data[at] >>> index % per * bits & (1L << bits) - 1);
        }

        private @Nullable Section section(int y) {
            int i = y - minY >> 4;
            return i < 0 || i >= sections.length ? null : sections[i];
        }

        @Override public int minY() { return minY; }

        @Override
        public BlockState at(int x, int y, int z) {
            Section s = section(y);
            if (s == null || s.blocks.length == 0) return Blocks.AIR.defaultBlockState();
            int k = s.blockData.length == 0 ? 0 : packed(s.blockData, s.blockBits, (y & 15) << 8 | z << 4 | x);
            return s.blocks[Math.min(k, s.blocks.length - 1)];
        }

        @Override
        public int height(Heightmap.Types type, int x, int z) {
            return minY - 1 + packed(type == Heightmap.Types.OCEAN_FLOOR ? floor : surface, bits, z << 4 | x);
        }

        @Override
        public int biome(int x, int y, int z) {
            Section s = section(y);
            if (s == null || s.biomes.length == 0) return 0;
            int k = s.biomeData.length == 0 ? 0 : packed(s.biomeData, s.biomeBits, (y & 15) >> 2 << 4 | z >> 2 << 2 | x >> 2);
            return s.biomes[Math.min(k, s.biomes.length - 1)];
        }
    }
}
