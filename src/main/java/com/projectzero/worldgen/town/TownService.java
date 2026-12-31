package com.projectzero.worldgen.town;

import com.projectzero.ProjectZero;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncTownsPacket;
import com.projectzero.waypoints.PlayerWaypoints;
import com.projectzero.waypoints.WaypointSavedData;
import com.projectzero.worldgen.civ.CivilizationTier;
import com.projectzero.worldgen.civ.CivilizationTierRegistry;
import com.projectzero.worldgen.civ.SettlementBuilder;
import com.projectzero.worldgen.civ.SettlementPlanner;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

/**
 * Server-authoritative Frontier Town &amp; Settlement lifecycle: world-spawn placement (searching up to
 * 1500 blocks for a gentle, water-adjacent Tier 1 site), worldgen finalization, shabby-shed
 * first-join &amp; respawn handling, and map synchronization (DESIGN-DOCUMENT.md §16a).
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

    public static void onTownFinalized(ServerLevel level, TownSavedData.TownRecord record) {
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
     * Ensures the overworld has a Tier 1 spawn Frontier Town when {@code projectzero:frontierStart} is true.
     * Searches outward up to {@link TownRules#SPAWN_SEARCH_RADIUS} (1500 blocks) using {@link SettlementPlanner}
     * to find gentle land with water nearby (never swamp/mountain), builds the v2 town, and sets world spawn
     * inside the player's starter shed.
     */
    public static @Nullable TownSavedData.TownRecord ensureSpawnTown(ServerLevel overworld) {
        if (!overworld.dimension().equals(Level.OVERWORLD)) return null;
        if (!overworld.getGameRules().getBoolean(TownRules.RULE_FRONTIER_START)) return null;

        TownSavedData data = TownSavedData.get(overworld);
        TownSavedData.TownRecord existing = data.spawnTown();
        if (existing != null) return existing;
        if (data.spawnTownAttempted()) return null;

        data.setSpawnTownAttempted(true);
        long searchStartNs = System.nanoTime();
        BlockPos origin = overworld.getSharedSpawnPos();
        BlockPos spot = findSuitableSpawnSpot(overworld, origin);
        long searchMs = (System.nanoTime() - searchStartNs) / 1_000_000L;

        long seed = overworld.getSeed() ^ 0x46524F4E54494552L;
        String name = data.pickUniqueName(seed, com.projectzero.worldgen.continent.Continent.orFirst(overworld));
        ProjectZero.LOGGER.info("Placing v2 spawn Tier 1 Frontier Town '{}' at {} (site search took {}ms)",
                name, spot.toShortString(), searchMs);

        SettlementBuilder.BuildTiming timing = SettlementBuilder.buildLive(overworld, spot, 1, name, true, seed);
        TownSavedData.TownRecord built = timing.record();
        BlockPos spawnInsideShed = built.shedSpots().isEmpty() ? built.center().above() : built.shedSpots().get(0);
        overworld.setDefaultSpawnPos(spawnInsideShed, 0.0F);
        return built;
    }

    /**
     * Searches outward from {@code start} up to {@link TownRules#SPAWN_SEARCH_RADIUS} (1500 blocks)
     * using {@link SettlementPlanner#scoreSite} over the chunk generator's noise heightmap &amp; biome
     * source (never loading chunks) to pick a gentle site for a Tier 1 Frontier Town with water nearby
     * if available, avoiding swamps and mountains.
     */
    public static BlockPos findSuitableSpawnSpot(ServerLevel level, BlockPos start) {
        SettlementPlanner.TerrainSampler sampler = SettlementPlanner.fromGenerator(
                level.getChunkSource().getGenerator(), level, level.getChunkSource().randomState());
        CivilizationTier tier1 = CivilizationTierRegistry.tier(1);
        int evalRadius = tier1.maxDiameter() / 2;

        int step = TownRules.SPAWN_SEARCH_STEP;
        int maxRings = TownRules.SPAWN_SEARCH_RADIUS / step;

        java.util.List<com.projectzero.worldgen.rail.RailNetwork.Town> planned =
                plannedTowns(level, start, TownRules.SPAWN_SEARCH_RADIUS * 3 / 2 + TOWN_ROOM);

        // Every site looked at, so the fallback below can still pick one with a way out.
        java.util.List<double[]> seen = new java.util.ArrayList<>();
        long deadlineNs = System.nanoTime() + 8_000_000_000L;

        search:
        for (int ring = 0; ring <= maxRings; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (ring > 0 && Math.abs(dx) != ring && Math.abs(dz) != ring) continue;
                    int x = start.getX() + dx * step;
                    int z = start.getZ() + dz * step;

                    // Reject disallowed biomes via noise-biome source first (microseconds, zero NoiseChunk cost).
                    if (!sampler.isAllowedBiome(x, z)) continue;
                    double crowd = crowding(planned, x, z, evalRadius);
                    if (crowd < 0) continue;
                    int cy = sampler.surfaceY(x, z);
                    if (cy < TownRules.MIN_SURFACE_Y || cy > TownRules.MAX_SURFACE_Y) continue;
                    if (sampler.isWater(x, z)) continue;

                    // scoreSite only calls a site suitable when it also has walkable routes out (MIN_ESCAPES).
                    SettlementPlanner.SiteScore s = SettlementPlanner.scoreSite(sampler, x, z, evalRadius);
                    double totalScore = s.score() + ring * 1.6 + crowd;
                    seen.add(new double[]{totalScore, x, cy, z, s.suitable() ? 1 : 0});
                    // Ideal site found early: suitable, gentle slope, AND has a river/lake edge!
                    if (crowd == 0 && s.suitable() && s.hasWaterNearby() && s.avgSlope() <= 2.6) {
                        return new BlockPos(x, cy, z);
                    }
                    // Very gentle dry site after scanning the inner 600 blocks
                    if (crowd == 0 && ring >= 9 && s.suitable() && s.avgSlope() <= 2.2 && totalScore < 45.0) {
                        return new BlockPos(x, cy, z);
                    }
                    // Never risk a dedicated-server watchdog stall searching outer rings once we have a candidate
                    if (!seen.isEmpty() && System.nanoTime() >= deadlineNs) break search;
                }
            }
        }
        if (!seen.isEmpty()) {
            seen.sort(java.util.Comparator.comparingDouble(a -> a[0]));
            // Best suitable site first (it already has its routes out).
            for (double[] c : seen) {
                if (c[4] == 1) return new BlockPos((int) c[1], (int) c[2], (int) c[3]);
            }
            // None suitable: of the best-scored sites, take the one a player can walk out of. The spawn town was once
            // put in a cliff-walled valley with no way out but a dead-end rail tunnel (owner playtest 2026-12-19).
            double[] pick = seen.get(0);
            int bestEsc = -1;
            for (int i = 0; i < Math.min(8, seen.size()); i++) {
                double[] c = seen.get(i);
                int esc = SettlementPlanner.walkableEscapes(sampler, (int) c[1], (int) c[3], evalRadius);
                if (esc >= SettlementPlanner.MIN_ESCAPES) return new BlockPos((int) c[1], (int) c[2], (int) c[3]);
                if (esc > bestEsc) {
                    bestEsc = esc;
                    pick = c;
                }
            }
            ProjectZero.LOGGER.warn("Spawn town: no site with {} walkable routes out in reach; best had {}",
                    SettlementPlanner.MIN_ESCAPES, bestEsc);
            return new BlockPos((int) pick[1], (int) pick[2], (int) pick[3]);
        }
        int fallbackY = Math.max(TownRules.MIN_SURFACE_Y, sampler.surfaceY(start.getX(), start.getZ()));
        return new BlockPos(start.getX(), fallbackY, start.getZ());
    }

    /** Blocks the spawn town keeps between itself and the next planned town where it can. */
    private static final int TOWN_ROOM = 1000;

    /** The towns the world will build within {@code reach} of a spot, from their site checks (no chunk is loaded). */
    private static java.util.List<com.projectzero.worldgen.rail.RailNetwork.Town> plannedTowns(ServerLevel level, BlockPos at, int reach) {
        java.util.List<com.projectzero.worldgen.rail.RailNetwork.Town> out = new java.util.ArrayList<>();
        for (int tier = 1; tier <= 4; tier++) {
            double from = 0;
            while (true) {
                com.projectzero.worldgen.rail.RailNetwork.Town t =
                        com.projectzero.worldgen.rail.RailNetwork.nearestTown(level, tier, at.getX(), at.getZ(), from, reach);
                if (t == null) break;
                out.add(t);
                from = Math.hypot(t.x() - at.getX(), t.z() - at.getZ()) + 0.01;
            }
        }
        return out;
    }

    /**
     * What a spawn town here loses for standing close to a planned one: 0 with room to spare, negative where the two
     * would run into each other. The search used to know nothing of them and could put one town on top of the other.
     */
    private static double crowding(java.util.List<com.projectzero.worldgen.rail.RailNetwork.Town> planned, int x, int z, int radius) {
        double worst = 0;
        for (com.projectzero.worldgen.rail.RailNetwork.Town t : planned) {
            double d = Math.hypot(t.x() - x, t.z() - z) - t.radius() - radius;
            if (d < 64) return -1;
            worst = Math.max(worst, (TOWN_ROOM - d) / 25);
        }
        return worst;
    }

    /**
     * The starter town of another continent than the first (§16i): built like the spawn town, but the world's spawn stays
     * where it is. {@code spot} comes from {@link #findStartSpot}, or is null to look for it here and now.
     */
    public static @Nullable TownSavedData.TownRecord ensureStartTown(ServerLevel level, @Nullable BlockPos spot) {
        if (level.dimension().equals(Level.OVERWORLD)) return ensureSpawnTown(level);
        TownSavedData data = TownSavedData.get(level);
        TownSavedData.TownRecord existing = data.startTown();
        if (existing != null) return existing;
        if (!level.getGameRules().getBoolean(TownRules.RULE_FRONTIER_START) || data.spawnTownAttempted()) return null;
        data.setSpawnTownAttempted(true);
        if (spot == null) spot = findStartSpot(level);
        long seed = startSeed(level);
        String name = data.pickUniqueName(seed, com.projectzero.worldgen.continent.Continent.orFirst(level));
        ProjectZero.LOGGER.info("Placing starter town '{}' on {} at {}", name, level.dimension().location(), spot.toShortString());
        return SettlementBuilder.buildLive(level, spot, 1, name, true, seed).record();
    }

    /** Room for a starter town near the hamlet nearest the middle of the continent, so that it lies on dry land. */
    public static BlockPos findStartSpot(ServerLevel level) {
        com.projectzero.worldgen.rail.RailNetwork.Town t =
                com.projectzero.worldgen.rail.RailNetwork.nearestTown(level, 1, 0, 0, 0, START_REACH);
        return findSuitableSpawnSpot(level, t == null ? BlockPos.ZERO : new BlockPos(t.x(), 0, t.z()));
    }

    private static final int START_REACH = 8000;

    /** Told apart by continent, or their starter towns would share a name. */
    private static long startSeed(ServerLevel level) {
        return level.getSeed() ^ 0x46524F4E54494552L + com.projectzero.worldgen.continent.Continent.orFirst(level).number() * 0x9E37L;
    }

    /**
     * Finds the spot of a continent's starter town and works its plan out, which {@link SettlementBuilder} then finds
     * ready. Its railway station waits for the line to the next town, and that search can take minutes: never on the
     * server thread while somebody plays.
     */
    public static BlockPos planStartTown(ServerLevel level) {
        BlockPos spot = findStartSpot(level);
        SettlementBuilder.planAhead(level, spot, 1, startSeed(level));
        return spot;
    }

    /**
     * Places a first-time player inside an assigned shabby shed of the starter town of their continent,
     * sets their respawn point there, attunes their shed waypoint stone, and nudges a brand-new
     * world to night-to-dawn light.
     */
    public static void handleFirstJoinShedStart(ServerPlayer player) {
        if (player.getPersistentData().getBoolean(TAG_FRONTIER_STARTED)) return;
        com.projectzero.continent.StartContinent.onFirstJoin(player);
        ServerLevel home = com.projectzero.continent.StartContinent.homeLevel(player);
        if (!home.getGameRules().getBoolean(TownRules.RULE_FRONTIER_START)) {
            player.getPersistentData().putBoolean(TAG_FRONTIER_STARTED, true);
            if (home != player.serverLevel()) com.projectzero.continent.StartContinent.moveWithoutTown(player, home);
            return;
        }

        TownSavedData.TownRecord town = ensureStartTown(home, null);
        if (town != null) putInShed(player, home, town);
    }

    /** Gives a player a shed of this starter town and puts them in it. */
    public static boolean putInShed(ServerPlayer player, ServerLevel level, TownSavedData.TownRecord town) {
        TownSavedData data = TownSavedData.get(level);
        TownSavedData.ShedAssignment shed = data.assignShed(player.getUUID(), town);
        if (shed == null) return false;

        BlockPos pos = shed.shedPos();
        ServerLevel clock = player.server.overworld();
        if (clock.getDayTime() < 200L) {
            clock.setDayTime(TownRules.FIRST_JOIN_DAWN_TIME);
        }

        player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, -90.0F, 0.0F);
        player.setRespawnPosition(level.dimension(), pos, -90.0F, true, false);
        player.getPersistentData().putBoolean(TAG_FRONTIER_STARTED, true);

        // Auto-attune the player to their own shed's waypoint stone (works for both v1 and v2 towns).
        int shedIdx = shed.shedIndex();
        BlockPos wpPos = null;
        if (shedIdx >= 0 && shedIdx < town.shedWaypointSpots().size()) {
            wpPos = town.shedWaypointSpots().get(shedIdx);
        } else if (!town.v2() && shedIdx >= 0 && shedIdx < FrontierTownBuilder.SHED_ORIGINS.length) {
            BlockPos off = FrontierTownBuilder.SHED_ORIGINS[shedIdx];
            wpPos = town.center().offset(off.getX() + 1, 1, off.getZ() + 4);
        }
        if (wpPos != null && WaypointSavedData.get(level).get(wpPos) != null) {
            PlayerWaypoints.add(player, level.dimension().location(), wpPos.asLong());
        }
        return true;
    }

    /** Returns a respawning player to their assigned shed if they have no bed set. */
    public static void handleRespawnFallback(ServerPlayer player) {
        ServerLevel home = com.projectzero.continent.StartContinent.homeLevel(player);
        if (!home.getGameRules().getBoolean(TownRules.RULE_FRONTIER_START)) return;
        if (player.getRespawnPosition() != null) return;

        TownSavedData.ShedAssignment shed = TownSavedData.get(home).shedFor(player.getUUID());
        if (shed == null) return;

        BlockPos pos = shed.shedPos();
        player.teleportTo(home, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, -90.0F, 0.0F);
        player.setRespawnPosition(home.dimension(), pos, -90.0F, true, false);
    }

    /** Finalizes any worldgen Frontier Towns (v1 or v2) once their surrounding chunks load on the server thread. */
    public static void tickPendingWorldgenTowns(ServerLevel level) {
        TownSavedData data = TownSavedData.get(level);
        List<TownSavedData.PendingWorldgenTown> pending = data.pendingWorldgen();
        if (pending.isEmpty()) return;

        for (TownSavedData.PendingWorldgenTown p : pending) {
            BlockPos c = p.center();
            int checkR = p.v2() ? Math.min(64, p.radius() / 2) : TownRules.TOWN_RADIUS;
            if (!level.isLoaded(c)
                    || !level.isLoaded(c.offset(-checkR, 0, -checkR))
                    || !level.isLoaded(c.offset(checkR, 0, -checkR))
                    || !level.isLoaded(c.offset(-checkR, 0, checkR))
                    || !level.isLoaded(c.offset(checkR, 0, checkR))) {
                continue;
            }
            data.removePendingWorldgen(p);
            if (data.hasTownNear(c, Math.max(36, checkR))) continue;
            String uniqueName = data.findByName(p.name()) == null ? p.name() : data.pickUniqueName(p.seed(), com.projectzero.worldgen.continent.Continent.orFirst(level));
            if (p.v2()) {
                SettlementBuilder.finalizeWorldgen(level, p.anchor(), p.tier(), uniqueName, p.seed());
                ProjectZero.LOGGER.info("Finalized v2 Tier {} Settlement '{}' at {}", p.tier(), uniqueName, c.toShortString());
            } else {
                FrontierTownBuilder.finalizeLiveEntitiesAndAssociation(level, c, uniqueName, false, p.seed(), true);
                ProjectZero.LOGGER.info("Finalized legacy Frontier Town '{}' at {}", uniqueName, c.toShortString());
            }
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
            List<SyncTownsPacket.Hub> hubs = t.transportHubs().stream()
                    .map(h -> new SyncTownsPacket.Hub(h.kind(), h.pos()))
                    .toList();
            entries.add(new SyncTownsPacket.Entry(t.id(), t.name(), t.center(), t.tier(), hubs));
        }
        return entries;
    }
}
