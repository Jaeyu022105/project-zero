package com.projectzero.transport;

import com.projectzero.ProjectZero;
import com.projectzero.worldgen.civ.CivilizationStructure;
import com.projectzero.worldgen.civ.CivilizationTier;
import com.projectzero.worldgen.civ.CivilizationTierRegistry;
import com.projectzero.worldgen.civ.SettlementPlan;
import com.projectzero.worldgen.civ.SettlementPlanner;
import com.projectzero.worldgen.civ.building.BuildingType;
import com.projectzero.worldgen.rail.RailNetwork;
import com.projectzero.worldgen.town.TownRules;
import com.projectzero.worldgen.town.TownSavedData;
import com.projectzero.worldgen.continent.Continent;
import com.projectzero.worldgen.town.FrontierTownStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.jetbrains.annotations.Nullable;


/**
 * Resolves the rail line one tier up (T1→T2→T3→T4) and one tier down (T4→T3→T2→T1) lazily and
 * caches the result per town in {@link TrainSavedData} (DESIGN-DOCUMENT.md §16f).
 *
 * <p>Never runs during worldgen and never runs every tick. Uses the towns' own site checks
 * ({@link CivilizationStructure#evaluateSite}, or {@link RailNetwork#nearestTown} for Tier 1) to find
 * the destination station's exact lot geometry before the destination chunks are ever generated.
 */
public final class TrainNetwork {
    private TrainNetwork() {}

    /** A line shorter than this would run back to the same town. */
    private static final int MIN_LINE_LENGTH = 400;
    /** How many Tier 1 towns to look at, nearest first, for one with a halt. */
    private static final int TIER1_TRIES = 6;
    private static final java.util.Set<String> RETRIED = new java.util.HashSet<>();

    /** Registers a finalized town's train halt / station geometry (or records hasStation=false if skipped). */
    public static void registerStationFromPlan(ServerLevel level, TownSavedData.TownRecord town, SettlementPlan plan) {
        SettlementPlan.BuildingLot stationLot = findTrainLot(plan);
        TrainStationLayout.LotGeom geom = stationLot != null ? TrainStationLayout.LotGeom.fromLot(stationLot) : null;
        TrainSavedData data = TrainSavedData.get(level);
        if (geom != null) {   // drop the stand-in a train arrival registered for this same station
            for (TrainSavedData.StationRecord s : data.allStations()) {
                if (!s.townId().equals(town.id()) && s.lot() != null
                        && s.lot().centerX() == geom.centerX() && s.lot().centerZ() == geom.centerZ()) {
                    data.removeStation(s.townId());
                }
            }
        }
        TrainSavedData.StationRecord existing = data.byTownId(town.id());
        if (existing != null && existing.linksResolved() && existing.hasStation() == (geom != null)) {
            return;
        }
        data.putStation(new TrainSavedData.StationRecord(
                town.id(),
                town.name(),
                town.tier(),
                town.center(),
                geom != null,
                geom,
                false,
                null,
                null
        ));
    }

    /** Ensures {@code station}'s up-tier and down-tier links are resolved and cached in {@link TrainSavedData}. */
    public static TrainSavedData.StationRecord ensureResolved(ServerLevel level, TrainSavedData.StationRecord station) {
        if (!station.hasStation() || station.lot() == null) {
            return station;
        }
        if (station.linksResolved()) {
            // A line cached as missing (older search gave up early) gets one fresh search per server run.
            boolean missing = (station.tier() < 4 && station.upLink() == null) || station.downLink() == null;
            if (!missing || !RETRIED.add(station.townId())) {
                return station;
            }
        }
        BlockPos origin = new BlockPos(station.lot().centerX(), station.lot().floorY(), station.lot().centerZ());
        java.util.List<TrainSavedData.StationRecord> known = new java.util.ArrayList<>(TrainSavedData.get(level).allStations());
        java.util.List<TownSavedData.TownRecord> towns = new java.util.ArrayList<>(TownSavedData.get(level).all());
        TrainSavedData.TrainLink up = station.tier() < 4
                ? resolveUp(level, station.townCenter(), origin, station.tier() + 1, known, towns)
                : null;
        // Tier 1 has no tier below it: its "down" line runs to the nearest other Tier 1 town, so a new player can buy
        // a ticket from the first halt even when the nearest market town is far off (owner playtest 2026-12-19).
        TrainSavedData.TrainLink down = station.tier() > 1
                ? resolveDown(level, origin, station.tier(), known, towns)
                : resolveNearestTier1(level, origin, known, towns);
        TrainSavedData.StationRecord updated = station.withLinks(up, down);
        TrainSavedData.get(level).putStation(updated);
        return updated;
    }

    private static final java.util.Set<String> WARMING = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * Works a station's lines out off the server thread ahead of time (TrainService calls it for stations players
     * are near), so opening the ticket window or buying a ticket does not stall the server while the next towns'
     * plans are worked out: that took 10-15 s on the server thread in the owner's playtest (2026-12-21).
     */
    public static void warmLinks(ServerLevel level, TrainSavedData.StationRecord station) {
        if (!station.hasStation() || station.lot() == null || station.linksResolved()) return;
        if (!WARMING.add(station.townId())) return;
        BlockPos origin = new BlockPos(station.lot().centerX(), station.lot().floorY(), station.lot().centerZ());
        java.util.List<TrainSavedData.StationRecord> known = new java.util.ArrayList<>(TrainSavedData.get(level).allStations());
        java.util.List<TownSavedData.TownRecord> towns = new java.util.ArrayList<>(TownSavedData.get(level).all());
        int tier = station.tier();
        BlockPos centre = station.townCenter();
        String id = station.townId();
        java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            TrainSavedData.TrainLink up = tier < 4 ? resolveUp(level, centre, origin, tier + 1, known, towns) : null;
            TrainSavedData.TrainLink down = tier > 1 ? resolveDown(level, origin, tier, known, towns)
                    : resolveNearestTier1(level, origin, known, towns);
            return new TrainSavedData.TrainLink[]{up, down};
        }, RailNetwork.planner()).whenComplete((links, ex) -> level.getServer().execute(() -> {
            WARMING.remove(id);
            if (ex != null) {
                ProjectZero.LOGGER.warn("Train line: working out the lines of {} failed", id, ex);
                return;
            }
            TrainSavedData data = TrainSavedData.get(level);
            TrainSavedData.StationRecord now = data.byTownId(id);
            if (now != null && !now.linksResolved()) data.putStation(now.withLinks(links[0], links[1]));
        }));
    }

    /** Finds the nearest station (including checking TownSavedData if TrainSavedData hasn't registered it yet). */
    public static @Nullable TrainSavedData.StationRecord findNearestStation(ServerLevel level, BlockPos pos, double maxDist) {
        TrainSavedData data = TrainSavedData.get(level);
        TrainSavedData.StationRecord rec = data.nearestStation(pos, maxDist);
        if (rec != null) return rec;
        // Fallback for older worlds created before TrainSavedData existed: find nearest town in TownSavedData
        TownSavedData.TownRecord nearestTown = null;
        double bestSq = Double.MAX_VALUE;
        for (TownSavedData.TownRecord t : TownSavedData.get(level).all()) {
            double dSq = t.center().distSqr(pos);
            if (dSq < bestSq) {
                bestSq = dSq;
                nearestTown = t;
            }
        }
        if (nearestTown == null) return null;
        if (maxDist > 0 && bestSq > (maxDist + nearestTown.radius() + 64) * (maxDist + nearestTown.radius() + 64)) {
            return null;
        }
        return data.byTownId(nearestTown.id());
    }

    /** Up the line: the town the track outside really leads to, else (no track in reach) the nearest with a station. */
    private static @Nullable TrainSavedData.TrainLink resolveUp(ServerLevel level, BlockPos townCentre, BlockPos origin, int targetTier,
            java.util.List<TrainSavedData.StationRecord> known, java.util.List<TownSavedData.TownRecord> towns) {
        CivilizationStructure.EvaluatedSite site = RailNetwork.stationUp(level, townCentre.getX(), townCentre.getZ()).orElse(null);
        return site != null && site.tierNumber() == targetTier ? linkTo(site, origin, towns)
                : resolveTargetTier(level, origin, targetTier, known, towns);
    }

    /** Down the line. The smallest towns with trains run to another town of their own size (§36f). */
    private static @Nullable TrainSavedData.TrainLink resolveDown(ServerLevel level, BlockPos origin, int tier,
            java.util.List<TrainSavedData.StationRecord> known, java.util.List<TownSavedData.TownRecord> towns) {
        return resolveTargetTier(level, origin, Math.max(tier - 1, Continent.orFirst(level).railFrom()), known, towns);
    }

    private static @Nullable TrainSavedData.TrainLink resolveTargetTier(ServerLevel level, BlockPos origin, int targetTier,
            java.util.List<TrainSavedData.StationRecord> known, java.util.List<TownSavedData.TownRecord> towns) {
        if (targetTier == 1) {
            return resolveNearestTier1(level, origin, known, towns);
        }
        // Scan the tier's placement cells outward and take the nearest town that really has a station
        // (findNearestMapStructure stopped at the first candidate even when the planner rejected it).
        CivilizationStructure.EvaluatedSite site = com.projectzero.worldgen.civ.CivilizationSiteIndex.findNearestSite(
                level, targetTier, origin, TrainRules.LINE_SEARCH_RADIUS_CHUNKS, p -> {
                    SettlementPlan.BuildingLot lot = findTrainLot(p);
                    return lot != null && Math.hypot(lot.centerX() - origin.getX(), lot.centerZ() - origin.getZ()) >= MIN_LINE_LENGTH;
                });
        if (site == null) {
            ProjectZero.LOGGER.warn("Train line: no Tier {} town with a station within {} chunks of {}",
                    targetTier, TrainRules.LINE_SEARCH_RADIUS_CHUNKS, origin.toShortString());
            return null;
        }
        return linkTo(site, origin, towns);
    }

    private static @Nullable TrainSavedData.TrainLink linkTo(CivilizationStructure.EvaluatedSite site, BlockPos origin,
            java.util.List<TownSavedData.TownRecord> towns) {
        int targetTier = site.tierNumber();
        SettlementPlan.BuildingLot stationLot = findTrainLot(site.plan());
        if (stationLot == null) return null;
        ChunkPos startChunk = site.startChunk();

        TrainStationLayout.LotGeom destGeom = TrainStationLayout.LotGeom.fromLot(stationLot);
        int dist = (int) Math.round(Math.hypot(
                destGeom.centerX() - origin.getX(), destGeom.centerZ() - origin.getZ()));
        String destId = "worldgen_t" + targetTier + "_" + startChunk.x + "_" + startChunk.z;
        // Prefer already-finalized TownSavedData id/name if this destination town was already visited
        TownSavedData.TownRecord existing = findTownNear(towns, site.plan().squareCenter, 96);
        String name = existing != null ? existing.name() : site.townName();
        if (existing != null) destId = existing.id();

        return new TrainSavedData.TrainLink(destId, name, targetTier, site.plan().squareCenter, destGeom, dist);
    }

    private static @Nullable TrainSavedData.TrainLink resolveNearestTier1(ServerLevel level, BlockPos origin,
            java.util.List<TrainSavedData.StationRecord> known, java.util.List<TownSavedData.TownRecord> towns) {
        TrainSavedData.TrainLink best = null;
        double bestDist = Double.MAX_VALUE;

        // 1. Check already-built Tier 1 stations (including the spawn Frontier Town!)
        for (TrainSavedData.StationRecord s : known) {
            if (s.tier() != 1 || !s.hasStation() || s.lot() == null) continue;
            double d = Math.hypot(s.lot().centerX() - origin.getX(), s.lot().centerZ() - origin.getZ());
            if (d < MIN_LINE_LENGTH) continue;   // this town's own halt
            if (d < bestDist) {
                bestDist = d;
                best = new TrainSavedData.TrainLink(s.townId(), s.townName(), 1, s.townCenter(), s.lot(), (int) Math.round(d));
            }
        }

        // 2. Also check the continent's nearest worldgen Tier 1 town, from the site checks the rail lines use. The
        // game's own findNearestMapStructure loads a chunk per candidate, and those loads ran on the server thread:
        // it froze a new world for about 10 s right after the player joined (2026-12-24).
        double from = MIN_LINE_LENGTH;
        for (int tries = 0; tries < TIER1_TRIES; tries++) {
            int reach = (int) Math.min(bestDist, TrainRules.LINE_SEARCH_RADIUS_CHUNKS * 16.0);
            RailNetwork.Town site = RailNetwork.nearestTown(level, 1, origin.getX(), origin.getZ(), from, reach);
            if (site == null) break;
            from = Math.hypot(site.x() - origin.getX(), site.z() - origin.getZ()) + 1;   // the next one out, if this has no halt
            TrainSavedData.TrainLink halt = haltLink(level, site, origin, towns);
            if (halt == null || halt.distanceBlocks() < MIN_LINE_LENGTH) continue;
            if (halt.distanceBlocks() < bestDist) best = halt;
            break;
        }
        return best;
    }

    /** The halt of a Tier 1 town that may not be built yet; null when its plan has none. */
    private static @Nullable TrainSavedData.TrainLink haltLink(ServerLevel level, RailNetwork.Town site, BlockPos origin,
                                                               java.util.List<TownSavedData.TownRecord> towns) {
        Continent continent = Continent.orFirst(level);
        SettlementPlanner.TerrainSampler sampler = SettlementPlanner.fromGenerator(level.getChunkSource().getGenerator(), level,
                level.getChunkSource().randomState());
        ChunkPos cp = new ChunkPos(site.x() >> 4, site.z() >> 4);
        long townSeed = continent.townSeed(level.getSeed()) ^ ((long) cp.x * 341873128712L) ^ ((long) cp.z * 132897987541L);
        SettlementPlan plan = SettlementPlanner.plan(sampler, cp.getMiddleBlockX(), cp.getMiddleBlockZ(), townSeed,
                CivilizationTierRegistry.tier(continent, 1));
        SettlementPlan.BuildingLot lot = plan.lots.size() < FrontierTownStructure.MIN_LOTS ? null : findTrainLot(plan);
        if (lot == null) return null;
        TrainStationLayout.LotGeom geom = TrainStationLayout.LotGeom.fromLot(lot);
        String name = TownRules.names(continent).get(Math.floorMod((int) (townSeed ^ (townSeed >>> 19)), TownRules.names(continent).size()));
        String id = "worldgen_t1_" + cp.x + "_" + cp.z;
        TownSavedData.TownRecord existing = findTownNear(towns, plan.squareCenter, 96);
        if (existing != null) {
            name = existing.name();
            id = existing.id();
        }
        int dist = (int) Math.round(Math.hypot(geom.centerX() - origin.getX(), geom.centerZ() - origin.getZ()));
        return new TrainSavedData.TrainLink(id, name, 1, plan.squareCenter, geom, dist);
    }

    /**
     * The station of a town of the rail network, for a train that is sent there by the points; null when it has none.
     * Slow for a town that is not built yet: for {@link RailNetwork#planner()} only, with copies of the saved data.
     */
    static @Nullable TrainSavedData.TrainLink linkToTown(ServerLevel level, RailNetwork.Town t, BlockPos origin,
            java.util.List<TrainSavedData.StationRecord> known, java.util.List<TownSavedData.TownRecord> towns) {
        for (TrainSavedData.StationRecord s : known) {
            if (!s.hasStation() || s.lot() == null || s.tier() != t.tier()) continue;
            double dx = s.townCenter().getX() - t.x(), dz = s.townCenter().getZ() - t.z();
            if (dx * dx + dz * dz > 96 * 96) continue;
            int dist = (int) Math.round(Math.hypot(s.lot().centerX() - origin.getX(), s.lot().centerZ() - origin.getZ()));
            return new TrainSavedData.TrainLink(s.townId(), s.townName(), s.tier(), s.townCenter(), s.lot(), dist);
        }
        if (t.tier() == 1) return haltLink(level, t, origin, towns);
        return RailNetwork.plan(level, t).map(site -> linkTo(site, origin, towns)).orElse(null);
    }

    private static @Nullable TownSavedData.TownRecord findTownNear(java.util.List<TownSavedData.TownRecord> towns, BlockPos center, int maxBlocks) {
        long maxSq = (long) maxBlocks * maxBlocks;
        for (TownSavedData.TownRecord t : towns) {
            if (t.center().distSqr(center) <= maxSq) return t;
        }
        return null;
    }

    public static @Nullable SettlementPlan.BuildingLot findTrainLot(SettlementPlan plan) {
        SettlementPlan.BuildingLot station = plan.firstLotOf(BuildingType.TRAIN_STATION);
        if (station != null) return station;
        return plan.firstLotOf(BuildingType.TRAIN_HALT);
    }
}
