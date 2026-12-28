package com.projectzero.farview;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BambooLeaves;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerRO;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/**
 * Turns blocks into the far view's columns (DESIGN-DOCUMENT §43), one for every block: from the chunk in memory, from its
 * saved form where a world was explored before the far view existed, or from land nobody has been to ({@link FarCanvas}).
 */
interface FarColumns {
    int SIDE = 16;
    /**
     * Solid blocks without a gap after which there is only ground to come, and how much of a cliff's face is kept beyond a
     * chunk's edge, at least and where the chunk has lower land itself.
     */
    int DEEP = 48, FACE = 8, TALL = 200;
    /** So much dark air over ground at least this high belongs to a floating island, not to a cave. */
    int AIRY = 10, HIGH = 56;
    /** Water falling so far is a waterfall, and water deeper than this lies in the ground. */
    int FALL = 4, POND = 16;
    int WATER_ID = Block.getId(Blocks.WATER.defaultBlockState()), LAVA_ID = Block.getId(Blocks.LAVA.defaultBlockState());

    int minY();
    BlockState at(int x, int y, int z);
    /** y of the highest block that isn't air. */
    int top(int x, int z);
    /** Whether daylight gets there: gaps without any are caves, which nobody sees from outside. */
    boolean lit(int x, int y, int z);
    int biome(int x, int y, int z);

    // ---------------------------------------------------------------- what a block is from afar

    byte NOTHING = 1, SOLID = 2, TREE = 3, WATER = 4, LAVA = 5, SNOW = 6;
    byte[] KINDS = new byte[1 << 17];

    @SuppressWarnings("deprecation")
    static byte kind(BlockState s) {
        int id = Block.getId(s);
        if (id < 0 || id >= KINDS.length) return s.blocksMotion() ? SOLID : NOTHING;
        byte k = KINDS[id];
        if (k != 0) return k;
        Block b = s.getBlock();
        if (b instanceof LeavesBlock || s.is(BlockTags.LOGS) || b instanceof HugeMushroomBlock || b instanceof VineBlock || b instanceof CaveVines) k = TREE;
        // the leafy top of a stalk is as wide as a block
        else if (b instanceof BambooStalkBlock && s.getValue(BambooStalkBlock.LEAVES) != BambooLeaves.NONE) k = TREE;
        // thin things would stand there as whole blocks
        else if (b instanceof FenceBlock || b instanceof FenceGateBlock || b instanceof ChainBlock || b instanceof LanternBlock || b instanceof BambooStalkBlock && s.getValue(BambooStalkBlock.LEAVES) == BambooLeaves.NONE
                || b instanceof SignBlock || b == Blocks.IRON_BARS || b == Blocks.LIGHTNING_ROD || b == Blocks.POINTED_DRIPSTONE) k = NOTHING;
        else if (s.blocksMotion()) k = SOLID;
        else if (s.is(Blocks.SNOW)) k = SNOW;
        else if (s.getFluidState().isEmpty()) k = NOTHING;
        else k = s.getFluidState().is(FluidTags.WATER) ? WATER : LAVA;
        return KINDS[id] = k;
    }

    private static int look(BlockState s) { return Block.getId(s.getBlock().defaultBlockState()); }

    // ---------------------------------------------------------------- reading

    /** Reads {@code side} x {@code side} columns, z * side + x. */
    static FarCells read(FarColumns c, int side) {
        FarCells out = new FarCells(side * side);
        // what lies on top of each floor and may show at a cliff, highest first
        long[][] face = new long[side * side][];
        long[] layers = new long[256], mass = new long[DEEP + 1];
        int min = c.minY();
        for (int i = 0; i < out.size; i++) {
            int x = i % side, z = i / side, y = c.top(x, z), n = 0, m = 0;
            boolean seen = false;
            int solid = 0, block = 0, low = 0, high = 0, massTop = min, massBlock = 0, massStart = 0;
            // the first dark gap or the first {@link #DEEP} solid blocks, kept until it is known whether open air follows below it
            int caveN = -1, caveTop = 0, caveBlock = 0, caveStart = 0;
            long deep = 0;
            // how many layers the thick rock itself has, down to the first gap in it
            int deepN = -1;
            int pond = 0;
            byte was = NOTHING;
            out.ground[i] = (short) min;
            while (true) {
                BlockState s = y < min ? null : c.at(x, y, z);
                byte k = s == null ? NOTHING : kind(s);
                boolean firm = k == SOLID || k == TREE;
                if (firm && !seen) {
                    seen = true;
                    out.biome[i] = c.biome(x, y, z);
                }
                if (k == SNOW && !seen) out.flags[i] |= FarCells.SNOW;
                boolean on = firm && was != NOTHING && block == look(s);
                if (was != NOTHING && !on) {
                    // one layer ends here
                    if (n < layers.length) layers[n++] = FarCells.layer(low, high, block);
                    // below a tree comes its soil: that is the ground, however the tree stands on it
                    if (k == SOLID && was == TREE) {
                        solid = 0;
                        massTop = y;
                        massBlock = look(s);
                        massStart = n;
                    }
                }
                if (firm) {
                    if (was == NOTHING) {
                        solid = 0;
                        massTop = y;
                        massBlock = look(s);
                        massStart = n;
                    }
                    if (!on) {
                        block = look(s);
                        high = y;
                    }
                    low = y;
                    was = k;
                    if (++solid >= DEEP && k == SOLID) {
                        if (caveN < 0) {
                            // ground, unless it is a floating island thicker than that
                            if (n < layers.length) layers[n] = FarCells.layer(low, high, block);
                            caveN = Math.min(n + 1, layers.length);
                            caveTop = massTop;
                            caveBlock = massBlock;
                            caveStart = massStart;
                            deep = layers[caveN - 1];
                            deepN = -1;
                        }
                        if (y < HIGH) {
                            if (deep != 0 && deepN < 0) {
                                if (n < layers.length) layers[n++] = FarCells.layer(low, high, block);
                                deepN = n;
                            }
                            break;
                        }
                    }
                    y--;
                    continue;
                }
                if (deep != 0 && deepN < 0) deepN = n;
                boolean crown = was == TREE, roofed = was == SOLID;
                was = NOTHING;
                if (y < min) break;
                if (k == WATER && !s.getFluidState().isSource()) {
                    // a waterfall is no floor, and what it comes down from may hang in the air
                    int to = y;
                    boolean light = false;
                    for (BlockState f = s; to >= min && kind(f) == WATER && !f.getFluidState().isSource(); f = --to < min ? null : c.at(x, to, z)) {
                        light = light || c.lit(x, to, z);
                    }
                    if (y - to >= FALL) {
                        if (!seen) {
                            seen = true;
                            out.biome[i] = c.biome(x, y, z);
                        }
                        if (caveN >= 0 && !light && y - to < AIRY) break;
                        caveN = -1;
                        pond = 0;
                        deep = 0;
                        if (n < layers.length) layers[n++] = FarCells.layer(to + 1, y, WATER_ID);
                        massStart = -1;
                        y = to;
                        continue;
                    }
                }
                if (k == WATER || k == LAVA) {
                    if (caveN >= 0) break;
                    if (roofed) {
                        // a lake inside the rock, which nobody sees
                        if (y < HIGH) break;
                        caveN = n;
                        caveTop = massTop;
                        caveBlock = massBlock;
                        caveStart = massStart;
                        while (y >= min && kind(c.at(x, y, z)) == k) y--;
                        continue;
                    }
                    // the floor is this surface
                    if (!seen) out.biome[i] = c.biome(x, y, z);
                    int bed = y - 1;
                    while (k == WATER && bed > min && y - bed < 100 && kind(c.at(x, bed, z)) != SOLID) bed--;
                    int still = y - 1;
                    while (y - still <= POND && still >= min && kind(c.at(x, still, z)) == WATER && c.at(x, still, z).getFluidState().isSource()) still--;
                    if (k == LAVA || y < HIGH || y - still > POND || n >= layers.length) {
                        out.ground[i] = (short) y;
                        out.groundBlock[i] = k == WATER ? WATER_ID : LAVA_ID;
                        if (k == WATER) out.depth[i] = (byte) (y - bed);
                        massStart = -1;
                        break;
                    }
                    // unless it is a pond on a floating island
                    seen = true;
                    caveN = n;
                    pond = y - still;
                    caveTop = y;
                    layers[n++] = FarCells.layer(still + 1, y, WATER_ID);
                    y = still;
                    continue;
                }
                // a gap: does any light get in?
                // under a great crown it is as dark as in a cave, and yet there is land below
                boolean light = !seen || crown;
                int under = y;
                while (y >= min) {
                    k = kind(c.at(x, y, z));
                    if (k != NOTHING && k != SNOW) break;
                    if (k == SNOW && !seen) out.flags[i] |= FarCells.SNOW;
                    light = light || c.lit(x, y, z);
                    y--;
                }
                // the middle of a floating island's shadow is just as dark: high up, a thin roof with much air under it is no cave
                if (light || under - y >= (solid < DEEP ? AIRY : 2 * AIRY) && y >= HIGH) {
                    caveN = -1;
                    deep = 0;
                    pond = 0;
                }
                else {
                    // a small hollow may lie inside such an island: look on below it, there may be open air yet
                    if (caveN < 0) {
                        caveN = n;
                        caveTop = massTop;
                        caveBlock = massBlock;
                        caveStart = massStart;
                    }
                    if (y < HIGH) break;
                }
                // open to nothing at all: it hangs over the void
                if (y < min) {
                    massStart = -1;
                    break;
                }
            }
            if (caveN >= 0 && pond > 0) {
                n = caveN;
                out.ground[i] = (short) caveTop;
                out.groundBlock[i] = WATER_ID;
                out.depth[i] = (byte) pond;
                massStart = -1;
            } else if (caveN >= 0) {
                // only a cave after all: the ground is above it
                n = caveN;
                if (deep != 0) {
                    // all of a cliff's face is kept, with its bands
                    if (deepN >= n) n = deepN;
                    else layers[n - 1] = deep;
                }
                massTop = caveTop;
                massBlock = caveBlock;
                massStart = caveStart;
            }
            if (massStart >= 0 && seen) {
                out.ground[i] = (short) massTop;
                out.groundBlock[i] = massBlock;
                face[i] = java.util.Arrays.copyOfRange(layers, massStart, n);
                n = massStart;
            }
            if (n > 0) {
                long[] up = new long[n];
                for (int k = 0; k < n; k++) up[k] = layers[n - 1 - k];
                out.layers[i] = up;
            }
        }
        cliffs(out, face, side);
        return out;
    }

    /** Where a neighbour's floor lies lower the face between is seen: its blocks become layers over a lower floor. */
    private static void cliffs(FarCells out, long[][] face, int side) {
        short[] floor = out.ground.clone();
        int lowest = Integer.MAX_VALUE;
        for (short f : floor) lowest = Math.min(lowest, f);
        for (int i = 0; i < out.size; i++) {
            if (face[i] == null || face[i].length == 0) continue;
            int x = i % side, z = i / side, top = floor[i], to = top;
            for (int d = 0; d < 4; d++) {
                int nx = x + (d == 0 ? -1 : d == 1 ? 1 : 0), nz = z + (d == 2 ? -1 : d == 3 ? 1 : 0);
                to = Math.min(to, nx < 0 || nz < 0 || nx >= side || nz >= side ? Math.min(top - FACE, Math.max(lowest, top - TALL)) : floor[nz * side + nx]);
            }
            to = Math.max(to, FarCells.low(face[i][face[i].length - 1]));
            if (top - to < 2) {
                if (face[i].length > 1) out.side[i] = FarCells.block(face[i][1]);
                continue;
            }
            int n = 0;
            while (n < face[i].length && FarCells.high(face[i][n]) > to) n++;
            // all of one kind: nothing gained
            int last = 0;
            for (int k = 0; k < face[i].length; k++) if (FarCells.low(face[i][k]) <= to) {
                last = FarCells.block(face[i][k]);
                break;
            }
            long[] old = out.layers[i], up = new long[n + (old == null ? 0 : old.length)];
            for (int k = 0; k < n; k++) {
                long l = face[i][n - 1 - k];
                up[k] = FarCells.layer(Math.max(FarCells.low(l), to + 1), FarCells.high(l), FarCells.block(l));
            }
            if (old != null) System.arraycopy(old, 0, up, n, old.length);
            out.layers[i] = up;
            out.ground[i] = (short) to;
            out.groundBlock[i] = last == 0 ? out.groundBlock[i] : last;
        }
    }

    // ---------------------------------------------------------------- a chunk in memory

    /** What reading needs of a chunk, copied on the server's own thread in no time; the reading itself is done by a worker. */
    final class Copied implements FarColumns {
        private final int minY, cx, cz;
        private final PalettedContainer<BlockState>[] blocks;
        private final PalettedContainerRO<Holder<Biome>>[] biomesOf;
        private final DataLayer[] sky;
        private final int[] tops = new int[SIDE * SIDE];
        private final Registry<Biome> biomes;

        @SuppressWarnings("unchecked")
        Copied(LevelChunk chunk, Registry<Biome> biomes) {
            minY = chunk.getMinBuildHeight();
            cx = chunk.getPos().x;
            cz = chunk.getPos().z;
            this.biomes = biomes;
            LevelChunkSection[] s = chunk.getSections();
            blocks = new PalettedContainer[s.length];
            biomesOf = new PalettedContainerRO[s.length];
            sky = new DataLayer[s.length];
            var light = chunk.getLevel().getLightEngine().getLayerListener(LightLayer.SKY);
            for (int i = 0; i < s.length; i++) {
                if (!s[i].hasOnlyAir()) blocks[i] = s[i].getStates().copy();
                biomesOf[i] = s[i].getBiomes();
                sky[i] = light.getDataLayerData(SectionPos.of(cx, chunk.getSectionYFromSectionIndex(i), cz));
            }
            for (int k = 0; k < tops.length; k++) tops[k] = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, k & 15, k >> 4);
        }

        private int section(int y) { return Math.min(y - minY >> 4, blocks.length - 1); }

        @Override public int minY() { return minY; }

        @Override
        public BlockState at(int x, int y, int z) {
            PalettedContainer<BlockState> b = blocks[section(y)];
            return b == null ? Blocks.AIR.defaultBlockState() : b.get(x, y & 15, z);
        }

        @Override public int top(int x, int z) { return tops[z << 4 | x]; }

        @Override
        public boolean lit(int x, int y, int z) {
            DataLayer l = sky[section(y)];
            // sections all in the light have none
            return l == null || l.get(x, y & 15, z) > 3;
        }

        @Override public int biome(int x, int y, int z) { return biomes.getId(biomesOf[section(y)].get(x >> 2, (y & 15) >> 2, z >> 2).value()); }
    }

    // ---------------------------------------------------------------- a saved chunk

    /** Null unless the saved chunk is a finished one. */
    static @Nullable FarColumns saved(CompoundTag tag, int minY, int height, HolderGetter<Block> blocks, Registry<Biome> biomes) {
        if (!tag.getString("Status").endsWith("full")) return null;
        CompoundTag maps = tag.getCompound("Heightmaps");
        long[] surface = maps.getLongArray("WORLD_SURFACE");
        return surface.length == 0 ? null : new Saved(tag, minY, height, blocks, biomes, surface);
    }

    final class Saved implements FarColumns {
        private final int minY, bits;
        private final long[] surface;
        private final Section[] sections;
        private final Registry<Biome> biomes;

        private static final class Section {
            BlockState[] blocks;
            int[] biomes;
            long[] blockData, biomeData;
            int blockBits, biomeBits;
            byte[] sky;
        }

        Saved(CompoundTag tag, int minY, int height, HolderGetter<Block> blocks, Registry<Biome> biomes, long[] surface) {
            this.minY = minY;
            this.bits = Mth.ceillog2(height + 1);
            this.surface = surface;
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
                out.sky = s.getByteArray("SkyLight");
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
        public int top(int x, int z) { return minY - 1 + packed(surface, bits, z << 4 | x); }

        @Override
        public boolean lit(int x, int y, int z) {
            // sections all in the light or all in the dark aren't written down: they are as what lies above them
            Section s = null;
            int i = y - minY >> 4, k = (y & 15) << 8 | z << 4 | x;
            for (; i >= 0 && i < sections.length; i++, k &= 255) {
                s = sections[i];
                if (s != null && s.sky.length >= 2048) break;
            }
            if (i < 0 || i >= sections.length) return true;
            return (s.sky[k >> 1] >> (k & 1) * 4 & 15) > 3;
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
