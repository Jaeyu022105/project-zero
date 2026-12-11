package com.projectzero.worldgen.civ;

import com.projectzero.worldgen.civ.building.BuildingType;
import com.projectzero.worldgen.town.FrontierTownStructure;
import com.projectzero.worldgen.town.TownRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Terrain-aware organic settlement planner (DESIGN-DOCUMENT.md §16a).
 *
 * <p>Samples heights and water strictly from {@link ChunkGenerator} (zero chunk loading during
 * structure placement), routes slope-limited organic trade roads &amp; bridges, places districts
 * and 35–50 varied building lots for Tier 1 (driven by {@link CivilizationTier} JSON), and caches
 * the resulting {@link SettlementPlan} so every chunk piece reads the exact same layout.
 */
public final class SettlementPlanner {
    private SettlementPlanner() {}

    public static final int GRID_STEP = 4;
    private static final int SEA_LEVEL = 63;

    /** Abstraction over Minecraft's ChunkGenerator so planning works during worldgen, live, and offline tests. */
    public interface TerrainSampler {
        int surfaceY(int x, int z);
        int oceanFloorY(int x, int z);
        String paletteIdAt(int x, int z);
        boolean isAllowedBiome(int x, int z);

        default boolean isWater(int x, int z) {
            int surf = surfaceY(x, z);
            int floor = oceanFloorY(x, z);
            return surf <= SEA_LEVEL && floor < surf;
        }
    }

    public static TerrainSampler fromGenerator(ChunkGenerator gen, LevelHeightAccessor heightAccessor, RandomState rs) {
        return new TerrainSampler() {
            @Override
            public int surfaceY(int x, int z) {
                return gen.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, rs);
            }

            @Override
            public int oceanFloorY(int x, int z) {
                return gen.getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, heightAccessor, rs);
            }

            @Override
            public String paletteIdAt(int x, int z) {
                int y = surfaceY(x, z);
                Holder<Biome> b = gen.getBiomeSource().getNoiseBiome(
                        QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), rs.sampler());
                return BiomeCivPalette.idForBiome(b);
            }

            @Override
            public boolean isAllowedBiome(int x, int z) {
                int y = surfaceY(x, z);
                Holder<Biome> b = gen.getBiomeSource().getNoiseBiome(
                        QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), rs.sampler());
                return FrontierTownStructure.isAllowedTemperateBiome(b);
            }
        };
    }

    private record CacheKey(int tier, int ax, int az, long seed) {}

    private static final Map<CacheKey, SettlementPlan> PLAN_CACHE = Collections.synchronizedMap(
            new LinkedHashMap<>(64, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<CacheKey, SettlementPlan> eldest) {
                    return size() > 48;
                }
            });

    public static void clearCache() {
        PLAN_CACHE.clear();
    }

    /**
     * Fast site suitability score (lower is better; >= 10000 means unsuitable).
     * Prefers gentle land, dry center, allowed temperate biomes, and a river or lake edge nearby.
     */
    public record SiteScore(double score, boolean suitable, boolean hasWaterNearby, int centerY, double avgSlope) {}

    public static SiteScore scoreSite(TerrainSampler sampler, int cx, int cz, int radius) {
        int cy = sampler.surfaceY(cx, cz);
        if (cy < TownRules.MIN_SURFACE_Y || cy > TownRules.MAX_SURFACE_Y) {
            return new SiteScore(50000.0, false, false, cy, 99.0);
        }
        if (sampler.isWater(cx, cz) || !sampler.isAllowedBiome(cx, cz)) {
            return new SiteScore(40000.0, false, false, cy, 99.0);
        }

        int dryBuildable = 0;
        int totalSamples = 0;
        int waterEdgeCount = 0;
        int deepWaterCount = 0;
        int disallowedBiomes = 0;
        double slopeSum = 0.0;
        int maxDelta = 0;

        int step = Math.max(16, radius / 4);
        for (int dx = -radius; dx <= radius; dx += step) {
            for (int dz = -radius; dz <= radius; dz += step) {
                if (dx * dx + dz * dz > radius * radius) continue;
                int wx = cx + dx;
                int wz = cz + dz;
                totalSamples++;
                int h = sampler.surfaceY(wx, wz);
                boolean water = sampler.isWater(wx, wz);
                if (water) {
                    double dist = Math.hypot(dx, dz);
                    if (dist > radius * 0.35) waterEdgeCount++;
                    else deepWaterCount++;
                    continue;
                }
                if (h < TownRules.MIN_SURFACE_Y || h > TownRules.MAX_SURFACE_Y + 28) continue;
                int hx = sampler.surfaceY(wx + 8, wz);
                int hz = sampler.surfaceY(wx, wz + 8);
                int localSlope = Math.max(Math.abs(h - hx), Math.abs(h - hz));
                slopeSum += localSlope;
                maxDelta = Math.max(maxDelta, Math.abs(h - cy));
                if (localSlope <= 5) dryBuildable++;
                if (Math.abs(dx) <= radius / 2 && Math.abs(dz) <= radius / 2 && !sampler.isAllowedBiome(wx, wz)) {
                    disallowedBiomes++;
                }
            }
        }

        double buildableFrac = totalSamples > 0 ? (double) dryBuildable / totalSamples : 0.0;
        double avgSlope = totalSamples > 0 ? slopeSum / totalSamples : 20.0;
        boolean hasWater = waterEdgeCount >= 1 && waterEdgeCount <= Math.max(4, totalSamples / 3);
        boolean suitable = buildableFrac >= 0.55 && deepWaterCount == 0 && disallowedBiomes <= 1 && avgSlope <= 4.5;

        double score = avgSlope * 18.0
                + (1.0 - buildableFrac) * 140.0
                + deepWaterCount * 120.0
                + disallowedBiomes * 200.0
                + Math.max(0, maxDelta - 14) * 3.5
                - (hasWater ? 24.0 : 0.0); // River or lake edge is ideal!
        return new SiteScore(score, suitable, hasWater, cy, avgSlope);
    }

    /** Plans a complete settlement deterministically and caches the result. */
    public static SettlementPlan plan(TerrainSampler sampler, int anchorX, int anchorZ, long seed, CivilizationTier tier) {
        CacheKey key = new CacheKey(tier.tier(), anchorX, anchorZ, seed);
        SettlementPlan cached = PLAN_CACHE.get(key);
        if (cached != null) return cached;

        long startNs = System.nanoTime();
        RandomSource rng = RandomSource.create(seed ^ 0x5E771E01L);

        int targetRadius = tier.targetRadius(rng);
        // For higher tiers not yet specialized, plan cleanly up to Tier 1 geometry or their configured size cap
        int effectiveRadius = tier.implemented() ? targetRadius : Math.min(targetRadius, 150);

        int canvasHalf = effectiveRadius + 28;
        int gridOriginX = anchorX - canvasHalf;
        int gridOriginZ = anchorZ - canvasHalf;
        int gridSize = (canvasHalf * 2) / GRID_STEP + 2;

        int[] heights = new int[gridSize * gridSize];
        boolean[] water = new boolean[gridSize * gridSize];
        int buildableCells = 0;
        int waterCells = 0;

        // Terrain sampling is the slow part (each sample runs the noise column; the owner's log showed 18 s
        // for a Tier 1 plan). Rows are sampled in parallel (the generator is thread-safe: worldgen calls it from
        // many threads), and the ocean floor is only sampled where the surface is low enough to be water.
        final int fGridSize = gridSize, fOriginX = gridOriginX, fOriginZ = gridOriginZ;
        java.util.stream.IntStream.range(0, gridSize).parallel().forEach(gz -> {
            int wz = fOriginZ + gz * GRID_STEP;
            for (int gx = 0; gx < fGridSize; gx++) {
                int wx = fOriginX + gx * GRID_STEP;
                int idx = gz * fGridSize + gx;
                int sy = sampler.surfaceY(wx, wz);
                boolean isW = sy <= SEA_LEVEL && sampler.oceanFloorY(wx, wz) < sy;
                heights[idx] = sy;
                water[idx] = isW;
            }
        });
        for (boolean w : water) if (w) waterCells++;

        // Compute slope per cell and pick the gentlest dry pocket near anchor for the Market Square.
        int[] slopes = new int[gridSize * gridSize];
        for (int gz = 0; gz < gridSize; gz++) {
            for (int gx = 0; gx < gridSize; gx++) {
                int idx = gz * gridSize + gx;
                int h = heights[idx];
                int s = 0;
                if (gx > 0) s = Math.max(s, Math.abs(h - heights[idx - 1]));
                if (gx + 1 < gridSize) s = Math.max(s, Math.abs(h - heights[idx + 1]));
                if (gz > 0) s = Math.max(s, Math.abs(h - heights[idx - gridSize]));
                if (gz + 1 < gridSize) s = Math.max(s, Math.abs(h - heights[idx + gridSize]));
                slopes[idx] = s;
                if (!water[idx] && s <= 4 && h >= TownRules.MIN_SURFACE_Y && h <= TownRules.MAX_SURFACE_Y + 32) {
                    buildableCells++;
                }
            }
        }

        // Adapt planned radius if terrain is rougher so we never force buildings onto cliffs or lakes.
        double buildableRatio = (double) buildableCells / (gridSize * gridSize);
        if (buildableRatio < 0.45) {
            effectiveRadius = Math.max(76, (int) (effectiveRadius * 0.80));
        } else if (buildableRatio < 0.60) {
            effectiveRadius = Math.max(82, (int) (effectiveRadius * 0.90));
        }

        // Find best Market Square center within 24 blocks of anchor
        int bestSqGx = gridSize / 2;
        int bestSqGz = gridSize / 2;
        double bestSqScore = Double.MAX_VALUE;
        int searchCells = 24 / GRID_STEP;
        int mid = gridSize / 2;
        for (int gz = Math.max(4, mid - searchCells); gz <= Math.min(gridSize - 5, mid + searchCells); gz++) {
            for (int gx = Math.max(4, mid - searchCells); gx <= Math.min(gridSize - 5, mid + searchCells); gx++) {
                int idx = gz * gridSize + gx;
                if (water[idx]) continue;
                int h = heights[idx];
                if (h < TownRules.MIN_SURFACE_Y || h > TownRules.MAX_SURFACE_Y + 20) continue;
                int localMin = h, localMax = h;
                boolean wetNear = false;
                for (int dz = -3; dz <= 3; dz++) {
                    for (int dx = -3; dx <= 3; dx++) {
                        int ni = (gz + dz) * gridSize + (gx + dx);
                        if (water[ni]) wetNear = true;
                        localMin = Math.min(localMin, heights[ni]);
                        localMax = Math.max(localMax, heights[ni]);
                    }
                }
                double distPen = Math.hypot(gx - mid, gz - mid) * 1.4;
                double sc = (localMax - localMin) * 8.0 + slopes[idx] * 4.0 + (wetNear ? 200.0 : 0.0) + distPen;
                if (sc < bestSqScore) {
                    bestSqScore = sc;
                    bestSqGx = gx;
                    bestSqGz = gz;
                }
            }
        }

        int sqX = gridOriginX + bestSqGx * GRID_STEP;
        int sqZ = gridOriginZ + bestSqGz * GRID_STEP;
        int sqY = heights[bestSqGz * gridSize + bestSqGx];
        BlockPos squareCenter = new BlockPos(sqX, sqY, sqZ);
        String paletteId = sampler.paletteIdAt(sqX, sqZ);

        // Block-resolution tile map for roads, bridges, square, farms, palisades, hedges
        int mapHalf = effectiveRadius + 26;
        int mapSize = mapHalf * 2 + 1;
        int mapOriginX = sqX - mapHalf;
        int mapOriginZ = sqZ - mapHalf;
        byte[] tiles = new byte[mapSize * mapSize];

        // 1. Paint organic rounded-irregular Market Square (radius ~14..16, following gentle ground)
        int squareR = 14;
        for (int dz = -squareR - 2; dz <= squareR + 2; dz++) {
            for (int dx = -squareR - 2; dx <= squareR + 2; dx++) {
                double ang = Math.atan2(dz, dx);
                double wobble = 1.6 * Math.sin(ang * 3.0 + (seed & 7)) + 0.9 * Math.cos(ang * 5.0);
                double d = Math.hypot(dx, dz);
                if (d <= squareR + wobble) {
                    int wx = sqX + dx;
                    int wz = sqZ + dz;
                    if (!sampleWater(wx, wz, gridOriginX, gridOriginZ, gridSize, water)) {
                        setTile(tiles, mapOriginX, mapOriginZ, mapSize, wx, wz, SettlementPlan.TILE_SQUARE);
                    }
                }
            }
        }

        // 2. Choose gentlest main trade road corridor (4 candidate axes) and route via slope-limited A*
        double[][] axes = {
                {1.0, 0.0},
                {0.85, 0.52},
                {0.85, -0.52},
                {0.0, 1.0}
        };
        int chosenAxis = 0;
        double bestAxisCost = Double.MAX_VALUE;
        int roadOutDist = effectiveRadius + 18;
        int[][] bestMainEntry = new int[2][2];

        for (int a = 0; a < axes.length; a++) {
            double ax = axes[a][0], az = axes[a][1];
            int ex1 = sqX - (int) Math.round(ax * roadOutDist);
            int ez1 = sqZ - (int) Math.round(az * roadOutDist);
            int ex2 = sqX + (int) Math.round(ax * roadOutDist);
            int ez2 = sqZ + (int) Math.round(az * roadOutDist);
            int g1x = clampGrid((ex1 - gridOriginX) / GRID_STEP, gridSize);
            int g1z = clampGrid((ez1 - gridOriginZ) / GRID_STEP, gridSize);
            int g2x = clampGrid((ex2 - gridOriginX) / GRID_STEP, gridSize);
            int g2z = clampGrid((ez2 - gridOriginZ) / GRID_STEP, gridSize);
            // Score endpoints + midpoint gentleness
            double c = (water[g1z * gridSize + g1x] ? 80 : 0) + (water[g2z * gridSize + g2x] ? 80 : 0)
                    + slopes[g1z * gridSize + g1x] * 10 + slopes[g2z * gridSize + g2x] * 10
                    + Math.abs(heights[g1z * gridSize + g1x] - sqY) + Math.abs(heights[g2z * gridSize + g2x] - sqY);
            if (c < bestAxisCost) {
                bestAxisCost = c;
                chosenAxis = a;
                bestMainEntry[0] = new int[]{g1x, g1z};
                bestMainEntry[1] = new int[]{g2x, g2z};
            }
        }

        double mainDirX = axes[chosenAxis][0];
        double mainDirZ = axes[chosenAxis][1];
        double perpDirX = -mainDirZ;
        double perpDirZ = mainDirX;

        List<int[]> mainRoadA = findOrganicPath(bestMainEntry[0][0], bestMainEntry[0][1], bestSqGx, bestSqGz,
                gridSize, heights, water, slopes);
        List<int[]> mainRoadB = findOrganicPath(bestSqGx, bestSqGz, bestMainEntry[1][0], bestMainEntry[1][1],
                gridSize, heights, water, slopes);

        List<BlockPos> roadAnchors = new ArrayList<>();
        paintPath(tiles, mapOriginX, mapOriginZ, mapSize, mainRoadA, gridOriginX, gridOriginZ, gridSize,
                water, sqX, sqZ, effectiveRadius, 2, true, roadAnchors, heights);
        paintPath(tiles, mapOriginX, mapOriginZ, mapSize, mainRoadB, gridOriginX, gridOriginZ, gridSize,
                water, sqX, sqZ, effectiveRadius, 2, true, roadAnchors, heights);

        // 3. Pick key district targets and route winding secondary lanes (width 3, organic A*)
        // Shrine rise: highest gentle knoll 42..78 blocks away
        int shrineGx = clampGrid(bestSqGx + (int) Math.round(perpDirX * 14), gridSize);
        int shrineGz = clampGrid(bestSqGz + (int) Math.round(perpDirZ * 14), gridSize);
        double bestRiseScore = -Double.MAX_VALUE;
        for (int gz = 3; gz < gridSize - 3; gz++) {
            for (int gx = 3; gx < gridSize - 3; gx++) {
                double dist = Math.hypot((gx - bestSqGx) * GRID_STEP, (gz - bestSqGz) * GRID_STEP);
                if (dist < 42 || dist > effectiveRadius * 0.78) continue;
                int idx = gz * gridSize + gx;
                if (water[idx] || slopes[idx] > 3) continue;
                double sc = (heights[idx] - sqY) * 3.0 - slopes[idx] * 4.0;
                if (sc > bestRiseScore) {
                    bestRiseScore = sc;
                    shrineGx = gx;
                    shrineGz = gz;
                }
            }
        }

        // Craft lane target (~54 blocks off one flank)
        int craftGx = clampGrid(bestSqGx + (int) Math.round((-perpDirX * 0.85 + mainDirX * 0.40) * (effectiveRadius * 0.58) / GRID_STEP), gridSize);
        int craftGz = clampGrid(bestSqGz + (int) Math.round((-perpDirZ * 0.85 + mainDirZ * 0.40) * (effectiveRadius * 0.58) / GRID_STEP), gridSize);

        // Residential lane 1 & 2 targets (spreading into gentle quarters)
        int res1Gx = clampGrid(bestSqGx + (int) Math.round((perpDirX * 0.85 + mainDirX * 0.45) * (effectiveRadius * 0.65) / GRID_STEP), gridSize);
        int res1Gz = clampGrid(bestSqGz + (int) Math.round((perpDirZ * 0.85 + mainDirZ * 0.45) * (effectiveRadius * 0.65) / GRID_STEP), gridSize);
        int res2Gx = clampGrid(bestSqGx + (int) Math.round((-perpDirX * 0.75 - mainDirX * 0.50) * (effectiveRadius * 0.62) / GRID_STEP), gridSize);
        int res2Gz = clampGrid(bestSqGz + (int) Math.round((-perpDirZ * 0.75 - mainDirZ * 0.50) * (effectiveRadius * 0.62) / GRID_STEP), gridSize);

        // Cart yard & outskirts sheds near main road entry A (~68% out along -mainDir)
        int cartGx = clampGrid(bestSqGx - (int) Math.round(mainDirX * (effectiveRadius * 0.66) / GRID_STEP), gridSize);
        int cartGz = clampGrid(bestSqGz - (int) Math.round(mainDirZ * (effectiveRadius * 0.66) / GRID_STEP), gridSize);
        // Find dry spot near cartGx, cartGz
        int[] dryCart = nearestDryCell(cartGx, cartGz, gridSize, water, slopes, 5);
        cartGx = dryCart[0];
        cartGz = dryCart[1];

        // Water edge spot for a watermill (if water exists within footprint)
        int[] waterEdgeCell = findWaterEdgeCell(bestSqGx, bestSqGz, gridSize, effectiveRadius, water, slopes);
        boolean hasWaterNearby = waterCells >= 6 && waterEdgeCell != null;

        List<BlockPos> craftLanePoints = new ArrayList<>();
        List<BlockPos> resLanePoints = new ArrayList<>();
        List<BlockPos> shrineLanePoints = new ArrayList<>();
        List<BlockPos> cartLanePoints = new ArrayList<>();

        paintPath(tiles, mapOriginX, mapOriginZ, mapSize,
                findOrganicPath(bestSqGx, bestSqGz, craftGx, craftGz, gridSize, heights, water, slopes),
                gridOriginX, gridOriginZ, gridSize, water, sqX, sqZ, effectiveRadius, 1, false, craftLanePoints, heights);
        paintPath(tiles, mapOriginX, mapOriginZ, mapSize,
                findOrganicPath(bestSqGx, bestSqGz, res1Gx, res1Gz, gridSize, heights, water, slopes),
                gridOriginX, gridOriginZ, gridSize, water, sqX, sqZ, effectiveRadius, 1, false, resLanePoints, heights);
        paintPath(tiles, mapOriginX, mapOriginZ, mapSize,
                findOrganicPath(bestSqGx, bestSqGz, res2Gx, res2Gz, gridSize, heights, water, slopes),
                gridOriginX, gridOriginZ, gridSize, water, sqX, sqZ, effectiveRadius, 1, false, resLanePoints, heights);
        paintPath(tiles, mapOriginX, mapOriginZ, mapSize,
                findOrganicPath(bestSqGx, bestSqGz, shrineGx, shrineGz, gridSize, heights, water, slopes),
                gridOriginX, gridOriginZ, gridSize, water, sqX, sqZ, effectiveRadius, 1, false, shrineLanePoints, heights);
        paintPath(tiles, mapOriginX, mapOriginZ, mapSize,
                findOrganicPath(cartGx, cartGz, bestSqGx, bestSqGz, gridSize, heights, water, slopes),
                gridOriginX, gridOriginZ, gridSize, water, sqX, sqZ, effectiveRadius, 1, false, cartLanePoints, heights);
        // Cross-lane connecting residential to craft for natural village circulation
        paintPath(tiles, mapOriginX, mapOriginZ, mapSize,
                findOrganicPath(res1Gx, res1Gz, craftGx, craftGz, gridSize, heights, water, slopes),
                gridOriginX, gridOriginZ, gridSize, water, sqX, sqZ, effectiveRadius, 1, false, resLanePoints, heights);

        // 4. Place building lots cleanly without overlap, each facing its nearest road/square!
        List<SettlementPlan.BuildingLot> lots = new ArrayList<>();
        List<int[]> occupiedBoxes = new ArrayList<>(); // [minX, minZ, maxX, maxZ]
        // Reserve central Awakening Stone plaza heart (radius 6)
        occupiedBoxes.add(new int[]{sqX - 6, sqZ - 6, sqX + 6, sqZ + 6});

        // 4a. Hunter's Association Frontier Office on the Market Square edge, facing the square!
        Direction assocFacing = Direction.SOUTH;
        SettlementPlan.BuildingLot assocLot = tryPlaceLotNear(
                lots, occupiedBoxes, BuildingType.ASSOCIATION_OFFICE, "market_square",
                sqX, sqZ - 23, 23, 17, Direction.SOUTH,
                gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 18, true);
        if (assocLot == null) {
            assocLot = forcePlaceLot(lots, occupiedBoxes, BuildingType.ASSOCIATION_OFFICE, "market_square",
                    sqX, sqZ - 23, 23, 17, assocFacing,
                    gridOriginX, gridOriginZ, gridSize, heights, rng);
        }

        // 4b. Grand Inn & Tavern prominently on the main road near the Market Square
        int innPrefX = sqX + (int) Math.round(mainDirX * 26 + perpDirX * 14);
        int innPrefZ = sqZ + (int) Math.round(mainDirZ * 26 + perpDirZ * 14);
        SettlementPlan.BuildingLot innLot = tryPlaceAlongRoad(
                lots, occupiedBoxes, BuildingType.INN_TAVERN, "market_square",
                roadAnchors, innPrefX, innPrefZ, 17, 13, 14, 42,
                gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
        if (innLot == null) {
            innLot = tryPlaceLotNear(lots, occupiedBoxes, BuildingType.INN_TAVERN, "market_square",
                    sqX + 24, sqZ + 12, 17, 13, Direction.WEST,
                    gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 28, true);
        }

        // 4c. Market Stalls around the inner square rim (4..5)
        int stallCount = tier.mixFor("market_stall").roll(rng);
        double[][] stallAngles = {{-10, 7}, {10, 7}, {-11, -4}, {11, -4}, {0, 12}};
        for (int i = 0; i < Math.min(stallCount, stallAngles.length); i++) {
            int sx = sqX + (int) stallAngles[i][0];
            int sz = sqZ + (int) stallAngles[i][1];
            Direction face = facingToward(sx, sz, sqX, sqZ);
            tryPlaceLotNear(lots, occupiedBoxes, BuildingType.MARKET_STALL, "market_square",
                    sx, sz, 5, 4, face,
                    gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 6, true);
        }

        // 4d. Townhouses & Shop-Houses framing the Market Square and inner Main Road
        int townhouseCount = tier.mixFor("townhouse").roll(rng);
        for (int i = 0; i < townhouseCount; i++) {
            int w = 8 + rng.nextInt(3);
            int d = 8 + rng.nextInt(3);
            double ang = (i * 1.45) + 0.55;
            int tx = sqX + (int) Math.round(Math.cos(ang) * 26);
            int tz = sqZ + (int) Math.round(Math.sin(ang) * 26);
            tryPlaceLotNear(lots, occupiedBoxes, BuildingType.TOWNHOUSE, "market_square",
                    tx, tz, w, d, facingToward(tx, tz, sqX, sqZ),
                    gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 18, false);
        }

        int shopCount = tier.mixFor("shop_house").roll(rng);
        for (int i = 0; i < shopCount; i++) {
            int w = 9 + rng.nextInt(3);
            int d = 8 + rng.nextInt(3);
            tryPlaceAlongRoad(lots, occupiedBoxes, BuildingType.SHOP_HOUSE, "market_square",
                    roadAnchors, sqX, sqZ, w, d, 18, 52,
                    gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
        }

        // 4e. Craft Lane buildings (Smithy, Bakery, Carpenter, Tannery, Granary)
        List<BlockPos> craftPlusMain = new ArrayList<>(craftLanePoints);
        craftPlusMain.addAll(roadAnchors);
        int craftCenterX = gridOriginX + craftGx * GRID_STEP;
        int craftCenterZ = gridOriginZ + craftGz * GRID_STEP;
        BuildingType[] craftTypes = {
                BuildingType.SMITHY, BuildingType.BAKERY, BuildingType.CARPENTER, BuildingType.TANNERY
        };
        for (BuildingType ct : craftTypes) {
            if (tier.mixFor(ct.id()).max() <= 0) continue;
            tryPlaceAlongRoad(lots, occupiedBoxes, ct, "craft_lane",
                    craftPlusMain, craftCenterX, craftCenterZ, ct.baseWidth(), ct.baseDepth(), 20, effectiveRadius - 12,
                    gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
        }
        int granaryCount = tier.mixFor("granary").roll(rng);
        for (int i = 0; i < granaryCount; i++) {
            tryPlaceAlongRoad(lots, occupiedBoxes, BuildingType.GRANARY, "craft_lane",
                    craftPlusMain, craftCenterX, craftCenterZ, 10, 10, 26, effectiveRadius - 10,
                    gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
        }

        // 4f. Cart Yard, Stables, Ysolde's Cottage & the 3 Outskirts Starter Sheds (the ONLY poor part of town!)
        int cartWX = gridOriginX + cartGx * GRID_STEP;
        int cartWZ = gridOriginZ + cartGz * GRID_STEP;
        BlockPos cartYardCenter = new BlockPos(cartWX, heightAtGrid(cartWX, cartWZ, gridOriginX, gridOriginZ, gridSize, heights), cartWZ);
        occupiedBoxes.add(new int[]{cartWX - 5, cartWZ - 5, cartWX + 5, cartWZ + 5});

        tryPlaceLotNear(lots, occupiedBoxes, BuildingType.STABLES, "cart_yard_and_sheds",
                cartWX + (int) Math.round(perpDirX * 14), cartWZ + (int) Math.round(perpDirZ * 14),
                13, 9, facingToward(cartWX + 14, cartWZ, cartWX, cartWZ),
                gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 20, false);

        // Guarantee 3 shabby starter sheds clustered on the outskirts beside the cart yard!
        int shedCount = Math.max(3, tier.mixFor("shabby_shed").roll(rng));
        int shedClusterX = cartWX - (int) Math.round(perpDirX * 14);
        int shedClusterZ = cartWZ - (int) Math.round(perpDirZ * 14);
        List<SettlementPlan.BuildingLot> placedSheds = new ArrayList<>();
        for (int i = 0; i < shedCount; i++) {
            int ox = shedClusterX + (i - 1) * 9;
            int oz = shedClusterZ + (i % 2 == 0 ? 0 : 8);
            Direction face = facingToward(ox, oz, cartWX, cartWZ);
            SettlementPlan.BuildingLot shed = tryPlaceLotNear(
                    lots, occupiedBoxes, BuildingType.SHABBY_SHED, "cart_yard_and_sheds",
                    ox, oz, 6, 6, face,
                    gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 26, false);
            if (shed == null) {
                shed = forcePlaceLot(lots, occupiedBoxes, BuildingType.SHABBY_SHED, "cart_yard_and_sheds",
                        ox, oz, 6, 6, face, gridOriginX, gridOriginZ, gridSize, heights, rng);
            }
            placedSheds.add(shed);
        }

        // Ysolde's cottage right beside the starter sheds!
        SettlementPlan.BuildingLot firstShed = placedSheds.get(0);
        SettlementPlan.BuildingLot ysoldeLot = tryPlaceLotNear(
                lots, occupiedBoxes, BuildingType.YSOLDE_COTTAGE, "cart_yard_and_sheds",
                firstShed.centerX() + 12, firstShed.centerZ() + 8, 9, 8, Direction.NORTH,
                gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 26, false);
        if (ysoldeLot == null) {
            ysoldeLot = forcePlaceLot(lots, occupiedBoxes, BuildingType.YSOLDE_COTTAGE, "cart_yard_and_sheds",
                    firstShed.centerX() + 12, firstShed.centerZ() + 10, 9, 8, Direction.NORTH,
                    gridOriginX, gridOriginZ, gridSize, heights, rng);
        }

        // 4g. Shrine on the local rise
        int shrineWX = gridOriginX + shrineGx * GRID_STEP;
        int shrineWZ = gridOriginZ + shrineGz * GRID_STEP;
        tryPlaceLotNear(lots, occupiedBoxes, BuildingType.SHRINE, "shrine_rise",
                shrineWX, shrineWZ, 11, 11, facingToward(shrineWX, shrineWZ, sqX, sqZ),
                gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 18, false);

        // 4h. Two Watchtowers guarding opposite approaches
        int towerCount = tier.mixFor("watchtower").roll(rng);
        for (int i = 0; i < towerCount; i++) {
            double sign = i == 0 ? -1.0 : 1.0;
            int wx = sqX + (int) Math.round(mainDirX * sign * (effectiveRadius * 0.78) + perpDirX * 10);
            int wz = sqZ + (int) Math.round(mainDirZ * sign * (effectiveRadius * 0.78) + perpDirZ * 10);
            tryPlaceLotNear(lots, occupiedBoxes, BuildingType.WATCHTOWER, "outskirts",
                    wx, wz, 7, 7, facingToward(wx, wz, sqX, sqZ),
                    gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 20, false);
        }

        // 4i. Watermill if water exists in the footprint
        if (hasWaterNearby && waterEdgeCell != null && tier.mixFor("watermill").max() > 0) {
            int millX = gridOriginX + waterEdgeCell[0] * GRID_STEP;
            int millZ = gridOriginZ + waterEdgeCell[1] * GRID_STEP;
            Direction toWater = facingToward(millX, millZ,
                    gridOriginX + waterEdgeCell[2] * GRID_STEP, gridOriginZ + waterEdgeCell[3] * GRID_STEP);
            tryPlaceLotNear(lots, occupiedBoxes, BuildingType.WATERMILL, "farms",
                    millX, millZ, 11, 9, toWater,
                    gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 12, true);
        }

        // 4j. Residential Quarter: varied Two-Storey Houses & Cottages along lanes and roads
        List<BlockPos> allLanes = new ArrayList<>();
        allLanes.addAll(resLanePoints);
        allLanes.addAll(roadAnchors);
        allLanes.addAll(shrineLanePoints);
        allLanes.addAll(craftLanePoints);

        int twoStoreyCount = tier.mixFor("two_storey_house").roll(rng);
        for (int i = 0; i < twoStoreyCount; i++) {
            int w = 9 + rng.nextInt(4);
            int d = 8 + rng.nextInt(3);
            tryPlaceAlongRoad(lots, occupiedBoxes, BuildingType.TWO_STOREY_HOUSE, "residential",
                    allLanes, sqX, sqZ, w, d, 24, effectiveRadius - 14,
                    gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
        }

        int cottageCount = tier.mixFor("cottage").roll(rng);
        for (int i = 0; i < cottageCount; i++) {
            int w = 7 + rng.nextInt(4);
            int d = 7 + rng.nextInt(3);
            tryPlaceAlongRoad(lots, occupiedBoxes, BuildingType.COTTAGE, "residential",
                    allLanes, sqX, sqZ, w, d, 26, effectiveRadius - 10,
                    gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
        }

        // 4k. Farmhouses with Barns near outer edge
        int farmHouseCount = tier.mixFor("farmhouse_barn").roll(rng);
        for (int i = 0; i < farmHouseCount; i++) {
            double ang = (i * 2.2) + 1.1;
            int fx = sqX + (int) Math.round(Math.cos(ang) * (effectiveRadius * 0.72));
            int fz = sqZ + (int) Math.round(Math.sin(ang) * (effectiveRadius * 0.72));
            tryPlaceLotNear(lots, occupiedBoxes, BuildingType.FARMHOUSE_BARN, "farms",
                    fx, fz, 13, 10, facingToward(fx, fz, sqX, sqZ),
                    gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 22, false);
        }

        // Fill up to tier.minBuildings with extra cozy cottages/townhouses if rough terrain skipped any
        int safety = 0;
        while (lots.size() < tier.minBuildings() && safety++ < 36) {
            int w = 7 + rng.nextInt(3);
            int d = 7 + rng.nextInt(3);
            BuildingType fillType = (safety % 3 == 0) ? BuildingType.TWO_STOREY_HOUSE : BuildingType.COTTAGE;
            if (tryPlaceAlongRoad(lots, occupiedBoxes, fillType, "residential",
                    allLanes, sqX, sqZ, w, d, 20, effectiveRadius - 6,
                    gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng) == null) {
                double ang = rng.nextDouble() * Math.PI * 2.0;
                double dist = 28 + rng.nextDouble() * (effectiveRadius - 36);
                int fx = sqX + (int) Math.round(Math.cos(ang) * dist);
                int fz = sqZ + (int) Math.round(Math.sin(ang) * dist);
                tryPlaceLotNear(lots, occupiedBoxes, fillType, "residential",
                        fx, fz, w, d, facingToward(fx, fz, sqX, sqZ),
                        gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 14, false);
            }
        }

        // 5. Terraced crop fields, orchards, and animal pens outside the houses
        List<SettlementPlan.FarmPatch> farms = new ArrayList<>();
        int farmAttempts = 0;
        for (int i = 0; i < 11 && farmAttempts < 60; farmAttempts++) {
            double ang = rng.nextDouble() * Math.PI * 2.0;
            double dist = effectiveRadius * (0.58 + rng.nextDouble() * 0.34);
            int fx = sqX + (int) Math.round(Math.cos(ang) * dist);
            int fz = sqZ + (int) Math.round(Math.sin(ang) * dist);
            int hw = 6 + rng.nextInt(4);
            int hd = 5 + rng.nextInt(4);
            if (!canReserveRect(occupiedBoxes, fx - hw - 1, fz - hd - 1, fx + hw + 1, fz + hd + 1)) continue;
            if (rectHitsWaterOrRoad(fx - hw, fz - hd, fx + hw, fz + hd,
                    gridOriginX, gridOriginZ, gridSize, water, tiles, mapOriginX, mapOriginZ, mapSize)) continue;
            int minH = Integer.MAX_VALUE, maxH = Integer.MIN_VALUE;
            for (int dz = -hd; dz <= hd; dz += 4) {
                for (int dx = -hw; dx <= hw; dx += 4) {
                    int h = heightAtGrid(fx + dx, fz + dz, gridOriginX, gridOriginZ, gridSize, heights);
                    minH = Math.min(minH, h);
                    maxH = Math.max(maxH, h);
                }
            }
            if (maxH - minH > 7) continue;

            byte kind;
            if (i < 6) kind = SettlementPlan.TILE_FARM;
            else if (i < 8) kind = SettlementPlan.TILE_ORCHARD;
            else kind = SettlementPlan.TILE_PEN;

            farms.add(new SettlementPlan.FarmPatch(fx, fz, hw, hd, kind, rng.nextInt(4)));
            occupiedBoxes.add(new int[]{fx - hw - 1, fz - hd - 1, fx + hw + 1, fz + hd + 1});
            for (int dz = -hd; dz <= hd; dz++) {
                for (int dx = -hw; dx <= hw; dx++) {
                    setTile(tiles, mapOriginX, mapOriginZ, mapSize, fx + dx, fz + dz, kind);
                }
            }
            i++;
        }

        // 6. Partial palisade and hedge arcs near road approaches (broken up organically — never a hard circle!)
        for (int arc = 0; arc < 5; arc++) {
            double startAng = arc * (Math.PI * 2.0 / 5.0) + (rng.nextDouble() * 0.45);
            double arcLen = 0.32 + rng.nextDouble() * 0.25;
            byte edgeKind = (arc % 2 == 0) ? SettlementPlan.TILE_PALISADE : SettlementPlan.TILE_HEDGE;
            double rEdge = effectiveRadius * (0.78 + rng.nextDouble() * 0.08);
            int steps = 28;
            for (int s = 0; s <= steps; s++) {
                double a = startAng + (arcLen * s / steps);
                int wx = sqX + (int) Math.round(Math.cos(a) * rEdge);
                int wz = sqZ + (int) Math.round(Math.sin(a) * rEdge);
                if (sampleWater(wx, wz, gridOriginX, gridOriginZ, gridSize, water)) continue;
                byte existing = getTile(tiles, mapOriginX, mapOriginZ, mapSize, wx, wz);
                if (existing == SettlementPlan.TILE_MAIN_ROAD || existing == SettlementPlan.TILE_LANE
                        || existing == SettlementPlan.TILE_BRIDGE || existing == SettlementPlan.TILE_APPROACH_ROAD) {
                    continue; // Leave clean road openings!
                }
                if (!canReserveRect(occupiedBoxes, wx - 1, wz - 1, wx + 1, wz + 1)) continue;
                setTile(tiles, mapOriginX, mapOriginZ, mapSize, wx, wz, edgeKind);
            }
        }

        // 7. Key square props, street lamps, benches, and distributed leisure perches
        BlockPos wellPos = new BlockPos(sqX - 8, heightAtGrid(sqX - 8, sqZ + 5, gridOriginX, gridOriginZ, gridSize, heights), sqZ + 5);
        BlockPos noticePos = new BlockPos(sqX + 7, heightAtGrid(sqX + 7, sqZ + 6, gridOriginX, gridOriginZ, gridSize, heights), sqZ + 6);

        List<BlockPos> lampSpots = new ArrayList<>();
        int[][] sqLamps = {{-9, -9}, {9, -9}, {-9, 9}, {9, 9}};
        for (int[] lp : sqLamps) {
            int lx = sqX + lp[0], lz = sqZ + lp[1];
            lampSpots.add(new BlockPos(lx, heightAtGrid(lx, lz, gridOriginX, gridOriginZ, gridSize, heights), lz));
        }
        for (int i = 0; i < roadAnchors.size(); i += 5) {
            BlockPos rp = roadAnchors.get(i);
            int lx = rp.getX() + 3;
            int lz = rp.getZ() + 2;
            if (getTile(tiles, mapOriginX, mapOriginZ, mapSize, lx, lz) == SettlementPlan.TILE_NONE
                    && canReserveRect(occupiedBoxes, lx, lz, lx, lz)
                    && !sampleWater(lx, lz, gridOriginX, gridOriginZ, gridSize, water)) {
                lampSpots.add(new BlockPos(lx, heightAtGrid(lx, lz, gridOriginX, gridOriginZ, gridSize, heights), lz));
            }
        }

        List<BlockPos> benchSpots = new ArrayList<>();
        int[][] sqBenches = {{-5, 8}, {5, -8}, {-8, -2}, {8, 2}};
        for (int[] bp : sqBenches) {
            int bx = sqX + bp[0], bz = sqZ + bp[1];
            benchSpots.add(new BlockPos(bx, heightAtGrid(bx, bz, gridOriginX, gridOriginZ, gridSize, heights), bz));
        }

        List<BlockPos> leisureSpots = new ArrayList<>();
        if (innLot != null) {
            leisureSpots.add(innLot.toWorld(innLot.width() / 2, 1, innLot.depth() / 2));
        }
        leisureSpots.add(squareCenter.above());
        leisureSpots.add(wellPos.above());
        for (BlockPos b : benchSpots) leisureSpots.add(b.above());
        SettlementPlan.BuildingLot shrineLot = lots.stream().filter(l -> l.type() == BuildingType.SHRINE).findFirst().orElse(null);
        if (shrineLot != null) leisureSpots.add(shrineLot.frontDoorOutside());
        if (hasWaterNearby && waterEdgeCell != null) {
            int rx = gridOriginX + waterEdgeCell[0] * GRID_STEP;
            int rz = gridOriginZ + waterEdgeCell[1] * GRID_STEP;
            leisureSpots.add(new BlockPos(rx, heightAtGrid(rx, rz, gridOriginX, gridOriginZ, gridSize, heights) + 1, rz));
        }

        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
        SettlementPlan plan = new SettlementPlan(
                seed, tier.tier(), tier.id(), paletteId,
                squareCenter, effectiveRadius,
                gridOriginX, gridOriginZ, gridSize, GRID_STEP,
                heights, water,
                mapOriginX, mapOriginZ, mapSize, tiles,
                lots, farms, lampSpots, benchSpots, leisureSpots,
                wellPos, noticePos, cartYardCenter,
                bestSqScore, hasWaterNearby, elapsedMs
        );
        PLAN_CACHE.put(key, plan);
        return plan;
    }

    // ------------------------------------------------------------------ pathfinding & placement helpers

    private static List<int[]> findOrganicPath(int sx, int sz, int tx, int tz, int gridSize,
                                               int[] heights, boolean[] water, int[] slopes) {
        int n = gridSize * gridSize;
        double[] dist = new double[n];
        int[] prev = new int[n];
        Arrays.fill(dist, Double.MAX_VALUE);
        Arrays.fill(prev, -1);

        int startIdx = sz * gridSize + sx;
        int goalIdx = tz * gridSize + tx;
        dist[startIdx] = 0.0;

        PriorityQueue<double[]> pq = new PriorityQueue<>(Comparator.comparingDouble(a -> a[1]));
        pq.add(new double[]{startIdx, Math.hypot(tx - sx, tz - sz)});

        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}};
        int expansions = 0;

        while (!pq.isEmpty() && expansions++ < n * 2) {
            double[] cur = pq.poll();
            int u = (int) cur[0];
            if (u == goalIdx) break;
            int ux = u % gridSize;
            int uz = u / gridSize;
            double du = dist[u];

            for (int[] d : dirs) {
                int vx = ux + d[0];
                int vz = uz + d[1];
                if (vx < 1 || vz < 1 || vx >= gridSize - 1 || vz >= gridSize - 1) continue;
                int v = vz * gridSize + vx;
                int dh = Math.abs(heights[v] - heights[u]);
                double stepLen = (d[0] != 0 && d[1] != 0) ? 1.414 : 1.0;
                double slopePen = dh * dh * 2.8 + (dh > 4 ? 120.0 : 0.0);
                double waterPen = water[v] ? 16.0 : 0.0;
                double cliffPen = slopes[v] > 6 ? 80.0 : 0.0;
                // Gentle lateral wobble so roads bend naturally rather than hugging exact diagonals
                double wobble = 0.35 * Math.sin(vx * 0.45 + vz * 0.31);
                double nd = du + stepLen + slopePen + waterPen + cliffPen + Math.abs(wobble);
                if (nd < dist[v]) {
                    dist[v] = nd;
                    prev[v] = u;
                    double h = Math.hypot(tx - vx, tz - vz);
                    pq.add(new double[]{v, nd + h * 1.15});
                }
            }
        }

        List<int[]> path = new ArrayList<>();
        int cur = goalIdx;
        if (prev[cur] == -1 && cur != startIdx) {
            // Direct fallback line if completely blocked by cliffs
            path.add(new int[]{sx, sz});
            path.add(new int[]{tx, tz});
            return path;
        }
        while (cur != -1) {
            path.add(new int[]{cur % gridSize, cur / gridSize});
            cur = prev[cur];
        }
        Collections.reverse(path);
        return path;
    }

    private static void paintPath(byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize,
                                  List<int[]> gridPath, int gridOriginX, int gridOriginZ, int gridSize,
                                  boolean[] water, int sqX, int sqZ, int effectiveRadius,
                                  int halfWidth, boolean isMainRoad, List<BlockPos> outAnchors, int[] heights) {
        for (int i = 0; i < gridPath.size() - 1; i++) {
            int x0 = gridOriginX + gridPath.get(i)[0] * GRID_STEP;
            int z0 = gridOriginZ + gridPath.get(i)[1] * GRID_STEP;
            int x1 = gridOriginX + gridPath.get(i + 1)[0] * GRID_STEP;
            int z1 = gridOriginZ + gridPath.get(i + 1)[1] * GRID_STEP;
            int steps = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
            if (steps == 0) continue;

            if (i % 2 == 0) {
                int y = heightAtGrid(x0, z0, gridOriginX, gridOriginZ, gridSize, heights);
                if (!sampleWater(x0, z0, gridOriginX, gridOriginZ, gridSize, water)) {
                    outAnchors.add(new BlockPos(x0, y, z0));
                }
            }

            for (int s = 0; s <= steps; s++) {
                int wx = x0 + (x1 - x0) * s / steps;
                int wz = z0 + (z1 - z0) * s / steps;
                double distFromSq = Math.hypot(wx - sqX, wz - sqZ);
                boolean approach = isMainRoad && distFromSq > effectiveRadius - 6;
                boolean onWater = sampleWater(wx, wz, gridOriginX, gridOriginZ, gridSize, water);
                int r = approach ? Math.max(1, halfWidth - 1) : halfWidth;

                for (int dz = -r; dz <= r; dz++) {
                    for (int dx = -r; dx <= r; dx++) {
                        if (dx * dx + dz * dz > r * r + 1) continue;
                        int px = wx + dx;
                        int pz = wz + dz;
                        byte existing = getTile(tiles, mapOriginX, mapOriginZ, mapSize, px, pz);
                        if (existing == SettlementPlan.TILE_SQUARE) continue;
                        byte paint;
                        if (onWater || sampleWater(px, pz, gridOriginX, gridOriginZ, gridSize, water)) {
                            paint = SettlementPlan.TILE_BRIDGE;
                        } else if (approach) {
                            paint = SettlementPlan.TILE_APPROACH_ROAD;
                        } else if (isMainRoad) {
                            paint = SettlementPlan.TILE_MAIN_ROAD;
                        } else {
                            paint = existing == SettlementPlan.TILE_MAIN_ROAD
                                    ? SettlementPlan.TILE_MAIN_ROAD : SettlementPlan.TILE_LANE;
                        }
                        setTile(tiles, mapOriginX, mapOriginZ, mapSize, px, pz, paint);
                    }
                }
            }
        }
    }

    private static SettlementPlan.BuildingLot tryPlaceAlongRoad(
            List<SettlementPlan.BuildingLot> lots, List<int[]> occupied,
            BuildingType type, String district,
            List<BlockPos> roadPoints, int prefX, int prefZ,
            int w, int d, int minDistFromSq, int maxDistFromSq,
            int gridOriginX, int gridOriginZ, int gridSize, int[] heights, boolean[] water,
            byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize, RandomSource rng) {
        if (roadPoints.isEmpty()) return null;
        long jitterSalt = rng.nextLong();
        List<BlockPos> candidates = new ArrayList<>(roadPoints);
        candidates.sort(Comparator.comparingDouble(p -> {
            double dp = Math.hypot(p.getX() - prefX, p.getZ() - prefZ);
            long h = (p.asLong() * 0x9E3779B97F4A7C15L) ^ jitterSalt;
            double jitter = ((h >>> 40) & 0xFFFFFFL) / (double) 0x1000000L * 24.0;
            return dp + jitter;
        }));

        int offsetDist = Math.max(w, d) / 2 + 5;
        Direction[] sides = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        for (BlockPos rp : candidates) {
            double dist = Math.hypot(rp.getX() - (mapOriginX + mapSize / 2), rp.getZ() - (mapOriginZ + mapSize / 2));
            if (dist < minDistFromSq || dist > maxDistFromSq) continue;
            int startSide = rng.nextInt(4);
            for (int si = 0; si < 4; si++) {
                Direction out = sides[(startSide + si) % 4];
                int cx = rp.getX() + out.getStepX() * offsetDist;
                int cz = rp.getZ() + out.getStepZ() * offsetDist;
                Direction facingRoad = out.getOpposite();
                SettlementPlan.BuildingLot lot = tryCommitLot(
                        lots, occupied, type, district, cx, cz, w, d, facingRoad,
                        gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, false);
                if (lot != null) return lot;
            }
        }
        return null;
    }

    private static SettlementPlan.BuildingLot tryPlaceLotNear(
            List<SettlementPlan.BuildingLot> lots, List<int[]> occupied,
            BuildingType type, String district,
            int targetX, int targetZ, int w, int d, Direction facing,
            int gridOriginX, int gridOriginZ, int gridSize, int[] heights, boolean[] water,
            byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize, RandomSource rng,
            int searchRadius, boolean allowSquareOverlap) {
        for (int r = 0; r <= searchRadius; r += 3) {
            int steps = r == 0 ? 1 : 12;
            for (int s = 0; s < steps; s++) {
                double a = (Math.PI * 2.0 * s) / steps;
                int cx = targetX + (int) Math.round(Math.cos(a) * r);
                int cz = targetZ + (int) Math.round(Math.sin(a) * r);
                SettlementPlan.BuildingLot lot = tryCommitLot(
                        lots, occupied, type, district, cx, cz, w, d, facing,
                        gridOriginX, gridOriginZ, gridSize, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, allowSquareOverlap);
                if (lot != null) return lot;
            }
        }
        return null;
    }

    private static SettlementPlan.BuildingLot tryCommitLot(
            List<SettlementPlan.BuildingLot> lots, List<int[]> occupied,
            BuildingType type, String district,
            int cx, int cz, int w, int d, Direction facing,
            int gridOriginX, int gridOriginZ, int gridSize, int[] heights, boolean[] water,
            byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize, RandomSource rng,
            boolean allowSquareOverlap) {
        int halfX = (facing.getAxis() == Direction.Axis.Z ? w : d) / 2;
        int halfZ = (facing.getAxis() == Direction.Axis.Z ? d : w) / 2;
        int minX = cx - halfX;
        int maxX = cx + halfX;
        int minZ = cz - halfZ;
        int maxZ = cz + halfZ;

        if (minX < mapOriginX + 6 || maxX >= mapOriginX + mapSize - 6
                || minZ < mapOriginZ + 6 || maxZ >= mapOriginZ + mapSize - 6) {
            return null;
        }
        // Check overlap with existing buildings (2-block breathing gap so roofs/yards don't collide)
        if (!canReserveRect(occupied, minX - 2, minZ - 2, maxX + 2, maxZ + 2)) {
            return null;
        }
        // Never build on water, roads, or bridges (except market stalls/Association touching square edge)
        boolean allowWaterEdge = (type == BuildingType.WATERMILL);
        int waterCorners = 0;
        for (int z = minZ; z <= maxZ; z += 2) {
            for (int x = minX; x <= maxX; x += 2) {
                if (sampleWater(x, z, gridOriginX, gridOriginZ, gridSize, water)) {
                    waterCorners++;
                    if (!allowWaterEdge || waterCorners > 4) return null;
                }
                byte t = getTile(tiles, mapOriginX, mapOriginZ, mapSize, x, z);
                if (t == SettlementPlan.TILE_MAIN_ROAD || t == SettlementPlan.TILE_LANE || t == SettlementPlan.TILE_BRIDGE) {
                    return null;
                }
                if (!allowSquareOverlap && t == SettlementPlan.TILE_SQUARE) {
                    return null;
                }
            }
        }

        // Check slope across the 4 corners + center (skip cliffs & ravines!)
        int hCenter = heightAtGrid(cx, cz, gridOriginX, gridOriginZ, gridSize, heights);
        int hNW = heightAtGrid(minX, minZ, gridOriginX, gridOriginZ, gridSize, heights);
        int hNE = heightAtGrid(maxX, minZ, gridOriginX, gridOriginZ, gridSize, heights);
        int hSW = heightAtGrid(minX, maxZ, gridOriginX, gridOriginZ, gridSize, heights);
        int hSE = heightAtGrid(maxX, maxZ, gridOriginX, gridOriginZ, gridSize, heights);
        int[] hs = {hCenter, hNW, hNE, hSW, hSE};
        Arrays.sort(hs);
        int delta = hs[4] - hs[0];
        int maxAllowedSlope = (type == BuildingType.ASSOCIATION_OFFICE || type == BuildingType.INN_TAVERN) ? 6 : 5;
        if (delta > maxAllowedSlope) return null;
        if (hs[2] < TownRules.MIN_SURFACE_Y || hs[2] > TownRules.MAX_SURFACE_Y + 34) return null;

        int floorY = hs[2]; // Median height -> natural stepped foundation downhill, minimal retaining wall uphill!
        SettlementPlan.BuildingLot lot = new SettlementPlan.BuildingLot(
                lots.size(), type, district, cx, floorY, cz, w, d, facing, rng.nextLong());
        lots.add(lot);
        occupied.add(new int[]{minX, minZ, maxX, maxZ});
        return lot;
    }

    private static SettlementPlan.BuildingLot forcePlaceLot(
            List<SettlementPlan.BuildingLot> lots, List<int[]> occupied,
            BuildingType type, String district,
            int cx, int cz, int w, int d, Direction facing,
            int gridOriginX, int gridOriginZ, int gridSize, int[] heights, RandomSource rng) {
        int floorY = Math.max(TownRules.MIN_SURFACE_Y, heightAtGrid(cx, cz, gridOriginX, gridOriginZ, gridSize, heights));
        int halfX = (facing.getAxis() == Direction.Axis.Z ? w : d) / 2;
        int halfZ = (facing.getAxis() == Direction.Axis.Z ? d : w) / 2;
        SettlementPlan.BuildingLot lot = new SettlementPlan.BuildingLot(
                lots.size(), type, district, cx, floorY, cz, w, d, facing, rng.nextLong());
        lots.add(lot);
        occupied.add(new int[]{cx - halfX, cz - halfZ, cx + halfX, cz + halfZ});
        return lot;
    }

    private static boolean canReserveRect(List<int[]> occupied, int minX, int minZ, int maxX, int maxZ) {
        for (int[] b : occupied) {
            if (minX <= b[2] && maxX >= b[0] && minZ <= b[3] && maxZ >= b[1]) return false;
        }
        return true;
    }

    private static boolean rectHitsWaterOrRoad(int minX, int minZ, int maxX, int maxZ,
                                               int gridOriginX, int gridOriginZ, int gridSize, boolean[] water,
                                               byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize) {
        for (int z = minZ; z <= maxZ; z += 2) {
            for (int x = minX; x <= maxX; x += 2) {
                if (sampleWater(x, z, gridOriginX, gridOriginZ, gridSize, water)) return true;
                byte t = getTile(tiles, mapOriginX, mapOriginZ, mapSize, x, z);
                if (t != SettlementPlan.TILE_NONE) return true;
            }
        }
        return false;
    }

    private static int[] nearestDryCell(int gx, int gz, int gridSize, boolean[] water, int[] slopes, int maxR) {
        for (int r = 0; r <= maxR; r++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int dx = -r; dx <= r; dx++) {
                    int x = clampGrid(gx + dx, gridSize);
                    int z = clampGrid(gz + dz, gridSize);
                    int idx = z * gridSize + x;
                    if (!water[idx] && slopes[idx] <= 4) return new int[]{x, z};
                }
            }
        }
        return new int[]{clampGrid(gx, gridSize), clampGrid(gz, gridSize)};
    }

    private static int[] findWaterEdgeCell(int sqGx, int sqGz, int gridSize, int effectiveRadius,
                                           boolean[] water, int[] slopes) {
        int[] best = null;
        double bestDist = Double.MAX_VALUE;
        for (int gz = 3; gz < gridSize - 3; gz++) {
            for (int gx = 3; gx < gridSize - 3; gx++) {
                int idx = gz * gridSize + gx;
                if (water[idx] || slopes[idx] > 4) continue;
                double d = Math.hypot((gx - sqGx) * GRID_STEP, (gz - sqGz) * GRID_STEP);
                if (d < 28 || d > effectiveRadius * 0.88) continue;
                int[][] nbrs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                for (int[] nb : nbrs) {
                    int wx = gx + nb[0], wz = gz + nb[1];
                    if (water[wz * gridSize + wx] && d < bestDist) {
                        bestDist = d;
                        best = new int[]{gx, gz, wx, wz};
                    }
                }
            }
        }
        return best;
    }

    private static Direction facingToward(int fromX, int fromZ, int toX, int toZ) {
        int dx = toX - fromX;
        int dz = toZ - fromZ;
        if (Math.abs(dx) >= Math.abs(dz)) {
            return dx >= 0 ? Direction.EAST : Direction.WEST;
        }
        return dz >= 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private static int clampGrid(int v, int gridSize) {
        return Math.max(2, Math.min(gridSize - 3, v));
    }

    private static int heightAtGrid(int wx, int wz, int gridOriginX, int gridOriginZ, int gridSize, int[] heights) {
        double fx = (wx - gridOriginX) / (double) GRID_STEP;
        double fz = (wz - gridOriginZ) / (double) GRID_STEP;
        int ix = Math.max(0, Math.min(gridSize - 2, (int) Math.floor(fx)));
        int iz = Math.max(0, Math.min(gridSize - 2, (int) Math.floor(fz)));
        double tx = Math.max(0.0, Math.min(1.0, fx - ix));
        double tz = Math.max(0.0, Math.min(1.0, fz - iz));
        int h00 = heights[iz * gridSize + ix];
        int h10 = heights[iz * gridSize + (ix + 1)];
        int h01 = heights[(iz + 1) * gridSize + ix];
        int h11 = heights[(iz + 1) * gridSize + (ix + 1)];
        double top = h00 + (h10 - h00) * tx;
        double bot = h01 + (h11 - h01) * tx;
        return (int) Math.round(top + (bot - top) * tz);
    }

    private static boolean sampleWater(int wx, int wz, int gridOriginX, int gridOriginZ, int gridSize, boolean[] water) {
        int ix = Math.max(0, Math.min(gridSize - 1, Math.round((float) (wx - gridOriginX) / GRID_STEP)));
        int iz = Math.max(0, Math.min(gridSize - 1, Math.round((float) (wz - gridOriginZ) / GRID_STEP)));
        return water[iz * gridSize + ix];
    }

    private static void setTile(byte[] tiles, int originX, int originZ, int size, int wx, int wz, byte val) {
        int lx = wx - originX;
        int lz = wz - originZ;
        if (lx >= 0 && lz >= 0 && lx < size && lz < size) {
            tiles[lz * size + lx] = val;
        }
    }

    private static byte getTile(byte[] tiles, int originX, int originZ, int size, int wx, int wz) {
        int lx = wx - originX;
        int lz = wz - originZ;
        if (lx < 0 || lz < 0 || lx >= size || lz >= size) return SettlementPlan.TILE_NONE;
        return tiles[lz * size + lx];
    }
}
