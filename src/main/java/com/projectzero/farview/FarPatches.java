package com.projectzero.farview;

import com.projectzero.ProjectZero;
import net.minecraft.world.level.ChunkPos;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** The patches of land {@link FarWild} has made: packed, for several tiles are cut out of each, and coming back costs nothing then. */
final class FarPatches {
    private static final int KEEP = 3000, OPEN = 24;

    static final AtomicLong MADE = new AtomicLong(), NANOS = new AtomicLong();

    private final FarStore store;
    private final Map<Long, byte[]> packed = lru(KEEP);
    private final Map<Long, FarCells> open = lru(OPEN);
    private final Map<Long, CompletableFuture<FarCells>> making = new ConcurrentHashMap<>();
    /** Goes up when a patch is thrown away, so that one being made from less isn't kept. */
    private final Map<Long, Integer> changes = new ConcurrentHashMap<>();

    private final FarDisk disk;
    /** Made in this run of the server. */
    private final Set<Long> fresh = ConcurrentHashMap.newKeySet();

    FarPatches(FarStore store, FarDisk disk) {
        this.store = store;
        this.disk = disk;
    }

    private static <T> Map<Long, T> lru(int most) {
        return new LinkedHashMap<>(256, 0.75F, true) {
            @Override protected boolean removeEldestEntry(Map.Entry<Long, T> e) { return size() > most; }
        };
    }

    boolean explored(int px, int pz) {
        int n = FarWild.PATCH / 16;
        return store.explored(px * n, pz * n, n);
    }

    boolean has(int px, int pz) {
        synchronized (this) {
            if (packed.containsKey(ChunkPos.asLong(px, pz))) return true;
        }
        return disk.has(kept(px, pz));
    }

    private static long kept(int px, int pz) { return FarTile.key(FarDisk.PATCH, px, pz); }

    Set<Long> making() { return making.keySet(); }

    FarCells get(FarBuilder by, int px, int pz) {
        long k = ChunkPos.asLong(px, pz);
        byte[] p;
        synchronized (this) {
            FarCells c = open.get(k);
            if (c != null) return c;
            p = packed.get(k);
        }
        if (p == null && (p = disk.get(kept(px, pz))) != null) {
            synchronized (this) {
                packed.put(k, p);
            }
        }
        if (p != null) {
            FarCells c = FarTile.unpack(p, FarWild.SIDE * FarWild.SIDE);
            if (c != null) {
                synchronized (this) {
                    open.put(k, c);
                }
                return c;
            }
        }
        CompletableFuture<FarCells> mine = new CompletableFuture<>(), other = making.putIfAbsent(k, mine);
        if (other != null) return other.join();
        try {
            int before = changes.getOrDefault(k, 0);
            long t = System.nanoTime();
            FarCells c = by.patch(px, pz, false);
            NANOS.addAndGet(System.nanoTime() - t);
            MADE.incrementAndGet();
            byte[] small = FarTile.pack(c);
            synchronized (this) {
                if (changes.getOrDefault(k, 0) == before) {
                    packed.put(k, small);
                    open.put(k, c);
                    fresh.add(k);
                    int x = px * FarWild.PATCH, z = pz * FarWild.PATCH, e = FarWild.EDGE + 16;
                    disk.put(kept(px, pz), small, x - e, z - e, x + FarWild.PATCH + e, z + FarWild.PATCH + e);
                }
            }
            mine.complete(c);
            return c;
        } catch (RuntimeException | Error e) {
            ProjectZero.LOGGER.error("Far view: the land at {}, {} could not be made", px * FarWild.PATCH, pz * FarWild.PATCH, e);
            mine.complete(new FarCells(FarWild.SIDE * FarWild.SIDE));
            throw e;
        } finally {
            making.remove(k, mine);
        }
    }

    /** Something more is known to stand there. {@code all} is false if what comes from the disk has it already. */
    void forget(int x0, int z0, int x1, int z1, boolean all) {
        int e = FarWild.EDGE + 16, n = FarWild.PATCH;
        synchronized (this) {
            for (int pz = Math.floorDiv(z0 - e, n); pz <= Math.floorDiv(z1 + e, n); pz++) {
                for (int px = Math.floorDiv(x0 - e, n); px <= Math.floorDiv(x1 + e, n); px++) {
                    long k = ChunkPos.asLong(px, pz);
                    // one being made right now lacks it too
                    if (!all && !fresh.contains(k) && !making.containsKey(k)) continue;
                    packed.remove(k);
                    open.remove(k);
                    disk.remove(kept(px, pz));
                    changes.merge(k, 1, Integer::sum);
                }
            }
        }
    }

    synchronized int kept() { return packed.size(); }

    synchronized long bytes() { return packed.values().stream().mapToLong(b -> b.length).sum(); }
}
