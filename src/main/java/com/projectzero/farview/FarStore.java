package com.projectzero.farview;

import com.projectzero.ProjectZero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Nullable;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * What the explored part of a level looks like from afar (DESIGN-DOCUMENT §41): real trees, towns and whatever players
 * built, a column for every 2 x 2 blocks, kept in {@code <dimension>/projectzero_far/} in squares of 512 blocks.
 * Chunks write themselves in when they load and unload. Reads come from worker threads.
 */
final class FarStore {
    static final int BLOCKS = 512, SIDE = BLOCKS / FarColumns.STEP, CHUNKS = BLOCKS / 16;
    private static final int KEEP = 24, FORMAT = 1;

    static final class Region {
        final int x, z;
        final FarCells cells = new FarCells(SIDE * SIDE);
        /** Chunks that are in here, and chunks known to have nothing to give. */
        final BitSet there = new BitSet(CHUNKS * CHUNKS), nothing = new BitSet(CHUNKS * CHUNKS);
        /** Chunks the game has saved; read from its own file once. */
        @Nullable BitSet onDisk;
        boolean dirty;
        /** One worker at a time reads saved chunks; the others would read the same ones. */
        final Object reading = new Object();

        Region(int x, int z) {
            this.x = x;
            this.z = z;
        }
    }

    private final ServerLevel level;
    private final Path folder, chunkFolder;
    private final Registry<Biome> biomes;
    private final HolderGetter<Block> blocks;
    private final Map<Long, Region> regions = new LinkedHashMap<>(16, 0.75F, true);

    FarStore(ServerLevel level) {
        this.level = level;
        Path root = DimensionType.getStorageFolder(level.dimension(), level.getServer().getWorldPath(LevelResource.ROOT));
        folder = root.resolve("projectzero_far");
        chunkFolder = root.resolve("region");
        biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        blocks = level.holderLookup(Registries.BLOCK);
    }

    private Region region(int x, int z) {
        List<Region> old = null;
        Region r;
        synchronized (regions) {
            long k = ChunkPos.asLong(x, z);
            r = regions.get(k);
            if (r == null) {
                regions.put(k, r = load(x, z));
                if (regions.size() > KEEP) {
                    var it = regions.values().iterator();
                    while (regions.size() > KEEP && it.hasNext()) {
                        Region o = it.next();
                        if (o == r) break;
                        it.remove();
                        if (o.dirty) (old == null ? old = new ArrayList<>() : old).add(o);
                    }
                    // written before anyone can ask for it again
                    if (old != null) old.forEach(this::write);
                }
            }
        }
        return r;
    }

    // ---------------------------------------------------------------- writing chunks in

    /** Takes the chunk's look over. True if it differs from what was known. */
    boolean take(LevelChunk chunk) {
        return put(chunk.getPos(), FarColumns.read(new FarColumns.Loaded(chunk, biomes, new BlockPos.MutableBlockPos())));
    }

    private boolean put(ChunkPos p, FarCells from) {
        Region r = region(p.getRegionX(), p.getRegionZ());
        int cx = p.getRegionLocalX(), cz = p.getRegionLocalZ(), n = FarColumns.SIDE;
        synchronized (r) {
            boolean changed = !r.there.get(cz * CHUNKS + cx);
            for (int i = 0; i < n * n; i++) {
                int to = (cz * n + i / n) * SIDE + cx * n + i % n;
                if (!changed && r.cells.same(to, from, i)) continue;
                changed = true;
                r.cells.copy(to, from, i);
            }
            r.there.set(cz * CHUNKS + cx);
            r.dirty |= changed;
            return changed;
        }
    }

    // ---------------------------------------------------------------- reading

    /**
     * Puts the real columns into a tile's cells wherever a chunk was seen. {@code x0, z0} is the tile's first cell,
     * {@code side} its cells in a row, {@code step} their distance.
     */
    void fill(FarCells out, int x0, int z0, int side, int step, int middle) {
        int last = (side - 1) * step + middle;
        for (int rz = Math.floorDiv(z0, BLOCKS); rz <= Math.floorDiv(z0 + last, BLOCKS); rz++) {
            for (int rx = Math.floorDiv(x0, BLOCKS); rx <= Math.floorDiv(x0 + last, BLOCKS); rx++) {
                if (!known(rx, rz)) continue;
                Region r = region(rx, rz);
                if (step <= 16) synchronized (r.reading) {
                    fetch(r, x0, z0, x0 + last, z0 + last);
                }
                synchronized (r) {
                    if (r.there.isEmpty()) continue;
                    int bx = rx * BLOCKS, bz = rz * BLOCKS;
                    for (int j = Math.max(0, Math.ceilDiv(bz - z0 - middle, step)); j < side; j++) {
                        int z = z0 + j * step + middle - bz;
                        if (z >= BLOCKS) break;
                        for (int i = Math.max(0, Math.ceilDiv(bx - x0 - middle, step)); i < side; i++) {
                            int x = x0 + i * step + middle - bx;
                            if (x >= BLOCKS) break;
                            if (r.there.get((z >> 4) * CHUNKS + (x >> 4))) out.copy(j * side + i, r.cells, (z >> 1) * SIDE + (x >> 1));
                        }
                    }
                }
            }
        }
    }

    private final Map<Long, Boolean> known = new HashMap<>();

    /** Whether anyone was ever there: spares wide tiles the opening of empty regions. */
    private boolean known(int rx, int rz) {
        long k = ChunkPos.asLong(rx, rz);
        synchronized (regions) {
            if (regions.containsKey(k)) return true;
        }
        synchronized (known) {
            return known.computeIfAbsent(k, q -> Files.exists(file(rx, rz)) || Files.exists(chunkFolder.resolve("r." + rx + "." + rz + ".mca")))
                    || Files.exists(file(rx, rz));
        }
    }

    /** Reads chunks the game saved before this store knew them, for the part of the region a tile covers. */
    private void fetch(Region r, int x0, int z0, int x1, int z1) {
        BitSet want;
        synchronized (r) {
            if (r.onDisk == null) r.onDisk = saved(r.x, r.z);
            want = (BitSet) r.onDisk.clone();
            want.andNot(r.there);
            want.andNot(r.nothing);
        }
        for (int i = want.nextSetBit(0); i >= 0; i = want.nextSetBit(i + 1)) {
            ChunkPos p = new ChunkPos(r.x * CHUNKS + i % CHUNKS, r.z * CHUNKS + i / CHUNKS);
            if (p.getMaxBlockX() < x0 || p.getMinBlockX() > x1 || p.getMaxBlockZ() < z0 || p.getMinBlockZ() > z1) continue;
            boolean good = false;
            try {
                CompoundTag tag = level.getChunkSource().chunkMap.read(p).get(20, TimeUnit.SECONDS).orElse(null);
                FarColumns c = tag == null ? null : FarColumns.saved(tag, level.getMinBuildHeight(), level.getHeight(), blocks, biomes);
                if (c != null) {
                    FarCells read = FarColumns.read(c);
                    synchronized (r) {
                        good = r.there.get(i);
                    }
                    if (!good) put(p, read);
                    good = true;
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                ProjectZero.LOGGER.debug("Far view: could not read chunk {}", p, e);
            }
            if (!good) synchronized (r) {
                r.nothing.set(i);
            }
        }
    }

    /** The first 4096 bytes of a region file say where each chunk lies in it, 0 for none. */
    private BitSet saved(int rx, int rz) {
        BitSet out = new BitSet(CHUNKS * CHUNKS);
        Path f = chunkFolder.resolve("r." + rx + "." + rz + ".mca");
        try {
            if (!Files.exists(f) || Files.size(f) < 8192) return out;
            try (DataInputStream in = new DataInputStream(Files.newInputStream(f))) {
                byte[] head = in.readNBytes(4096);
                for (int i = 0; i < 1024; i++) {
                    if ((head[i * 4] | head[i * 4 + 1] | head[i * 4 + 2] | head[i * 4 + 3]) != 0) out.set(i);
                }
            }
        } catch (IOException e) {
            ProjectZero.LOGGER.debug("Far view: could not look into {}", f, e);
        }
        return out;
    }

    // ---------------------------------------------------------------- files

    private Path file(int x, int z) { return folder.resolve("r." + x + "." + z + ".far"); }

    private Region load(int x, int z) {
        Region r = new Region(x, z);
        Path f = file(x, z);
        if (!Files.exists(f)) return r;
        try {
            CompoundTag t = NbtIo.readCompressed(f, NbtAccounter.create(64L << 20));
            if (t.getInt("format") != FORMAT) return r;
            FarCells c = FarTile.unpack(t.getByteArray("cells"), r.cells.size);
            if (c == null) return r;
            ListTag states = t.getList("blocks", Tag.TAG_COMPOUND), names = t.getList("biomes", Tag.TAG_STRING);
            int[] block = new int[states.size()], biome = new int[names.size()];
            for (int i = 0; i < block.length; i++) block[i] = Block.getId(NbtUtils.readBlockState(blocks, states.getCompound(i)));
            for (int i = 0; i < biome.length; i++) {
                Biome b = biomes.get(ResourceLocation.tryParse(names.getString(i)));
                biome[i] = b == null ? 0 : biomes.getId(b);
            }
            for (int i = 0; i < c.size; i++) {
                c.groundBlock[i] = block[c.groundBlock[i]];
                c.topBlock[i] = block[c.topBlock[i]];
                c.side[i] = block[c.side[i]];
                c.biome[i] = biome[c.biome[i]];
                r.cells.copy(i, c, i);
            }
            r.there.or(BitSet.valueOf(t.getLongArray("chunks")));
        } catch (IOException | RuntimeException e) {
            ProjectZero.LOGGER.warn("Far view: {} can't be read and starts again", f, e);
            r.there.clear();
        }
        return r;
    }

    /** Ids change from run to run, so the file holds names. */
    private void write(Region r) {
        CompoundTag t = new CompoundTag();
        synchronized (r) {
            FarCells c = new FarCells(r.cells.size);
            Map<Integer, Integer> block = new LinkedHashMap<>(), biome = new LinkedHashMap<>();
            block.put(0, 0);
            for (int i = 0; i < c.size; i++) {
                c.copy(i, r.cells, i);
                c.groundBlock[i] = block.computeIfAbsent(c.groundBlock[i], k -> block.size());
                c.topBlock[i] = block.computeIfAbsent(c.topBlock[i], k -> block.size());
                c.side[i] = block.computeIfAbsent(c.side[i], k -> block.size());
                c.biome[i] = biome.computeIfAbsent(c.biome[i], k -> biome.size());
            }
            ListTag states = new ListTag(), names = new ListTag();
            for (int k : block.keySet()) states.add(NbtUtils.writeBlockState(Block.stateById(k)));
            for (int k : biome.keySet()) {
                Biome b = biomes.byId(k);
                names.add(StringTag.valueOf(b == null ? "minecraft:plains" : String.valueOf(biomes.getKey(b))));
            }
            t.putInt("format", FORMAT);
            t.putByteArray("cells", FarTile.pack(c));
            t.put("blocks", states);
            t.put("biomes", names);
            t.putLongArray("chunks", r.there.toLongArray());
            r.dirty = false;
        }
        try {
            Files.createDirectories(folder);
            Path to = file(r.x, r.z), part = folder.resolve(to.getFileName() + ".part");
            NbtIo.writeCompressed(t, part);
            Files.move(part, to, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            ProjectZero.LOGGER.warn("Far view: could not save {}, {}", r.x, r.z, e);
        }
    }

    void save() {
        List<Region> all;
        synchronized (regions) {
            all = new ArrayList<>(regions.values());
        }
        for (Region r : all) if (r.dirty) write(r);
    }
}
