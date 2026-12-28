package com.projectzero.farview;

import com.projectzero.ProjectZero;
import com.projectzero.config.ServerConfig;
import it.unimi.dsi.fastutil.longs.Long2LongLinkedOpenHashMap;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.CRC32;

/**
 * Land worked out once is kept on disk (DESIGN-DOCUMENT §43), so that it is there at once the next time the world is
 * opened or the player comes by again. One file for each level: records one behind the other, the last one for a key
 * counts, and what was thrown away is a record without content. Its head says which seed, blocks, biomes and land forms
 * it was made with; with any other it starts anew. Not for the server's thread, except {@link #has}.
 */
final class FarDisk {
    private static final int FORMAT = 1, HEAD = 16, RECORD = 16, LARGEST = 1 << 24;
    /** So many bytes are kept of a level at most; then the older half goes. */
    private static final long MOST = 768L << 20;
    /** Stands in the place of a tile's level: a patch of {@link FarPatches}, a place that became known. */
    static final int PATCH = 15, FOUND = 14;

    private final ServerLevel level;
    private final Path path;
    /** Where the content of a record starts, and how long it is in the upper bits. */
    private final Long2LongLinkedOpenHashMap index = new Long2LongLinkedOpenHashMap();
    /** Places whose towns and railways the kept land knows, but this run of the server not yet. */
    private final Set<BoundingBox> known = new HashSet<>(), waiting = new HashSet<>();
    private @Nullable FileChannel file;
    private long end;
    private volatile boolean ready;
    private boolean broken;

    FarDisk(ServerLevel level) {
        this.level = level;
        index.defaultReturnValue(-1);
        path = DimensionType.getStorageFolder(level.dimension(), level.getServer().getWorldPath(LevelResource.ROOT)).resolve("projectzero_far").resolve("made.bin");
    }

    // ---------------------------------------------------------------- opening

    /** Finds out what is there. Takes up to a second the first time. */
    synchronized void open() {
        if (ready || broken) return;
        try {
            long mark = mark(level);
            Files.createDirectories(path.getParent());
            file = FileChannel.open(path, StandardOpenOption.CREATE, StandardOpenOption.READ, StandardOpenOption.WRITE);
            ByteBuffer head = ByteBuffer.allocate(HEAD);
            if (!read(head, 0) || head.getInt() != FORMAT || head.getInt() != 0 || head.getLong() != mark) {
                file.truncate(0);
                write(ByteBuffer.allocate(HEAD).putInt(FORMAT).putInt(0).putLong(mark).flip(), 0);
                end = HEAD;
            } else {
                long live = scan();
                if (live > MOST || end - HEAD > live * 2 + (16 << 20)) squeeze(mark, live);
            }
            ready = true;
        } catch (IOException | RuntimeException e) {
            fail(e);
        }
    }

    /** Reads which records there are, up to the first broken one. The bytes of those that count. */
    private long scan() throws IOException {
        long at = HEAD, size = file.size(), live = 0;
        ByteBuffer b = ByteBuffer.allocate(1 << 16);
        b.limit(0);
        long from = at;                       // where the buffer's first byte lies in the file
        while (at + RECORD <= size) {
            if (at < from || at + RECORD > from + b.limit()) {
                b.clear();
                from = at;
                while (b.hasRemaining() && file.read(b, from + b.position()) > 0) { }
                b.flip();
                if (b.limit() < RECORD) break;
            }
            int o = (int) (at - from);
            long key = b.getLong(o);
            int n = b.getInt(o + 8);
            if (n < 0 || n > LARGEST || at + RECORD + n > size) break;
            long was = index.remove(key);
            if (was != -1) live -= RECORD + (was >>> 40);
            if (n > 0) {
                index.put(key, (long) n << 40 | at + RECORD);
                live += RECORD + n;
            }
            at += RECORD + n;
        }
        end = at;
        if (end < size) file.truncate(end);
        for (long k : index.keySet().toLongArray()) {
            byte[] v = FarTile.level(k) == FOUND ? content(k) : null;
            if (v == null || v.length != 16) continue;
            ByteBuffer c = ByteBuffer.wrap(v);
            known.add(new BoundingBox(c.getInt(), 0, c.getInt(), c.getInt(), 0, c.getInt()));
        }
        waiting.addAll(known);
        return live;
    }

    /** Writes the file anew without what no longer counts, and without the oldest if it is too much. */
    private void squeeze(long mark, long live) throws IOException {
        Path other = path.resolveSibling("made.tmp");
        long spare = live > MOST ? live - MOST / 2 : 0;
        try (FileChannel out = FileChannel.open(other, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            out.write(ByteBuffer.allocate(HEAD).putInt(FORMAT).putInt(0).putLong(mark).flip());
            for (var e : index.long2LongEntrySet()) {
                long n = RECORD + (e.getLongValue() >>> 40), at = (e.getLongValue() & (1L << 40) - 1) - RECORD;
                if (spare > 0 && FarTile.level(e.getLongKey()) != FOUND) {
                    spare -= n;
                    continue;
                }
                for (long done = 0; done < n; ) {
                    long k = file.transferTo(at + done, n - done, out);
                    if (k <= 0) throw new IOException("short copy");
                    done += k;
                }
            }
        }
        file.close();
        Files.move(other, path, StandardCopyOption.REPLACE_EXISTING);
        file = FileChannel.open(path, StandardOpenOption.READ, StandardOpenOption.WRITE);
        index.clear();
        known.clear();
        waiting.clear();
        scan();
    }

    private static volatile long landForms;

    /** Changes with everything that decides what the kept land looks like and how it is written down. */
    private static long mark(ServerLevel level) throws IOException {
        if (landForms == 0) landForms = landForms();
        CRC32 c = new CRC32();
        for (Block b : BuiltInRegistries.BLOCK) add(c, BuiltInRegistries.BLOCK.getKey(b) + "/" + Block.getId(b.defaultBlockState()));
        Registry<Biome> biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        for (Biome b : biomes) add(c, biomes.getKey(b) + "/" + biomes.getId(b));
        level.getServer().getPackRepository().getSelectedIds().forEach(s -> add(c, s));
        add(c, "towns " + ServerConfig.FAR_VIEW_TOWNS.get());
        return (c.getValue() << 32 | landForms) ^ level.getSeed() * 0x9E3779B97F4A7C15L;
    }

    /** Of the mod's own code and data that shape the land. */
    private static long landForms() throws IOException {
        CRC32 c = new CRC32();
        var mod = ModList.get().getModFileById(ProjectZero.MOD_ID).getFile();
        for (String part : List.of("com/projectzero/worldgen", "com/projectzero/farview", "data")) {
            Path root = mod.findResource(part.split("/"));
            if (!Files.exists(root)) continue;
            List<Path> all;
            try (Stream<Path> s = Files.walk(root)) {
                all = s.filter(Files::isRegularFile).sorted(java.util.Comparator.comparing(Path::toString)).toList();
            }
            for (Path p : all) {
                add(c, root.relativize(p).toString());
                c.update(Files.readAllBytes(p));
            }
        }
        return Math.max(1, c.getValue());
    }

    private static void add(CRC32 c, String s) { c.update(s.getBytes(StandardCharsets.UTF_8)); }

    // ---------------------------------------------------------------- reading and writing

    boolean has(long key) {
        if (!ready) return false;
        synchronized (this) {
            return index.containsKey(key);
        }
    }

    synchronized byte @Nullable [] get(long key) {
        open();
        try {
            return ready ? content(key) : null;
        } catch (IOException | RuntimeException e) {
            fail(e);
            return null;
        }
    }

    private byte @Nullable [] content(long key) throws IOException {
        long v = index.get(key);
        if (v == -1) return null;
        int n = (int) (v >>> 40);
        ByteBuffer b = ByteBuffer.allocate(RECORD + n);
        if (read(b, (v & (1L << 40) - 1) - RECORD) && b.getLong() == key && b.getInt() == n && b.getInt() == sum(b.array(), RECORD, n)) {
            byte[] out = new byte[n];
            b.get(out);
            return out;
        }
        index.remove(key);
        return null;
    }

    /** Keeps the land of a square, unless a town or railway that is known to stand there is missing from it. */
    synchronized void put(long key, byte[] v, int x0, int z0, int x1, int z1) {
        open();
        if (!ready || v.length == 0 || v.length > LARGEST || end > MOST * 2) return;
        for (BoundingBox b : waiting) if (b.intersects(x0, z0, x1, z1)) return;
        append(key, v);
    }

    synchronized void remove(long key) {
        if (ready && index.containsKey(key)) append(key, new byte[0]);
    }

    /** Something stands there. True if the land kept so far was made without it. */
    synchronized boolean found(int x0, int z0, int x1, int z1) {
        open();
        BoundingBox b = new BoundingBox(x0, 0, z0, x1, 0, z1);
        waiting.remove(b);
        return !known.contains(b);
    }

    /** From here on kept land has it; to be called once all that hasn't is gone. */
    synchronized void remember(int x0, int z0, int x1, int z1) {
        if (!ready || !known.add(new BoundingBox(x0, 0, z0, x1, 0, z1))) return;
        long h = (x0 * 0x9E3779B97F4A7C15L ^ z0) * 0xC2B2AE3D27D4EB4FL;
        h = ((h ^ h >>> 31 ^ x1) * 0x9E3779B97F4A7C15L ^ z1) * 0xC2B2AE3D27D4EB4FL;
        append((long) FOUND << 60 | h >>> 4, ByteBuffer.allocate(16).putInt(x0).putInt(z0).putInt(x1).putInt(z1).array());
    }

    private void append(long key, byte[] v) {
        try {
            ByteBuffer b = ByteBuffer.allocate(RECORD + v.length).putLong(key).putInt(v.length).putInt(sum(v, 0, v.length)).put(v).flip();
            write(b, end);
            index.remove(key);
            if (v.length > 0) index.put(key, (long) v.length << 40 | end + RECORD);
            end += RECORD + v.length;
        } catch (IOException e) {
            fail(e);
        }
    }

    private static int sum(byte[] v, int from, int n) {
        CRC32 c = new CRC32();
        c.update(v, from, n);
        return (int) c.getValue();
    }

    private boolean read(ByteBuffer to, long at) throws IOException {
        while (to.hasRemaining()) if (file.read(to, at + to.position()) <= 0) return false;
        to.flip();
        return true;
    }

    private void write(ByteBuffer from, long at) throws IOException {
        while (from.hasRemaining()) at += file.write(from, at);
    }

    private void fail(Exception e) {
        ProjectZero.LOGGER.warn("Far view: the land kept on disk can't be used, it is made anew each time", e);
        broken = true;
        close();
    }

    synchronized void close() {
        ready = false;
        broken = true;
        try {
            if (file != null) file.close();
        } catch (IOException e) {
            ProjectZero.LOGGER.warn("Far view: could not close {}", path, e);
        }
        file = null;
        index.clear();
    }

    synchronized String report() { return ready ? index.size() + " pieces of land on disk, " + (end >> 20) + " MB" : "nothing on disk"; }
}
