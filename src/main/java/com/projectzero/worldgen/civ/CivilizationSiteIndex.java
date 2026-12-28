package com.projectzero.worldgen.civ;

import com.projectzero.worldgen.continent.Continent;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Pure placement-math site index for Tier 2–4 {@link CivilizationStructure}s (DESIGN-DOCUMENT.md §16a).
 *
 * <p>Vanilla's {@code ChunkGenerator.createReferences} only links a structure start to chunks within
 * Chebyshev distance {@value #VANILLA_STRUCTURE_REACH_CHUNKS} (8 chunks = 128 blocks) of the start chunk.
 * Tier 2–4 settlements span up to ~450–600 blocks in radius, so outer districts would otherwise be cut off.
 * This index uses the exact {@link RandomSpreadStructurePlacement#getPotentialStructureChunk} math from
 * each tier's registered {@link StructureSet} to reject 98%+ of chunks in nanoseconds before evaluating
 * candidate sites via the shared {@link CivilizationStructure#evaluateSite} check (zero far-chunk reads).
 */
public final class CivilizationSiteIndex {
    private CivilizationSiteIndex() {}

    /** Vanilla {@code ChunkGenerator.createReferences} Chebyshev chunk reach from a structure's start chunk. */
    public static final int VANILLA_STRUCTURE_REACH_CHUNKS = 8;

    /** Generous upper bound on chunk reach from a Tier 2–4 start chunk to any block/canopy in its plan. */
    public static int maxReachChunks(int tierNumber) {
        // plus how far a town may settle from its cell's start chunk (CivilizationStructure.findCenter)
        return CivilizationStructure.maxShiftChunks(tierNumber) + switch (tierNumber) {
            case 2 -> 16; // maxDiameter 350 -> r<=175 + 28 margin -> ~13 chunks
            case 3 -> 24; // maxDiameter 600 -> r<=300 + 28 margin -> ~21 chunks
            case 4 -> 42; // maxDiameter 900 -> r<=450 + 132 airport margin -> ~37 chunks
            default -> 10;
        };
    }

    /**
     * Ultra-cheap pure-math precheck (zero noise/plan calls) returning {@code true} only when
     * {@code chunkPos} lies past vanilla's 8-chunk structure reach and inside the maximum possible
     * reach of a candidate Tier 2–4 start chunk. Used on {@code ChunkEvent.Load} by
     * {@link SettlementTreeCleanup}.
     */
    public static boolean hasCandidateBeyondReach(ServerLevel level, ChunkPos chunkPos) {
        if (!Continent.isContinent(level)) return false;
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        long levelSeed = state.getLevelSeed();

        for (Holder<StructureSet> setHolder : state.possibleStructureSets()) {
            StructureSet set = setHolder.value();
            if (!(set.placement() instanceof RandomSpreadStructurePlacement placement)) continue;
            CivilizationStructure civ = extractCivStructure(set);
            if (civ == null) continue;

            int reach = maxReachChunks(civ.tierNumber());
            int spacing = placement.spacing();
            int minCellX = Math.floorDiv(chunkPos.x - reach, spacing);
            int maxCellX = Math.floorDiv(chunkPos.x + reach, spacing);
            int minCellZ = Math.floorDiv(chunkPos.z - reach, spacing);
            int maxCellZ = Math.floorDiv(chunkPos.z + reach, spacing);

            for (int cellZ = minCellZ; cellZ <= maxCellZ; cellZ++) {
                for (int cellX = minCellX; cellX <= maxCellX; cellX++) {
                    ChunkPos cand = placement.getPotentialStructureChunk(levelSeed, cellX * spacing, cellZ * spacing);
                    int cheb = Math.max(Math.abs(chunkPos.x - cand.x), Math.abs(chunkPos.z - cand.z));
                    if (cheb > VANILLA_STRUCTURE_REACH_CHUNKS && cheb <= reach) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Returns all valid Tier 2–4 sites whose planned footprint intersects {@code chunkPos} (with a
     * 4-block canopy margin) and whose start chunk is strictly more than
     * {@value #VANILLA_STRUCTURE_REACH_CHUNKS} chunks away in Chebyshev distance (so vanilla structure
     * pieces do not already build this chunk).
     */
    public static List<CivilizationStructure.EvaluatedSite> findSitesCoveringBeyondReach(
            ServerLevel serverLevel,
            ChunkPos chunkPos,
            ChunkGenerator generator,
            LevelHeightAccessor heightAccessor,
            RandomState randomState) {
        if (!Continent.isContinent(serverLevel)) return List.of();
        ChunkGeneratorStructureState state = serverLevel.getChunkSource().getGeneratorState();
        long levelSeed = state.getLevelSeed();
        long worldSeed = Continent.orFirst(serverLevel).townSeed(serverLevel.getSeed());

        int cMinX = chunkPos.getMinBlockX() - 4;
        int cMaxX = chunkPos.getMaxBlockX() + 4;
        int cMinZ = chunkPos.getMinBlockZ() - 4;
        int cMaxZ = chunkPos.getMaxBlockZ() + 4;

        List<CivilizationStructure.EvaluatedSite> matches = null;

        for (Holder<StructureSet> setHolder : state.possibleStructureSets()) {
            StructureSet set = setHolder.value();
            if (!(set.placement() instanceof RandomSpreadStructurePlacement placement)) continue;
            CivilizationStructure civ = extractCivStructure(set);
            if (civ == null) continue;

            int tierNum = civ.tierNumber();
            int reach = maxReachChunks(tierNum);
            int spacing = placement.spacing();
            int minCellX = Math.floorDiv(chunkPos.x - reach, spacing);
            int maxCellX = Math.floorDiv(chunkPos.x + reach, spacing);
            int minCellZ = Math.floorDiv(chunkPos.z - reach, spacing);
            int maxCellZ = Math.floorDiv(chunkPos.z + reach, spacing);

            for (int cellZ = minCellZ; cellZ <= maxCellZ; cellZ++) {
                for (int cellX = minCellX; cellX <= maxCellX; cellX++) {
                    ChunkPos cand = placement.getPotentialStructureChunk(levelSeed, cellX * spacing, cellZ * spacing);
                    int cheb = Math.max(Math.abs(chunkPos.x - cand.x), Math.abs(chunkPos.z - cand.z));
                    if (cheb <= VANILLA_STRUCTURE_REACH_CHUNKS || cheb > reach) {
                        continue;
                    }
                    Optional<CivilizationStructure.EvaluatedSite> siteOpt = CivilizationStructure.evaluateSite(
                            tierNum, cand, worldSeed, generator, heightAccessor, randomState, civ.biomes());
                    if (siteOpt.isEmpty()) continue;

                    CivilizationStructure.EvaluatedSite site = siteOpt.get();
                    BoundingBox bounds = site.plan().fullBounds();
                    if (bounds.maxX() < cMinX || bounds.minX() > cMaxX
                            || bounds.maxZ() < cMinZ || bounds.minZ() > cMaxZ) {
                        continue;
                    }
                    if (matches == null) matches = new ArrayList<>(1);
                    matches.add(site);
                }
            }
        }
        return matches == null ? List.of() : matches;
    }

    /**
     * Nearest valid site of {@code tierNumber} whose plan passes {@code filter}, scanning the structure's placement
     * cells outward from {@code origin} (zero chunk loading). Unlike {@code findNearestMapStructure} this skips
     * candidates that the planner rejects or that lack what the caller needs (a train station, for the rail lines),
     * instead of giving up on the first one.
     */
    public static @org.jetbrains.annotations.Nullable CivilizationStructure.EvaluatedSite findNearestSite(
            ServerLevel level, int tierNumber, net.minecraft.core.BlockPos origin, int maxChunks,
            java.util.function.Predicate<SettlementPlan> filter) {
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        long levelSeed = state.getLevelSeed();
        long worldSeed = Continent.orFirst(level).townSeed(level.getSeed());
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        RandomState rs = level.getChunkSource().randomState();
        ChunkPos o = new ChunkPos(origin);
        CivilizationStructure.EvaluatedSite best = null;
        double bestD = Double.MAX_VALUE;
        for (Holder<StructureSet> setHolder : state.possibleStructureSets()) {
            StructureSet set = setHolder.value();
            if (!(set.placement() instanceof RandomSpreadStructurePlacement placement)) continue;
            CivilizationStructure civ = extractCivStructure(set);
            if (civ == null || civ.tierNumber() != tierNumber) continue;
            int spacing = placement.spacing();
            int ocx = Math.floorDiv(o.x, spacing), ocz = Math.floorDiv(o.z, spacing);
            int maxR = maxChunks / spacing + 1;
            for (int r = 0; r <= maxR; r++) {
                if (best != null && (r - 1) * spacing * 16.0 - CivilizationStructure.MAX_SHIFT_BLOCKS > bestD) break;
                for (int dz = -r; dz <= r; dz++) {
                    for (int dx = -r; dx <= r; dx++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                        ChunkPos cand = placement.getPotentialStructureChunk(levelSeed, (ocx + dx) * spacing, (ocz + dz) * spacing);
                        double cd = Math.hypot(cand.x - o.x, cand.z - o.z);
                        if (cd > maxChunks || cd * 16.0 - 400 - CivilizationStructure.MAX_SHIFT_BLOCKS > bestD) continue;
                        Optional<CivilizationStructure.EvaluatedSite> siteOpt = CivilizationStructure.evaluateSite(
                                tierNumber, cand, worldSeed, generator, level, rs, civ.biomes());
                        if (siteOpt.isEmpty() || !filter.test(siteOpt.get().plan())) continue;
                        net.minecraft.core.BlockPos c = siteOpt.get().plan().squareCenter;
                        double d = Math.hypot(c.getX() - origin.getX(), c.getZ() - origin.getZ());
                        if (d < bestD) {
                            bestD = d;
                            best = siteOpt.get();
                        }
                    }
                }
            }
        }
        return best;
    }

    /** One place where a town of this tier may stand: the start chunk its placement picked. */
    public record Cell(CivilizationStructure structure, ChunkPos start) {}

    /** All such places within {@code reach} chunks (pure arithmetic, no noise). */
    public static List<Cell> cells(ServerLevel level, ChunkPos at, int reach) {
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        List<Cell> out = new ArrayList<>();
        for (Holder<StructureSet> setHolder : state.possibleStructureSets()) {
            if (!(setHolder.value().placement() instanceof RandomSpreadStructurePlacement placement)) continue;
            CivilizationStructure civ = extractCivStructure(setHolder.value());
            if (civ == null) continue;
            int spacing = placement.spacing();
            for (int cz = Math.floorDiv(at.z - reach, spacing); cz <= Math.floorDiv(at.z + reach, spacing); cz++) {
                for (int cx = Math.floorDiv(at.x - reach, spacing); cx <= Math.floorDiv(at.x + reach, spacing); cx++) {
                    out.add(new Cell(civ, placement.getPotentialStructureChunk(state.getLevelSeed(), cx * spacing, cz * spacing)));
                }
            }
        }
        return out;
    }

    /** The town that stands there, if one can. Slow: for background threads. */
    public static Optional<CivilizationStructure.EvaluatedSite> evaluate(ServerLevel level, Cell cell) {
        return CivilizationStructure.evaluateSite(cell.structure().tierNumber(), cell.start(),
                Continent.orFirst(level).townSeed(level.getSeed()), level.getChunkSource().getGenerator(), level,
                level.getChunkSource().randomState(), cell.structure().biomes());
    }

    /** Result of a cached-only beyond-reach lookup (never runs {@link SettlementPlanner#plan} on the caller's thread). */
    public record CachedBeyondReach(List<SettlementPlan> plans, boolean hadUncachedCandidate) {}

    /**
     * Cached-only variant of {@link #findSitesCoveringBeyondReach} safe to call on the server thread
     * (e.g. from {@link SettlementTreeCleanup}). Never invokes {@link SettlementPlanner#plan} when the
     * cache is cold; reports {@code hadUncachedCandidate = true} so the caller can retry later.
     */
    public static CachedBeyondReach findCachedPlansCoveringBeyondReach(ServerLevel serverLevel, ChunkPos chunkPos) {
        if (!Continent.isContinent(serverLevel)) {
            return new CachedBeyondReach(List.of(), false);
        }
        ChunkGeneratorStructureState state = serverLevel.getChunkSource().getGeneratorState();
        long levelSeed = state.getLevelSeed();
        long worldSeed = Continent.orFirst(serverLevel).townSeed(serverLevel.getSeed());

        int cMinX = chunkPos.getMinBlockX() - 4;
        int cMaxX = chunkPos.getMaxBlockX() + 4;
        int cMinZ = chunkPos.getMinBlockZ() - 4;
        int cMaxZ = chunkPos.getMaxBlockZ() + 4;

        List<SettlementPlan> matches = null;
        boolean hadUncached = false;

        for (Holder<StructureSet> setHolder : state.possibleStructureSets()) {
            StructureSet set = setHolder.value();
            if (!(set.placement() instanceof RandomSpreadStructurePlacement placement)) continue;
            CivilizationStructure civ = extractCivStructure(set);
            if (civ == null) continue;

            int tierNum = civ.tierNumber();
            int reach = maxReachChunks(tierNum);
            int spacing = placement.spacing();
            int minCellX = Math.floorDiv(chunkPos.x - reach, spacing);
            int maxCellX = Math.floorDiv(chunkPos.x + reach, spacing);
            int minCellZ = Math.floorDiv(chunkPos.z - reach, spacing);
            int maxCellZ = Math.floorDiv(chunkPos.z + reach, spacing);

            for (int cellZ = minCellZ; cellZ <= maxCellZ; cellZ++) {
                for (int cellX = minCellX; cellX <= maxCellX; cellX++) {
                    ChunkPos cand = placement.getPotentialStructureChunk(levelSeed, cellX * spacing, cellZ * spacing);
                    int cheb = Math.max(Math.abs(chunkPos.x - cand.x), Math.abs(chunkPos.z - cand.z));
                    if (cheb <= VANILLA_STRUCTURE_REACH_CHUNKS || cheb > reach) {
                        continue;
                    }
                    if (CivilizationStructure.isKnownRejected(worldSeed, tierNum, cand)) continue;
                    Optional<CivilizationStructure.SiteCenter> center =
                            CivilizationStructure.cachedCenter(worldSeed, tierNum, cand);
                    if (center == null) {
                        hadUncached = true;
                        continue;
                    }
                    if (center.isEmpty()) continue;
                    int x = center.get().x();
                    int z = center.get().z();

                    long townSeed = CivilizationStructure.townSeedFor(worldSeed, tierNum, cand);
                    SettlementPlan plan = SettlementPlanner.getCachedPlan(tierNum, x, z, townSeed);
                    if (plan == null) {
                        hadUncached = true;
                        continue;
                    }
                    BoundingBox bounds = plan.fullBounds();
                    if (bounds.maxX() < cMinX || bounds.minX() > cMaxX
                            || bounds.maxZ() < cMinZ || bounds.minZ() > cMaxZ) {
                        continue;
                    }
                    if (matches == null) matches = new ArrayList<>(1);
                    matches.add(plan);
                }
            }
        }
        return new CachedBeyondReach(matches == null ? List.of() : matches, hadUncached);
    }

    /** Cells whose town is being worked out for {@link #plansCoveringNow}, so each is asked for once. */
    private static final java.util.Set<String> ASKED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /**
     * {@link #findSitesCoveringBeyondReach} for the running game: null when a town that may reach here is not worked
     * out yet. That takes seconds, so on the server thread it is only asked for in the background (spawn checks near
     * an unseen town used to hold the whole game until its plan was done). Other threads wait for the answer.
     */
    public static @org.jetbrains.annotations.Nullable List<SettlementPlan> plansCoveringNow(ServerLevel level, ChunkPos at) {
        if (!level.getServer().isSameThread()) {
            return findSitesCoveringBeyondReach(level, at, level.getChunkSource().getGenerator(), level,
                    level.getChunkSource().randomState()).stream().map(CivilizationStructure.EvaluatedSite::plan).toList();
        }
        CachedBeyondReach known = findCachedPlansCoveringBeyondReach(level, at);
        if (!known.hadUncachedCandidate()) return known.plans();
        String key = level.dimension().location() + " " + level.getSeed() + " " + (at.x >> 3) + " " + (at.z >> 3);
        if (ASKED.add(key)) {
            java.util.concurrent.CompletableFuture.runAsync(() -> findSitesCoveringBeyondReach(level, at,
                    level.getChunkSource().getGenerator(), level, level.getChunkSource().randomState()),
                    com.projectzero.worldgen.rail.RailNetwork.planner()).whenComplete((done, ex) -> {
                ASKED.remove(key);
                if (ex != null) com.projectzero.ProjectZero.LOGGER.warn("Towns round chunk {} could not be worked out", at, ex);
            });
        }
        return null;
    }

    private static CivilizationStructure extractCivStructure(StructureSet set) {
        for (StructureSet.StructureSelectionEntry entry : set.structures()) {
            Structure s = entry.structure().value();
            if (s instanceof CivilizationStructure civ) {
                return civ;
            }
        }
        return null;
    }
}
