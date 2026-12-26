package com.projectzero.farview;

import com.projectzero.ProjectZero;
import com.projectzero.config.ServerConfig;
import com.projectzero.network.FarStalePacket;
import com.projectzero.network.FarTilePacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.worldgen.continent.Continent;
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
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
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
    private record Seen(ChunkPos at, FarCells cells) {}

    private static final class Land {
        final ServerLevel level;
        final FarStore store;
        final FarTowns towns;
        final ThreadLocal<FarBuilder> builder;
        final Map<Long, byte[]> tiles = new LinkedHashMap<>(256, 0.75F, true) {
            @Override protected boolean removeEldestEntry(Map.Entry<Long, byte[]> e) { return size() > KEEP_TILES; }
        };
        /** Goes up when a tile is thrown away, so that one being worked out from older land isn't kept. */
        final Map<Long, Integer> changes = new HashMap<>();
        final LongOpenHashSet stale = new LongOpenHashSet();
        volatile boolean planning;
        volatile int planAgain;
        final ConcurrentLinkedQueue<Seen> seen = new ConcurrentLinkedQueue<>();
        final AtomicBoolean settling = new AtomicBoolean();

        Land(ServerLevel level) {
            this.level = level;
            store = new FarStore(level);
            towns = new FarTowns(level);
            builder = ThreadLocal.withInitial(() -> new FarBuilder(level));
        }

        /** Writes the chunks seen into the store, in the order they were seen. Opening its files takes too long for the server's thread. */
        void settle() {
            synchronized (seen) {
                for (Seen s; (s = seen.poll()) != null; ) {
                    if (store.put(s.at, s.cells, false)) changed(s.at.getMinBlockX(), s.at.getMinBlockZ(), s.at.getMaxBlockX(), s.at.getMaxBlockZ());
                }
            }
        }

        /** Throws away every tile the area lies in. */
        void changed(int x0, int z0, int x1, int z1) {
            synchronized (tiles) {
                for (int lv = 0; lv < REAL_LEVELS; lv++) {
                    int span = FarTile.span(lv), edge = FarTile.cell(lv);
                    for (int z = Math.floorDiv(z0 - edge, span); z <= Math.floorDiv(z1 + edge, span); z++) {
                        for (int x = Math.floorDiv(x0 - edge, span); x <= Math.floorDiv(x1 + edge, span); x++) {
                            long k = FarTile.key(lv, x, z);
                            tiles.remove(k);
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
        int askedAt = -100;
        final ArrayDeque<Long> wants = new ArrayDeque<>();
        final LongOpenHashSet has = new LongOpenHashSet();
        /** Being made for this player right now. */
        final LongOpenHashSet busy = new LongOpenHashSet();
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
        return LANDS.computeIfAbsent(s.dimension(), k -> new Land(s));
    }

    private static ExecutorService workers() {
        if (workers == null) {
            int set = ServerConfig.FAR_VIEW_THREADS.get();
            threads = set > 0 ? set : Math.clamp(Runtime.getRuntime().availableProcessors() / 2, 1, 6);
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
        Viewer v = VIEWERS.computeIfAbsent(player.getUUID(), k -> new Viewer());
        int now = player.server.getTickCount();
        if (now - v.askedAt < 3 && now >= v.askedAt) return;
        v.askedAt = now;
        if (v.dimension != player.level().dimension()) {
            v.dimension = player.level().dimension();
            v.has.clear();
        }
        v.wants.clear();
        double reach = ServerConfig.FAR_VIEW_CHUNKS.get() * 16.0;
        for (int i = 0; i < Math.min(keys.length, MOST_WANTED); i++) {
            int lv = FarTile.level(keys[i]);
            if (lv >= FarTile.LEVELS || v.busy.contains(keys[i])) continue;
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
            if (v != null) v.busy.remove(r.key);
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
            while (v.busy.size() < most && !v.wants.isEmpty()) ask(land, p.getUUID(), v, v.wants.poll());
            if (ServerConfig.FAR_VIEW_TOWNS.get() && v.wants.isEmpty() && !land.planning && server.getTickCount() >= land.planAgain) plan(land, p.getBlockX(), p.getBlockZ());
        }
        if (server.getTickCount() % STALE_EVERY == 0) LANDS.values().forEach(FarService::tellStale);
    }

    private static void ask(Land land, UUID player, Viewer v, long key) {
        ResourceKey<Level> dim = land.level.dimension();
        byte[] known;
        synchronized (land.tiles) {
            known = land.tiles.get(key);
        }
        v.busy.add(key);
        if (known != null) {
            READY.add(new Ready(player, dim, key, known));
            return;
        }
        if (!run(() -> {
            byte[] tile = {};
            try {
                tile = make(land, key);
            } finally {
                READY.add(new Ready(player, dim, key, tile));
            }
        })) v.busy.remove(key);
    }

    private static byte[] make(Land land, long key) {
        int before;
        synchronized (land.tiles) {
            byte[] known = land.tiles.get(key);
            if (known != null) return known;
            before = land.changes.getOrDefault(key, 0);
        }
        long t = System.nanoTime();
        byte[] tile = FarTile.pack(land.builder.get().build(FarTile.level(key), FarTile.x(key), FarTile.z(key), land.store, land.towns));
        NANOS.addAndGet(System.nanoTime() - t);
        MADE.incrementAndGet();
        synchronized (land.tiles) {
            if (land.changes.getOrDefault(key, 0) == before) land.tiles.put(key, tile);
        }
        return tile;
    }

    /** With nothing else to do, looks for the next town that could be seen. */
    private static void plan(Land land, int x, int z) {
        land.planning = true;
        int reach = Math.min(ServerConfig.FAR_VIEW_CHUNKS.get() * 16, 6500);
        if (!run(() -> {
            boolean more = false;
            try {
                more = land.towns.planNext(x, z, reach, b -> land.changed(b.minX(), b.minZ(), b.maxX(), b.maxZ()));
            } finally {
                if (!more) land.planAgain = land.level.getServer().getTickCount() + 200;
                land.planning = false;
            }
        })) land.planning = false;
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
        if (workers == null) return;
        workers.shutdownNow();
        try {
            workers.awaitTermination(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        LANDS.values().forEach(l -> {
            l.settle();
            l.store.save();
        });
        LANDS.clear();
        VIEWERS.clear();
        READY.clear();
        FarPlants.forget();
        workers = null;
        MADE.set(0);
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
            land.changed(b.minX(), b.minZ(), b.maxX(), b.maxZ());
            out.add("planned the town at " + b.getCenter().toShortString());
        });
        FarBuilder b = new FarBuilder(level);
        for (int lv = 0; lv < FarTile.LEVELS; lv++) {
            long t = System.nanoTime();
            FarCells c = b.build(lv, Math.floorDiv(x, FarTile.span(lv)), Math.floorDiv(z, FarTile.span(lv)), land.store, land.towns);
            double ms = (System.nanoTime() - t) / 1e6;
            byte[] packed = FarTile.pack(c);
            FarCells back = FarTile.unpack(packed, c.size);
            int upper = 0, real = 0, house = 0, wrong = 0;
            for (int i = 0; i < c.size; i++) {
                if (c.top[i] != FarCells.NONE) upper++;
                if ((c.flags[i] & FarCells.REAL) != 0) real++;
                if ((c.flags[i] & FarCells.HOUSE) != 0) house++;
                if (back == null || !back.same(i, c, i)) wrong++;
            }
            out.add(String.format("level %d, %d blocks a column: %.1f ms, %.1f KB, %d%% overgrown, %d%% explored, %d of houses, %d lost on the way",
                    lv, FarTile.cell(lv), ms, packed.length / 1024.0, upper * 100 / c.size, real * 100 / c.size, house, wrong));
        }
        return out;
    }

    static List<String> report(ServerLevel level) {
        List<String> out = new ArrayList<>();
        long made = Math.max(1, MADE.get()), taken = Math.max(1, TAKEN.get());
        out.add(String.format("%d tiles made on %d threads, %.1f ms each, %.1f KB sent", MADE.get(), threads, NANOS.get() / 1e6 / made, BYTES.get() / 1024.0));
        out.add(String.format("%d chunks read, %.0f microseconds each", TAKEN.get(), TAKE_NANOS.get() / 1e3 / taken));
        Land land = LANDS.get(level.dimension());
        if (land != null) out.add(land.towns.known() + " towns planned here, " + land.tiles.size() + " tiles kept");
        VIEWERS.forEach((id, v) -> out.add("a player wants " + v.wants.size() + ", " + v.busy.size() + " being made, has " + v.has.size()));
        return out;
    }
}
