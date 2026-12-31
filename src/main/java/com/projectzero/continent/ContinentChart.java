package com.projectzero.continent;

import com.projectzero.ProjectZero;
import com.projectzero.network.ContinentChartPacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.worldgen.GroundHeights;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.core.QuartPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;

/**
 * The world chart's picture of a continent (DESIGN-DOCUMENT §16k, roadmap 29): the kind of land and its height every
 * {@link #STEP} blocks round the middle, read from the generator without loading a chunk. Made once per world on a thread
 * of its own when somebody first looks, then kept on disk. A continent a player has not set foot on only shows its outline.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ContinentChart {
    private ContinentChart() {}

    public static final int SIDE = 128, STEP = 160;
    /** Goes up when the terrain or the kinds of land change, so that kept charts are drawn anew. */
    private static final int VERSION = 1;

    /** Kinds of land; the client has a color for each. */
    public static final byte DEEP = 0, SEA = 1, SHORE = 2, GRASS = 3, FOREST = 4, PINE = 5, JUNGLE = 6, SWAMP = 7, SAND = 8, MESA = 9,
            SAVANNA = 10, SNOW = 11, ROCK = 12, CINDER = 13, BLOSSOM = 14, AMBER = 15, CRYSTAL = 16, BLOOD = 17, RIVER = 18, UNKNOWN = 19;

    private static final Map<Continent, byte[]> READY = new EnumMap<>(Continent.class);
    private static final Map<Continent, Set<UUID>> WAITING = new EnumMap<>(Continent.class);
    private static @Nullable ExecutorService worker;
    private static volatile boolean stop;

    /** Asked for by a client whose world chart is open. */
    public static void request(ServerPlayer p, int number) {
        Continent c = Continent.byNumber(number);
        ServerLevel level = c == null ? null : p.server.getLevel(c.dimension());
        if (level == null) return;
        byte[] ready = READY.get(c);
        if (ready != null) {
            send(p, c, ready);
            return;
        }
        Set<UUID> waiting = WAITING.get(c);
        if (waiting != null) {
            waiting.add(p.getUUID());
            return;
        }
        WAITING.put(c, new HashSet<>(Set.of(p.getUUID())));
        stop = false;
        if (worker == null) worker = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "projectzero-chart");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            return t;
        });
        MinecraftServer server = p.server;
        worker.execute(() -> {
            byte[] made = null;
            try {
                made = load(level, c);
            } catch (RuntimeException ex) {
                ProjectZero.LOGGER.error("World chart: continent {} could not be drawn", c.number(), ex);
            }
            byte[] done = made;
            server.execute(() -> {
                Set<UUID> to = WAITING.remove(c);
                if (done == null || to == null) return;
                READY.put(c, done);
                for (UUID id : to) {
                    ServerPlayer q = server.getPlayerList().getPlayer(id);
                    if (q != null) send(q, c, done);
                }
            });
        });
    }

    private static void send(ServerPlayer p, Continent c, byte[] raw) {
        boolean known = ContinentProgress.reached(p, c.number());
        if (!known) {
            byte[] outline = new byte[raw.length];
            for (int i = 0; i < SIDE * SIDE; i++) outline[i] = raw[i] == DEEP || raw[i] == SEA ? DEEP : UNKNOWN;
            raw = outline;
        }
        ModNetwork.sendToPlayer(p, new ContinentChartPacket(c.number(), known, deflate(raw)));
    }

    private static byte[] deflate(byte[] raw) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(8192);
        try (DeflaterOutputStream z = new DeflaterOutputStream(out, new Deflater(Deflater.BEST_COMPRESSION))) {
            z.write(raw);
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
        return out.toByteArray();
    }

    // ------------------------------------------------------------------ drawing it

    private static byte @Nullable [] load(ServerLevel level, Continent c) {
        Path file = level.getServer().getWorldPath(LevelResource.ROOT).resolve("data").resolve("pz_chart_" + c.number() + "_v" + VERSION + ".bin");
        try {
            if (Files.exists(file)) {
                byte[] kept = Files.readAllBytes(file);
                if (kept.length == SIDE * SIDE * 2) return kept;
            }
        } catch (IOException ex) {
            ProjectZero.LOGGER.warn("World chart: {} could not be read", file, ex);
        }
        byte[] made = draw(level, c);
        if (made == null) return null;
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, made);
        } catch (IOException ex) {
            ProjectZero.LOGGER.warn("World chart: {} could not be kept", file, ex);
        }
        return made;
    }

    private static byte @Nullable [] draw(ServerLevel level, Continent c) {
        long t0 = System.nanoTime();
        ChunkGenerator gen = level.getChunkSource().getGenerator();
        RandomState rs = level.getChunkSource().randomState();
        byte[] out = new byte[SIDE * SIDE * 2];
        int sea = level.getSeaLevel();
        for (int j = 0; j < SIDE; j++) {
            for (int i = 0; i < SIDE; i++) {
                if (stop) return null;
                int x = (i - SIDE / 2) * STEP, z = (j - SIDE / 2) * STEP;
                int y = GroundHeights.corner(gen, x, z, level, rs);
                if (y == Integer.MIN_VALUE) y = gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, rs);
                String biome = gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(Math.max(y, sea) + 1), QuartPos.fromBlock(z), rs.sampler())
                        .unwrapKey().map(k -> k.location().getPath()).orElse("");
                out[j * SIDE + i] = kind(biome, y, sea);
                out[SIDE * SIDE + j * SIDE + i] = (byte) Math.max(0, Math.min(255, (y + 64) / 3));
            }
        }
        ProjectZero.LOGGER.info("World chart: continent {} drawn in {} ms", c.number(), (System.nanoTime() - t0) / 1_000_000L);
        return out;
    }

    private static byte kind(String b, int y, int sea) {
        if (y < sea) return b.contains("river") || b.contains("lake") || b.contains("mere") || b.contains("fjord") ? RIVER : y < sea - 24 ? DEEP : SEA;
        if (has(b, "ocean")) return SHORE;
        if (has(b, "beach", "shore", "strand")) return SHORE;
        if (has(b, "bloodmoon")) return BLOOD;
        if (has(b, "blossom", "peachbloom", "cherry")) return BLOSSOM;
        if (has(b, "amberwood", "redmaple")) return AMBER;
        if (has(b, "cinder", "emberflow", "mosslava", "basalt")) return CINDER;
        if (has(b, "mana_wastes", "gloam", "crystal")) return CRYSTAL;
        if (has(b, "snow", "ice", "frozen", "hoarcap", "white", "grove", "frostpine", "jagged_peaks", "stillsnow")) return SNOW;
        if (has(b, "badlands", "mesas", "copper_steppe")) return MESA;
        if (has(b, "desert", "salt")) return SAND;
        if (has(b, "savanna", "baobab", "geyser")) return SAVANNA;
        if (has(b, "swamp", "marsh", "mangrove", "lotus")) return SWAMP;
        if (has(b, "jungle", "rainveil", "bamboo", "karst")) return JUNGLE;
        if (has(b, "taiga", "pine", "fir", "cedar", "cloud_forest", "elderwood")) return PINE;
        if (has(b, "stony", "peaks", "tsingy", "pillars", "shattered", "windswept", "fell", "cloud_columns", "heights", "crater")) return ROCK;
        if (has(b, "forest", "wood", "birkshade", "holm")) return FOREST;
        return GRASS;
    }

    private static boolean has(String b, String... words) {
        for (String w : words) if (b.contains(w)) return true;
        return false;
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        stop = true;
        if (worker != null) worker.shutdown();
        worker = null;
        READY.clear();
        WAITING.clear();
    }
}
