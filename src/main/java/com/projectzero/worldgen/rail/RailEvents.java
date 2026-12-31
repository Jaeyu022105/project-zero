package com.projectzero.worldgen.rail;

import com.projectzero.ProjectZero;
import com.projectzero.worldgen.town.TownSavedData;
import com.projectzero.worldgen.town.TownService;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Links the spawn Frontier Town (which is not on a structure grid) into the rail network: when it is built
 * its line to the nearest market town is laid at once through the chunks around it that already exist,
 * and chunks generated later lay their part through {@link RailLineFeature}.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RailEvents {
    private RailEvents() {}

    /** Chunks around the town (Chebyshev, in chunks) that are laid at once when the town is built. */
    private static final int LIVE_CHUNKS = 24;

    static {
        TownService.registerOnTownBuilt((level, town) -> {
            if (!town.spawnTown()) return;
            RailNetwork.Town t = asNetworkTown(town);
            RailNetwork.addTown(level, t);
            layLive(level, t);
        });
    }

    private static RailNetwork.Town asNetworkTown(TownSavedData.TownRecord town) {
        return new RailNetwork.Town(1, town.center().getX(), town.center().getZ(), town.radius() + 24, "spawn:" + town.id());
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        for (com.projectzero.worldgen.continent.Continent c : com.projectzero.worldgen.continent.Continent.values()) {
            ServerLevel level = event.getServer().getLevel(c.dimension());
            if (level != null) linkStartTown(level);
        }
    }

    private static void linkStartTown(ServerLevel level) {
        try {
            TownSavedData.TownRecord spawn = TownSavedData.get(level).startTown();
            if (spawn != null) RailNetwork.addTown(level, asNetworkTown(spawn));
        } catch (RuntimeException e) {
            ProjectZero.LOGGER.warn("Rail network: could not link the spawn town", e);
        }
    }

    @SubscribeEvent
    public static void onLogin(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        RailNetwork.playing(true);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        RailNetwork.clear();
        RailNetwork.playing(false);
        PENDING.clear();
        LIVE.clear();
        LIVE_KEYS.clear();
        pendingLine = null;
        pendingLevel = null;
    }

    /**
     * Nothing spawns on a railway out in the open, so a bridge the {@link com.projectzero.city.transit.CattleGuardBlock
     * cattle guards} keep clear does not fill up at night by itself. Tunnels and mineshafts are left alone.
     */
    @SubscribeEvent
    public static void onSpawn(MobSpawnEvent.PositionCheck event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL && event.getSpawnType() != MobSpawnType.CHUNK_GENERATION) return;
        BlockPos at = BlockPos.containing(event.getX(), event.getY(), event.getZ());
        LevelReader level = event.getLevel();
        if (level.getBrightness(LightLayer.SKY, at) < 8 || !level.hasChunksAt(at.offset(-4, 0, -4), at.offset(4, 0, 4))) return;
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-4, -2, -4), at.offset(4, 1, 4))) {
            if (com.projectzero.transport.track.TrackBlock.isTrack(level.getBlockState(p))) {
                event.setResult(Event.Result.DENY);
                return;
            }
        }
    }

    /** Spawn-town line chunks waiting to be laid, a few per tick (laying them all at once held one tick for over a minute). */
    private static final java.util.ArrayDeque<long[]> PENDING = new java.util.ArrayDeque<>();
    private static RailLine pendingLine;
    private static ServerLevel pendingLevel;
    private static int laidCount;
    private static final int CHUNKS_PER_TICK = 2;

    /**
     * Works the line out off the server thread (finding the market town scores dozens of candidate sites, which
     * took the server watchdog past its 60 s on a fresh dedicated server), then lays it through the chunks that
     * already exist a couple per tick.
     */
    private static void layLive(ServerLevel level, RailNetwork.Town town) {
        java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            Optional<RailLine> found = RailNetwork.lineFor(level, town);
            found.ifPresent(l -> l.heights(level));
            return found;
        }, RailNetwork.planner()).whenComplete((found, err) -> level.getServer().execute(() -> {
            if (err != null) {
                ProjectZero.LOGGER.warn("Rail network: spawn town line failed", err);
                return;
            }
            if (found.isEmpty()) {
                ProjectZero.LOGGER.info("Rail network: no market town in reach of the spawn town, no line laid");
                return;
            }
            queue(level, town, found.get());
        }));
    }

    private static void queue(ServerLevel level, RailNetwork.Town town, RailLine line) {
        int ocx = town.x() >> 4, ocz = town.z() >> 4;
        Set<Long> chunks = new LinkedHashSet<>();
        int r = RailLineBuilder.REACH;
        for (int i = 0; i < line.length(); i++) {
            for (int dz = -r; dz <= r; dz += r) {
                for (int dx = -r; dx <= r; dx += r) {
                    int cx = (line.cx[i] + dx) >> 4, cz = (line.cz[i] + dz) >> 4;
                    if (Math.max(Math.abs(cx - ocx), Math.abs(cz - ocz)) <= LIVE_CHUNKS) chunks.add(ChunkPos.asLong(cx, cz));
                }
            }
        }
        PENDING.clear();
        for (long k : chunks) PENDING.add(new long[]{k, 0});
        pendingLine = line;
        pendingLevel = level;
        laidCount = 0;
    }

    private static final net.minecraft.server.level.TicketType<ChunkPos> LAY_TICKET = net.minecraft.server.level.TicketType.create(
            "pz_rail_lay", java.util.Comparator.comparingLong(ChunkPos::toLong), 400);

    /** A chunk generated before its rail region was worked out, and a line that crosses it. */
    private static final class LiveJob {
        final ServerLevel level;
        final RailLine line;
        final long chunk;
        long ticketAt = -1000;

        LiveJob(ServerLevel level, RailLine line, long chunk) {
            this.level = level;
            this.line = line;
            this.chunk = chunk;
        }

        ServerLevel level() { return level; }
        RailLine line() { return line; }
        long chunk() { return chunk; }
    }

    private static final java.util.ArrayDeque<LiveJob> LIVE = new java.util.ArrayDeque<>();
    private static final Set<String> LIVE_KEYS = new java.util.HashSet<>();

    /**
     * The chunk and the ones round it are there. Laying a bed at a chunk's edge looks at the blocks next door, and
     * a missing neighbour was generated on the spot with the whole server waiting: right after joining a new world,
     * with all the land in view queued ahead of it, that froze the server for most of a minute (2026-12-23).
     */
    private static boolean ready(ServerLevel level, int cx, int cz) {
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                if (level.getChunkSource().getChunkNow(cx + dx, cz + dz) == null) return false;
            }
        }
        return true;
    }

    /** The levels of this line and of the ones it meets in the chunk are known: laying a bed reads them all. */
    private static boolean levelled(ServerLevel level, RailLine line, int cx, int cz) {
        boolean all = line.readyOrAsk(level) && (line.joins == null || line.joins.readyOrAsk(level));
        for (RailLine o : RailNetwork.known(level, cx, cz)) {
            if (o.touches((cx << 4) - 4, (cz << 4) - 4, (cx << 4) + 19, (cz << 4) + 19)) all &= o.readyOrAsk(level);
        }
        return all;
    }

    /** Lays a line's part in a chunk that already exists, a few chunks a tick (server thread only). */
    static void queueLive(ServerLevel level, RailLine line, long chunk) {
        if (LIVE_KEYS.add(System.identityHashCode(line) + ":" + chunk)) LIVE.add(new LiveJob(level, line, chunk));
    }

    @SubscribeEvent
    public static void onLiveTick(net.minecraftforge.event.TickEvent.ServerTickEvent.Post event) {
        int built = 0, size = LIVE.size();
        for (int seen = 0; seen < size && built < CHUNKS_PER_TICK && !LIVE.isEmpty(); seen++) {
            LiveJob job = LIVE.poll();
            int cx = ChunkPos.getX(job.chunk()), cz = ChunkPos.getZ(job.chunk());
            if (!ready(job.level(), cx, cz)) {
                // unloaded since it was made: load it with a short ticket and come back to it
                long now = job.level().getGameTime();
                if (now - job.ticketAt > 380) {
                    ChunkPos c = new ChunkPos(cx, cz);
                    job.level().getChunkSource().addRegionTicket(LAY_TICKET, c, 1, c);
                    job.ticketAt = now;
                }
                LIVE.add(job);
                continue;
            }
            if (!levelled(job.level(), job.line(), cx, cz)) {
                LIVE.add(job);
                continue;
            }
            LIVE_KEYS.remove(System.identityHashCode(job.line()) + ":" + job.chunk());
            try {
                com.projectzero.worldgen.QuietBuild.run(() ->
                        RailLineBuilder.build(job.level(), job.level(), job.line(), cx << 4, cz << 4, true));
            } catch (RuntimeException e) {
                ProjectZero.LOGGER.warn("Rail network: live line failed in chunk {},{}", cx, cz, e);
            }
            built++;
        }
    }

    @SubscribeEvent
    public static void onServerTick(net.minecraftforge.event.TickEvent.ServerTickEvent.Post event) {
        if (PENDING.isEmpty() || pendingLine == null || pendingLevel == null) return;
        ServerLevel level = pendingLevel;
        long now = level.getGameTime();
        int built = 0, seen = 0, size = PENDING.size();
        while (built < CHUNKS_PER_TICK && seen < size && !PENDING.isEmpty()) {
            seen++;
            long[] job = PENDING.poll();
            int cx = ChunkPos.getX(job[0]), cz = ChunkPos.getZ(job[0]);
            if (!ready(level, cx, cz)) {
                // chunks made before the spawn town was known have no track: load them (a short ticket) and come
                // back; a chunk that never was is generated and lays its own part
                if (job[1] == 0 || now - job[1] >= 380) {
                    ChunkPos c = new ChunkPos(cx, cz);
                    level.getChunkSource().addRegionTicket(LAY_TICKET, c, 1, c);
                    job[1] = Math.max(1, now);
                }
                PENDING.add(job);
                continue;
            }
            if (!levelled(level, pendingLine, cx, cz)) {
                PENDING.add(job);
                continue;
            }
            try {
                com.projectzero.worldgen.QuietBuild.run(() ->
                        RailLineBuilder.build(level, level, pendingLine, cx << 4, cz << 4, true));
                laidCount++;
            } catch (RuntimeException e) {
                ProjectZero.LOGGER.warn("Rail network: live line failed in chunk {},{}", cx, cz, e);
            }
            built++;
        }
        if (PENDING.isEmpty()) {
            ProjectZero.LOGGER.info("Rail network: spawn town line ({} blocks) laid through {} chunks",
                    pendingLine.length(), laidCount);
            pendingLine = null;
            pendingLevel = null;
        }
    }
}
