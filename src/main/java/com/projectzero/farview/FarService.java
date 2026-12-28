package com.projectzero.farview;

import com.projectzero.ProjectZero;
import com.projectzero.config.ServerConfig;
import com.projectzero.network.FarMarksPacket;
import com.projectzero.network.FarStalePacket;
import com.projectzero.network.FarTilePacket;
import com.projectzero.network.FarWantPacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.worldgen.continent.Continent;
import com.projectzero.worldgen.rail.RailLine;
import com.projectzero.worldgen.rail.RailNetwork;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * The server's side of the far view (DESIGN-DOCUMENT §43). Players ask for the tiles they want to see, nearest first;
 * worker threads work them out from the seed and from what was explored, and the server sends them. The seed itself never
 * leaves the server. When explored land changes, the tiles it lies in are thrown away and their owners told.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FarService {
    private FarService() {}

    private static final int KEEP_TILES = 6000, MOST_WANTED = 512, STALE_EVERY = 100;
    /** Levels fine enough to show real chunks and towns. */
    static final int REAL_LEVELS = 6;

    /** What a chunk looked like when it came or went. */
    private record Seen(ChunkPos at, FarColumns look) {}

    private static final class Land {
        final ServerLevel level;
        final FarStore store;
        final FarDisk disk;
        final FarTowns towns;
        final FarBuilds builds;
        final FarPatches patches;
        final ThreadLocal<FarBuilder> builder;
        final Map<Long, byte[]> tiles = new LinkedHashMap<>(256, 0.75F, true) {
            @Override protected boolean removeEldestEntry(Map.Entry<Long, byte[]> e) { return size() > KEEP_TILES; }
        };
        /** Goes up when a tile is thrown away, so that one being worked out from older land isn't kept. */
        final Map<Long, Integer> changes = new HashMap<>();
        final LongOpenHashSet stale = new LongOpenHashSet();
        /** Made in this run of the server, or being made. */
        final LongOpenHashSet fresh = new LongOpenHashSet();
        /** Patches that a tile now being made will make. */
        final LongOpenHashSet claimed = new LongOpenHashSet();
        final Map<Long, long[]> claims = new HashMap<>();
        final java.util.Set<Long> railsAsked = ConcurrentHashMap.newKeySet();
        volatile boolean railing;
        volatile boolean planning;
        volatile int planAgain;
        final ConcurrentLinkedQueue<Seen> seen = new ConcurrentLinkedQueue<>();
        final AtomicBoolean settling = new AtomicBoolean();

        Land(ServerLevel level) {
            this.level = level;
            store = new FarStore(level);
            towns = new FarTowns(level);
            builds = new FarBuilds(level);
            disk = new FarDisk(level);
            patches = new FarPatches(store, disk);
            FarWild.Plan plan = new FarWild.Plan(level, builds, towns);
            builder = ThreadLocal.withInitial(() -> new FarBuilder(level, plan));
        }

        /** Writes the chunks seen into the store, in the order they were seen. Opening its files takes too long for the server's thread. */
        void settle() {
            synchronized (seen) {
                for (Seen s; (s = seen.poll()) != null; ) {
                    if (store.put(s.at, FarColumns.read(s.look, FarColumns.SIDE), false)) changed(s.at.getMinBlockX(), s.at.getMinBlockZ(), s.at.getMaxBlockX(), s.at.getMaxBlockZ(), true);
                }
            }
        }

        /** Something more is known to stand there: land made without it is made again. */
        void found(int x0, int z0, int x1, int z1) {
            // land from the disk may know of it since the last time
            boolean all = disk.found(x0, z0, x1, z1);
            patches.forget(x0, z0, x1, z1, all);
            changed(x0, z0, x1, z1, all);
            disk.remember(x0, z0, x1, z1);
        }

        /** Throws away every tile the area lies in, or only those made in this run. */
        void changed(int x0, int z0, int x1, int z1, boolean all) {
            synchronized (tiles) {
                for (int lv = 0; lv < REAL_LEVELS; lv++) {
                    int span = FarTile.span(lv), edge = FarTile.cell(lv);
                    for (int z = Math.floorDiv(z0 - edge, span); z <= Math.floorDiv(z1 + edge, span); z++) {
                        for (int x = Math.floorDiv(x0 - edge, span); x <= Math.floorDiv(x1 + edge, span); x++) {
                            long k = FarTile.key(lv, x, z);
                            if (!all && !fresh.contains(k)) continue;
                            tiles.remove(k);
                            disk.remove(k);
                            changes.merge(k, 1, Integer::sum);
                            stale.add(k);
                        }
                    }
                }
            }
        }
    }

    private static final class Viewer {
        ResourceKey<Level> dimension;
        int askedAt = -100, marks;
        final ArrayDeque<Long> wants = new ArrayDeque<>();
        final LongOpenHashSet has = new LongOpenHashSet();
        /** Being made for this player right now. */
        final LongOpenHashSet busy = new LongOpenHashSet();
        /** Being read from the disk for this player. */
        final LongOpenHashSet reading = new LongOpenHashSet();
    }

    private record Ready(UUID player, ResourceKey<Level> dimension, long key, byte[] tile) {}

    private static final Map<ResourceKey<Level>, Land> LANDS = new ConcurrentHashMap<>();
    private static final Map<UUID, Viewer> VIEWERS = new HashMap<>();
    private static final ConcurrentLinkedQueue<Ready> READY = new ConcurrentLinkedQueue<>();
    private static @Nullable ExecutorService workers;
    private static int threads;
    static final AtomicLong MADE = new AtomicLong(), NANOS = new AtomicLong(), BYTES = new AtomicLong(), TAKEN = new AtomicLong(), TAKE_NANOS = new AtomicLong();

    private static @Nullable Land land(@Nullable Level level) {
        if (!(level instanceof ServerLevel s) || !ServerConfig.FAR_VIEW.get() || !Continent.isContinent(level)) return null;
        return LANDS.computeIfAbsent(s.dimension(), k -> {
            Land made = new Land(s);
            reader().execute(made.disk::open);
            return made;
        });
    }

    private static ExecutorService workers() {
        if (workers == null) {
            int set = ServerConfig.FAR_VIEW_THREADS.get();
            threads = set > 0 ? set : Math.clamp(Runtime.getRuntime().availableProcessors() / 4, 2, 4);
            AtomicInteger n = new AtomicInteger();
            workers = Executors.newFixedThreadPool(threads, r -> {
                Thread t = new Thread(r, "Far view " + n.incrementAndGet());
                t.setDaemon(true);
                t.setPriority(Thread.MIN_PRIORITY);
                return t;
            });
        }
        return workers;
    }

    private static boolean run(Runnable job) {
        try {
            workers().execute(() -> {
                try {
                    job.run();
                } catch (Throwable e) {
                    ProjectZero.LOGGER.error("Far view: a job failed", e);
                }
            });
            return true;
        } catch (RejectedExecutionException e) {
            return false;
        }
    }

    // ---------------------------------------------------------------- what players ask for

    /** The whole list of what a player still wants, best first; it takes the place of the last one. */
    public static void want(ServerPlayer player, long[] keys) {
        Land land = land(player.level());
        if (land == null) return;
        if (java.util.Arrays.equals(keys, FarWantPacket.NO_MORE)) {
            VIEWERS.remove(player.getUUID());
            return;
        }
        Viewer v = VIEWERS.computeIfAbsent(player.getUUID(), k -> new Viewer());
        int now = player.server.getTickCount();
        if (now - v.askedAt < 3 && now >= v.askedAt) return;
        v.askedAt = now;
        if (v.dimension != player.level().dimension()) {
            v.dimension = player.level().dimension();
            v.has.clear();
            v.marks = 0;
        }
        v.wants.clear();
        double reach = ServerConfig.FAR_VIEW_CHUNKS.get() * 16.0;
        for (int i = 0; i < Math.min(keys.length, MOST_WANTED); i++) {
            int lv = FarTile.level(keys[i]);
            if (lv >= FarTile.LEVELS || v.busy.contains(keys[i]) || v.reading.contains(keys[i])) continue;
            double span = FarTile.span(lv);
            double dx = Math.max(0, Math.abs((FarTile.x(keys[i]) + 0.5) * span - player.getX()) - span / 2);
            double dz = Math.max(0, Math.abs((FarTile.z(keys[i]) + 0.5) * span - player.getZ()) - span / 2);
            if (dx * dx + dz * dz <= reach * reach) v.wants.add(keys[i]);
            // an empty tile: there is nothing to come
            else ModNetwork.sendToPlayer(player, new FarTilePacket(v.dimension.location(), keys[i], new byte[0]));
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        for (Ready r; (r = READY.poll()) != null; ) {
            ServerPlayer p = server.getPlayerList().getPlayer(r.player);
            Viewer v = VIEWERS.get(r.player);
            if (v != null) {
                v.busy.remove(r.key);
                v.reading.remove(r.key);
            }
            if (p == null || v == null || p.level().dimension() != r.dimension || v.dimension != r.dimension || r.tile.length == 0) continue;
            v.has.add(r.key);
            BYTES.addAndGet(r.tile.length);
            ModNetwork.sendToPlayer(p, new FarTilePacket(r.dimension.location(), r.key, r.tile));
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Viewer v = VIEWERS.get(p.getUUID());
            Land land = v == null ? null : land(p.level());
            if (land == null || v.dimension != p.level().dimension()) continue;
            boolean host = server.isSingleplayerOwner(p.getGameProfile());
            int most = host ? threads * 3 + 3 : Math.min(8, threads * 2 + 2);
            int atOnce = host ? READ : 8;
            for (var it = v.wants.iterator(); (v.busy.size() < most || v.reading.size() < atOnce) && it.hasNext(); ) {
                long k = it.next();
                if (land.disk.has(k)) {
                    if (v.reading.size() >= atOnce) continue;
                    it.remove();
                    v.reading.add(k);
                    read(land, p.getUUID(), k);
                    continue;
                }
                if (v.busy.size() >= most) continue;
                // two threads on one patch would only wait for each other
                if (!claim(land, k)) continue;
                it.remove();
                ask(land, p.getUUID(), v, k);
            }
            if (v.marks != land.builds.marks().size()) {
                v.marks = land.builds.marks().size();
                ModNetwork.sendToPlayer(p, new FarMarksPacket(v.dimension.location(), land.builds.marks().stream()
                        .map(m -> new FarMarksPacket.Mark(m.box().minX(), m.box().minZ(), m.box().maxX(), m.box().maxZ(), m.high(), m.finest())).toList()));
            }
            // one job at a time beside the tiles, once the first rough land is there
            if ((v.wants.isEmpty() || v.has.size() > ROUGH) && !land.planning && server.getTickCount() >= land.planAgain) plan(land, p.getBlockX(), p.getBlockZ());
        }
        if (server.getTickCount() % STALE_EVERY == 0) LANDS.values().forEach(FarService::tellStale);
    }

    /** Tiles read from the disk at a time for the one whose world it is. */
    private static final int READ = 48;

    /** Off the workers' line: reading takes no time, and mustn't wait for land still to be made. */
    private static void read(Land land, UUID player, long key) {
        reader().execute(() -> {
            byte[] tile = {};
            try {
                tile = make(land, key);
            } catch (RuntimeException e) {
                ProjectZero.LOGGER.error("Far view: a tile could not be read", e);
            } finally {
                READY.add(new Ready(player, land.level.dimension(), key, tile));
            }
        });
    }

    private static @Nullable ExecutorService reader;

    private static ExecutorService reader() {
        if (reader == null) reader = Executors.newFixedThreadPool(1, r -> {
            Thread t = new Thread(r, "Far view reader");
            t.setDaemon(true);
            return t;
        });
        return reader;
    }

    private static void ask(Land land, UUID player, Viewer v, long key) {
        ResourceKey<Level> dim = land.level.dimension();
        byte[] known;
        synchronized (land.tiles) {
            known = land.tiles.get(key);
        }
        v.busy.add(key);
        if (known != null) {
            release(land, key);
            READY.add(new Ready(player, dim, key, known));
            return;
        }
        if (!run(() -> {
            byte[] tile = {};
            try {
                tile = make(land, key);
            } finally {
                release(land, key);
                READY.add(new Ready(player, dim, key, tile));
            }
        })) {
            v.busy.remove(key);
            release(land, key);
        }
    }

    /** Takes the patches a fine tile is made of; false while another tile's thread makes one of them. */
    private static boolean claim(Land land, long key) {
        long[] p = patches(land, key);
        synchronized (land.claimed) {
            for (long k : p) if (land.claimed.contains(k)) return false;
            for (long k : p) land.claimed.add(k);
            if (p.length > 0) land.claims.put(key, p);
        }
        return true;
    }

    private static void release(Land land, long key) {
        synchronized (land.claimed) {
            long[] p = land.claims.remove(key);
            if (p != null) for (long k : p) land.claimed.remove(k);
        }
    }

    private static long[] patches(Land land, long key) {
        it.unimi.dsi.fastutil.longs.LongArrayList out = new it.unimi.dsi.fastutil.longs.LongArrayList();
        if (FarTile.level(key) <= FarBuilder.WILD) each(key, k -> {
            if (!land.patches.has(ChunkPos.getX(k), ChunkPos.getZ(k))) out.add(k);
        });
        return out.toLongArray();
    }

    private static void each(long key, java.util.function.LongConsumer with) {
        int span = FarTile.span(FarTile.level(key)), n = Math.max(1, span / FarWild.PATCH);
        int px = Math.floorDiv(FarTile.x(key) * span, FarWild.PATCH), pz = Math.floorDiv(FarTile.z(key) * span, FarWild.PATCH);
        for (int z = 0; z < n; z++) for (int x = 0; x < n; x++) with.accept(ChunkPos.asLong(px + x, pz + z));
    }

    private static byte[] make(Land land, long key) {
        int before;
        synchronized (land.tiles) {
            byte[] known = land.tiles.get(key);
            if (known != null) return known;
            before = land.changes.getOrDefault(key, 0);
        }
        byte[] kept = land.disk.get(key);
        synchronized (land.tiles) {
            if (kept != null && land.changes.getOrDefault(key, 0) == before) {
                land.tiles.put(key, kept);
                return kept;
            }
            land.fresh.add(key);
        }
        long t = System.nanoTime();
        byte[] tile = FarTile.pack(land.builder.get().build(FarTile.level(key), FarTile.x(key), FarTile.z(key), land.store, land.towns, land.patches));
        NANOS.addAndGet(System.nanoTime() - t);
        MADE.incrementAndGet();
        synchronized (land.tiles) {
            if (land.changes.getOrDefault(key, 0) == before) {
                land.tiles.put(key, tile);
                int lv = FarTile.level(key), span = FarTile.span(lv), e = lv < REAL_LEVELS ? FarTile.cell(lv) : -span;
                int x = FarTile.x(key) * span, z = FarTile.z(key) * span;
                land.disk.put(key, tile, x - e, z - e, x + span + e, z + span + e);
            }
        }
        return tile;
    }

    /** So many tiles show the rough land all round. */
    private static final int ROUGH = 60;

    /** Looks for the next landmark, town or railway that could be seen. */
    private static void plan(Land land, int x, int z) {
        land.planning = true;
        int reach = Math.min(ServerConfig.FAR_VIEW_CHUNKS.get() * 16, 6500);
        if (!run(() -> {
            boolean more = false;
            try {
                // the railways are worked out elsewhere; a site takes a few milliseconds, a town seconds
                boolean railway = rails(land, x, z);
                // a town close by comes before all else: its houses are what is looked at
                more = town(land, x, z, Math.min(reach, TOWN_FIRST)) || look(land, x, z, LANDMARKS / 3) || town(land, x, z, reach);
                if (!more) more = look(land, x, z, LANDMARKS) || railway || land.railing;
            } finally {
                if (!more) land.planAgain = land.level.getServer().getTickCount() + 200;
                land.planning = false;
            }
        })) land.planning = false;
    }

    /** Plans one more town. */
    private static boolean town(Land land, int x, int z, int reach) {
        return ServerConfig.FAR_VIEW_TOWNS.get() && land.towns.planNext(x, z, reach, b -> land.found(b.minX(), b.minZ(), b.maxX(), b.maxZ()));
    }

    private static boolean look(Land land, int x, int z, int reach) {
        boolean more = false;
        for (long until = System.nanoTime() + 200_000_000L; System.nanoTime() < until && (more = land.builds.lookNext(x, z, reach)); ) { }
        return more;
    }

    /** How far off landmarks are looked for, and railways worked out. */
    private static final int LANDMARKS = 12000, RAILS = 2600, TOWN_FIRST = 1500;
    private static final int BRIDGE_PIECE = 96;

    /** Has the network's own threads work out the railways of one more square of land near by, one at a time. */
    private static boolean rails(Land land, int x, int z) {
        int n = RailNetwork.REGION_CHUNKS * 16;
        if (land.railing) return false;
        long best = 0;
        double near = RAILS;
        for (int rz = Math.floorDiv(z - RAILS, n); rz <= Math.floorDiv(z + RAILS, n); rz++) {
            for (int rx = Math.floorDiv(x - RAILS, n); rx <= Math.floorDiv(x + RAILS, n); rx++) {
                double dx = Math.max(0, Math.abs((rx + 0.5) * n - x) - n / 2.0), dz = Math.max(0, Math.abs((rz + 0.5) * n - z) - n / 2.0), d = Math.hypot(dx, dz);
                if (d < near && !land.railsAsked.contains(ChunkPos.asLong(rx, rz))) {
                    near = d;
                    best = ChunkPos.asLong(rx, rz);
                }
            }
        }
        if (near >= RAILS) return false;
        int rx = ChunkPos.getX(best), rz = ChunkPos.getZ(best);
        land.railsAsked.add(best);
        land.railing = true;
        CompletableFuture.runAsync(() -> {
            for (RailLine l : RailNetwork.linesNear(land.level, new ChunkPos(rx * RailNetwork.REGION_CHUNKS, rz * RailNetwork.REGION_CHUNKS))) {
                l.heights(land.level);
                for (int[] b : l.bridges(land.level)) {
                    for (int i = b[0]; i <= b[1]; i += BRIDGE_PIECE) {
                        int j = Math.min(b[1], i + BRIDGE_PIECE - 1);
                        if (Math.floorDiv(l.cx[i], n) == rx && Math.floorDiv(l.cz[i], n) == rz) land.builds.bridge(BoundingBox.fromCorners(new net.minecraft.core.Vec3i(l.cx[i], 0, l.cz[i]), new net.minecraft.core.Vec3i(l.cx[j], 0, l.cz[j])), b[2]);
                    }
                }
                // the stretch of it that runs through this square, a piece at a time
                for (int i = 0; i < l.length(); i += 48) {
                    int cx = l.cx[i], cz = l.cz[i];
                    if (Math.floorDiv(cx, n) == rx && Math.floorDiv(cz, n) == rz) land.found(cx - 48, cz - 48, cx + 48, cz + 48);
                }
            }
        }, RailNetwork.planner()).whenComplete((v, e) -> {
            if (e != null) ProjectZero.LOGGER.warn("Far view: could not work out the railways of {}, {}", rx, rz, e);
            land.railing = false;
        });
        return true;
    }

    /** Tells players which of their tiles are out of date. They ask again when they look that way. */
    private static void tellStale(Land land) {
        long[] keys;
        synchronized (land.tiles) {
            if (land.stale.isEmpty()) return;
            keys = land.stale.toLongArray();
            land.stale.clear();
        }
        for (ServerPlayer p : land.level.players()) {
            Viewer v = VIEWERS.get(p.getUUID());
            if (v == null || v.dimension != land.level.dimension()) continue;
            LongOpenHashSet tell = new LongOpenHashSet();
            for (long k : keys) if (v.has.contains(k)) tell.add(k);
            if (!tell.isEmpty()) ModNetwork.sendToPlayer(p, new FarStalePacket(land.level.dimension().location(), tell.toLongArray()));
        }
    }

    // ---------------------------------------------------------------- explored land

    private static void take(Level level, LevelChunk chunk) {
        Land land = land(level);
        if (land == null) return;
        long t = System.nanoTime();
        land.seen.add(new Seen(chunk.getPos(), land.store.look(chunk)));
        if (land.settling.compareAndSet(false, true) && !run(() -> {
            land.settling.set(false);
            land.settle();
        })) land.settling.set(false);
        TAKE_NANOS.addAndGet(System.nanoTime() - t);
        TAKEN.incrementAndGet();
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getChunk() instanceof LevelChunk c && event.getLevel() instanceof ServerLevel s && s.getServer().isSameThread()) take(s, c);
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getChunk() instanceof LevelChunk c && event.getLevel() instanceof ServerLevel s && s.getServer().isSameThread()) take(s, c);
    }

    @SubscribeEvent
    public static void onSave(LevelEvent.Save event) {
        Land land = event.getLevel() instanceof ServerLevel s ? LANDS.get(s.dimension()) : null;
        if (land != null) run(() -> {
            land.settle();
            land.store.save();
        });
    }

    // ---------------------------------------------------------------- coming and going

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        VIEWERS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        stop(reader);
        if (workers == null) return;
        stop(workers);
        try {
            workers.awaitTermination(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** No new jobs, but the running ones end by themselves: an interrupt in the middle of a write closes the file of {@link FarDisk}. */
    private static void stop(@Nullable ExecutorService pool) {
        if (pool == null) return;
        pool.shutdown();
        if (pool instanceof ThreadPoolExecutor p) p.getQueue().clear();
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        LANDS.values().forEach(l -> {
            l.settle();
            l.store.save();
            l.disk.close();
        });
        LANDS.clear();
        VIEWERS.clear();
        READY.clear();
        FarPlants.forget();
        workers = null;
        reader = null;
        MADE.set(0);
        FarPatches.MADE.set(0);
        FarPatches.NANOS.set(0);
        NANOS.set(0);
        BYTES.set(0);
        TAKEN.set(0);
        TAKE_NANOS.set(0);
    }

    // ---------------------------------------------------------------- for the command

    /** Plans the nearest town not planned yet, then works out the tile at a place on every level: how long each takes and how large it is. */
    static List<String> time(ServerLevel level, int x, int z) {
        Land land = land(level);
        if (land == null) return List.of("no far view here");
        List<String> out = new ArrayList<>();
        land.settle();
        land.towns.planNext(x, z, 6500, b -> {
            land.found(b.minX(), b.minZ(), b.maxX(), b.maxZ());
            out.add("planned the town at " + b.getCenter().toShortString());
        });
        FarBuilder b = land.builder.get();
        for (int lv = 0; lv < FarTile.LEVELS; lv++) {
            long t = System.nanoTime();
            FarCells c = b.build(lv, Math.floorDiv(x, FarTile.span(lv)), Math.floorDiv(z, FarTile.span(lv)), land.store, land.towns, land.patches);
            double ms = (System.nanoTime() - t) / 1e6;
            byte[] packed = FarTile.pack(c);
            FarCells back = FarTile.unpack(packed, c.size);
            int upper = 0, real = 0, house = 0, wrong = 0;
            for (int i = 0; i < c.size; i++) {
                if (c.layers[i] != null) upper++;
                if ((c.flags[i] & FarCells.REAL) != 0) real++;
                if ((c.flags[i] & FarCells.HOUSE) != 0) house++;
                if (back == null || !back.same(i, c, i)) wrong++;
            }
            out.add(String.format("level %d, %d blocks a column: %.1f ms, %.1f KB, %d%% overgrown, %d%% explored, %d of houses, %d lost on the way",
                    lv, FarTile.cell(lv), ms, packed.length / 1024.0, upper * 100 / c.size, real * 100 / c.size, house, wrong));
        }
        return out;
    }

    /** Makes the land round a place as if nobody had been there and compares it with what is really there. */
    static List<String> compare(ServerLevel level, int x, int z) {
        Land land = land(level);
        if (land == null) return List.of("no far view here");
        land.settle();
        int px = Math.floorDiv(x, FarWild.PATCH), pz = Math.floorDiv(z, FarWild.PATCH), n = FarWild.PATCH, e = FarWild.EDGE;
        long t = System.nanoTime();
        FarCells made = land.builder.get().patch(px, pz, false);
        double ms = (System.nanoTime() - t) / 1e6;
        if (!land.patches.explored(px, pz)) return List.of("not all of this patch has been seen");
        FarCells real = new FarCells(n * n), guess = new FarCells(n * n), other = new FarCells(n * n), again = land.builder.get().patch(px, pz, true);
        land.store.fill(real, px * n, pz * n, n, 1, 0);
        for (int i = 0; i < real.size; i++) {
            guess.copy(i, made, (i / n + e) * FarWild.SIDE + i % n + e);
            other.copy(i, again, (i / n + e) * FarWild.SIDE + i % n + e);
        }
        List<String> out = new ArrayList<>();
        out.add(String.format("made in %.0f ms", ms));
        out.addAll(differences("against the real land", guess, real));
        // trees depend on which chunk the game happens to grow first: no guess can be closer than two orders are to each other
        out.add(differences("with the chunks grown the other way round", guess, other).get(0));
        return out;
    }

    private static List<String> differences(String what, FarCells guess, FarCells real) {
        Map<String, Integer> tops = new HashMap<>(), floors = new HashMap<>();
        int close = 0, alike = 0, level = 0, same = 0, trees = 0, both = 0, wooded = 0;
        for (int i = 0; i < real.size; i++) {
            if (Math.abs(guess.peak(i) - real.peak(i)) <= 2) close++;
            count(tops, name(top(guess, i, true)), name(top(real, i, true)));
            boolean a = top(guess, i, true) != top(guess, i, false), b = top(real, i, true) != top(real, i, false);
            if (a) trees++;
            if (b) wooded++;
            if (a && b) both++;
            long f = top(guess, i, false), g = top(real, i, false);
            if (Math.abs(FarCells.high(f) - FarCells.high(g)) <= 1) level++;
            count(floors, name(f), name(g));
        }
        for (int v : tops.values()) alike += v;
        for (int v : floors.values()) same += v;
        double all = real.size / 100.0;
        return List.of(String.format("%s: as high %.1f%%, same block on top %.1f%%; without trees: as high %.1f%%, same block %.1f%%; trees over %.1f%%, really %.1f%%, both %.1f%%",
                what, close / all, 100 - alike / all, level / all, 100 - same / all, trees / all, wooded / all, both / all), "on top " + most(tops), "ground " + most(floors));
    }

    private static void count(Map<String, Integer> to, String a, String b) {
        if (!a.equals(b)) to.merge(a + " for " + b, 1, Integer::sum);
    }

    private static String most(Map<String, Integer> counts) {
        return counts.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(8).map(e -> e.getValue() + " " + e.getKey()).toList().toString();
    }

    /** The highest layer of a column, with or without what grows there. */
    private static long top(FarCells c, int i, boolean trees) {
        long[] l = c.layers[i];
        for (int k = l == null ? -1 : l.length - 1; k >= 0; k--) {
            if (trees || FarColumns.kind(net.minecraft.world.level.block.Block.stateById(FarCells.block(l[k]))) != FarColumns.TREE) return l[k];
        }
        return FarCells.layer(c.ground[i], c.ground[i], c.groundBlock[i]);
    }

    private static String name(long layer) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(net.minecraft.world.level.block.Block.stateById(FarCells.block(layer)).getBlock()).getPath();
    }

    /** Looks for every landmark within a few thousand blocks of a place and lists them, nearest first. Takes a while. */
    static void landmarks(ServerLevel level, int x, int z, java.util.function.Consumer<String> say) {
        Land land = land(level);
        if (land != null) run(() -> {
            while (look(land, x, z, LANDMARKS / 2)) { }
            land.builds.marks().stream().filter(m -> m.finest() == 0).sorted(java.util.Comparator.comparingDouble(m -> Math.hypot(m.box().getCenter().getX() - x, m.box().getCenter().getZ() - z)))
                    .forEach(m -> say.accept("landmark " + m.name() + " at " + m.box().getCenter().toShortString() + ", " + m.high() + " high"));
            say.accept("landmarks done");
        });
    }


    static List<String> report(ServerLevel level) {
        List<String> out = new ArrayList<>();
        long made = Math.max(1, MADE.get()), taken = Math.max(1, TAKEN.get());
        out.add(String.format("%d tiles made on %d threads, %.1f ms each, %.1f KB sent", MADE.get(), threads, NANOS.get() / 1e6 / made, BYTES.get() / 1024.0));
        out.add(String.format("%d chunks read, %.0f microseconds each", TAKEN.get(), TAKE_NANOS.get() / 1e3 / taken));
        out.add(String.format("%d patches of land made, %.0f ms each", FarPatches.MADE.get(), FarPatches.NANOS.get() / 1e6 / Math.max(1, FarPatches.MADE.get())));
        Land land = LANDS.get(level.dimension());
        if (land != null) out.add(String.format("%d landmarks known, %d patches kept, %.1f MB", land.builds.marks().size(), land.patches.kept(), land.patches.bytes() / 1048576.0));
        if (land != null) out.add(land.towns.known() + " towns planned here, " + land.tiles.size() + " tiles kept, " + land.disk.report());
        if (land != null) level.players().stream().findFirst().ifPresent(p -> land.builds.marks().stream().filter(m -> m.finest() == 0)
                .sorted(java.util.Comparator.comparingDouble(m -> m.box().getCenter().distSqr(p.blockPosition()))).limit(6)
                .forEach(m -> out.add(m.name() + " at " + m.box().getCenter().toShortString() + ", " + m.high() + " high")));
        VIEWERS.forEach((id, v) -> out.add("a player wants " + v.wants.size() + ", " + v.busy.size() + " being made, has " + v.has.size()));
        return out;
    }
}
