package com.projectzero.worldgen.town;

import com.projectzero.ProjectZero;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncTownsPacket;
import com.projectzero.waypoints.PlayerWaypoints;
import com.projectzero.waypoints.WaypointSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

/**
 * Server-authoritative Frontier Town lifecycle: world-spawn placement, worldgen finalization,
 * shabby-shed first-join & respawn handling, and map synchronization (DESIGN-DOCUMENT.md §16a).
 */
public final class TownService {
    private TownService() {}

    public static final String TAG_FRONTIER_STARTED = "projectzero:frontier_started";

    private static final List<BiConsumer<ServerLevel, TownSavedData.TownRecord>> TOWN_BUILT_LISTENERS =
            new CopyOnWriteArrayList<>();

    /** Registers a callback fired whenever a Frontier Town finishes building (e.g. spawning the Mentor NPC). */
    public static void registerOnTownBuilt(BiConsumer<ServerLevel, TownSavedData.TownRecord> listener) {
        TOWN_BUILT_LISTENERS.add(listener);
    }

    static void onTownFinalized(ServerLevel level, TownSavedData.TownRecord record) {
        for (BiConsumer<ServerLevel, TownSavedData.TownRecord> listener : TOWN_BUILT_LISTENERS) {
            try {
                listener.accept(level, record);
            } catch (Exception ex) {
                ProjectZero.LOGGER.error("Town built listener failed for {}", record.name(), ex);
            }
        }
        syncAllToDimension(level);
    }

    /**
     * Ensures the overworld has a spawn Frontier Town when {@code projectzero:frontierStart} is true.
     * Searches outward up to {@link TownRules#SPAWN_SEARCH_RADIUS} blocks for a flat temperate spot,
     * builds the town, and sets the world spawn to its plaza.
     */
    public static @Nullable TownSavedData.TownRecord ensureSpawnTown(ServerLevel overworld) {
        if (!overworld.dimension().equals(Level.OVERWORLD)) return null;
        if (!overworld.getGameRules().getBoolean(TownRules.RULE_FRONTIER_START)) return null;

        TownSavedData data = TownSavedData.get(overworld);
        TownSavedData.TownRecord existing = data.spawnTown();
        if (existing != null) return existing;
        if (data.spawnTownAttempted()) return null;

        data.setSpawnTownAttempted(true);
        BlockPos origin = overworld.getSharedSpawnPos();
        BlockPos spot = findSuitableSpawnSpot(overworld, origin);
        long seed = overworld.getSeed() ^ 0x46524F4E54494552L;
        String name = data.pickUniqueName(seed);
        ProjectZero.LOGGER.info("Placing spawn Frontier Town '{}' at {}", name, spot.toShortString());

        TownSavedData.TownRecord built = FrontierTownBuilder.buildLive(overworld, spot, name, true, seed);
        overworld.setDefaultSpawnPos(built.center().above(), 0.0F);
        return built;
    }

    /**
     * Searches outward from {@code start} up to {@link TownRules#SPAWN_SEARCH_RADIUS} blocks using
     * the chunk generator's biome source & heightmap (never forcing 400-block chunk loads!) to find
     * a flat temperate spot.
     */
    private static BlockPos findSuitableSpawnSpot(ServerLevel level, BlockPos start) {
        ChunkGenerator gen = level.getChunkSource().getGenerator();
        RandomState rs = level.getChunkSource().randomState();
        int step = TownRules.SPAWN_SEARCH_STEP;
        int maxRings = TownRules.SPAWN_SEARCH_RADIUS / step;

        BlockPos bestPos = null;
        int bestScore = Integer.MAX_VALUE;

        for (int ring = 0; ring <= maxRings; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (ring > 0 && Math.abs(dx) != ring && Math.abs(dz) != ring) continue;
                    int x = start.getX() + dx * step;
                    int z = start.getZ() + dz * step;
                    int cy = gen.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, rs);
                    if (cy < TownRules.MIN_SURFACE_Y || cy > TownRules.MAX_SURFACE_Y) continue;

                    Holder<Biome> biome = gen.getBiomeSource().getNoiseBiome(
                            QuartPos.fromBlock(x), QuartPos.fromBlock(cy), QuartPos.fromBlock(z), rs.sampler());
                    boolean temperate = FrontierTownStructure.isAllowedTemperateBiome(biome);

                    int minY = cy, maxY = cy;
                    int[] ox = {20, -20, 0, 0};
                    int[] oz = {0, 0, 20, -20};
                    boolean wet = false;
                    for (int i = 0; i < 4; i++) {
                        int sy = gen.getFirstOccupiedHeight(x + ox[i], z + oz[i], Heightmap.Types.WORLD_SURFACE_WG, level, rs);
                        if (sy < TownRules.MIN_SURFACE_Y) wet = true;
                        minY = Math.min(minY, sy);
                        maxY = Math.max(maxY, sy);
                    }
                    int delta = maxY - minY;
                    int score = (temperate ? 0 : 1000) + (wet ? 500 : 0) + delta * 25 + ring * 2;
                    if (score < bestScore) {
                        bestScore = score;
                        bestPos = new BlockPos(x, cy, z);
                    }
                    if (temperate && !wet && delta <= TownRules.FLATNESS_MAX_DELTA) {
                        return new BlockPos(x, cy, z);
                    }
                }
            }
        }
        if (bestPos != null) return bestPos;
        int fallbackY = Math.max(TownRules.MIN_SURFACE_Y,
                gen.getFirstOccupiedHeight(start.getX(), start.getZ(), Heightmap.Types.WORLD_SURFACE_WG, level, rs));
        return new BlockPos(start.getX(), fallbackY, start.getZ());
    }

    /**
     * Places a first-time player inside an assigned shabby shed of the spawn Frontier Town,
     * sets their respawn point there, attunes their shed waypoint stone, and nudges a brand-new
     * world to night-to-dawn light.
     */
    public static void handleFirstJoinShedStart(ServerPlayer player) {
        ServerLevel overworld = player.server.overworld();
        if (!overworld.getGameRules().getBoolean(TownRules.RULE_FRONTIER_START)) return;
        if (player.getPersistentData().getBoolean(TAG_FRONTIER_STARTED)) return;

        TownSavedData.TownRecord town = ensureSpawnTown(overworld);
        if (town == null) return;

        TownSavedData data = TownSavedData.get(overworld);
        TownSavedData.ShedAssignment shed = data.assignShed(player.getUUID(), town);
        if (shed == null) return;

        BlockPos pos = shed.shedPos();
        // Set brand-new world time to night-to-dawn twilight so waking in the shed feels atmospheric.
        if (overworld.getDayTime() < 200L) {
            overworld.setDayTime(TownRules.FIRST_JOIN_DAWN_TIME);
        }

        // Place player beside the straw bed facing east toward the shed door.
        player.teleportTo(overworld, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, -90.0F, 0.0F);
        player.setRespawnPosition(overworld.dimension(), pos, -90.0F, true, false);
        player.getPersistentData().putBoolean(TAG_FRONTIER_STARTED, true);

        // Auto-attune the player to their own shed's waypoint stone so they can return to it.
        int shedIdx = shed.shedIndex();
        if (shedIdx >= 0 && shedIdx < FrontierTownBuilder.SHED_ORIGINS.length) {
            BlockPos off = FrontierTownBuilder.SHED_ORIGINS[shedIdx];
            BlockPos wpPos = town.center().offset(off.getX() + 1, 1, off.getZ() + 4);
            if (WaypointSavedData.get(overworld).get(wpPos) != null) {
                PlayerWaypoints.add(player, overworld.dimension().location(), wpPos.asLong());
            }
        }
    }

    /** Returns a respawning player to their assigned shed if they have no bed set. */
    public static void handleRespawnFallback(ServerPlayer player) {
        ServerLevel overworld = player.server.overworld();
        if (!overworld.getGameRules().getBoolean(TownRules.RULE_FRONTIER_START)) return;
        if (player.getRespawnPosition() != null) return;

        TownSavedData.ShedAssignment shed = TownSavedData.get(overworld).shedFor(player.getUUID());
        if (shed == null) return;

        BlockPos pos = shed.shedPos();
        player.teleportTo(overworld, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, -90.0F, 0.0F);
        player.setRespawnPosition(overworld.dimension(), pos, -90.0F, true, false);
    }

    /** Finalizes any worldgen Frontier Towns once their surrounding chunks are loaded on the server thread. */
    public static void tickPendingWorldgenTowns(ServerLevel level) {
        TownSavedData data = TownSavedData.get(level);
        List<TownSavedData.PendingWorldgenTown> pending = data.pendingWorldgen();
        if (pending.isEmpty()) return;

        for (TownSavedData.PendingWorldgenTown p : pending) {
            BlockPos c = p.center();
            int r = TownRules.TOWN_RADIUS;
            if (!level.isLoaded(c)
                    || !level.isLoaded(c.offset(-r, 0, -r))
                    || !level.isLoaded(c.offset(r, 0, -r))
                    || !level.isLoaded(c.offset(-r, 0, r))
                    || !level.isLoaded(c.offset(r, 0, r))) {
                continue;
            }
            data.removePendingWorldgen(p);
            if (data.hasTownNear(c, TownRules.TOWN_RADIUS)) continue;
            String uniqueName = data.findByName(p.name()) == null ? p.name() : data.pickUniqueName(p.seed());
            FrontierTownBuilder.finalizeLiveEntitiesAndAssociation(level, c, uniqueName, false, p.seed(), true);
            ProjectZero.LOGGER.info("Finalized worldgen Frontier Town '{}' at {}", uniqueName, c.toShortString());
        }
    }

    public static void syncToPlayer(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        List<SyncTownsPacket.Entry> entries = collectEntries(level);
        ModNetwork.sendToPlayer(player, new SyncTownsPacket(level.dimension().location(), entries));
    }

    public static void syncAllToDimension(ServerLevel level) {
        List<SyncTownsPacket.Entry> entries = collectEntries(level);
        SyncTownsPacket packet = new SyncTownsPacket(level.dimension().location(), entries);
        for (ServerPlayer sp : level.players()) {
            ModNetwork.sendToPlayer(sp, packet);
        }
    }

    private static List<SyncTownsPacket.Entry> collectEntries(ServerLevel level) {
        List<SyncTownsPacket.Entry> entries = new ArrayList<>();
        for (TownSavedData.TownRecord t : TownSavedData.get(level).all()) {
            entries.add(new SyncTownsPacket.Entry(t.id(), t.name(), t.center(), 1));
        }
        return entries;
    }
}
