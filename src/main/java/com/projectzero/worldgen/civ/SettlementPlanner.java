package com.projectzero.worldgen.civ;

import com.projectzero.ProjectZero;
import com.projectzero.worldgen.civ.building.BuildingType;
import com.projectzero.worldgen.civ.building.OldTownHouses;
import com.projectzero.worldgen.town.FrontierTownStructure;
import com.projectzero.worldgen.town.TownRules;
import com.projectzero.worldgen.continent.Continent;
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
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Terrain-aware organic settlement planner for Civilization Tiers 1–4 (DESIGN-DOCUMENT.md §16a, §16f, §16i).
 *
 * <p>Samples heights and water strictly from {@link ChunkGenerator} (zero chunk loading during
 * structure placement), routes slope-limited organic trade roads &amp; bridges, traces terrain-hugging
 * stone walls (stopping at water/cliffs) for Tiers 2–4, places named districts, river ports, keeps,
 * and reserved station/subway/airport lots, enforces contour-fit lot placement so no bare piers tower
 * above ~3 blocks, and caches the resulting {@link SettlementPlan}.
 */
public final class SettlementPlanner {
    private SettlementPlanner() {}

    public static final int GRID_STEP = 4;
    private static final int SEA_LEVEL = 63;

    /** Adaptive sampling stride so Tiers 2–4 plan in roughly the same time budget as Tier 1. */
    private static int gridStepForTier(int tier) {
        return switch (tier) {
            case 2 -> 6;
            case 3 -> 8;
            case 4 -> 12;
            default -> GRID_STEP;
        };
    }

    /** Abstraction over Minecraft's ChunkGenerator so planning works during worldgen, live, and offline tests. */
    public interface TerrainSampler {
        int surfaceY(int x, int z);
        int oceanFloorY(int x, int z);
        String paletteIdAt(int x, int z);
        boolean isAllowedBiome(int x, int z);

        /** The land's height within a few blocks, where a quicker answer than {@link #oceanFloorY} will do. */
        default double roughGround(int x, int z) {
            return oceanFloorY(x, z);
        }

        default boolean isWater(int x, int z) {
            int surf = surfaceY(x, z);
            if (surf > SEA_LEVEL) return false;
            int floor = oceanFloorY(x, z);
            return floor < surf;
        }
    }

    public static TerrainSampler fromGenerator(ChunkGenerator gen, LevelHeightAccessor heightAccessor, RandomState rs) {
        return new TerrainSampler() {
            // computePlan samples on parallel ForkJoin threads, so per-sampler caches must be thread-safe.
            private final ConcurrentHashMap<Long, Integer> surfaceCache = new ConcurrentHashMap<>(512);
            private final ConcurrentHashMap<Long, Integer> floorCache = new ConcurrentHashMap<>(128);

            private final com.projectzero.transport.SeaLanes.Ground rough =
                    com.projectzero.worldgen.continent.Continent.of(gen) == com.projectzero.worldgen.continent.Continent.FOURTH
                            ? com.projectzero.transport.SeaLanes.ground(rs) : null;

            @Override
            public double roughGround(int x, int z) {
                return rough == null ? oceanFloorY(x, z) : rough.at(x, z);
            }

            private long key(int x, int z) {
                return (((long) x) << 32) ^ (z & 0xFFFFFFFFL);
            }

            @Override
            public int surfaceY(int x, int z) {
                long k = key(x, z);
                Integer cached = surfaceCache.get(k);
                if (cached != null) return cached;
                int v = com.projectzero.worldgen.GroundHeights.top(gen, x, z, Heightmap.Types.WORLD_SURFACE_WG, heightAccessor, rs);
                if (surfaceCache.size() < 4096) surfaceCache.put(k, v);
                return v;
            }

            @Override
            public int oceanFloorY(int x, int z) {
                long k = key(x, z);
                Integer cached = floorCache.get(k);
                if (cached != null) return cached;
                int v = com.projectzero.worldgen.GroundHeights.top(gen, x, z, Heightmap.Types.OCEAN_FLOOR_WG, heightAccessor, rs);
                if (floorCache.size() < 2048) floorCache.put(k, v);
                return v;
            }

            @Override
            public String paletteIdAt(int x, int z) {
                // Overworld surface biomes are 2D at surface elevation; sample at y=68 to avoid a NoiseChunk allocation.
                Holder<Biome> b = gen.getBiomeSource().getNoiseBiome(
                        QuartPos.fromBlock(x), QuartPos.fromBlock(68), QuartPos.fromBlock(z), rs.sampler());
                return BiomeCivPalette.idForBiome(b);
            }

            @Override
            public boolean isAllowedBiome(int x, int z) {
                // The biome at the ground itself. Biomes are 3D: sampling a fixed y=68 hit cave biomes (lush caves,
                // deep dark, dripstone) under raised land and rejected most hill country, and on high ground it could
                // read a different surface biome (owner playtest 2026-12-18: Alderbrook stood among tsingy needles).
                int surf = Math.max(surfaceY(x, z), SEA_LEVEL);
                Holder<Biome> top = gen.getBiomeSource().getNoiseBiome(
                        QuartPos.fromBlock(x), QuartPos.fromBlock(surf + 1), QuartPos.fromBlock(z), rs.sampler());
                return FrontierTownStructure.isAllowedTemperateBiome(top);
            }
        };
    }

    private record CacheKey(int tier, int ax, int az, long seed) {}

    private static final int MAX_CACHED_PLANS = 48;
    private static final ConcurrentHashMap<CacheKey, CompletableFuture<SettlementPlan>> PLAN_CACHE =
            new ConcurrentHashMap<>(64);
    private static final Deque<CacheKey> CACHE_ORDER = new ArrayDeque<>(64);

    public static void clearCache() {
        PLAN_CACHE.clear();
        synchronized (CACHE_ORDER) {
            CACHE_ORDER.clear();
        }
        CivilizationStructure.clearSiteCache();
    }

    /** Returns the already-cached plan for this exact site without planning on the caller's thread, or null. */
    public static @Nullable SettlementPlan getCachedPlan(int tier, int ax, int az, long seed) {
        CompletableFuture<SettlementPlan> f = PLAN_CACHE.get(new CacheKey(tier, ax, az, seed));
        if (f == null || !f.isDone() || f.isCompletedExceptionally()) return null;
        return f.getNow(null);
    }

    /** Returns any already-cached plan whose full bounds contain (x, z), or null (zero generation cost). */
    public static @Nullable SettlementPlan findCachedPlanCovering(Continent continent, int x, int z) {
        for (CompletableFuture<SettlementPlan> f : PLAN_CACHE.values()) {
            if (!f.isDone() || f.isCompletedExceptionally()) continue;
            SettlementPlan plan = f.getNow(null);
            if (plan == null || plan.continent != continent.number()) continue;
            var b = plan.fullBounds();
            if (x >= b.minX() && x <= b.maxX() && z >= b.minZ() && z <= b.maxZ()) {
                return plan;
            }
        }
        return null;
    }

    private static void recordCacheKey(CacheKey key) {
        synchronized (CACHE_ORDER) {
            CACHE_ORDER.remove(key);
            CACHE_ORDER.addLast(key);
            while (CACHE_ORDER.size() > MAX_CACHED_PLANS) {
                CacheKey oldest = CACHE_ORDER.pollFirst();
                if (oldest != null) {
                    CompletableFuture<SettlementPlan> f = PLAN_CACHE.get(oldest);
                    if (f != null && f.isDone()) {
                        PLAN_CACHE.remove(oldest, f);
                    }
                }
            }
        }
    }

    /**
     * Fast site suitability score (lower is better; >= 10000 means unsuitable).
     * Prefers gentle land, dry center, allowed temperate biomes, and a river or lake edge nearby.
     */
    public record SiteScore(double score, boolean suitable, boolean hasWaterNearby, int centerY, double avgSlope) {}

    public static SiteScore scoreSite(TerrainSampler sampler, int cx, int cz, int radius) {
        if (!sampler.isAllowedBiome(cx, cz)) {
            return new SiteScore(40000.0, false, false, 64, 99.0);
        }
        int cy = sampler.surfaceY(cx, cz);
        if (cy < TownRules.MIN_SURFACE_Y || cy > TownRules.MAX_SURFACE_Y) {
            return new SiteScore(50000.0, false, false, cy, 99.0);
        }
        if (sampler.isWater(cx, cz)) {
            return new SiteScore(40000.0, false, false, cy, 99.0);
        }

        int dryBuildable = 0;
        int totalSamples = 0;
        int waterEdgeCount = 0;
        int deepWaterCount = 0;
        int disallowedBiomes = 0;
        int outerDisallowed = 0;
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
                if (!sampler.isAllowedBiome(wx, wz)) {
                    // Inner half decides suitability; the outskirts still cost score so a town isn't ringed by
                    // tsingy or peaks it can't blend into.
                    if (Math.abs(dx) <= radius / 2 && Math.abs(dz) <= radius / 2) disallowedBiomes++;
                    else outerDisallowed++;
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
                + outerDisallowed * 45.0
                + Math.max(0, maxDelta - 14) * 3.5
                - (hasWater ? 24.0 : 0.0);
        return new SiteScore(score, suitable, hasWater, cy, avgSlope);
    }

    /**
     * Walkable routes out (of {@link #ESCAPE_DIRECTIONS}) the spawn town needs, spread round at least a quarter turn.
     * The spawn town once sat in a cliff-walled valley whose only way on was a dead-end rail tunnel (owner playtest
     * 2026-12-19). Only the spawn search enforces it: a probe of seed 42 found most land within 1,600 blocks has
     * fewer, so worldgen towns would mostly vanish under a hard rule.
     */
    public static final int MIN_ESCAPES = 3;
    private static final int ESCAPE_DIRECTIONS = 16;
    /** Blocks walked per probe step and the most the ground may rise or fall in one (1 in 1: a stepped hill a player can jump up). */
    private static final int ESCAPE_STEP = 4;
    private static final int ESCAPE_MAX_RISE = 4;

    /**
     * Counts directions in which a player can walk from the town centre out past its edge ({@code radius} + 64)
     * without meeting a cliff, wiggling up to 35 degrees either side of the heading to follow the easiest ground.
     * Water counts as passable (a player swims). Stops as soon as {@link #MIN_ESCAPES} routes spread round at least
     * 90 degrees are found (three paths out the same gap are one way out, and count as one short of the minimum).
     */
    public static int walkableEscapes(TerrainSampler sampler, int cx, int cz, int radius) {
        int outTo = radius + 64;
        // Spread-out order (0, 120, 240 degrees first, then the gaps) so a good site proves itself in a few rays.
        int[] order = {0, 5, 11, 3, 8, 13, 1, 6, 10, 14, 2, 7, 12, 4, 9, 15};
        List<Double> ok = new ArrayList<>();
        for (int i = 0; i < order.length; i++) {
            double heading = Math.PI * 2.0 * order[i] / ESCAPE_DIRECTIONS;
            if (walkOut(sampler, cx, cz, heading, outTo)) {
                ok.add(heading);
                if (ok.size() >= MIN_ESCAPES && spread(ok) >= Math.PI / 2 - 1e-6) return ok.size();
            }
            // Not enough rays left to reach the minimum: stop early.
            if (ok.size() + (order.length - 1 - i) < MIN_ESCAPES) break;
        }
        if (ok.size() >= MIN_ESCAPES && spread(ok) < Math.PI / 2 - 1e-6) return MIN_ESCAPES - 1;
        return ok.size();
    }

    private static double spread(List<Double> headings) {
        double best = 0;
        for (double a : headings) {
            for (double b : headings) {
                double d = Math.abs(a - b);
                best = Math.max(best, Math.min(d, Math.PI * 2 - d));
            }
        }
        return best;
    }

    private static boolean walkOut(TerrainSampler sampler, int cx, int cz, double heading, int outTo) {
        double x = cx, z = cz, dir = heading;
        int h = sampler.surfaceY(cx, cz);
        double travelled = 0;
        int guard = 0;
        while (travelled < outTo && guard++ < 200) {
            double bestDir = Double.NaN;
            int bestRise = Integer.MAX_VALUE, bestH = h;
            boolean bestWet = false;
            for (double turn : new double[]{0.0, 0.45, -0.45}) {
                double nd = dir + turn;
                // Never wander more than 35 degrees off the heading, or the route curls back into the valley.
                double off = Math.atan2(Math.sin(nd - heading), Math.cos(nd - heading));
                if (Math.abs(off) > 0.62) continue;
                if (turn != 0.0 && bestRise <= 1) break;   // straight on is easy enough: skip the side probes
                int nx = (int) Math.round(x + Math.cos(nd) * ESCAPE_STEP);
                int nz = (int) Math.round(z + Math.sin(nd) * ESCAPE_STEP);
                boolean wet = sampler.isWater(nx, nz);
                int nh = sampler.surfaceY(nx, nz);
                int rise = wet ? 0 : Math.abs(nh - h);
                if (rise < bestRise) {
                    bestRise = rise;
                    bestDir = nd;
                    bestH = nh;
                    bestWet = wet;
                }
            }
            if (Double.isNaN(bestDir) || bestRise > ESCAPE_MAX_RISE) return false;
            dir = bestDir;
            x += Math.cos(dir) * ESCAPE_STEP;
            z += Math.sin(dir) * ESCAPE_STEP;
            h = bestWet ? Math.max(bestH, SEA_LEVEL) : bestH;
            travelled = Math.hypot(x - cx, z - cz);
        }
        return travelled >= outTo;
    }

    /** Plans a complete settlement deterministically for any tier 1–4 and caches the result single-flight. */
    public static SettlementPlan plan(TerrainSampler sampler, int anchorX, int anchorZ, long seed, CivilizationTier tier) {
        CacheKey key = new CacheKey(tier.tier(), anchorX, anchorZ, seed);
        CompletableFuture<SettlementPlan> existing = PLAN_CACHE.get(key);
        if (existing != null) {
            return existing.join();
        }
        CompletableFuture<SettlementPlan> created = new CompletableFuture<>();
        CompletableFuture<SettlementPlan> raced = PLAN_CACHE.putIfAbsent(key, created);
        if (raced != null) {
            return raced.join();
        }
        try {
            SettlementPlan built = computePlan(sampler, anchorX, anchorZ, seed, tier);
            created.complete(built);
            recordCacheKey(key);
            return built;
        } catch (Throwable t) {
            PLAN_CACHE.remove(key, created);
            created.completeExceptionally(t);
            throw t;
        }
    }

    private static SettlementPlan computePlan(TerrainSampler sampler, int anchorX, int anchorZ, long seed, CivilizationTier tier) {

        long startNs = System.nanoTime();
        RandomSource rng = RandomSource.create(seed ^ 0x5E771E01L);
        int tierNum = tier.tier();
        // The look (tier.modern) is separate from the size and services (tierNum): the second continent's small towns
        // are modern too (DESIGN-DOCUMENT §36). lowRise = a modern town below city size, bigCity = Tier 3-4 in any look.
        boolean modern = tier.modern(), lowRise = modern && tierNum < 3, bigCity = tierNum >= 3;
        // The first continent's cities are stone and timber (§36c), but as big and as dense as the modern ones, so they
        // share the street grid, the unbroken frontage, the lamps and the arches.
        boolean kingdom = bigCity && !modern, dense = modern || bigCity;
        int step = gridStepForTier(tierNum);

        int targetRadius = tier.targetRadius(rng);
        int effectiveRadius = tier.implemented() ? targetRadius : Math.min(targetRadius, 150);

        // Tier 4 reserves room beyond the outer walls for the graded airport strip
        // and Tier 3 room for a station when the streets leave none inside.
        int extraMargin = tierNum >= 4 ? 132 : tier.continent() == 4 && tierNum > 1 ? 104 : tierNum == 3 ? tier.continent() == 3 ? 104 : 72 : 28; // §36f: airship docks
        int canvasHalf = effectiveRadius + extraMargin;
        int gridOriginX = anchorX - canvasHalf;
        int gridOriginZ = anchorZ - canvasHalf;
        int gridSize = (canvasHalf * 2) / step + 2;

        int[] heights = new int[gridSize * gridSize];
        boolean[] water = new boolean[gridSize * gridSize];
        int buildableCells = 0;
        int waterCells = 0;

        final int fGridSize = gridSize, fOriginX = gridOriginX, fOriginZ = gridOriginZ, fStep = step;
        java.util.stream.IntStream.range(0, gridSize).parallel().forEach(gz -> {
            int wz = fOriginZ + gz * fStep;
            for (int gx = 0; gx < fGridSize; gx++) {
                int wx = fOriginX + gx * fStep;
                int idx = gz * fGridSize + gx;
                int sy = sampler.surfaceY(wx, wz);
                boolean isW = sy <= SEA_LEVEL && sampler.oceanFloorY(wx, wz) < sy;
                heights[idx] = sy;
                water[idx] = isW;
            }
        });
        for (boolean w : water) if (w) waterCells++;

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
                if (!water[idx] && s <= Math.max(4, step) && h >= TownRules.MIN_SURFACE_Y && h <= TownRules.MAX_SURFACE_Y + 32) {
                    buildableCells++;
                }
            }
        }

        // Adapt planned radius if terrain is rougher so we never force buildings onto cliffs or lakes.
        double buildableRatio = (double) buildableCells / (gridSize * gridSize);
        int minRadForTier = switch (tierNum) {
            case 2 -> 115;
            case 3 -> 175;
            case 4 -> 300;
            default -> 76;
        };
        if (buildableRatio < 0.45) {
            effectiveRadius = Math.max(minRadForTier, (int) (effectiveRadius * 0.82));
        } else if (buildableRatio < 0.60) {
            effectiveRadius = Math.max(minRadForTier, (int) (effectiveRadius * 0.90));
        }

        // Find best Market Square center within 24..36 blocks of anchor
        int bestSqGx = gridSize / 2;
        int bestSqGz = gridSize / 2;
        double bestSqScore = Double.MAX_VALUE;
        int searchCells = Math.max(3, (tierNum >= 3 ? 36 : 24) / step);
        int mid = gridSize / 2;
        for (int gz = Math.max(4, mid - searchCells); gz <= Math.min(gridSize - 5, mid + searchCells); gz++) {
            for (int gx = Math.max(4, mid - searchCells); gx <= Math.min(gridSize - 5, mid + searchCells); gx++) {
                int idx = gz * gridSize + gx;
                if (water[idx]) continue;
                int h = heights[idx];
                if (h < TownRules.MIN_SURFACE_Y || h > TownRules.MAX_SURFACE_Y + 20) continue;
                int localMin = h, localMax = h;
                boolean wetNear = false;
                for (int dz = -2; dz <= 2; dz++) {
                    for (int dx = -2; dx <= 2; dx++) {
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

        int sqX = gridOriginX + bestSqGx * step;
        int sqZ = gridOriginZ + bestSqGz * step;
        int sqY = heights[bestSqGz * gridSize + bestSqGx];
        BlockPos squareCenter = new BlockPos(sqX, sqY, sqZ);
        String paletteId = tier.continent() == 4 ? (bigCity ? "nordic_hall" : "nordic_holm") : tier.continent() == 3 ? (bigCity ? "temple_court" : "temple_vale") : kingdom ? "kingdom" : sampler.paletteIdAt(sqX, sqZ);

        // Block-resolution tile map for roads, bridges, squares, walls, farms, palisades, hedges
        int mapHalf = effectiveRadius + (tierNum >= 4 ? 36 : 26);
        int mapSize = mapHalf * 2 + 1;
        int mapOriginX = sqX - mapHalf;
        int mapOriginZ = sqZ - mapHalf;
        byte[] tiles = new byte[mapSize * mapSize];

        // 1. Paint organic rounded-irregular Market Square
        int squareR = tierNum == 1 ? 14 : (tierNum == 2 ? 16 : (tierNum == 3 ? 19 : 22));
        paintOrganicSquare(tiles, mapOriginX, mapOriginZ, mapSize, sqX, sqZ, squareR, seed,
                gridOriginX, gridOriginZ, gridSize, step, water, SettlementPlan.TILE_SQUARE);

        // 2. Choose gentlest main trade road corridor and route via slope-limited A*
        double[][] axes = {{1.0, 0.0}, {0.85, 0.52}, {0.85, -0.52}, {0.0, 1.0}};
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
            int g1x = clampGrid((ex1 - gridOriginX) / step, gridSize);
            int g1z = clampGrid((ez1 - gridOriginZ) / step, gridSize);
            int g2x = clampGrid((ex2 - gridOriginX) / step, gridSize);
            int g2z = clampGrid((ez2 - gridOriginZ) / step, gridSize);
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

        int mainHalfW = dense ? 3 : 2;
        List<BlockPos> roadAnchors = new ArrayList<>();
        List<SettlementPlan.BridgeSpan> bridges = new ArrayList<>();
        paintPath(sampler, tiles, mapOriginX, mapOriginZ, mapSize,
                findOrganicPath(bestMainEntry[0][0], bestMainEntry[0][1], bestSqGx, bestSqGz, gridSize, heights, water, slopes),
                gridOriginX, gridOriginZ, gridSize, step, water, sqX, sqZ, effectiveRadius, mainHalfW, true, roadAnchors, heights, bridges);
        paintPath(sampler, tiles, mapOriginX, mapOriginZ, mapSize,
                findOrganicPath(bestSqGx, bestSqGz, bestMainEntry[1][0], bestMainEntry[1][1], gridSize, heights, water, slopes),
                gridOriginX, gridOriginZ, gridSize, step, water, sqX, sqZ, effectiveRadius, mainHalfW, true, roadAnchors, heights, bridges);

        // Tiers 2-4 also get a perpendicular main boulevard for 4-way gate approaches & rich circulation
        if (tierNum >= 2) {
            int p1x = clampGrid((sqX - (int) Math.round(perpDirX * roadOutDist) - gridOriginX) / step, gridSize);
            int p1z = clampGrid((sqZ - (int) Math.round(perpDirZ * roadOutDist) - gridOriginZ) / step, gridSize);
            int p2x = clampGrid((sqX + (int) Math.round(perpDirX * roadOutDist) - gridOriginX) / step, gridSize);
            int p2z = clampGrid((sqZ + (int) Math.round(perpDirZ * roadOutDist) - gridOriginZ) / step, gridSize);
            paintPath(sampler, tiles, mapOriginX, mapOriginZ, mapSize,
                    findOrganicPath(p1x, p1z, bestSqGx, bestSqGz, gridSize, heights, water, slopes),
                    gridOriginX, gridOriginZ, gridSize, step, water, sqX, sqZ, effectiveRadius, 2, true, roadAnchors, heights, bridges);
            paintPath(sampler, tiles, mapOriginX, mapOriginZ, mapSize,
                    findOrganicPath(bestSqGx, bestSqGz, p2x, p2z, gridSize, heights, water, slopes),
                    gridOriginX, gridOriginZ, gridSize, step, water, sqX, sqZ, effectiveRadius, 2, true, roadAnchors, heights, bridges);
        }

        // 3. Pick key district targets and route winding secondary lanes (organic A*)
        // Shrine / Temple rise: highest gentle knoll
        int[] shrineRise = findGentleHighKnoll(bestSqGx, bestSqGz, gridSize, step,
                Math.max(42, effectiveRadius * 0.34), effectiveRadius * 0.70, sqY, heights, water, slopes);
        int shrineGx = shrineRise != null ? shrineRise[0] : clampGrid(bestSqGx + (int) Math.round(perpDirX * 14 * 4 / (double) step), gridSize);
        int shrineGz = shrineRise != null ? shrineRise[1] : clampGrid(bestSqGz + (int) Math.round(perpDirZ * 14 * 4 / (double) step), gridSize);

        // Craft quarter target
        int craftGx = clampGrid(bestSqGx + (int) Math.round((-perpDirX * 0.85 + mainDirX * 0.40) * (effectiveRadius * 0.48) / step), gridSize);
        int craftGz = clampGrid(bestSqGz + (int) Math.round((-perpDirZ * 0.85 + mainDirZ * 0.40) * (effectiveRadius * 0.48) / step), gridSize);
        int[] dryCraft = nearestDryCell(craftGx, craftGz, gridSize, water, slopes, 5);
        craftGx = dryCraft[0];
        craftGz = dryCraft[1];

        // Residential targets
        int res1Gx = clampGrid(bestSqGx + (int) Math.round((perpDirX * 0.85 + mainDirX * 0.45) * (effectiveRadius * 0.58) / step), gridSize);
        int res1Gz = clampGrid(bestSqGz + (int) Math.round((perpDirZ * 0.85 + mainDirZ * 0.45) * (effectiveRadius * 0.58) / step), gridSize);
        int res2Gx = clampGrid(bestSqGx + (int) Math.round((-perpDirX * 0.75 - mainDirX * 0.50) * (effectiveRadius * 0.56) / step), gridSize);
        int res2Gz = clampGrid(bestSqGz + (int) Math.round((-perpDirZ * 0.75 - mainDirZ * 0.50) * (effectiveRadius * 0.56) / step), gridSize);

        // Cart yard & outskirts
        int cartGx = clampGrid(bestSqGx - (int) Math.round(mainDirX * (effectiveRadius * 0.66) / step), gridSize);
        int cartGz = clampGrid(bestSqGz - (int) Math.round(mainDirZ * (effectiveRadius * 0.66) / step), gridSize);
        int[] dryCart = nearestDryCell(cartGx, cartGz, gridSize, water, slopes, 5);
        cartGx = dryCart[0];
        cartGz = dryCart[1];

        // Water edge cells (for watermill in Tier 1-2, plus river port quays + warehouses in Tier 3-4)
        List<int[]> waterEdgeCells = findWaterEdgeCells(bestSqGx, bestSqGz, gridSize, step, effectiveRadius, water, slopes, 6);
        int[] waterEdgeCell = waterEdgeCells.isEmpty() ? null : waterEdgeCells.get(0);
        boolean hasWaterNearby = waterCells >= 6 && waterEdgeCell != null;

        List<BlockPos> craftLanePoints = new ArrayList<>();
        List<BlockPos> resLanePoints = new ArrayList<>();
        List<BlockPos> shrineLanePoints = new ArrayList<>();
        List<BlockPos> cartLanePoints = new ArrayList<>();

        paintPath(sampler, tiles, mapOriginX, mapOriginZ, mapSize,
                findOrganicPath(bestSqGx, bestSqGz, craftGx, craftGz, gridSize, heights, water, slopes),
                gridOriginX, gridOriginZ, gridSize, step, water, sqX, sqZ, effectiveRadius, 1, false, craftLanePoints, heights, bridges);
        paintPath(sampler, tiles, mapOriginX, mapOriginZ, mapSize,
                findOrganicPath(bestSqGx, bestSqGz, res1Gx, res1Gz, gridSize, heights, water, slopes),
                gridOriginX, gridOriginZ, gridSize, step, water, sqX, sqZ, effectiveRadius, 1, false, resLanePoints, heights, bridges);
        paintPath(sampler, tiles, mapOriginX, mapOriginZ, mapSize,
                findOrganicPath(bestSqGx, bestSqGz, res2Gx, res2Gz, gridSize, heights, water, slopes),
                gridOriginX, gridOriginZ, gridSize, step, water, sqX, sqZ, effectiveRadius, 1, false, resLanePoints, heights, bridges);
        paintPath(sampler, tiles, mapOriginX, mapOriginZ, mapSize,
                findOrganicPath(bestSqGx, bestSqGz, shrineGx, shrineGz, gridSize, heights, water, slopes),
                gridOriginX, gridOriginZ, gridSize, step, water, sqX, sqZ, effectiveRadius, 1, false, shrineLanePoints, heights, bridges);
        paintPath(sampler, tiles, mapOriginX, mapOriginZ, mapSize,
                findOrganicPath(cartGx, cartGz, bestSqGx, bestSqGz, gridSize, heights, water, slopes),
                gridOriginX, gridOriginZ, gridSize, step, water, sqX, sqZ, effectiveRadius, 1, false, cartLanePoints, heights, bridges);
        paintPath(sampler, tiles, mapOriginX, mapOriginZ, mapSize,
                findOrganicPath(res1Gx, res1Gz, craftGx, craftGz, gridSize, heights, water, slopes),
                gridOriginX, gridOriginZ, gridSize, step, water, sqX, sqZ, effectiveRadius, 1, false, resLanePoints, heights, bridges);

        // Tiers 2-4: secondary Craft Square + extra ring/district lanes for big city circulation
        int craftCenterX = gridOriginX + craftGx * step;
        int craftCenterZ = gridOriginZ + craftGz * step;
        if (tierNum >= 2) {
            paintOrganicSquare(tiles, mapOriginX, mapOriginZ, mapSize, craftCenterX, craftCenterZ,
                    tierNum == 2 ? 10 : 12, seed ^ 0xCAFEBABEL,
                    gridOriginX, gridOriginZ, gridSize, step, water, SettlementPlan.TILE_CRAFT_SQUARE);
            // Extra organic cross-lanes connecting districts inside the walls (Tier 3 gets its street grid instead)
            int ringWaypoints = lowRise ? 0 : tierNum == 2 ? 4 : (tierNum == 3 ? 0 : 8);
            double ringR = effectiveRadius * 0.52;
            int prevRx = -1, prevRz = -1, firstRx = -1, firstRz = -1;
            for (int k = 0; k < ringWaypoints; k++) {
                double a = (Math.PI * 2.0 * k) / ringWaypoints + 0.35;
                int rgx = clampGrid((sqX + (int) Math.round(Math.cos(a) * ringR) - gridOriginX) / step, gridSize);
                int rgz = clampGrid((sqZ + (int) Math.round(Math.sin(a) * ringR) - gridOriginZ) / step, gridSize);
                int[] dryR = nearestDryCell(rgx, rgz, gridSize, water, slopes, 4);
                rgx = dryR[0];
                rgz = dryR[1];
                if (prevRx >= 0) {
                    paintPath(sampler, tiles, mapOriginX, mapOriginZ, mapSize,
                            findOrganicPath(prevRx, prevRz, rgx, rgz, gridSize, heights, water, slopes),
                            gridOriginX, gridOriginZ, gridSize, step, water, sqX, sqZ, effectiveRadius, 1, false, resLanePoints, heights, bridges);
                } else {
                    firstRx = rgx;
                    firstRz = rgz;
                }
                prevRx = rgx;
                prevRz = rgz;
            }
            if (prevRx >= 0 && firstRx >= 0) {
                paintPath(sampler, tiles, mapOriginX, mapOriginZ, mapSize,
                        findOrganicPath(prevRx, prevRz, firstRx, firstRz, gridSize, heights, water, slopes),
                        gridOriginX, gridOriginZ, gridSize, step, water, sqX, sqZ, effectiveRadius, 1, false, resLanePoints, heights, bridges);
            }
        }

        // 3b. Tier 3 mid-century city (§16j): a street grid of city blocks (40 blocks centre to centre) on the
        //     world axes inside the city, so buildings line the streets instead of scattering. Streets stop at water
        //     and where the ground is too steep, so hills keep their winding roads.
        List<int[]> gridStreets = new ArrayList<>(); // {axis (0 = runs along x), fixed coord, from, to}
        if (dense) {
            int spacing = 40;
            int gridR = (int) (effectiveRadius * 0.74);
            for (int axis = 0; axis < 2; axis++) {
                for (int k = -gridR / spacing; k <= gridR / spacing; k++) {
                    int off = k * spacing;
                    if (Math.abs(off) < squareR + 4) continue; // the square already has its main roads through it
                    int half = (int) Math.sqrt(Math.max(0, (double) gridR * gridR - (double) off * off));
                    List<int[]> seg = new ArrayList<>();
                    int prevH = Integer.MIN_VALUE;
                    for (int t = -half; t <= half; t += step) {
                        int wx = axis == 0 ? sqX + t : sqX + off;
                        int wz = axis == 0 ? sqZ + off : sqZ + t;
                        int gx = (wx - gridOriginX) / step, gz = (wz - gridOriginZ) / step;
                        boolean ok = gx >= 0 && gz >= 0 && gx < gridSize && gz < gridSize;
                        int h = ok ? heights[gz * gridSize + gx] : 0;
                        ok = ok && !water[gz * gridSize + gx] && (prevH == Integer.MIN_VALUE || Math.abs(h - prevH) <= 3);
                        if (!ok) {
                            if (seg.size() >= 3) {
                                paintPath(sampler, tiles, mapOriginX, mapOriginZ, mapSize, seg, gridOriginX, gridOriginZ,
                                        gridSize, step, water, sqX, sqZ, effectiveRadius, 2, true, roadAnchors, heights, bridges);
                                gridStreets.add(streetRecord(axis, seg, gridOriginX, gridOriginZ, step));
                            }
                            seg = new ArrayList<>();
                            prevH = Integer.MIN_VALUE;
                            continue;
                        }
                        seg.add(new int[]{gx, gz});
                        prevH = h;
                    }
                    if (seg.size() >= 3) {
                        paintPath(sampler, tiles, mapOriginX, mapOriginZ, mapSize, seg, gridOriginX, gridOriginZ,
                                gridSize, step, water, sqX, sqZ, effectiveRadius, 2, true, roadAnchors, heights, bridges);
                        gridStreets.add(streetRecord(axis, seg, gridOriginX, gridOriginZ, step));
                    }
                }
            }
        }

        // 4. Place building lots cleanly without overlap, each contour-fitted (Task 5!) and facing its road/square
        List<SettlementPlan.BuildingLot> lots = new ArrayList<>();
        List<int[]> occupiedBoxes = new ArrayList<>();
        occupiedBoxes.add(new int[]{sqX - 6, sqZ - 6, sqX + 6, sqZ + 6});

        // 4-. The station on the town's line out, before anything else takes the ground: the track cannot go anywhere
        // else, and a town's walls and buildings can (owner playtest 2026-12-24: most stations stood apart from their
        // line). Null leaves it to the searches further down.
        List<int[]> railGround = new ArrayList<>();
        SettlementPlan.BuildingLot lineHalt = tierNum < tier.continentOf().railFrom() ? null : placeLineStation(lots, occupiedBoxes, railGround,
                tierNum == 1 ? BuildingType.TRAIN_HALT : BuildingType.TRAIN_STATION, tierNum == 1 ? "outskirts" : "gate_yard",
                tier.continentOf(), tierNum, tierNum > 1, sqX, sqZ, effectiveRadius, bridges, tiles, mapOriginX, mapOriginZ, mapSize, rng);

        // A harbour goes where low land meets deep water, before anything else takes that shore (§36m).
        if (tier.continent() == 4 && tierNum > 1) {
            placeHarbour(sampler, lots, occupiedBoxes, railGround, tierNum, sqX, sqZ, effectiveRadius,
                    gridOriginX, gridOriginZ, gridSize, step, rng);
        }

        // A commuter town's station is far bigger than a halt and its streets fill up, so it takes its ground first.
        if (tierNum == 1 && lineHalt == null && modern) {
            placeHalt(lots, occupiedBoxes, tier.continentOf(), cartGx, cartGz, sqX, sqZ, mainDirX, mainDirZ, perpDirX, perpDirZ,
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
        }

        // 4a. Hunter's Association on the Market Square edge, facing the square
        // Tier 3 and 4 towns have a wing behind the hall (training floor, butchery): it needs a lot twice as deep.
        SettlementPlan.BuildingLot assocLot = tierNum < 3 ? null : tryPlaceLotNear(
                lots, occupiedBoxes, BuildingType.ASSOCIATION_OFFICE, "association_quarter",
                sqX, sqZ - (squareR + 17), 23, 33, Direction.SOUTH,
                gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 30, true);
        if (assocLot == null) assocLot = tryPlaceLotNear(
                lots, occupiedBoxes, BuildingType.ASSOCIATION_OFFICE, tierNum >= 3 ? "association_quarter" : "market_square",
                sqX, sqZ - (squareR + 9), 23, 17, Direction.SOUTH,
                gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 20, true);
        if (assocLot == null) {
            assocLot = forcePlaceLot(lots, occupiedBoxes, BuildingType.ASSOCIATION_OFFICE, "market_square",
                    sqX, sqZ - (squareR + 9), 23, 17, Direction.SOUTH,
                    gridOriginX, gridOriginZ, gridSize, step, heights, water,
                    tiles, mapOriginX, mapOriginZ, mapSize, rng);
        }

        // 4b. Grand Inn(s) & Tavern
        int innCount = Math.max(1, tier.mixFor("inn_tavern").roll(rng));
        int innPrefX = sqX + (int) Math.round(mainDirX * (squareR + 14) + perpDirX * 14);
        int innPrefZ = sqZ + (int) Math.round(mainDirZ * (squareR + 14) + perpDirZ * 14);
        SettlementPlan.BuildingLot innLot = tryPlaceAlongRoad(
                lots, occupiedBoxes, BuildingType.INN_TAVERN, "market_square",
                roadAnchors, innPrefX, innPrefZ, 17, 13, squareR + 2, Math.min(60, effectiveRadius / 2),
                gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
        if (innLot == null) {
            innLot = tryPlaceLotNear(lots, occupiedBoxes, BuildingType.INN_TAVERN, "market_square",
                    sqX + squareR + 10, sqZ + 12, 17, 13, Direction.WEST,
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 30, true);
        }
        for (int i = 1; i < innCount; i++) {
            tryPlaceAlongRoad(lots, occupiedBoxes, BuildingType.INN_TAVERN, "residential",
                    resLanePoints.isEmpty() ? roadAnchors : resLanePoints, sqX, sqZ, 17, 13,
                    squareR + 20, (int) (effectiveRadius * 0.72),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
        }

        // 4c. Tier 2–4 Walls, Gate Towers, High Town / Royal Keep, Guild Hall, Temple, River Port!
        List<BlockPos> wallGateCenters = new ArrayList<>();
        if (tierNum >= 2) {
            if (tier.walled()) {
                double wallRadius = effectiveRadius * (tierNum == 2 ? 0.78 : (tierNum == 3 ? 0.80 : 0.75));
                paintStoneWallRing(tiles, mapOriginX, mapOriginZ, mapSize, sqX, sqZ, wallRadius, seed,
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, slopes,
                        SettlementPlan.TILE_STONE_WALL, wallGateCenters, railGround);
            }

            // Place Gate Towers straddling main road crossings where walls open
            for (BlockPos gc : wallGateCenters) {
                Direction face = facingToward(gc.getX(), gc.getZ(), sqX, sqZ).getOpposite();
                tryPlaceLotNear(lots, occupiedBoxes, BuildingType.GATE_TOWER, "walls",
                        gc.getX(), gc.getZ(), 9, 9, face,
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 6, true);
            }

            // Tier 3 High Town / Tier 4 Citadel Heights inner wall on highest gentle ground
            if (tierNum >= 3 && tier.walled()) {
                int[] highKnoll = findGentleHighKnoll(bestSqGx, bestSqGz, gridSize, step,
                        effectiveRadius * 0.28, effectiveRadius * 0.55, sqY, heights, water, slopes);
                int hx = highKnoll != null ? gridOriginX + highKnoll[0] * step : sqX - (int) Math.round(perpDirX * effectiveRadius * 0.35);
                int hz = highKnoll != null ? gridOriginZ + highKnoll[1] * step : sqZ - (int) Math.round(perpDirZ * effectiveRadius * 0.35);
                double innerR = tierNum == 4 ? 36.0 : 26.0;
                List<BlockPos> innerGates = new ArrayList<>();
                paintStoneWallRing(tiles, mapOriginX, mapOriginZ, mapSize, hx, hz, innerR, seed ^ 0x112233L,
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, slopes,
                        SettlementPlan.TILE_INNER_WALL, innerGates, railGround);

                // Route a lane up to High Town / Citadel
                int hgx = clampGrid((hx - gridOriginX) / step, gridSize);
                int hgz = clampGrid((hz - gridOriginZ) / step, gridSize);
                paintPath(sampler, tiles, mapOriginX, mapOriginZ, mapSize,
                        findOrganicPath(bestSqGx, bestSqGz, hgx, hgz, gridSize, heights, water, slopes),
                        gridOriginX, gridOriginZ, gridSize, step, water, sqX, sqZ, effectiveRadius, 2, false, resLanePoints, heights, bridges);

                if (tierNum == 4) {
                    // Royal Keep / Palace inside its citadel wall on high ground
                    SettlementPlan.BuildingLot keepLot = tryPlaceLotNear(lots, occupiedBoxes, BuildingType.KEEP, "citadel_heights",
                            hx, hz, kingdom ? 41 : 27, kingdom ? 33 : 27, facingToward(hx, hz, sqX, sqZ),
                            gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 20, true);
                    if (keepLot == null) {
                        forcePlaceLot(lots, occupiedBoxes, BuildingType.KEEP, "citadel_heights",
                                hx, hz, kingdom ? 41 : 27, kingdom ? 33 : 27, facingToward(hx, hz, sqX, sqZ),
                                gridOriginX, gridOriginZ, gridSize, step, heights, water,
                                tiles, mapOriginX, mapOriginZ, mapSize, rng);
                    }
                    // Two Domed Civic Halls crowning high ground & grand plaza approach (§15b)
                    int hall1X = hx + (int) Math.round(perpDirX * 30);
                    int hall1Z = hz + (int) Math.round(perpDirZ * 30);
                    SettlementPlan.BuildingLot ch1 = tryPlaceLotNear(lots, occupiedBoxes, BuildingType.CIVIC_HALL, "citadel_heights",
                            hall1X, hall1Z, 21, 21, facingToward(hall1X, hall1Z, sqX, sqZ),
                            gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 48, false);
                    if (ch1 == null) {
                        forcePlaceLot(lots, occupiedBoxes, BuildingType.CIVIC_HALL, "citadel_heights",
                                hall1X, hall1Z, 21, 21, facingToward(hall1X, hall1Z, sqX, sqZ),
                                gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
                    }
                    int hall2X = sqX + (int) Math.round(-mainDirX * (squareR + 24) + perpDirX * 22);
                    int hall2Z = sqZ + (int) Math.round(-mainDirZ * (squareR + 24) + perpDirZ * 22);
                    SettlementPlan.BuildingLot ch2 = tryPlaceLotNear(lots, occupiedBoxes, BuildingType.CIVIC_HALL, "high_town",
                            hall2X, hall2Z, 21, 21, facingToward(hall2X, hall2Z, sqX, sqZ),
                            gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 48, false);
                    if (ch2 == null) {
                        forcePlaceLot(lots, occupiedBoxes, BuildingType.CIVIC_HALL, "high_town",
                                hall2X, hall2Z, 21, 21, facingToward(hall2X, hall2Z, sqX, sqZ),
                                gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
                    }
                } else {
                    // Tier 3 Domed Civic Hall crowning the High Town hilltop (§15b)
                    SettlementPlan.BuildingLot civicHall = tryPlaceLotNear(lots, occupiedBoxes, BuildingType.CIVIC_HALL, "high_town",
                            hx, hz, 21, 21, facingToward(hx, hz, sqX, sqZ),
                            gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 42, false);
                    if (civicHall == null) {
                        civicHall = tryPlaceLotNear(lots, occupiedBoxes, BuildingType.CIVIC_HALL, "high_town",
                                sqX + (int) Math.round(perpDirX * (squareR + 24)), sqZ + (int) Math.round(perpDirZ * (squareR + 24)),
                                21, 21, facingToward(hx, hz, sqX, sqZ),
                                gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 52, false);
                    }
                    if (civicHall == null) {
                        forcePlaceLot(lots, occupiedBoxes, BuildingType.CIVIC_HALL, "high_town",
                                hx, hz, 21, 21, facingToward(hx, hz, sqX, sqZ),
                                gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
                    }
                    // Tier 3 High Town noble townhouses framing the hilltop civic hall
                    for (int n = 0; n < 4; n++) {
                        double na = n * (Math.PI / 2.0) + 0.4;
                        int nx = hx + (int) Math.round(Math.cos(na) * 20);
                        int nz = hz + (int) Math.round(Math.sin(na) * 20);
                        tryPlaceLotNear(lots, occupiedBoxes, BuildingType.TOWNHOUSE, "high_town",
                                nx, nz, 10, 10, facingToward(nx, nz, hx, hz),
                                gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 14, false);
                    }
                }
            }

            // Guild Hall reserved lot(s) (TODO(guilds))
            int guildCount = tierNum == 2 ? 1 : 2;
            for (int g = 0; g < guildCount; g++) {
                double ga = (g == 0 ? 1.15 : -1.15);
                int gx = sqX + (int) Math.round((mainDirX * Math.cos(ga) - mainDirZ * Math.sin(ga)) * (effectiveRadius * 0.38));
                int gz = sqZ + (int) Math.round((mainDirX * Math.sin(ga) + mainDirZ * Math.cos(ga)) * (effectiveRadius * 0.38));
                tryPlaceLotNear(lots, occupiedBoxes, BuildingType.GUILD_HALL, "guild_quarter",
                        gx, gz, 17, 15, facingToward(gx, gz, sqX, sqZ),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 28, false);
            }

            // Temple on the local rise
            int templeX = gridOriginX + shrineGx * step;
            int templeZ = gridOriginZ + shrineGz * step;
            tryPlaceLotNear(lots, occupiedBoxes, BuildingType.TEMPLE, "temple_rise",
                    templeX, templeZ, 17, 21, facingToward(templeX, templeZ, sqX, sqZ),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 28, false);

            // Each tier's signature buildings (§16j), placed before the street fill so they get the best ground.
            placeTierLandmarks(lots, occupiedBoxes, tier, tierNum, sqX, sqZ, squareR, effectiveRadius,
                    mainDirX, mainDirZ, perpDirX, perpDirZ, craftCenterX, craftCenterZ, roadAnchors,
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);

            // Tier 3–4 Harbour Quarter (stone quay promenade, timber piers + dock cranes, warehouses, fish market stalls; §15b)
            if (tierNum >= 3 && hasWaterNearby) {
                int quaysPlaced = 0;
                int fishMarketsPlaced = 0;
                for (int[] we : waterEdgeCells) {
                    int qx = gridOriginX + we[0] * step;
                    int qz = gridOriginZ + we[1] * step;
                    Direction toWater = facingToward(qx, qz, gridOriginX + we[2] * step, gridOriginZ + we[3] * step);
                    // Paint a continuous stone quay promenade along the dry shore edge beside water
                    for (int dz = -6; dz <= 6; dz++) {
                        for (int dx = -6; dx <= 6; dx++) {
                            int px = qx + dx, pz = qz + dz;
                            if (sampleWater(px, pz, gridOriginX, gridOriginZ, gridSize, step, water)) continue;
                            boolean nearW = sampleWater(px + 3, pz, gridOriginX, gridOriginZ, gridSize, step, water)
                                    || sampleWater(px - 3, pz, gridOriginX, gridOriginZ, gridSize, step, water)
                                    || sampleWater(px, pz + 3, gridOriginX, gridOriginZ, gridSize, step, water)
                                    || sampleWater(px, pz - 3, gridOriginX, gridOriginZ, gridSize, step, water);
                            if (nearW && getTile(tiles, mapOriginX, mapOriginZ, mapSize, px, pz) == SettlementPlan.TILE_NONE) {
                                setTile(tiles, mapOriginX, mapOriginZ, mapSize, px, pz, SettlementPlan.TILE_QUAY_PROMENADE);
                            }
                        }
                    }
                    if (quaysPlaced < (tierNum == 4 ? 3 : 2)) {
                        SettlementPlan.BuildingLot qLot = tryPlaceLotNear(lots, occupiedBoxes, BuildingType.QUAY, "harbour_quarter",
                                qx, qz, 17, 13, toWater,
                                gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 16, true);
                        if (qLot != null) {
                            quaysPlaced++;
                            // Connect harbour quay back to the city square with a paved harbour lane
                            if (quaysPlaced == 1) {
                                int qgx = clampGrid((qLot.centerX() - gridOriginX) / step, gridSize);
                                int qgz = clampGrid((qLot.centerZ() - gridOriginZ) / step, gridSize);
                                paintPath(sampler, tiles, mapOriginX, mapOriginZ, mapSize,
                                        findOrganicPath(bestSqGx, bestSqGz, qgx, qgz, gridSize, heights, water, slopes),
                                        gridOriginX, gridOriginZ, gridSize, step, water, sqX, sqZ, effectiveRadius, 2, false, resLanePoints, heights, bridges);
                            }
                            // Warehouse behind the quay + fish market stall beside the waterfront
                            Direction inland = toWater.getOpposite();
                            int whX = qLot.centerX() + inland.getStepX() * 16;
                            int whZ = qLot.centerZ() + inland.getStepZ() * 16;
                            tryPlaceLotNear(lots, occupiedBoxes, BuildingType.WAREHOUSE, "harbour_quarter",
                                    whX, whZ, 15, 9, toWater,
                                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 18, false);
                            if (fishMarketsPlaced < 2) {
                                Direction side = toWater.getClockWise();
                                int fmX = qLot.centerX() + side.getStepX() * 14 + inland.getStepX() * 5;
                                int fmZ = qLot.centerZ() + side.getStepZ() * 14 + inland.getStepZ() * 5;
                                if (tryPlaceLotNear(lots, occupiedBoxes, BuildingType.FISH_MARKET, "harbour_quarter",
                                        fmX, fmZ, 9, 6, toWater,
                                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 16, false) != null) {
                                    fishMarketsPlaced++;
                                }
                            }
                        }
                    }
                }
            }

            // Transport lots for Tiers 2–4 (TODO(transport)): Station, Subways, and Tier 4 Airport!
            placeHigherTierTransportLots(lots, occupiedBoxes, tier.continentOf(), tierNum, sampler, sqX, sqZ, sqY, effectiveRadius,
                    mainDirX, mainDirZ, perpDirX, perpDirZ, craftCenterX, craftCenterZ,
                    wallGateCenters, roadAnchors, resLanePoints,
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
        }

        // 4d. Market Stalls around the Market Square (and Craft Square on Tier 2+)
        int stallCount = tier.mixFor("market_stall").roll(rng);
        // Only the MARKET_RING setting rings the crystal with stalls. The others keep a small market corner on the
        // side away from the Association, so the pedestal, fountain or garden stands free (owner 2026-12-14).
        boolean stallRing = SettlementPlan.crystalSettingFor(seed) == SettlementPlan.CrystalSetting.MARKET_RING;
        int innerStalls = Math.min(stallCount, stallRing ? (tierNum == 1 ? 5 : 10) : 3);
        for (int i = 0; i < innerStalls; i++) {
            double ang = stallRing
                    ? (Math.PI * 2.0 * i) / Math.max(1, innerStalls) + 0.4
                    : Math.PI / 2.0 + (i - (innerStalls - 1) / 2.0) * 0.6;
            int sx = sqX + (int) Math.round(Math.cos(ang) * (squareR - 2));
            int sz = sqZ + (int) Math.round(Math.sin(ang) * (squareR - 2));
            tryPlaceLotNear(lots, occupiedBoxes, BuildingType.MARKET_STALL, "market_square",
                    sx, sz, 5, 4, facingToward(sx, sz, sqX, sqZ),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 6, true);
        }
        if (tierNum >= 2 && stallCount > innerStalls) {
            int craftStalls = Math.min(stallCount - innerStalls, 8);
            for (int i = 0; i < craftStalls; i++) {
                double ang = (Math.PI * 2.0 * i) / craftStalls;
                int sx = craftCenterX + (int) Math.round(Math.cos(ang) * 9);
                int sz = craftCenterZ + (int) Math.round(Math.sin(ang) * 9);
                tryPlaceLotNear(lots, occupiedBoxes, BuildingType.MARKET_STALL, "craft_square",
                        sx, sz, 5, 4, facingToward(sx, sz, craftCenterX, craftCenterZ),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 6, true);
            }
        }

        // 4d1. The old houses (§50): big and odd, so they choose their ground before the rows fill the streets
        placeOldHouses(lots, occupiedBoxes, tier, paletteId, sqX, sqZ, squareR, effectiveRadius, roadAnchors, resLanePoints,
                gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);

        // 4d2. Tier 3-4 Tall Tenement Rows (4-5 storeys with ground-floor shops & corner turrets along main streets; §15b)
        if (tierNum >= 3 && tier.walled()) {
            // Tier 4 keeps a smaller old quarter round the royal heart; its streets are glass and steel (§16j).
            int tenementTarget = Math.min(tier.mixFor("tenement").roll(rng), tierNum == 3 ? 22 : 16);
            if (tenementTarget <= 0) tenementTarget = tierNum == 3 ? 18 : 12;
            List<BlockPos> tenementStreets = new ArrayList<>(roadAnchors);
            tenementStreets.addAll(resLanePoints);
            for (int i = 0; i < tenementTarget; i++) {
                int w = 10 + rng.nextInt(3);
                int d = 9 + rng.nextInt(2);
                boolean corner = (i % 3 == 0);
                String distName = corner ? "tenement_corner" : "main_avenue";
                SettlementPlan.BuildingLot tLot = tryPlaceAlongRoad(lots, occupiedBoxes, BuildingType.TENEMENT, distName,
                        roadAnchors, sqX, sqZ, w, d, squareR + 8, (int) (effectiveRadius * 0.68),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
                if (tLot == null) {
                    tryPlaceAlongRoad(lots, occupiedBoxes, BuildingType.TENEMENT, distName,
                            tenementStreets, sqX, sqZ, w, d, squareR + 8, (int) (effectiveRadius * 0.72),
                            gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
                }
            }
        }

        // 4d3. Tier 3 mid-century city (§16j): department store by the square, office blocks on the central avenues,
        //      shop rows along the main roads, apartment blocks along roads and lanes, a clinic in high town.
        if (bigCity || (lowRise && tier.mixFor("clinic").max() > 0)) {
            List<BlockPos> cityStreets = new ArrayList<>(roadAnchors);
            cityStreets.addAll(resLanePoints);
            int stores = tier.mixFor("department_store").roll(rng);
            for (int i = 0; i < stores; i++) {
                int w = 19 + rng.nextInt(5), d = 15 + rng.nextInt(4);
                tryPlaceAlongRoad(lots, occupiedBoxes, BuildingType.DEPARTMENT_STORE, "market_square",
                        roadAnchors, sqX, sqZ, w, d, squareR + 4, (int) (effectiveRadius * 0.40),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
            }
            // With a street grid the frontage pass below lines the streets; only gridless (steep) cities scatter.
            boolean scatter = gridStreets.size() < 6;
            int offices = scatter ? tier.mixFor("office_block").roll(rng) : 0;
            for (int i = 0; i < offices; i++) {
                int w = 11 + rng.nextInt(5), d = 11 + rng.nextInt(4);
                tryPlaceAlongRoad(lots, occupiedBoxes, BuildingType.OFFICE_BLOCK, "main_avenue",
                        roadAnchors, sqX, sqZ, w, d, squareR + 6, (int) (effectiveRadius * 0.50),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
            }
            int clinics = tier.mixFor("clinic").roll(rng);
            for (int i = 0; i < clinics; i++) {
                tryPlaceAlongRoad(lots, occupiedBoxes, BuildingType.CLINIC, "high_town",
                        cityStreets, sqX, sqZ, 13 + rng.nextInt(3), 11, squareR + 10, (int) (effectiveRadius * 0.62),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
            }
            int rows = scatter ? tier.mixFor("shop_row").roll(rng) : 0;
            for (int i = 0; i < rows; i++) {
                int w = 15 + rng.nextInt(4), d = 9 + rng.nextInt(2);
                tryPlaceAlongRoad(lots, occupiedBoxes, BuildingType.SHOP_ROW, "main_avenue",
                        roadAnchors, sqX, sqZ, w, d, squareR + 6, (int) (effectiveRadius * 0.66),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
            }
            int flats = scatter ? tier.mixFor("apartment_block").roll(rng) : 0;
            for (int i = 0; i < flats; i++) {
                int w = 13 + rng.nextInt(5), d = 11 + rng.nextInt(3);
                tryPlaceAlongRoad(lots, occupiedBoxes, BuildingType.APARTMENT_BLOCK, "residential",
                        cityStreets, sqX, sqZ, w, d, squareR + 10, (int) (effectiveRadius * 0.80),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
            }
        }

        // 4d3b. Second-continent modern Tier 3-4 Terraced Districts (§34e, §36b): blocks of homes on a 4..14 block
        //       slope step up in rows with a balustrade retaining wall between rows, 2-wide stair lanes beside uphill
        //       streets with flat landings at every row, and flush footpaths to every door. Uses its own RNG so
        //       kingdom cities and Continent 2 small towns never change.
        Map<Long, Integer> terraceHeights = new HashMap<>();
        if (modern && tierNum >= 3 && gridStreets.size() >= 6) {
            planTerracedBlocks(sampler, gridStreets, lots, occupiedBoxes, tiles, mapOriginX, mapOriginZ, mapSize,
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, sqX, sqZ, effectiveRadius,
                    tierNum, seed, terraceHeights);
        }

        // 4d4. Tier 3-4 street frontage: walk both sides of every grid street and line it with buildings shoulder to
        //      shoulder, offices and shop rows near the centre, apartment blocks further out (§16j). In the Tier 4
        //      capital the centre is glass towers. In the kingdom: tenements, shop-houses, guild halls and row houses.
        if (dense) {
            int cap = tier.maxBuildings();
            int before = lots.size(), tries = 0;
            for (int[] st : gridStreets) {
                for (int side = -1; side <= 1; side += 2) {
                    int t = st[2] + 4;
                    while (t < st[3] - 4 && lots.size() < cap) {
                        int sx = st[0] == 0 ? t : st[1];
                        int sz = st[0] == 0 ? st[1] : t;
                        double r = Math.hypot(sx - sqX, sz - sqZ) / Math.max(1.0, effectiveRadius);
                        BuildingType bt;
                        int roll = rng.nextInt(10);
                        // A small modern town: shops on the inner streets, tiled townhouses and a few low flats behind.
                        boolean townhouse = false;
                        if (lowRise) {
                            bt = r < 0.6 && roll < 7 ? BuildingType.SHOP_ROW
                                    : tierNum == 2 && r < 0.45 && roll < 8 ? BuildingType.OFFICE_BLOCK : BuildingType.APARTMENT_BLOCK;
                            townhouse = bt == BuildingType.APARTMENT_BLOCK && roll % 4 != 1;
                        }
                        else if (kingdom) {
                            bt = r < 0.34 ? (roll < 4 ? BuildingType.TENEMENT : roll < 7 ? BuildingType.SHOP_HOUSE
                                            : roll < 8 ? BuildingType.GUILD_HALL : BuildingType.TOWNHOUSE)
                                    : r < 0.58 ? (roll < 3 ? BuildingType.TENEMENT : roll < 5 ? BuildingType.SHOP_HOUSE
                                            : roll < 8 ? BuildingType.ROW_HOUSE : BuildingType.TOWNHOUSE)
                                    : roll < 6 ? BuildingType.ROW_HOUSE : roll < 8 ? BuildingType.TWO_STOREY_HOUSE : BuildingType.TOWNHOUSE;
                        }
                        else if (tierNum == 4 && r < 0.34) bt = roll < 7 ? BuildingType.SKYSCRAPER : BuildingType.OFFICE_BLOCK;
                        else if (tierNum == 4 && r < 0.55) bt = roll < 3 ? BuildingType.SKYSCRAPER
                                : (roll < 6 ? BuildingType.OFFICE_BLOCK : BuildingType.SHOP_ROW);
                        else if (r < 0.38) bt = roll < 4 ? BuildingType.OFFICE_BLOCK : (roll < 8 ? BuildingType.SHOP_ROW : BuildingType.APARTMENT_BLOCK);
                        else bt = roll < 3 ? BuildingType.SHOP_ROW : BuildingType.APARTMENT_BLOCK;
                        int w = switch (bt) {
                            case SKYSCRAPER -> 17 + rng.nextInt(7);
                            case OFFICE_BLOCK -> 11 + rng.nextInt(5);
                            case SHOP_ROW -> 15 + rng.nextInt(3);
                            case TENEMENT -> 10 + rng.nextInt(4);
                            case GUILD_HALL -> 17;
                            case ROW_HOUSE, TOWNHOUSE -> 8 + rng.nextInt(3);
                            case SHOP_HOUSE, TWO_STOREY_HOUSE -> 9 + rng.nextInt(3);
                            default -> townhouse ? 10 + rng.nextInt(3) : 13 + rng.nextInt(4);
                        };
                        int d = switch (bt) {
                            case SKYSCRAPER -> 17 + rng.nextInt(7);
                            case OFFICE_BLOCK -> 11 + rng.nextInt(4);
                            case SHOP_ROW -> 9 + rng.nextInt(2);
                            case TENEMENT, ROW_HOUSE -> 10 + rng.nextInt(2);
                            case GUILD_HALL -> 15;
                            case SHOP_HOUSE, TOWNHOUSE, TWO_STOREY_HOUSE -> 9;
                            default -> townhouse ? 10 : 11 + rng.nextInt(3);
                        };
                        int off = 4 + (d + 1) / 2;
                        int along = t + w / 2;
                        int cx = st[0] == 0 ? along : st[1] + side * off;
                        int cz = st[0] == 0 ? st[1] + side * off : along;
                        Direction face = st[0] == 0 ? (side < 0 ? Direction.SOUTH : Direction.NORTH)
                                : (side < 0 ? Direction.EAST : Direction.WEST);
                        String dist = switch (bt) {
                            case APARTMENT_BLOCK, ROW_HOUSE, TWO_STOREY_HOUSE -> "residential";
                            case TENEMENT -> t == st[2] + 4 ? "tenement_corner" : "main_avenue";
                            default -> "main_avenue";
                        };
                        SettlementPlan.BuildingLot lot = evaluateAndCommitLot(lots, occupiedBoxes, bt, dist, cx, cz, w, d, face,
                                gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, false, -1);
                        if (lot == null && bt != BuildingType.SHOP_ROW) {
                            // A narrower block (terraced row houses on steep ground) before giving up on this spot.
                            int w2 = kingdom ? 8 : 11, d2 = 10;
                            int off2 = 4 + (d2 + 1) / 2;
                            int cx2 = st[0] == 0 ? t + w2 / 2 : st[1] + side * off2;
                            int cz2 = st[0] == 0 ? st[1] + side * off2 : t + w2 / 2;
                            lot = evaluateAndCommitLot(lots, occupiedBoxes, kingdom ? BuildingType.ROW_HOUSE : BuildingType.APARTMENT_BLOCK, "residential", cx2, cz2, w2, d2, face,
                                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, false, 10);
                            if (lot != null) w = w2;
                        }
                        t += lot != null ? w + 3 : 2;
                        tries++;
                    }
                }
            }
            ProjectZero.LOGGER.debug("Tier {} frontage: {} streets, {} tries, {} buildings", tierNum, gridStreets.size(), tries, lots.size() - before);
        }

        // 4e. Townhouses & Shop-Houses framing Market Square and main avenues
        int townhouseCount = Math.min(tier.mixFor("townhouse").roll(rng), tierNum == 1 ? 4 : (tierNum == 2 ? 14 : (tierNum == 3 ? 42 : 70)));
        for (int i = 0; i < townhouseCount; i++) {
            int w = 8 + rng.nextInt(3);
            int d = 8 + rng.nextInt(3);
            if (i < 8) {
                double ang = (i * 0.85) + 0.45;
                int tx = sqX + (int) Math.round(Math.cos(ang) * (squareR + 13));
                int tz = sqZ + (int) Math.round(Math.sin(ang) * (squareR + 13));
                tryPlaceLotNear(lots, occupiedBoxes, BuildingType.TOWNHOUSE, "market_square",
                        tx, tz, w, d, facingToward(tx, tz, sqX, sqZ),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 18, false);
            } else {
                tryPlaceAlongRoad(lots, occupiedBoxes, BuildingType.TOWNHOUSE, "residential",
                        roadAnchors, sqX, sqZ, w, d, squareR + 10, (int) (effectiveRadius * 0.72),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
            }
        }

        int shopCount = Math.min(tier.mixFor("shop_house").roll(rng), tierNum == 1 ? 4 : (tierNum == 2 ? 12 : (tierNum == 3 ? 32 : 52)));
        for (int i = 0; i < shopCount; i++) {
            int w = 9 + rng.nextInt(3);
            int d = 8 + rng.nextInt(3);
            tryPlaceAlongRoad(lots, occupiedBoxes, BuildingType.SHOP_HOUSE, "market_square",
                    roadAnchors, sqX, sqZ, w, d, squareR + 6, (int) (effectiveRadius * 0.68),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
        }

        // 4f. Craft Lane / Craft Square buildings (Smithy, Bakery, Carpenter, Tannery, Granary)
        List<BlockPos> craftPlusMain = new ArrayList<>(craftLanePoints);
        craftPlusMain.addAll(roadAnchors);
        BuildingType[] craftTypes = {BuildingType.SMITHY, BuildingType.BAKERY, BuildingType.CARPENTER, BuildingType.TANNERY};
        for (BuildingType ct : craftTypes) {
            int cnt = tier.mixFor(ct.id()).roll(rng);
            for (int c = 0; c < cnt; c++) {
                tryPlaceAlongRoad(lots, occupiedBoxes, ct, tierNum >= 2 ? "craft_square" : "craft_lane",
                        craftPlusMain, craftCenterX, craftCenterZ, ct.baseWidth(), ct.baseDepth(), 18, (int) (effectiveRadius * 0.74),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
            }
        }
        int granaryCount = tier.mixFor("granary").roll(rng);
        for (int i = 0; i < granaryCount; i++) {
            tryPlaceAlongRoad(lots, occupiedBoxes, BuildingType.GRANARY, "craft_lane",
                    craftPlusMain, craftCenterX, craftCenterZ, 10, 10, 24, (int) (effectiveRadius * 0.80),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
        }

        // 4g. Cart Yard, Stables — and ONLY on Tier 1: Ysolde's Cottage & the 3 Outskirts Starter Sheds!
        int cartWX = gridOriginX + cartGx * step;
        int cartWZ = gridOriginZ + cartGz * step;
        BlockPos cartYardCenter = new BlockPos(cartWX, heightAtGrid(cartWX, cartWZ, gridOriginX, gridOriginZ, gridSize, step, heights), cartWZ);
        occupiedBoxes.add(new int[]{cartWX - 5, cartWZ - 5, cartWX + 5, cartWZ + 5});

        int stablesCount = modern ? tier.mixFor("stables").roll(rng) : Math.max(1, tier.mixFor("stables").roll(rng));
        for (int s = 0; s < stablesCount; s++) {
            int stX = s == 0 ? cartWX + (int) Math.round(perpDirX * 14) : sqX + (int) Math.round(mainDirX * (effectiveRadius * 0.62));
            int stZ = s == 0 ? cartWZ + (int) Math.round(perpDirZ * 14) : sqZ + (int) Math.round(mainDirZ * (effectiveRadius * 0.62));
            tryPlaceLotNear(lots, occupiedBoxes, BuildingType.STABLES, "cart_yard_and_sheds",
                    stX, stZ, 13, 9, facingToward(stX, stZ, cartWX, cartWZ),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 22, false);
        }

        if (tierNum == 1 && tier.continent() == 1) { // where the story starts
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
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 26, false);
                if (shed == null) {
                    shed = forcePlaceLot(lots, occupiedBoxes, BuildingType.SHABBY_SHED, "cart_yard_and_sheds",
                            ox, oz, 6, 6, face, gridOriginX, gridOriginZ, gridSize, step, heights, water,
                    tiles, mapOriginX, mapOriginZ, mapSize, rng);
                }
                placedSheds.add(shed);
            }
            SettlementPlan.BuildingLot firstShed = placedSheds.get(0);
            SettlementPlan.BuildingLot ysoldeLot = tryPlaceLotNear(
                    lots, occupiedBoxes, BuildingType.YSOLDE_COTTAGE, "cart_yard_and_sheds",
                    firstShed.centerX() + 12, firstShed.centerZ() + 8, 9, 8, Direction.NORTH,
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 26, false);
            if (ysoldeLot == null) {
                forcePlaceLot(lots, occupiedBoxes, BuildingType.YSOLDE_COTTAGE, "cart_yard_and_sheds",
                        firstShed.centerX() + 12, firstShed.centerZ() + 10, 9, 8, Direction.NORTH,
                        gridOriginX, gridOriginZ, gridSize, step, heights, water,
                    tiles, mapOriginX, mapOriginZ, mapSize, rng);
            }
        }

        // 4h. Shrine(s) on local rises
        int shrineCount = tier.mixFor("shrine").roll(rng);
        int shrineWX = gridOriginX + shrineGx * step;
        int shrineWZ = gridOriginZ + shrineGz * step;
        for (int i = 0; i < shrineCount; i++) {
            int sx = i == 0 ? shrineWX : sqX + (int) Math.round(Math.cos(i * 2.1) * effectiveRadius * 0.55);
            int sz = i == 0 ? shrineWZ : sqZ + (int) Math.round(Math.sin(i * 2.1) * effectiveRadius * 0.55);
            tryPlaceLotNear(lots, occupiedBoxes, BuildingType.SHRINE, "shrine_rise",
                    sx, sz, 11, 11, facingToward(sx, sz, sqX, sqZ),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 18, false);
        }

        // 4i. Watchtowers guarding approaches / wall perimeter
        int towerCount = Math.min(tier.mixFor("watchtower").roll(rng), tierNum == 1 ? 2 : (tierNum == 2 ? 6 : 10));
        for (int i = 0; i < towerCount; i++) {
            double ang = (Math.PI * 2.0 * i) / Math.max(1, towerCount) + 0.3;
            int wx = sqX + (int) Math.round(Math.cos(ang) * (effectiveRadius * 0.78));
            int wz = sqZ + (int) Math.round(Math.sin(ang) * (effectiveRadius * 0.78));
            tryPlaceLotNear(lots, occupiedBoxes, BuildingType.WATCHTOWER, "outskirts",
                    wx, wz, 7, 7, facingToward(wx, wz, sqX, sqZ),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 20, false);
        }

        // 4j. Watermill if water exists in the footprint
        if (hasWaterNearby && waterEdgeCell != null && tier.mixFor("watermill").max() > 0) {
            int millX = gridOriginX + waterEdgeCell[0] * step;
            int millZ = gridOriginZ + waterEdgeCell[1] * step;
            Direction toWater = facingToward(millX, millZ,
                    gridOriginX + waterEdgeCell[2] * step, gridOriginZ + waterEdgeCell[3] * step);
            tryPlaceLotNear(lots, occupiedBoxes, BuildingType.WATERMILL, "farms",
                    millX, millZ, 11, 9, toWater,
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 12, true);
        }

        // 4k. Residential Quarter: varied Two-Storey Houses & Cottages along lanes and roads
        List<BlockPos> allLanes = new ArrayList<>();
        allLanes.addAll(resLanePoints);
        allLanes.addAll(roadAnchors);
        allLanes.addAll(shrineLanePoints);
        allLanes.addAll(craftLanePoints);

        int maxResDist = (int) (effectiveRadius * (tierNum >= 2 ? 0.73 : 0.90));
        int twoStoreyCount = Math.min(tier.mixFor("two_storey_house").roll(rng), tierNum == 1 ? 7 : (tierNum == 2 ? 18 : (tierNum == 3 ? 38 : 65)));
        for (int i = 0; i < twoStoreyCount; i++) {
            int w = 9 + rng.nextInt(4);
            int d = 8 + rng.nextInt(3);
            tryPlaceAlongRoad(lots, occupiedBoxes, BuildingType.TWO_STOREY_HOUSE, "residential",
                    allLanes, sqX, sqZ, w, d, squareR + 10, maxResDist,
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
        }

        int cottageCount = Math.min(tier.mixFor("cottage").roll(rng), tierNum == 1 ? 11 : (tierNum == 2 ? 20 : (tierNum == 3 ? 28 : 38)));
        for (int i = 0; i < cottageCount; i++) {
            int w = 7 + rng.nextInt(4);
            int d = 7 + rng.nextInt(3);
            tryPlaceAlongRoad(lots, occupiedBoxes, BuildingType.COTTAGE, "residential",
                    allLanes, sqX, sqZ, w, d, squareR + 12, effectiveRadius - 10,
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
        }

        // 4l. Farmhouses with Barns near outer edge (outside walls on Tiers 2–4)
        int farmHouseCount = Math.min(tier.mixFor("farmhouse_barn").roll(rng), tierNum == 1 ? 3 : 10);
        for (int i = 0; i < farmHouseCount; i++) {
            double ang = (i * 2.2) + 1.1;
            double frac = tierNum >= 2 ? 0.86 : 0.72;
            int fx = sqX + (int) Math.round(Math.cos(ang) * (effectiveRadius * frac));
            int fz = sqZ + (int) Math.round(Math.sin(ang) * (effectiveRadius * frac));
            tryPlaceLotNear(lots, occupiedBoxes, BuildingType.FARMHOUSE_BARN, "farms",
                    fx, fz, 13, 10, facingToward(fx, fz, sqX, sqZ),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 22, false);
        }

        // Fill up toward tier.minBuildings smoothly along lanes/open pockets without forcing cliffs
        int targetFill = Math.min(tier.minBuildings(), tierNum == 1 ? 35 : (tierNum == 2 ? 72 : (tierNum == 3 ? 145 : 230)));
        int safety = 0;
        int maxSafety = tierNum == 1 ? 36 : (tierNum == 2 ? 90 : (tierNum == 3 ? 180 : 280));
        while (lots.size() < targetFill && safety++ < maxSafety) {
            int w = 7 + rng.nextInt(4);
            int d = 7 + rng.nextInt(3);
            BuildingType fillType = (safety % 3 == 0) ? BuildingType.TWO_STOREY_HOUSE
                    : (safety % 5 == 0 ? BuildingType.TOWNHOUSE : BuildingType.COTTAGE);
            if (tierNum >= 2 && !modern) {
                // Market towns and the kingdom's cities fill out with half-timber and brick row houses (§16j).
                fillType = (safety % 3 == 0) ? BuildingType.TWO_STOREY_HOUSE : BuildingType.ROW_HOUSE;
                w = fillType == BuildingType.ROW_HOUSE ? 8 + rng.nextInt(3) : w;
                d = fillType == BuildingType.ROW_HOUSE ? 10 + rng.nextInt(2) : d;
            }
            if (modern) {
                // The mid-century city fills out with flats and shop rows, not cottages (§16j).
                fillType = (safety % 3 == 0) ? BuildingType.SHOP_ROW : BuildingType.APARTMENT_BLOCK;
                w = fillType == BuildingType.SHOP_ROW ? 15 + rng.nextInt(3) : 13 + rng.nextInt(4);
                d = fillType == BuildingType.SHOP_ROW ? 9 : 11 + rng.nextInt(2);
            }
            if (tryPlaceAlongRoad(lots, occupiedBoxes, fillType, "residential",
                    allLanes, sqX, sqZ, w, d, squareR + 8, maxResDist,
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng) == null) {
                double ang = rng.nextDouble() * Math.PI * 2.0;
                double dist = (squareR + 14) + rng.nextDouble() * Math.max(20, maxResDist - squareR - 18);
                int fx = sqX + (int) Math.round(Math.cos(ang) * dist);
                int fz = sqZ + (int) Math.round(Math.sin(ang) * dist);
                tryPlaceLotNear(lots, occupiedBoxes, fillType, "residential",
                        fx, fz, w, d, facingToward(fx, fz, sqX, sqZ),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 14, false);
            }
        }

        // Tier 1 TRAIN_HALT at the town edge on the trade road near the cart yard (ONLY if it fits without moving anything!)
        if (tierNum == 1 && lineHalt == null && !modern && tier.continentOf().railFrom() == 1) {
            placeHalt(lots, occupiedBoxes, tier.continentOf(), cartGx, cartGz, sqX, sqZ, mainDirX, mainDirZ, perpDirX, perpDirZ,
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
        }

        // 4l. Every door gets a footpath to the nearest road, lane or square (lots placed by search or by force used to
        //     stand alone in the grass with no way in).
        List<int[]> lotRects = new ArrayList<>();
        for (SettlementPlan.BuildingLot l : lots) lotRects.add(lotRect(l));
        // The station's street comes first, so the paths of the houses near it can join it.
        Map<Long, Integer> stationStreet = new HashMap<>();
        Set<Integer> streetLots = new HashSet<>();
        for (int li = 0; li < lots.size(); li++) {
            BuildingType lt = lots.get(li).type();
            if ((lt == BuildingType.TRAIN_STATION || lt == BuildingType.TRAIN_HALT || lt == BuildingType.AIRSHIP_DOCK || lt == BuildingType.FERRY_DOCK
                    || lt == BuildingType.CABLE_STATION)
                    && layStationStreet(sampler, tiles, mapOriginX, mapOriginZ, mapSize, sqX, sqZ, lots, li, lotRects, railGround,
                    tierNum, gridOriginX, gridOriginZ, gridSize, step, heights, water, stationStreet)) streetLots.add(li);
        }
        for (int li = 0; li < lots.size(); li++) {
            SettlementPlan.BuildingLot l = lots.get(li);
            BuildingType lt = l.type();
            if (streetLots.contains(li)) continue;
            if (lt == BuildingType.ASSOCIATION_OFFICE || lt == BuildingType.MARKET_STALL || lt == BuildingType.GATE_TOWER
                    || lt == BuildingType.QUAY
                    || (tierNum > 1 && lt == BuildingType.WATCHTOWER)) continue; // Wall towers are reached from the wall.
            int[] dl = lt.doorOutsideLocal(l.width(), l.depth());
            BlockPos door = l.toWorld(dl[0], 0, dl[1]);
            layFootpath(sampler, tiles, mapOriginX, mapOriginZ, mapSize, door.getX(), door.getZ(), lotRects, li,
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, bridges);
        }

        // 4m. Tier 3-4 Terraced Hillside Districts: turn sloped lanes into stone stair lanes and paint stone
        //     retaining walls along downhill terrace edges (strictly keeping off doors, footpaths, roads, and water; §15b)
        if (dense) {
            applyHillsideTerracing(tiles, mapOriginX, mapOriginZ, mapSize, lots, lotRects,
                    gridOriginX, gridOriginZ, gridSize, step, heights, water);
            for (long k : stationStreet.keySet()) { // It has its own slope: no stair lane or terrace wall in it.
                int kx = SettlementPlan.columnX(k), kz = SettlementPlan.columnZ(k);
                setTile(tiles, mapOriginX, mapOriginZ, mapSize, kx, kz, SettlementPlan.TILE_LANE);
            }
        }

        // 5. Terraced crop fields, orchards, and animal pens outside the houses / outer walls
        List<SettlementPlan.FarmPatch> farms = new ArrayList<>();
        int farmTarget = tierNum == 1 ? 11 : (tierNum == 2 ? 14 : (tierNum == 3 ? 18 : 24));
        int farmAttempts = 0;
        for (int i = 0; i < farmTarget && farmAttempts < farmTarget * 6; farmAttempts++) {
            double ang = rng.nextDouble() * Math.PI * 2.0;
            double minF = tierNum >= 2 ? 0.82 : 0.58;
            double dist = effectiveRadius * (minF + rng.nextDouble() * (0.96 - minF));
            int fx = sqX + (int) Math.round(Math.cos(ang) * dist);
            int fz = sqZ + (int) Math.round(Math.sin(ang) * dist);
            int hw = 6 + rng.nextInt(4);
            int hd = 5 + rng.nextInt(4);
            if (!canReserveRect(occupiedBoxes, fx - hw - 1, fz - hd - 1, fx + hw + 1, fz + hd + 1)) continue;
            if (rectHitsWaterOrRoad(fx - hw, fz - hd, fx + hw, fz + hd,
                    gridOriginX, gridOriginZ, gridSize, step, water, tiles, mapOriginX, mapOriginZ, mapSize)) continue;
            int minH = Integer.MAX_VALUE, maxH = Integer.MIN_VALUE;
            for (int dz = -hd; dz <= hd; dz += 4) {
                for (int dx = -hw; dx <= hw; dx += 4) {
                    int h = heightAtGrid(fx + dx, fz + dz, gridOriginX, gridOriginZ, gridSize, step, heights);
                    minH = Math.min(minH, h);
                    maxH = Math.max(maxH, h);
                }
            }
            if (maxH - minH > 7) continue;

            byte kind;
            if (i % 5 < 3) kind = SettlementPlan.TILE_FARM;
            else if (i % 5 == 3) kind = SettlementPlan.TILE_ORCHARD;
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

        // 6. Tier 1 partial palisade and hedge arcs (Tiers 2-4 have full terrain-hugging stone walls above)
        if (tierNum == 1 && !modern) {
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
                    if (sampleWater(wx, wz, gridOriginX, gridOriginZ, gridSize, step, water)) continue;
                    byte existing = getTile(tiles, mapOriginX, mapOriginZ, mapSize, wx, wz);
                    if (existing == SettlementPlan.TILE_MAIN_ROAD || existing == SettlementPlan.TILE_LANE
                            || existing == SettlementPlan.TILE_BRIDGE || existing == SettlementPlan.TILE_APPROACH_ROAD
                            || existing == SettlementPlan.TILE_FOOTPATH) {
                        continue;
                    }
                    if (!canReserveRect(occupiedBoxes, wx - 1, wz - 1, wx + 1, wz + 1)) continue;
                    setTile(tiles, mapOriginX, mapOriginZ, mapSize, wx, wz, edgeKind);
                }
            }
        }

        // 7. Key square props, street lamps, benches, and distributed leisure perches
        BlockPos wellPos = new BlockPos(sqX - 8, heightAtGrid(sqX - 8, sqZ + 5, gridOriginX, gridOriginZ, gridSize, step, heights), sqZ + 5);
        BlockPos noticePos = new BlockPos(sqX + 7, heightAtGrid(sqX + 7, sqZ + 6, gridOriginX, gridOriginZ, gridSize, step, heights), sqZ + 6);

        // Lamp posts never stand in a doorway or on the path to one (owner playtest 2026-12-14: "lanterns blocking
        // the front door of houses"). Keep them 3 blocks from every door front, out of every lot and off paths.
        List<BlockPos> doorFronts = new ArrayList<>();
        for (SettlementPlan.BuildingLot l : lots) {
            int[] dl = l.type().doorOutsideLocal(l.width(), l.depth());
            doorFronts.add(l.toWorld(dl[0], 0, dl[1]));
        }
        List<BlockPos> lampSpots = new ArrayList<>();
        int[][] sqLamps = {{-9, -9}, {9, -9}, {-9, 9}, {9, 9}};
        for (int[] lp : sqLamps) {
            int lx = sqX + lp[0], lz = sqZ + lp[1];
            if (!lampSpotClear(lx, lz, doorFronts, lotRects, tiles, mapOriginX, mapOriginZ, mapSize)) continue;
            lampSpots.add(new BlockPos(lx, heightAtGrid(lx, lz, gridOriginX, gridOriginZ, gridSize, step, heights), lz));
        }
        if (dense) {
            // Steady ~14-block lamp spacing along Tier 3-4 main avenues (never in doorways or on paths)
            for (BlockPos rp : roadAnchors) {
                boolean tooClose = false;
                for (BlockPos ex : lampSpots) {
                    if (ex.distSqr(rp) < 13 * 13) { tooClose = true; break; }
                }
                if (tooClose) continue;
                int[][] offsets = {{4, 0}, {-4, 0}, {0, 4}, {0, -4}, {4, 4}, {-4, -4}};
                for (int[] off : offsets) {
                    int lx = rp.getX() + off[0];
                    int lz = rp.getZ() + off[1];
                    if (getTile(tiles, mapOriginX, mapOriginZ, mapSize, lx, lz) == SettlementPlan.TILE_NONE
                            && touchesStreet(tiles, mapOriginX, mapOriginZ, mapSize, lx, lz)
                            && canReserveRect(occupiedBoxes, lx, lz, lx, lz)
                            && lampSpotClear(lx, lz, doorFronts, lotRects, tiles, mapOriginX, mapOriginZ, mapSize)
                            && !sampleWater(lx, lz, gridOriginX, gridOriginZ, gridSize, step, water)) {
                        lampSpots.add(new BlockPos(lx, heightAtGrid(lx, lz, gridOriginX, gridOriginZ, gridSize, step, heights), lz));
                        break;
                    }
                }
            }
        } else {
            int lampStride = Math.max(4, roadAnchors.size() / (tierNum == 1 ? 14 : 22));
            for (int i = 0; i < roadAnchors.size(); i += lampStride) {
                BlockPos rp = roadAnchors.get(i);
                int lx = rp.getX() + 3;
                int lz = rp.getZ() + 2;
                if (getTile(tiles, mapOriginX, mapOriginZ, mapSize, lx, lz) == SettlementPlan.TILE_NONE
                        && canReserveRect(occupiedBoxes, lx, lz, lx, lz)
                        && lampSpotClear(lx, lz, doorFronts, lotRects, tiles, mapOriginX, mapOriginZ, mapSize)
                        && !sampleWater(lx, lz, gridOriginX, gridOriginZ, gridSize, step, water)) {
                    lampSpots.add(new BlockPos(lx, heightAtGrid(lx, lz, gridOriginX, gridOriginZ, gridSize, step, heights), lz));
                }
            }
        }

        // 7b. Tier 3-4 City Entry Stone Arches spanning main avenues & Plaza/Street Props (fountain/statue, post box, bins)
        List<SettlementPlan.StreetArch> streetArches = new ArrayList<>();
        List<SettlementPlan.PlazaProp> plazaProps = new ArrayList<>();
        if (dense) {
            // Stone arches spanning the main road approaches where they enter the city
            double archMinR = effectiveRadius * 0.56;
            double archMaxR = effectiveRadius * 0.74;
            for (int i = 1; i < roadAnchors.size() - 1 && streetArches.size() < 4; i++) {
                BlockPos rp = roadAnchors.get(i);
                double dSq = Math.hypot(rp.getX() - sqX, rp.getZ() - sqZ);
                if (dSq < archMinR || dSq > archMaxR) continue;
                if (sampleWater(rp.getX(), rp.getZ(), gridOriginX, gridOriginZ, gridSize, step, water)) continue;
                if (getTile(tiles, mapOriginX, mapOriginZ, mapSize, rp.getX(), rp.getZ()) != SettlementPlan.TILE_MAIN_ROAD) continue;
                boolean nearExisting = false;
                for (SettlementPlan.StreetArch a : streetArches) {
                    if (Math.hypot(a.x() - rp.getX(), a.z() - rp.getZ()) < 48) { nearExisting = true; break; }
                }
                if (nearExisting) continue;
                // Keep clear of bridges, gate towers, and any building lots
                boolean blocked = false;
                for (SettlementPlan.BuildingLot l : lots) {
                    if (Math.hypot(l.centerX() - rp.getX(), l.centerZ() - rp.getZ()) < 16) { blocked = true; break; }
                }
                if (blocked) continue;
                for (int dz = -6; dz <= 6 && !blocked; dz += 2) {
                    for (int dx = -6; dx <= 6; dx += 2) {
                        byte t = getTile(tiles, mapOriginX, mapOriginZ, mapSize, rp.getX() + dx, rp.getZ() + dz);
                        if (t == SettlementPlan.TILE_BRIDGE || t == SettlementPlan.TILE_STONE_WALL) { blocked = true; break; }
                    }
                }
                if (blocked) continue;
                BlockPos prevP = roadAnchors.get(i - 1);
                BlockPos nextP = roadAnchors.get(i + 1);
                Direction.Axis roadAxis = Math.abs(nextP.getX() - prevP.getX()) >= Math.abs(nextP.getZ() - prevP.getZ())
                        ? Direction.Axis.X : Direction.Axis.Z;
                int ay = heightAtGrid(rp.getX(), rp.getZ(), gridOriginX, gridOriginZ, gridSize, step, heights);
                // The piers (lateral +-4..5, along +-1; see SettlementTerrainBuilder.buildStreetArch) must stand on
                // open verge: not on the carriageway (curved or wide road), a lane, a footpath, a lot, a lamp, or in
                // front of a door, and on ground close to the road's level so the arch doesn't bury itself in a bank.
                int psx = roadAxis == Direction.Axis.Z ? 1 : 0, psz = roadAxis == Direction.Axis.Z ? 0 : 1;
                int pax = roadAxis == Direction.Axis.Z ? 0 : 1, paz = roadAxis == Direction.Axis.Z ? 1 : 0;
                for (int side = -1; side <= 1 && !blocked; side += 2) {
                    for (int p = 4; p <= 5 && !blocked; p++) {
                        for (int d = -1; d <= 1; d++) {
                            int px = rp.getX() + psx * side * p + pax * d;
                            int pz = rp.getZ() + psz * side * p + paz * d;
                            if (!propCellClear(px, pz, doorFronts, lotRects, tiles, mapOriginX, mapOriginZ, mapSize, lampSpots, true)
                                    || sampleWater(px, pz, gridOriginX, gridOriginZ, gridSize, step, water)
                                    || Math.abs(heightAtGrid(px, pz, gridOriginX, gridOriginZ, gridSize, step, heights) - ay) > 2) {
                                blocked = true;
                                break;
                            }
                        }
                    }
                }
                if (blocked) continue;
                streetArches.add(new SettlementPlan.StreetArch(rp.getX(), ay, rp.getZ(), roadAxis));
            }

            // Craft Square centerpiece: Fountain or Statue (grounded on paving, clear of lots/doors)
            // Props keep clear of the well, notice board, square benches, lamps and the cart yard as well as doors/paths.
            List<BlockPos> propAvoid = new ArrayList<>(lampSpots);
            propAvoid.add(wellPos);
            propAvoid.add(noticePos);
            for (int[] bo : new int[][]{{-5, 8}, {5, -8}, {-8, -2}, {8, 2}}) propAvoid.add(new BlockPos(sqX + bo[0], sqY, sqZ + bo[1]));
            boolean clearOfCartYard = Math.abs(craftCenterX - cartYardCenter.getX()) > 9
                    || Math.abs(craftCenterZ - cartYardCenter.getZ()) > 9;
            if (clearOfCartYard && propAreaClear(craftCenterX, craftCenterZ, 2, doorFronts, lotRects, tiles, mapOriginX, mapOriginZ, mapSize, propAvoid)
                    && !sampleWater(craftCenterX, craftCenterZ, gridOriginX, gridOriginZ, gridSize, step, water)) {
                SettlementPlan.PropKind centerKind = (seed & 1L) == 0 ? SettlementPlan.PropKind.FOUNTAIN : SettlementPlan.PropKind.STATUE;
                plazaProps.add(new SettlementPlan.PlazaProp(
                        craftCenterX, heightAtGrid(craftCenterX, craftCenterZ, gridOriginX, gridOriginZ, gridSize, step, heights),
                        craftCenterZ, centerKind));
            }
            // Secondary Statue in Market Square alcove (well outside the Awakening Crystal setting)
            int statX = sqX + (SettlementPlan.crystalSettingRadius(tierNum) + 5);
            int statZ = sqZ - 5;
            if (getTile(tiles, mapOriginX, mapOriginZ, mapSize, statX, statZ) == SettlementPlan.TILE_SQUARE
                    && propAreaClear(statX, statZ, 1, doorFronts, lotRects, tiles, mapOriginX, mapOriginZ, mapSize, propAvoid)) {
                plazaProps.add(new SettlementPlan.PlazaProp(statX, sqY, statZ, SettlementPlan.PropKind.STATUE));
            }
            // Post boxes at Market Square & Craft Square
            int[][] postSpots = {{sqX - 10, sqZ - 4}, {craftCenterX + 6, craftCenterZ + 4}};
            for (int[] ps : postSpots) {
                if (propAreaClear(ps[0], ps[1], 0, doorFronts, lotRects, tiles, mapOriginX, mapOriginZ, mapSize, propAvoid)
                        && !sampleWater(ps[0], ps[1], gridOriginX, gridOriginZ, gridSize, step, water)) {
                    plazaProps.add(new SettlementPlan.PlazaProp(
                            ps[0], heightAtGrid(ps[0], ps[1], gridOriginX, gridOriginZ, gridSize, step, heights),
                            ps[1], SettlementPlan.PropKind.POST_BOX));
                }
            }
            // Street bins tucked neatly beside plaza benches and steady main-street lamps
            int binsAdded = 0;
            for (int i = 0; i < lampSpots.size() && binsAdded < 10; i += 3) {
                BlockPos lp = lampSpots.get(i);
                int bx = lp.getX() + 1, bz = lp.getZ();
                if (propCellClear(bx, bz, doorFronts, lotRects, tiles, mapOriginX, mapOriginZ, mapSize, List.of(), true)
                        && getTile(tiles, mapOriginX, mapOriginZ, mapSize, bx, bz) == SettlementPlan.TILE_NONE
                        && !sampleWater(bx, bz, gridOriginX, gridOriginZ, gridSize, step, water)) {
                    plazaProps.add(new SettlementPlan.PlazaProp(
                            bx, heightAtGrid(bx, bz, gridOriginX, gridOriginZ, gridSize, step, heights),
                            bz, SettlementPlan.PropKind.BIN));
                    binsAdded++;
                }
            }
        }

        List<BlockPos> benchSpots = new ArrayList<>();
        int[][] sqBenches = {{-5, 8}, {5, -8}, {-8, -2}, {8, 2}};
        for (int[] bp : sqBenches) {
            int bx = sqX + bp[0], bz = sqZ + bp[1];
            benchSpots.add(new BlockPos(bx, heightAtGrid(bx, bz, gridOriginX, gridOriginZ, gridSize, step, heights), bz));
        }

        List<BlockPos> leisureSpots = new ArrayList<>();
        if (innLot != null) {
            leisureSpots.add(innLot.toWorld(innLot.width() / 2, 1, innLot.depth() / 2));
        }
        // Beside the crystal's setting, not inside the fountain or on the pedestal.
        int besideCrystal = SettlementPlan.crystalSettingRadius(tierNum) + 2;
        leisureSpots.add(squareCenter.offset(0, 1, besideCrystal));
        leisureSpots.add(wellPos.above());
        for (BlockPos b : benchSpots) leisureSpots.add(b.above());
        SettlementPlan.BuildingLot shrineLot = lots.stream()
                .filter(l -> l.type() == BuildingType.SHRINE || l.type() == BuildingType.TEMPLE).findFirst().orElse(null);
        if (shrineLot != null) leisureSpots.add(shrineLot.frontDoorOutside());
        if (hasWaterNearby && waterEdgeCell != null) {
            int rx = gridOriginX + waterEdgeCell[0] * step;
            int rz = gridOriginZ + waterEdgeCell[1] * step;
            leisureSpots.add(new BlockPos(rx, heightAtGrid(rx, rz, gridOriginX, gridOriginZ, gridSize, step, heights) + 1, rz));
        }

        // 7b. Tier 3-4: the promenade along the city's shore (§34), before the trees so none is planted on it.
        if (modern && hasWaterNearby) {
            WaterfrontPlanner.paint(tiles, mapOriginX, mapOriginZ, mapSize, gridOriginX, gridOriginZ, gridSize, step,
                    heights, water, lotRects, sqX, sqZ, effectiveRadius);
        }

        // 8. Trees the townsfolk planted themselves: a showpiece ring in the square, rows along the streets and a tree
        //    in some back yards. One species for the whole town, never the biome's own wild tree.
        List<SettlementPlan.PlantedTree> planted = new ArrayList<>();
        List<BlockPos> avoidProps = new ArrayList<>(lampSpots);
        avoidProps.addAll(benchSpots);
        avoidProps.add(wellPos);
        avoidProps.add(noticePos);
        avoidProps.add(cartYardCenter);
        for (int i = 0; i < 32 && countKind(planted, SettlementPlan.TreeKind.SQUARE) < 4; i++) {
            double a = (Math.PI * 2.0 * (i % 16)) / 16.0 + Math.PI / 16.0;
            double rad = i < 16 ? 11.5 : 9.0;
            int tx = sqX + (int) Math.round(Math.cos(a) * rad);
            int tz = sqZ + (int) Math.round(Math.sin(a) * rad);
            if (getTile(tiles, mapOriginX, mapOriginZ, mapSize, tx, tz) != SettlementPlan.TILE_SQUARE) continue;
            if (!treeSpotFree(tx, tz, 3, 3, lotRects, avoidProps, planted, 7, false,
                    tiles, mapOriginX, mapOriginZ, mapSize, gridOriginX, gridOriginZ, gridSize, step, water)) continue;
            planted.add(new SettlementPlan.PlantedTree(tx, tz, SettlementPlan.TreeKind.SQUARE));
        }
        List<BlockPos> streetPoints = new ArrayList<>(roadAnchors);
        streetPoints.addAll(allLanes);
        for (int i = 0; i < streetPoints.size() && countKind(planted, SettlementPlan.TreeKind.STREET) < 28; i++) {
            BlockPos p = streetPoints.get(i);
            double dSq = Math.hypot(p.getX() - sqX, p.getZ() - sqZ);
            if (dSq < 18 || dSq > effectiveRadius * 0.8) continue;
            // Find the road verge next to this point: an empty column 1 block past the paving.
            boolean done = false;
            for (int r = 2; r <= 5 && !done; r++) {
                for (int k = 0; k < 8 && !done; k++) {
                    double a = (Math.PI * 2.0 * k) / 8.0 + (i & 1) * Math.PI;
                    int tx = p.getX() + (int) Math.round(Math.cos(a) * r);
                    int tz = p.getZ() + (int) Math.round(Math.sin(a) * r);
                    if (getTile(tiles, mapOriginX, mapOriginZ, mapSize, tx, tz) != SettlementPlan.TILE_NONE) continue;
                    if (!touchesStreet(tiles, mapOriginX, mapOriginZ, mapSize, tx, tz)) continue;
                    if (!treeSpotFree(tx, tz, 4, 5, lotRects, avoidProps, planted, 9, true,
                            tiles, mapOriginX, mapOriginZ, mapSize, gridOriginX, gridOriginZ, gridSize, step, water)) continue;
                    planted.add(new SettlementPlan.PlantedTree(tx, tz, SettlementPlan.TreeKind.STREET));
                    done = true;
                }
            }
        }
        for (SettlementPlan.BuildingLot l : lots) {
            BuildingType t = l.type();
            if (t != BuildingType.COTTAGE && t != BuildingType.TWO_STOREY_HOUSE && t != BuildingType.TOWNHOUSE
                    && t != BuildingType.FARMHOUSE_BARN && t != BuildingType.YSOLDE_COTTAGE && !OldTownHouses.is(t)) continue;
            if (rng.nextInt(10) >= 6) continue;
            int[][] spots = {{-5, l.depth() + 3}, {l.width() + 4, l.depth() + 3}, {-5, l.depth() / 2}, {l.width() + 4, l.depth() / 2}};
            int start = rng.nextInt(spots.length);
            for (int k = 0; k < spots.length; k++) {
                int[] sp = spots[(start + k) % spots.length];
                BlockPos w = l.toWorld(sp[0], 0, sp[1]);
                if (getTile(tiles, mapOriginX, mapOriginZ, mapSize, w.getX(), w.getZ()) != SettlementPlan.TILE_NONE) continue;
                if (!treeSpotFree(w.getX(), w.getZ(), 4, 5, lotRects, avoidProps, planted, 6, true,
                        tiles, mapOriginX, mapOriginZ, mapSize, gridOriginX, gridOriginZ, gridSize, step, water)) continue;
                planted.add(new SettlementPlan.PlantedTree(w.getX(), w.getZ(), SettlementPlan.TreeKind.YARD));
                break;
            }
        }
        int plantedSpecies = Math.floorMod((int) (seed ^ (seed >>> 29)), 4);

        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
        ProjectZero.LOGGER.info("Planned tier {} at {} in {} ms (radius={}, lots={})",
                tierNum, squareCenter.toShortString(), elapsedMs, effectiveRadius, lots.size());

        SettlementPlan plan = new SettlementPlan(
                seed, tierNum, tier.id(), paletteId,
                squareCenter, effectiveRadius,
                gridOriginX, gridOriginZ, gridSize, step,
                heights, water,
                mapOriginX, mapOriginZ, mapSize, tiles,
                lots, farms, lampSpots, benchSpots, leisureSpots,
                wellPos, noticePos, cartYardCenter,
                bridges, bridgeLandings(sampler, bridges, tiles, mapOriginX, mapOriginZ, mapSize, lots), terraceHeights, stationStreet, planted, plantedSpecies,
                streetArches, plazaProps,
                bestSqScore, hasWaterNearby, elapsedMs,
                tier.continent(), modern
        );
        return plan;
    }

    // ------------------------------------------------------------------ modern terraced districts (§34e)

    /**
     * Plans terraced rows of modern townhomes on sloped grid blocks (slope 4..14 blocks across the block) in
     * second-continent Tier 3–4 cities (§34e, §36b). Never runs for kingdom cities or Tier 1–2 towns.
     */
    private static void planTerracedBlocks(
            TerrainSampler sampler, List<int[]> gridStreets,
            List<SettlementPlan.BuildingLot> lots, List<int[]> occupied,
            byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize,
            int gridOriginX, int gridOriginZ, int gridSize, int step,
            int[] heights, boolean[] water,
            int sqX, int sqZ, int effectiveRadius, int tierNum, long seed,
            Map<Long, Integer> terraceHeights
    ) {
        TreeSet<Integer> xSet = new TreeSet<>(), zSet = new TreeSet<>();
        for (int[] st : gridStreets) {
            if (st[0] == 1) xSet.add(st[1]);
            else zSet.add(st[1]);
        }
        List<Integer> xs = new ArrayList<>(xSet);
        List<Integer> zs = new ArrayList<>(zSet);
        RandomSource tRng = RandomSource.create(seed ^ 0x7E44ACE5L);
        int cTotal = 0, cOcc = 0, cTile = 0, cSlope = 0, cAxis = 0, cStreet = 0, cFloor = 0, cWall = 0, cLane = 0, cPlaced = 0;

        for (int ix = 0; ix < xs.size() - 1; ix++) {
            int sx0 = xs.get(ix), sx1 = xs.get(ix + 1);
            int gapX = sx1 - sx0;
            if (gapX < 34 || gapX > 48) continue;
            int bx0 = sx0 + 3, bx1 = sx1 - 3;

            for (int iz = 0; iz < zs.size() - 1; iz++) {
                int sz0 = zs.get(iz), sz1 = zs.get(iz + 1);
                int gapZ = sz1 - sz0;
                if (gapZ < 34 || gapZ > 48) continue;
                int bz0 = sz0 + 3, bz1 = sz1 - 3;

                int midX = (bx0 + bx1) / 2, midZ = (bz0 + bz1) / 2;
                double distFrac = Math.hypot(midX - sqX, midZ - sqZ) / Math.max(1.0, effectiveRadius);
                if (tierNum == 4 && distFrac < 0.36) continue; // Keep downtown core for skyscrapers.
                if (distFrac > 0.78) continue;
                cTotal++;
                if (!canReserveRect(occupied, bx0, bz0, bx1, bz1)) { cOcc++; continue; }

                // Ensure block interior is dry and free of streets, squares, bridges, or walls.
                boolean blocked = false;
                int minH = Integer.MAX_VALUE, maxH = Integer.MIN_VALUE;
                for (int z = bz0; z <= bz1 && !blocked; z += 2) {
                    for (int x = bx0; x <= bx1; x += 2) {
                        if (sampleWater(x, z, gridOriginX, gridOriginZ, gridSize, step, water)) { blocked = true; break; }
                        byte t = getTile(tiles, mapOriginX, mapOriginZ, mapSize, x, z);
                        if (t != SettlementPlan.TILE_NONE) { blocked = true; break; }
                        int h = sampler.surfaceY(x, z);
                        minH = Math.min(minH, h);
                        maxH = Math.max(maxH, h);
                    }
                }
                if (blocked) { cTile++; continue; }
                int slope = maxH - minH;
                if (slope < 4 || slope > 14) { cSlope++; continue; }

                // Primary slope axis (along Z vs along X).
                int sumN = 0, sumS = 0, sumW = 0, sumE = 0, cnt = 0;
                for (int x = bx0; x <= bx1; x += 4) {
                    sumN += sampler.surfaceY(x, bz0);
                    sumS += sampler.surfaceY(x, bz1);
                    cnt++;
                }
                int cntZ = 0;
                for (int z = bz0; z <= bz1; z += 4) {
                    sumW += sampler.surfaceY(bx0, z);
                    sumE += sampler.surfaceY(bx1, z);
                    cntZ++;
                }
                int dzSlope = (sumS - sumN) / Math.max(1, cnt);
                int dxSlope = (sumE - sumW) / Math.max(1, cntZ);
                boolean alongZ = Math.abs(dzSlope) >= Math.abs(dxSlope);
                int primaryDelta = alongZ ? dzSlope : dxSlope;
                if (Math.abs(primaryDelta) < 3) { cAxis++; continue; } // Slope is too diagonal/flat for crisp terraced rows.
                int upSign = primaryDelta >= 0 ? 1 : -1;

                // s runs 0..lenS-1 from downhill edge to uphill edge; a runs 0..lenA-1 across the row.
                int lenS = alongZ ? (bz1 - bz0 + 1) : (bx1 - bx0 + 1);
                int lenA = alongZ ? (bx1 - bx0 + 1) : (bz1 - bz0 + 1);
                if (lenS < 33 || lenA < 31) continue;

                // Check uphill streets along side edges (a = -1 and a = lenA) and end streets (s = -1 and s = lenS).
                int lowRoadHits = 0, highRoadHits = 0;
                int downEndHits = 0, upEndHits = 0;
                for (int s = 0; s < lenS; s++) {
                    int[] pLow = terraceCoord(bx0, bz0, bx1, bz1, alongZ, upSign, -1, s);
                    int[] pHigh = terraceCoord(bx0, bz0, bx1, bz1, alongZ, upSign, lenA, s);
                    if (isMainRoadTile(tiles, mapOriginX, mapOriginZ, mapSize, pLow[0], pLow[1])) lowRoadHits++;
                    if (isMainRoadTile(tiles, mapOriginX, mapOriginZ, mapSize, pHigh[0], pHigh[1])) highRoadHits++;
                }
                for (int a = 0; a < lenA; a++) {
                    int[] pDown = terraceCoord(bx0, bz0, bx1, bz1, alongZ, upSign, a, -1);
                    int[] pUp = terraceCoord(bx0, bz0, bx1, bz1, alongZ, upSign, a, lenS);
                    if (isMainRoadTile(tiles, mapOriginX, mapOriginZ, mapSize, pDown[0], pDown[1])) downEndHits++;
                    if (isMainRoadTile(tiles, mapOriginX, mapOriginZ, mapSize, pUp[0], pUp[1])) upEndHits++;
                }
                boolean hasLowStreet = lowRoadHits >= lenS * 7 / 10;
                boolean hasHighStreet = highRoadHits >= lenS * 7 / 10;
                if (!hasLowStreet && !hasHighStreet) { cStreet++; continue; }
                if (downEndHits < lenA / 2 && upEndHits < lenA / 2) { cStreet++; continue; }

                // Two homes per row, width 10, depth 9, with a 4-block gap so terraceOwner stays unbroken across s = 18.
                int w = 10, d = 9;
                int aStart0 = (lenA - (2 * w + 4)) / 2;
                int aStart1 = aStart0 + w + 4;
                if (aStart0 < 4 || aStart1 + w > lenA - 4) continue;

                // Row 0 (downhill): front at s = 4 (doorOutside at s = 3), back at s = 12.
                // Row 1 (uphill): back at s = 20 (wall rim 2 out = s = 18), front at s = 28 (doorOutside at s = 29).
                int s0Front = 4, s0Back = s0Front + d - 1;
                int s1Back = 20, s1Front = s1Back + d - 1;
                if (s1Front + 1 >= lenS - 2) continue;

                Direction face0 = alongZ ? (upSign > 0 ? Direction.NORTH : Direction.SOUTH)
                        : (upSign > 0 ? Direction.WEST : Direction.EAST);
                Direction face1 = face0.getOpposite();

                int[] r0Sample = sampleRowHeights(sampler, bx0, bz0, bx1, bz1, alongZ, upSign, aStart0, aStart1 + w - 1, s0Front, s0Back);
                int[] r1Sample = sampleRowHeights(sampler, bx0, bz0, bx1, bz1, alongZ, upSign, aStart0, aStart1 + w - 1, s1Back, s1Front);
                // Measure natural ground along the terrace wall line (s = s1Back - 2 = 18).
                int wallS = s1Back - 2;
                int[] wallSample = sampleRowHeights(sampler, bx0, bz0, bx1, bz1, alongZ, upSign, aStart0, aStart1 + w - 1, wallS, wallS);
                // Anchor street heights right outside the block ends so stair lanes step cleanly onto both streets.
                int[] lowLaneRef = terraceCoord(bx0, bz0, bx1, bz1, alongZ, upSign, hasLowStreet ? 0 : lenA - 1, -1);
                int[] highLaneRef = terraceCoord(bx0, bz0, bx1, bz1, alongZ, upSign, hasLowStreet ? 0 : lenA - 1, lenS);
                int floorY0 = Math.max(r0Sample[0], Math.min(r0Sample[1], r0Sample[0] + 3));
                int streetDownY = downEndHits >= lenA / 2 ? sampler.surfaceY(lowLaneRef[0], lowLaneRef[1]) : floorY0;
                int streetUpY = upEndHits >= lenA / 2 ? sampler.surfaceY(highLaneRef[0], highLaneRef[1]) : Math.max(floorY0 + 2, r1Sample[1]);
                // Keep Row 0 within reach of the downhill street (s = -1 -> s0Front-1 = 3: 4 steps = 2 blocks).
                floorY0 = Math.max(streetDownY - 1, Math.min(floorY0, streetDownY + 2));
                // Seat Row 1 at its median (or at least 2 blocks above the wall line & Row 0) so the terrace wall carries a balustrade.
                int floorY1 = Math.max(Math.max(floorY0 + 2, r1Sample[1]), wallSample[1] + 2);
                floorY1 = Math.min(floorY1, Math.min(r1Sample[0] + 5, wallSample[0] + 7));
                // Keep Row 1 within reach of the uphill street (s1Front+1 = 29 -> lenS = 35: 6 steps = 3 blocks).
                if (upEndHits >= lenA / 2) {
                    floorY1 = Math.max(streetUpY - 2, Math.min(floorY1, streetUpY + 2));
                }
                if (floorY1 < floorY0 + 2 || floorY1 > r1Sample[2] + 4 || floorY0 < r0Sample[0] - 2) { cFloor++; continue; }

                int wallOk = 0;
                for (int a = aStart0; a < aStart1 + w; a++) {
                    int[] wp = terraceCoord(bx0, bz0, bx1, bz1, alongZ, upSign, a, wallS);
                    int drop = floorY1 - sampler.surfaceY(wp[0], wp[1]);
                    if (drop >= 2 && drop <= 7) wallOk++;
                }
                if (wallOk < 6) { cWall++; continue; }

                // Build stair lane half-block profile s = 0..lenS-1 with flat landings at both row footpaths (s = 3 and s = 29).
                int[] laneHalf = buildStairLaneProfile(lenS, streetDownY * 2, streetUpY * 2,
                        s0Front - 1, s0Front, floorY0 * 2,
                        s1Front + 1, Math.min(lenS - 1, s1Front + 1), floorY1 * 2);
                if (laneHalf == null) { cLane++; continue; }
                cPlaced++;

                // Commit all 4 townhome lots.
                int[] lotAs = {aStart0, aStart1};
                for (int a0 : lotAs) {
                    int[] c0 = terraceLotCenter(bx0, bz0, bx1, bz1, alongZ, upSign, a0, a0 + w - 1, s0Front, s0Back, face0);
                    lots.add(new SettlementPlan.BuildingLot(lots.size(), BuildingType.APARTMENT_BLOCK, "terraced",
                            c0[0], floorY0, c0[1], w, d, face0, tRng.nextLong()));
                    int[] c1 = terraceLotCenter(bx0, bz0, bx1, bz1, alongZ, upSign, a0, a0 + w - 1, s1Back, s1Front, face1);
                    lots.add(new SettlementPlan.BuildingLot(lots.size(), BuildingType.APARTMENT_BLOCK, "terraced",
                            c1[0], floorY1, c1[1], w, d, face1, tRng.nextLong()));
                }
                occupied.add(new int[]{bx0, bz0, bx1, bz1});

                // Paint 2-wide TILE_STAIR_LANE beside each uphill street.
                if (hasLowStreet) {
                    for (int s = 0; s < lenS; s++) {
                        for (int a = 0; a <= 1; a++) {
                            int[] p = terraceCoord(bx0, bz0, bx1, bz1, alongZ, upSign, a, s);
                            setTile(tiles, mapOriginX, mapOriginZ, mapSize, p[0], p[1], SettlementPlan.TILE_STAIR_LANE);
                            terraceHeights.put(SettlementPlan.columnKey(p[0], p[1]), laneHalf[s]);
                        }
                    }
                }
                if (hasHighStreet) {
                    for (int s = 0; s < lenS; s++) {
                        for (int a = lenA - 2; a < lenA; a++) {
                            int[] p = terraceCoord(bx0, bz0, bx1, bz1, alongZ, upSign, a, s);
                            setTile(tiles, mapOriginX, mapOriginZ, mapSize, p[0], p[1], SettlementPlan.TILE_STAIR_LANE);
                            terraceHeights.put(SettlementPlan.columnKey(p[0], p[1]), laneHalf[s]);
                        }
                    }
                }

                // Paint flush TILE_FOOTPATH along both rows connecting every door to the stair-lane landing(s).
                int pathMinA = hasLowStreet ? 2 : aStart0;
                int pathMaxA = hasHighStreet ? lenA - 3 : (aStart1 + w - 1);
                for (int a = pathMinA; a <= pathMaxA; a++) {
                    int[] p0 = terraceCoord(bx0, bz0, bx1, bz1, alongZ, upSign, a, s0Front - 1);
                    setTile(tiles, mapOriginX, mapOriginZ, mapSize, p0[0], p0[1], SettlementPlan.TILE_FOOTPATH);
                    terraceHeights.put(SettlementPlan.columnKey(p0[0], p0[1]), floorY0 * 2);

                    int[] p1 = terraceCoord(bx0, bz0, bx1, bz1, alongZ, upSign, a, s1Front + 1);
                    setTile(tiles, mapOriginX, mapOriginZ, mapSize, p1[0], p1[1], SettlementPlan.TILE_FOOTPATH);
                    terraceHeights.put(SettlementPlan.columnKey(p1[0], p1[1]), floorY1 * 2);
                }

                // Paint TILE_TERRACE_WALL along s = s1Back - 2 (2 blocks outside Row 1's back wall).
                for (int a = Math.max(2, aStart0 - 2); a <= Math.min(lenA - 3, aStart1 + w + 1); a++) {
                    int[] wp = terraceCoord(bx0, bz0, bx1, bz1, alongZ, upSign, a, wallS);
                    int drop = floorY1 - sampler.surfaceY(wp[0], wp[1]);
                    if (drop >= 2 && drop <= 7 && getTile(tiles, mapOriginX, mapOriginZ, mapSize, wp[0], wp[1]) == SettlementPlan.TILE_NONE) {
                        setTile(tiles, mapOriginX, mapOriginZ, mapSize, wp[0], wp[1], SettlementPlan.TILE_TERRACE_WALL);
                    }
                }
            }
        }
        ProjectZero.LOGGER.debug("Terraced blocks: placed={}/{} (occ={}, tile={}, slope={}, axis={}, street={}, floor={}, wall={}, lane={})",
                cPlaced, cTotal, cOcc, cTile, cSlope, cAxis, cStreet, cFloor, cWall, cLane);
        if (cPlaced == 0) {
            ProjectZero.LOGGER.info("Terraced blocks: placed=0/{} (xs={}, zs={}, occ={}, tile={}, slope={}, axis={}, street={}, floor={}, wall={}, lane={})",
                    cTotal, xs.size(), zs.size(), cOcc, cTile, cSlope, cAxis, cStreet, cFloor, cWall, cLane);
        }
    }

    private static boolean isMainRoadTile(byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize, int x, int z) {
        return getTile(tiles, mapOriginX, mapOriginZ, mapSize, x, z) == SettlementPlan.TILE_MAIN_ROAD;
    }

    private static int[] terraceCoord(int bx0, int bz0, int bx1, int bz1, boolean alongZ, int upSign, int a, int s) {
        if (alongZ) {
            return new int[]{bx0 + a, upSign > 0 ? bz0 + s : bz1 - s};
        }
        return new int[]{upSign > 0 ? bx0 + s : bx1 - s, bz0 + a};
    }

    private static int[] terraceLotCenter(int bx0, int bz0, int bx1, int bz1, boolean alongZ, int upSign,
                                          int a0, int a1, int s0, int s1, Direction face) {
        int[] p0 = terraceCoord(bx0, bz0, bx1, bz1, alongZ, upSign, a0, s0);
        int[] p1 = terraceCoord(bx0, bz0, bx1, bz1, alongZ, upSign, a1, s1);
        int minX = Math.min(p0[0], p1[0]), maxX = Math.max(p0[0], p1[0]);
        int minZ = Math.min(p0[1], p1[1]), maxZ = Math.max(p0[1], p1[1]);
        int w = a1 - a0 + 1;
        int halfW = w / 2;
        return switch (face) {
            case NORTH -> new int[]{minX + halfW, (minZ + maxZ) / 2};
            case SOUTH -> new int[]{maxX - halfW, (minZ + maxZ) / 2};
            case WEST -> new int[]{(minX + maxX) / 2, minZ + halfW};
            case EAST -> new int[]{(minX + maxX) / 2, maxZ - halfW};
            default -> new int[]{(minX + maxX) / 2, (minZ + maxZ) / 2};
        };
    }

    private static int[] sampleRowHeights(TerrainSampler sampler, int bx0, int bz0, int bx1, int bz1,
                                          boolean alongZ, int upSign, int a0, int a1, int s0, int s1) {
        List<Integer> hs = new ArrayList<>();
        for (int a = a0; a <= a1; a += 3) {
            for (int s = s0; s <= s1; s += 3) {
                int[] p = terraceCoord(bx0, bz0, bx1, bz1, alongZ, upSign, a, s);
                hs.add(sampler.surfaceY(p[0], p[1]));
            }
        }
        Collections.sort(hs);
        return new int[]{hs.get(0), hs.get(hs.size() / 2), hs.get(hs.size() - 1)};
    }

    /** Linear half-block stair lane profile with flat landings, stepping at most 1 half-block per cell. */
    private static int @Nullable [] buildStairLaneProfile(int len, int startHalf, int endHalf,
                                                          int l0a, int l0b, int l0Half,
                                                          int l1a, int l1b, int l1Half) {
        int[] out = new int[len];
        for (int s = 0; s < len; s++) {
            if (s <= l0a) out[s] = interpolateHalf(0, startHalf, l0a, l0Half, s);
            else if (s <= l0b) out[s] = l0Half;
            else if (s < l1a) out[s] = interpolateHalf(l0b, l0Half, l1a, l1Half, s);
            else if (s <= l1b) out[s] = l1Half;
            else out[s] = interpolateHalf(l1b, l1Half, len - 1, endHalf, s);
        }
        for (int s = 1; s < len; s++) {
            if (Math.abs(out[s] - out[s - 1]) > 1) return null;
        }
        return out;
    }

    private static int interpolateHalf(int x0, int y0, int x1, int y1, int x) {
        if (x1 <= x0) return y1;
        return (int) Math.round(y0 + (y1 - y0) * ((x - x0) / (double) (x1 - x0)));
    }

    // ------------------------------------------------------------------ footpaths & planted trees

    /** World rectangle {minX, minZ, maxX, maxZ} of a lot's walls. */
    private static int[] lotRect(SettlementPlan.BuildingLot lot) {
        BlockPos a = lot.toWorld(0, 0, 0);
        BlockPos b = lot.toWorld(lot.width() - 1, 0, lot.depth() - 1);
        return new int[]{Math.min(a.getX(), b.getX()), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()), Math.max(a.getZ(), b.getZ())};
    }

    private static boolean isStreetTile(byte t) {
        return t == SettlementPlan.TILE_MAIN_ROAD || t == SettlementPlan.TILE_LANE || t == SettlementPlan.TILE_SQUARE
                || t == SettlementPlan.TILE_APPROACH_ROAD || t == SettlementPlan.TILE_BRIDGE || t == SettlementPlan.TILE_CRAFT_SQUARE
                || t == SettlementPlan.TILE_STAIR_LANE || t == SettlementPlan.TILE_QUAY_PROMENADE;
    }

    private static boolean touchesStreet(byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize, int x, int z) {
        for (int dz = -2; dz <= 2; dz++) {
            for (int dx = -2; dx <= 2; dx++) {
                byte t = getTile(tiles, mapOriginX, mapOriginZ, mapSize, x + dx, z + dz);
                if (t == SettlementPlan.TILE_MAIN_ROAD || t == SettlementPlan.TILE_LANE || t == SettlementPlan.TILE_STAIR_LANE) return true;
            }
        }
        return false;
    }

    /**
     * Tier 3-4 Terraced Hillside Districts (§15b): upgrades sloped city lanes into stepped stone stair lanes
     * and places grounded stone retaining walls along downhill terrace drops beside hillside lots, never
     * touching doors, footpaths, roads, bridges, or water.
     */
    private static void applyHillsideTerracing(byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize,
                                               List<SettlementPlan.BuildingLot> lots, List<int[]> lotRects,
                                               int gridOriginX, int gridOriginZ, int gridSize, int step,
                                               int[] heights, boolean[] water) {
        // 1. Convert sloped TILE_LANE segments into stepped TILE_STAIR_LANE
        for (int lz = 2; lz < mapSize - 2; lz++) {
            for (int lx = 2; lx < mapSize - 2; lx++) {
                if (tiles[lz * mapSize + lx] != SettlementPlan.TILE_LANE) continue;
                int wx = mapOriginX + lx, wz = mapOriginZ + lz;
                int h = heightAtGrid(wx, wz, gridOriginX, gridOriginZ, gridSize, step, heights);
                int maxDiff = Math.max(
                        Math.max(Math.abs(heightAtGrid(wx + 2, wz, gridOriginX, gridOriginZ, gridSize, step, heights) - h),
                                Math.abs(heightAtGrid(wx - 2, wz, gridOriginX, gridOriginZ, gridSize, step, heights) - h)),
                        Math.max(Math.abs(heightAtGrid(wx, wz + 2, gridOriginX, gridOriginZ, gridSize, step, heights) - h),
                                Math.abs(heightAtGrid(wx, wz - 2, gridOriginX, gridOriginZ, gridSize, step, heights) - h)));
                if (maxDiff >= 1) {
                    tiles[lz * mapSize + lx] = SettlementPlan.TILE_STAIR_LANE;
                }
            }
        }

        // 2. Place downhill stone terrace retaining walls along hillside lots (2 blocks outside the wall)
        List<BlockPos> doors = new ArrayList<>();
        for (SettlementPlan.BuildingLot l : lots) {
            int[] dl = l.type().doorOutsideLocal(l.width(), l.depth());
            doors.add(l.toWorld(dl[0], 0, dl[1]));
        }
        for (int li = 0; li < lots.size(); li++) {
            SettlementPlan.BuildingLot l = lots.get(li);
            if (l.type().isTransportLot() || l.type() == BuildingType.QUAY || l.type() == BuildingType.MARKET_STALL) continue;
            int[] r = lotRects.get(li);
            // Big buildings on a deep drop get a walk-out cellar door in the middle of that side
            // (BuildingKit.prepareLotFoundation): leave that stretch of the terrace open.
            boolean cellarLot = l.width() >= 7 && l.depth() >= 7 && l.type() != BuildingType.GUILD_HALL
                    && l.type() != BuildingType.SHABBY_SHED
                    && !com.projectzero.worldgen.civ.building.OldTownHouses.is(l.type());
            int midX = (r[0] + r[2]) / 2, midZ = (r[1] + r[3]) / 2;
            for (int wx = r[0] - 2; wx <= r[2] + 2; wx++) {
                for (int wz = r[1] - 2; wz <= r[3] + 2; wz++) {
                    boolean onRim = (wx == r[0] - 2 || wx == r[2] + 2 || wz == r[1] - 2 || wz == r[3] + 2);
                    if (!onRim) continue;
                    if (getTile(tiles, mapOriginX, mapOriginZ, mapSize, wx, wz) != SettlementPlan.TILE_NONE) continue;
                    if (sampleWater(wx, wz, gridOriginX, gridOriginZ, gridSize, step, water)) continue;
                    int natH = heightAtGrid(wx, wz, gridOriginX, gridOriginZ, gridSize, step, heights);
                    int drop = l.floorY() - natH;
                    if (drop < 2) continue; // Only on genuine downhill terrace drops!
                    if (drop > 7) continue; // Taller than a believable retaining wall: the foundation berm handles it
                    if (cellarLot && drop >= 3) {
                        boolean sideX = wx == r[0] - 2 || wx == r[2] + 2;
                        boolean sideZ = wz == r[1] - 2 || wz == r[3] + 2;
                        if ((sideX && Math.abs(wz - midZ) <= 2) || (sideZ && Math.abs(wx - midX) <= 2)) continue;
                    }
                    boolean blocked = insideAnyLot(lotRects, -1, wx, wz);
                    for (BlockPos d : doors) {
                        if (Math.max(Math.abs(d.getX() - wx), Math.abs(d.getZ() - wz)) <= 2) { blocked = true; break; }
                    }
                    if (!blocked) {
                        setTile(tiles, mapOriginX, mapOriginZ, mapSize, wx, wz, SettlementPlan.TILE_TERRACE_WALL);
                    }
                }
            }
        }
    }

    /**
     * Lays a one-block footpath from {@code (sx, sz)} (just outside a door) to the nearest street or earlier footpath:
     * cheapest route around buildings, farms, hedges and water, preferring gentle ground.
     */
    private static void layFootpath(TerrainSampler sampler, byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize, int sx, int sz,
                                    List<int[]> lotRects, int ownLot,
                                    int gridOriginX, int gridOriginZ, int gridSize, int step, int[] heights, boolean[] water,
                                    List<SettlementPlan.BridgeSpan> bridges) {
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                byte t = getTile(tiles, mapOriginX, mapOriginZ, mapSize, sx + dx, sz + dz);
                if (isStreetTile(t) || t == SettlementPlan.TILE_FOOTPATH) {
                    if (getTile(tiles, mapOriginX, mapOriginZ, mapSize, sx, sz) == SettlementPlan.TILE_NONE) {
                        setTile(tiles, mapOriginX, mapOriginZ, mapSize, sx, sz, SettlementPlan.TILE_FOOTPATH);
                    }
                    return;
                }
            }
        }
        // Outlying farmsteads in Tier 2-4 may be far from a street: search wider only when the first search fails.
        int goal = -1;
        int R = 0, W = 0;
        int[] prev = null;
        for (int radius : new int[]{96, 160}) {
            R = radius;
            W = R * 2 + 1;
            double[] dist = new double[W * W];
            prev = new int[W * W];
            Arrays.fill(dist, Double.MAX_VALUE);
            Arrays.fill(prev, -1);
            int start = R * W + R;
            dist[start] = 0;
            PriorityQueue<double[]> pq = new PriorityQueue<>(Comparator.comparingDouble(a -> a[1]));
            pq.add(new double[]{start, 0});
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            while (!pq.isEmpty()) {
                double[] cur = pq.poll();
                int u = (int) cur[0];
                if (cur[1] > dist[u]) continue;
                int ux = sx + (u % W) - R, uz = sz + (u / W) - R;
                byte ut = getTile(tiles, mapOriginX, mapOriginZ, mapSize, ux, uz);
                if (u != start && (isStreetTile(ut) || ut == SettlementPlan.TILE_FOOTPATH)) { goal = u; break; }
                int uh = heightAtGrid(ux, uz, gridOriginX, gridOriginZ, gridSize, step, heights);
                for (int[] dd : dirs) {
                    int vxl = (u % W) + dd[0], vzl = (u / W) + dd[1];
                    if (vxl < 0 || vzl < 0 || vxl >= W || vzl >= W) continue;
                    int vx = sx + vxl - R, vz = sz + vzl - R;
                    int v = vzl * W + vxl;
                    byte vt = getTile(tiles, mapOriginX, mapOriginZ, mapSize, vx, vz);
                    if (vt == SettlementPlan.TILE_FARM || vt == SettlementPlan.TILE_ORCHARD || vt == SettlementPlan.TILE_PEN
                            || vt == SettlementPlan.TILE_PALISADE || vt == SettlementPlan.TILE_HEDGE) continue;
                    // A town wall is crossed only when there is no way round within reach: that spot becomes a postern.
                    boolean wall = vt == SettlementPlan.TILE_STONE_WALL || vt == SettlementPlan.TILE_INNER_WALL;
                    // Water can be crossed on a footbridge, but only when there is no dry way round.
                    boolean wet = !isStreetTile(vt) && sampleWater(vx, vz, gridOriginX, gridOriginZ, gridSize, step, water);
                    if (insideAnyLot(lotRects, ownLot, vx, vz)) continue;
                    int dh = wet ? 0 : Math.abs(heightAtGrid(vx, vz, gridOriginX, gridOriginZ, gridSize, step, heights) - uh);
                    double nd = dist[u] + 1.0 + dh * dh * 1.5 + (dh >= 3 ? 25.0 : 0.0) + (wet ? 12.0 : 0.0) + (wall ? 80.0 : 0.0)
                            + (vt == SettlementPlan.TILE_NONE ? 0.0 : -0.4); // Joining paving early is nicer than running beside it.
                    if (nd < dist[v]) {
                        dist[v] = nd;
                        prev[v] = u;
                        pq.add(new double[]{v, nd});
                    }
                }
            }
            if (goal >= 0) break;
        }
        if (goal < 0) return;
        List<int[]> route = new ArrayList<>();
        for (int c = goal; c >= 0; c = prev[c]) route.add(new int[]{sx + (c % W) - R, sz + (c / W) - R});
        Collections.reverse(route); // Door first, street last.
        int i = 0;
        while (i < route.size() - 1) {
            int[] c = route.get(i);
            boolean wet = sampleWater(c[0], c[1], gridOriginX, gridOriginZ, gridSize, step, water)
                    && !isStreetTile(getTile(tiles, mapOriginX, mapOriginZ, mapSize, c[0], c[1]));
            if (!wet) {
                byte ct = getTile(tiles, mapOriginX, mapOriginZ, mapSize, c[0], c[1]);
                if (ct == SettlementPlan.TILE_NONE || ct == SettlementPlan.TILE_STONE_WALL || ct == SettlementPlan.TILE_INNER_WALL) {
                    setTile(tiles, mapOriginX, mapOriginZ, mapSize, c[0], c[1], SettlementPlan.TILE_FOOTPATH);
                }
                i++;
                continue;
            }
            // A footbridge from the last dry step to the first dry step after the water.
            int s0 = Math.max(0, i - 1);
            while (i < route.size() - 1 && sampleWater(route.get(i)[0], route.get(i)[1], gridOriginX, gridOriginZ, gridSize, step, water)) i++;
            int[] a = route.get(s0), b = route.get(i);
            SettlementPlan.BridgeSpan span = new SettlementPlan.BridgeSpan(
                    a[0], sampler.surfaceY(a[0], a[1]), a[1], b[0], sampler.surfaceY(b[0], b[1]), b[1], 0, false);
            if (!span.walkable()) span = gentlerSpan(sampler, span, route, s0, i, 1);
            bridges.add(span);
            paintSpan(tiles, mapOriginX, mapOriginZ, mapSize, span);
        }
    }

    /** Blocks the station's street keeps from the station's own walls: past the banks graded around the lot. */
    private static final int STATION_STREET_GAP = SettlementPlan.BuildingLot.STATION_BANK + 3;
    private static final int STATION_STREET_REACH = 230;

    /**
     * Lays a real street from the station's entrance to the town's streets (owner playtest 2026-12-25: the station stood
     * beside the town with no way to it; its one-block footpath ran along the wall, under the banks). It leaves the
     * entrance straight out through the bank, goes round the lot, the tracks and the houses by the gentlest dry way,
     * and ends on a street that is joined to the square. {@code out} gets its paving heights in half blocks, climbing
     * at most half a block per step; it may run outside the tile map. Returns false if there is no such way.
     */
    private static boolean layStationStreet(TerrainSampler sampler, byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize,
                                            int sqX, int sqZ, List<SettlementPlan.BuildingLot> lots, int own,
                                            List<int[]> lotRects, List<int[]> railGround, int tierNum,
                                            int gridOriginX, int gridOriginZ, int gridSize, int step, int[] heights, boolean[] water,
                                            Map<Long, Integer> out) {
        SettlementPlan.BuildingLot lot = lots.get(own);
        int[] dl = lot.type().doorOutsideLocal(lot.width(), lot.depth());
        BlockPos door = lot.toWorld(dl[0], 0, dl[1]);
        int fx = lot.facing().getStepX(), fz = lot.facing().getStepZ();
        int half = tierNum >= 3 ? 2 : 1;
        // Straight out through the bank first; with a house or water close in front it turns off before it.
        List<int[]> route = new ArrayList<>();
        int gap = STATION_STREET_GAP - 1;
        for (int k = 0; k <= STATION_STREET_GAP; k++) {
            int x = door.getX() + fx * k, z = door.getZ() + fz * k;
            if (k > 0 && (insideAnyLot(lotRects, own, x, z)
                    || sampleWater(x, z, gridOriginX, gridOriginZ, gridSize, step, water))) {
                gap = k - 1 - half;
                if (gap <= half) return false;
                route.subList(gap + 1, route.size()).clear();
                break;
            }
            route.add(new int[]{x, z});
            if (isStreetTile(getTile(tiles, mapOriginX, mapOriginZ, mapSize, x, z))) break;
        }
        int[] joined = streetsToSquare(tiles, mapOriginX, mapOriginZ, mapSize, sqX, sqZ);
        int[] from = route.get(route.size() - 1);
        if (streetSteps(joined, mapOriginX, mapOriginZ, mapSize, from[0], from[1]) < 0) {
            // The station's own keep-out box is wider than its banks: turning off before a house runs inside it.
            int[] o = lotRects.get(own);
            List<int[]> rails = new ArrayList<>(railGround);
            rails.removeIf(q -> q[0] <= o[0] && q[1] <= o[1] && q[2] >= o[2] && q[3] >= o[3]);
            // Clear of the banks if there is room; with a pond or another house beside the lot, along its front.
            List<int[]> way = null;
            for (int g = gap; way == null && g > half; g = g > 2 * half + 2 ? g / 2 : g - 1) {
                if (g < gap && g + 1 < route.size()) route.subList(g + 1, route.size()).clear(); // it may have stopped short of the gap
                from = route.get(route.size() - 1);
                way = stationStreetRoute(tiles, mapOriginX, mapOriginZ, mapSize, from[0], from[1], own, g, lotRects, rails,
                        half, joined, gridOriginX, gridOriginZ, gridSize, step, heights, water);
            }
            if (way == null) return false;
            route.addAll(way.subList(1, way.size()));
        }

        // Heights: the land's own, evened out so no step is more than half a block, tied to the entrance and the street.
        int n = route.size();
        int[] land = new int[n];
        for (int i = 0; i < n; i++) land[i] = 2 * sampler.surfaceY(route.get(i)[0], route.get(i)[1]);
        int first = 2 * lot.floorY(), last = land[n - 1];
        for (int i = 0; i < n; i++) {
            int lo = Math.max(first - i, last - (n - 1 - i)), hi = Math.min(first + i, last + (n - 1 - i));
            land[i] = lo > hi ? (first > last ? first - i : first + i) : Math.max(lo, Math.min(hi, land[i]));
        }
        int[] up = land.clone(), down = land.clone();
        for (int i = 1; i < n; i++) { up[i] = Math.min(up[i], up[i - 1] + 1); down[i] = Math.max(down[i], down[i - 1] - 1); }
        for (int i = n - 2; i >= 0; i--) { up[i] = Math.min(up[i], up[i + 1] + 1); down[i] = Math.max(down[i], down[i + 1] - 1); }

        // Pave a round spot at every step; where spots overlap a column takes the height of the nearest one.
        Map<Long, Integer> near = new HashMap<>();
        for (int i = 0; i < n; i++) {
            int h = Math.floorDiv(up[i] + down[i], 2);
            for (int dz = -half; dz <= half; dz++) {
                for (int dx = -half; dx <= half; dx++) {
                    int d = dx * dx + dz * dz;
                    if (d > half * half + 1) continue;
                    int x = route.get(i)[0] + dx, z = route.get(i)[1] + dz;
                    byte t = getTile(tiles, mapOriginX, mapOriginZ, mapSize, x, z);
                    // Streets of the town keep their own heights; a stray road it crosses is laid again at this one's.
                    if (streetSteps(joined, mapOriginX, mapOriginZ, mapSize, x, z) >= 0) continue;
                    if (insideAnyRect(lotRects, x, z, 0)) continue;
                    long key = SettlementPlan.columnKey(x, z);
                    if (near.getOrDefault(key, Integer.MAX_VALUE) <= d) continue;
                    near.put(key, d);
                    out.put(key, h);
                    setTile(tiles, mapOriginX, mapOriginZ, mapSize, x, z, SettlementPlan.TILE_LANE);
                }
            }
        }
        ProjectZero.LOGGER.debug("Station street of {} blocks from {} to {}, {}", n, door.toShortString(),
                route.get(n - 1)[0], route.get(n - 1)[1]);
        return true;
    }

    /** Cheapest way for a street {@code 2 * half + 1} wide that keeps {@code gap} blocks from its own station, both ends included; null if there is none. */
    private static @Nullable List<int[]> stationStreetRoute(byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize, int sx, int sz,
                                                            int own, int gap, List<int[]> lotRects, List<int[]> railGround, int half,
                                                            int[] joined, int gridOriginX, int gridOriginZ, int gridSize,
                                                            int step, int[] heights, boolean[] water) {
        final int r = STATION_STREET_REACH, w = r * 2 + 1;
        int[] o = lotRects.get(own);
        double[] dist = new double[w * w];
        int[] prev = new int[w * w];
        Arrays.fill(dist, Double.MAX_VALUE);
        Arrays.fill(prev, -1);
        int start = r * w + r, goal = -1;
        double best = Double.MAX_VALUE;
        dist[start] = 0;
        PriorityQueue<double[]> pq = new PriorityQueue<>(Comparator.comparingDouble(a -> a[1]));
        pq.add(new double[]{start, 0});
        while (!pq.isEmpty()) {
            double[] cur = pq.poll();
            int u = (int) cur[0];
            if (cur[1] >= best) break;
            if (cur[1] > dist[u]) continue;
            int ux = sx + u % w - r, uz = sz + u / w - r;
            int steps = streetSteps(joined, mapOriginX, mapOriginZ, mapSize, ux, uz);
            if (steps >= 0) { // On a street: the rest of the walk to the square counts too, or it joins some far road's end.
                if (cur[1] + steps * 0.7 < best) {
                    best = cur[1] + steps * 0.7;
                    goal = u;
                }
                continue;
            }
            double uh = smoothHeight(ux, uz, gridOriginX, gridOriginZ, gridSize, step, heights);
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int vxl = u % w + dx, vzl = u / w + dz;
                    if ((dx == 0 && dz == 0) || vxl < 0 || vzl < 0 || vxl >= w || vzl >= w) continue;
                    int vx = ux + dx, vz = uz + dz, v = vzl * w + vxl;
                    if (vx >= o[0] - gap && vx <= o[2] + gap && vz >= o[1] - gap && vz <= o[3] + gap) continue;
                    boolean bank = vx > o[0] - STATION_STREET_GAP && vx < o[2] + STATION_STREET_GAP
                            && vz > o[1] - STATION_STREET_GAP && vz < o[3] + STATION_STREET_GAP;
                    if (insideAnyRect(railGround, vx, vz, half) || insideAnyRect(lotRects, vx, vz, half + 1)) continue;
                    byte vt = getTile(tiles, mapOriginX, mapOriginZ, mapSize, vx, vz);
                    if (vt == SettlementPlan.TILE_FARM || vt == SettlementPlan.TILE_ORCHARD || vt == SettlementPlan.TILE_PEN) continue;
                    if (!isStreetTile(vt) && sampleWater(vx, vz, gridOriginX, gridOriginZ, gridSize, step, water)) continue;
                    // The town's fence or wall opens for the street, though a gate already there is better.
                    boolean wall = vt == SettlementPlan.TILE_PALISADE || vt == SettlementPlan.TILE_HEDGE
                            || vt == SettlementPlan.TILE_STONE_WALL || vt == SettlementPlan.TILE_INNER_WALL;
                    double len = dx != 0 && dz != 0 ? 1.41421356 : 1.0;
                    // A street climbs half a block per step; steeper land needs a cutting or a bank, so it costs far more.
                    double climb = Math.abs(smoothHeight(vx, vz, gridOriginX, gridOriginZ, gridSize, step, heights) - uh);
                    double nd = dist[u] + len + climb * 2.0 + Math.max(0.0, climb - 0.5 * len) * 5.0 + (wall ? 30.0 : 0.0) + (bank ? 1.0 : 0.0);
                    if (nd < dist[v]) {
                        dist[v] = nd;
                        prev[v] = u;
                        pq.add(new double[]{v, nd});
                    }
                }
            }
        }
        if (goal < 0) return null;
        List<int[]> way = new ArrayList<>();
        for (int c = goal; c >= 0; c = prev[c]) way.add(new int[]{sx + c % w - r, sz + c / w - r});
        Collections.reverse(way);
        return way;
    }

    /** The sampled ground between its grid points, for slopes; {@link #heightAtGrid} is a staircase. */
    private static double smoothHeight(int wx, int wz, int originX, int originZ, int gridSize, int step, int[] heights) {
        double fx = Math.max(0, Math.min(gridSize - 1.001, (wx - originX) / (double) step));
        double fz = Math.max(0, Math.min(gridSize - 1.001, (wz - originZ) / (double) step));
        int ix = (int) fx, iz = (int) fz;
        double tx = fx - ix, tz = fz - iz;
        double a = heights[iz * gridSize + ix] * (1 - tx) + heights[iz * gridSize + ix + 1] * tx;
        double b = heights[(iz + 1) * gridSize + ix] * (1 - tx) + heights[(iz + 1) * gridSize + ix + 1] * tx;
        return a * (1 - tz) + b * tz;
    }

    /** Steps from the square along streets to every street column of the tile map; -1 where there is no such way. */
    private static int[] streetsToSquare(byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize, int sqX, int sqZ) {
        int[] steps = new int[mapSize * mapSize];
        Arrays.fill(steps, -1);
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        int start = (sqZ - mapOriginZ) * mapSize + sqX - mapOriginX;
        steps[start] = 0;
        queue.add(start);
        while (!queue.isEmpty()) {
            int u = queue.poll();
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int x = u % mapSize + dx, z = u / mapSize + dz;
                    if (x < 0 || z < 0 || x >= mapSize || z >= mapSize || steps[z * mapSize + x] >= 0
                            || !isStreetTile(tiles[z * mapSize + x])) continue;
                    steps[z * mapSize + x] = steps[u] + 1;
                    queue.add(z * mapSize + x);
                }
            }
        }
        return steps;
    }

    private static int streetSteps(int[] steps, int mapOriginX, int mapOriginZ, int mapSize, int wx, int wz) {
        int x = wx - mapOriginX, z = wz - mapOriginZ;
        return x >= 0 && z >= 0 && x < mapSize && z < mapSize ? steps[z * mapSize + x] : -1;
    }

    private static boolean insideAnyRect(List<int[]> rects, int x, int z, int margin) {
        for (int[] q : rects) {
            if (x >= q[0] - margin && x <= q[2] + margin && z >= q[1] - margin && z <= q[3] + margin) return true;
        }
        return false;
    }

    /** Inside the walls of {@code ownLot}, or within one block (the eaves) of any other lot. */
    private static boolean insideAnyLot(List<int[]> rects, int ownLot, int x, int z) {
        for (int i = 0; i < rects.size(); i++) {
            int[] r = rects.get(i);
            int m = i == ownLot ? 0 : 1;
            if (x >= r[0] - m && x <= r[2] + m && z >= r[1] - m && z <= r[3] + m) return true;
        }
        return false;
    }

    private static int countKind(List<SettlementPlan.PlantedTree> trees, SettlementPlan.TreeKind kind) {
        int n = 0;
        for (SettlementPlan.PlantedTree t : trees) if (t.kind() == kind) n++;
        return n;
    }

    /** A planted tree's crown is 5 wide: keep it off walls, props, water, other trees and (optionally) any tile. */
    private static boolean treeSpotFree(int x, int z, int wallGap, int propGap, List<int[]> lotRects, List<BlockPos> props,
                                        List<SettlementPlan.PlantedTree> trees, int treeGap, boolean needGrassAround,
                                        byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize,
                                        int gridOriginX, int gridOriginZ, int gridSize, int step, boolean[] water) {
        for (int[] r : lotRects) {
            if (x >= r[0] - wallGap && x <= r[2] + wallGap && z >= r[1] - wallGap && z <= r[3] + wallGap) return false;
        }
        for (BlockPos p : props) {
            if (Math.abs(p.getX() - x) <= propGap && Math.abs(p.getZ() - z) <= propGap) return false; // Wagon, well, board, lamps.
        }
        for (SettlementPlan.PlantedTree t : trees) {
            if (Math.abs(t.x() - x) < treeGap && Math.abs(t.z() - z) < treeGap) return false;
        }
        for (int dz = -2; dz <= 2; dz++) {
            for (int dx = -2; dx <= 2; dx++) {
                if (sampleWater(x + dx, z + dz, gridOriginX, gridOriginZ, gridSize, step, water)) return false;
                byte t = getTile(tiles, mapOriginX, mapOriginZ, mapSize, x + dx, z + dz);
                if (t == SettlementPlan.TILE_BRIDGE || t == SettlementPlan.TILE_FOOTPATH || t == SettlementPlan.TILE_FARM
                        || t == SettlementPlan.TILE_ORCHARD || t == SettlementPlan.TILE_PEN || t == SettlementPlan.TILE_PALISADE
                        || t == SettlementPlan.TILE_HEDGE) return false;
                if (needGrassAround && Math.abs(dx) <= 1 && Math.abs(dz) <= 1 && t != SettlementPlan.TILE_NONE) return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ Tiers 2-4 Walls & Transport Lots

    /**
     * Paints a terrain-following stone wall ring that stops cleanly at water, steep cliffs, and road crossings,
     * collecting main-road crossing centers so {@link BuildingType#GATE_TOWER}s can be placed over them.
     */
    private static void paintStoneWallRing(byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize,
                                           int cx, int cz, double radius, long seed,
                                           int gridOriginX, int gridOriginZ, int gridSize, int step,
                                           int[] heights, boolean[] water, int[] slopes,
                                           byte wallTile, List<BlockPos> outGateCrossings, List<int[]> keepOff) {
        int steps = Math.max(120, (int) Math.round(radius * 7.5));
        int prevY = heightAtGrid(cx + (int) radius, cz, gridOriginX, gridOriginZ, gridSize, step, heights);
        boolean inRoadGap = false;
        int gapStartX = 0, gapStartZ = 0;

        for (int s = 0; s < steps; s++) {
            double ang = (Math.PI * 2.0 * s) / steps;
            double wobble = Math.sin(ang * 3.0 + (seed & 7)) * (radius * 0.05)
                    + Math.cos(ang * 5.0 + ((seed >> 4) & 7)) * (radius * 0.03);
            double r = radius + wobble;
            int wx = cx + (int) Math.round(Math.cos(ang) * r);
            int wz = cz + (int) Math.round(Math.sin(ang) * r);

            // The wall opens for the railway
            boolean onRails = false;
            for (int[] k : keepOff) onRails |= wx >= k[0] - 1 && wx <= k[2] + 1 && wz >= k[1] - 1 && wz <= k[3] + 1;
            if (onRails) {
                inRoadGap = false;
                continue;
            }

            // Stop at water or cliffs!
            if (sampleWater(wx, wz, gridOriginX, gridOriginZ, gridSize, step, water)) {
                inRoadGap = false;
                continue;
            }
            int gx = clampGrid((wx - gridOriginX) / step, gridSize);
            int gz = clampGrid((wz - gridOriginZ) / step, gridSize);
            int y = heights[gz * gridSize + gx];
            if (slopes[gz * gridSize + gx] > Math.max(5, step + 1) || Math.abs(y - prevY) > 5) {
                inRoadGap = false;
                prevY = y;
                continue;
            }
            prevY = y;

            byte existing = getTile(tiles, mapOriginX, mapOriginZ, mapSize, wx, wz);
            boolean isRoad = existing == SettlementPlan.TILE_MAIN_ROAD
                    || existing == SettlementPlan.TILE_LANE
                    || existing == SettlementPlan.TILE_BRIDGE
                    || existing == SettlementPlan.TILE_APPROACH_ROAD
                    || existing == SettlementPlan.TILE_SQUARE
                    || existing == SettlementPlan.TILE_CRAFT_SQUARE;
            if (isRoad) {
                if (!inRoadGap && existing == SettlementPlan.TILE_MAIN_ROAD) {
                    inRoadGap = true;
                    gapStartX = wx;
                    gapStartZ = wz;
                }
                continue;
            } else if (inRoadGap) {
                inRoadGap = false;
                int midX = (gapStartX + wx) / 2;
                int midZ = (gapStartZ + wz) / 2;
                boolean farFromExisting = true;
                for (BlockPos existingGate : outGateCrossings) {
                    if (existingGate.distSqr(new BlockPos(midX, y, midZ)) < 28 * 28) {
                        farFromExisting = false;
                        break;
                    }
                }
                if (farFromExisting) {
                    outGateCrossings.add(new BlockPos(midX, y, midZ));
                }
            }

            // Paint a 3-block-thick battlemented stone curtain wall
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int px = wx + dx, pz = wz + dz;
                    if (sampleWater(px, pz, gridOriginX, gridOriginZ, gridSize, step, water)) continue;
                    byte cur = getTile(tiles, mapOriginX, mapOriginZ, mapSize, px, pz);
                    if (cur == SettlementPlan.TILE_NONE || cur == SettlementPlan.TILE_PALISADE || cur == SettlementPlan.TILE_HEDGE) {
                        setTile(tiles, mapOriginX, mapOriginZ, mapSize, px, pz, wallTile);
                    }
                }
            }
        }
    }

    /** A Tier 1 town's halt off the line: by the cart yard, else further out, else anywhere at the edge. */
    private static void placeHalt(
            List<SettlementPlan.BuildingLot> lots, List<int[]> occupied, Continent continent, int cartGx, int cartGz,
            int sqX, int sqZ, double mainDirX, double mainDirZ, double perpDirX, double perpDirZ,
            int gridOriginX, int gridOriginZ, int gridSize, int step,
            int[] heights, boolean[] water, byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize, RandomSource rng) {
        int cartWX = gridOriginX + cartGx * step;
        int cartWZ = gridOriginZ + cartGz * step;
        int haltX = cartWX - (int) Math.round(mainDirX * 16 + perpDirX * 8);
        int haltZ = cartWZ - (int) Math.round(mainDirZ * 16 + perpDirZ * 8);
        // Long lot first (the line runs on into tunnels), then the compact halt.
        String haltId = com.projectzero.transport.StationTemplate.idFor(continent, 1, false);
        String haltLong = haltId + com.projectzero.transport.StationTemplate.LONG_SUFFIX;
        SettlementPlan.BuildingLot halt = tryPlaceLotNear(lots, occupied, BuildingType.TRAIN_HALT, "outskirts",
                haltX, haltZ, com.projectzero.transport.StationTemplate.widthOf(haltLong),
                com.projectzero.transport.StationTemplate.depthOf(haltLong), facingToward(haltX, haltZ, cartWX, cartWZ),
                gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 28, false);
        if (halt == null) {
            halt = tryPlaceLotNear(lots, occupied, BuildingType.TRAIN_HALT, "outskirts",
                    haltX, haltZ, com.projectzero.transport.StationTemplate.widthOf(haltId),
                    com.projectzero.transport.StationTemplate.depthOf(haltId), facingToward(haltX, haltZ, cartWX, cartWZ),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 28, false);
        }
        if (halt == null) {
            // The live halt (48-72 x 25) rarely fits the 28-block search: widen it before giving up.
            halt = tryPlaceLotNear(lots, occupied, BuildingType.TRAIN_HALT, "outskirts",
                    haltX, haltZ, com.projectzero.transport.StationTemplate.widthOf(haltId),
                    com.projectzero.transport.StationTemplate.depthOf(haltId), facingToward(haltX, haltZ, cartWX, cartWZ),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 90, false);
        }
        if (halt == null) {
            // Every town needs its halt or the rail line has nowhere to stop: same last resort as Tiers 2-4.
            halt = placeStationAnywhere(lots, occupied, BuildingType.TRAIN_HALT, "outskirts", sqX, sqZ,
                    new int[][]{{com.projectzero.transport.StationTemplate.widthOf(haltLong),
                            com.projectzero.transport.StationTemplate.depthOf(haltLong)},
                            {com.projectzero.transport.StationTemplate.widthOf(haltId),
                                    com.projectzero.transport.StationTemplate.depthOf(haltId)}},
                    facingToward(haltX, haltZ, cartWX, cartWZ),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
        }
        if (halt == null) {
            ProjectZero.LOGGER.warn("Tier 1 TRAIN_HALT dropped at {}: no free spot anywhere",
                    sqX + ", " + sqZ);
        }
    }

    /** Places reserved Train Station, Subway Entrance, and (Tier 4 ONLY!) outside-wall Airport lots (§16f, §16i). */
    private static void placeHigherTierTransportLots(
            List<SettlementPlan.BuildingLot> lots, List<int[]> occupied, Continent continent, int tierNum,
            TerrainSampler sampler, int sqX, int sqZ, int sqY, int effectiveRadius,
            double mainDirX, double mainDirZ, double perpDirX, double perpDirZ,
            int craftCenterX, int craftCenterZ,
            List<BlockPos> wallGates, List<BlockPos> roadAnchors, List<BlockPos> resLanePoints,
            int gridOriginX, int gridOriginZ, int gridSize, int step,
            int[] heights, boolean[] water, byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize, RandomSource rng) {

        // 1. Train Station lot: Tier 2 by a wall gate, Tier 3 central, Tier 4 grand central station
        // Tier 2 gets the old film-era station, Tiers 3-4 the modern one (StationTemplate, tools/worldgen/stations.py)
        String stId = com.projectzero.transport.StationTemplate.idFor(continent, tierNum, true);
        int stW = com.projectzero.transport.StationTemplate.widthOf(stId);
        int stD = com.projectzero.transport.StationTemplate.depthOf(stId);
        int stPrefX, stPrefZ;
        if (tierNum == 2 && !wallGates.isEmpty()) {
            BlockPos g = wallGates.get(0);
            stPrefX = g.getX() + (int) Math.round(perpDirX * 18);
            stPrefZ = g.getZ() + (int) Math.round(perpDirZ * 18);
        } else {
            stPrefX = sqX + (int) Math.round(mainDirX * (effectiveRadius * 0.28) - perpDirX * 18);
            stPrefZ = sqZ + (int) Math.round(mainDirZ * (effectiveRadius * 0.28) - perpDirZ * 18);
        }
        // Long lot first: the same station with the line running on into tunnels at both ends.
        String stLong = stId + com.projectzero.transport.StationTemplate.LONG_SUFFIX;
        // First choice, placed before everything else: on the town's line out, its track running on as the real line.
        SettlementPlan.BuildingLot stationLot = null;
        boolean trains = continent.hasTrains();         // the islands of the fourth continent have none (§36k)
        for (SettlementPlan.BuildingLot l : lots) if (l.type() == BuildingType.TRAIN_STATION) stationLot = l;
        if (trains && stationLot == null) stationLot = tryPlaceLotNear(lots, occupied, BuildingType.TRAIN_STATION, "gate_yard",
                stPrefX, stPrefZ, com.projectzero.transport.StationTemplate.widthOf(stLong),
                com.projectzero.transport.StationTemplate.depthOf(stLong), facingToward(stPrefX, stPrefZ, sqX, sqZ),
                gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 34, false);
        if (trains && stationLot == null) {
            stationLot = tryPlaceLotNear(lots, occupied, BuildingType.TRAIN_STATION, "gate_yard",
                    stPrefX, stPrefZ, stW, stD, facingToward(stPrefX, stPrefZ, sqX, sqZ),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 34, false);
        }
        if (trains && stationLot == null) {
            // The station is the town's rail line: look further out before giving up on it.
            stationLot = tryPlaceLotNear(lots, occupied, BuildingType.TRAIN_STATION, "gate_yard",
                    stPrefX, stPrefZ, stW, stD, facingToward(stPrefX, stPrefZ, sqX, sqZ),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 90, false);
        }
        if (trains && stationLot == null) {
            // Every Tier 2-4 town must have its station, or no rail line can reach it. Last resort: walk
            // out to the town edge and beyond, densely sampled, accepting steeper ground (the template's
            // foundation and the tunnel hills absorb it), long lot first, then the compact one.
            stationLot = placeStationAnywhere(lots, occupied, BuildingType.TRAIN_STATION, "gate_yard", sqX, sqZ,
                    new int[][]{{com.projectzero.transport.StationTemplate.widthOf(stLong),
                            com.projectzero.transport.StationTemplate.depthOf(stLong)}, {stW, stD}},
                    facingToward(stPrefX, stPrefZ, sqX, sqZ),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
        }
        if (trains && stationLot == null) {
            ProjectZero.LOGGER.warn("Tier {} train station dropped at ({}, {}): no free {}x{} spot anywhere", tierNum, sqX, sqZ, stW, stD);
        }

        // 2. Subway Entrance lots: Tier 3 gets 2-3 spread across districts; Tier 4 gets 1 hub + 2 district entrances
        if (trains && tierNum >= 3) {
            int[][] subTargets = {
                    {sqX + (int) Math.round(-mainDirX * 26 + perpDirX * 16), sqZ + (int) Math.round(-mainDirZ * 26 + perpDirZ * 16)},
                    {craftCenterX + 16, craftCenterZ - 10},
                    {sqX + (int) Math.round(perpDirX * (effectiveRadius * 0.45)), sqZ + (int) Math.round(perpDirZ * (effectiveRadius * 0.45))}
            };
            String[] subDistricts = {tierNum == 4 ? "subway_hub" : "market_square", "craft_square", "residential"};
            for (int i = 0; i < subTargets.length; i++) {
                int sw = com.projectzero.worldgen.civ.building.SubwayStation.WIDTH;
                int sd = com.projectzero.worldgen.civ.building.SubwayStation.LENGTH;
                SettlementPlan.BuildingLot sub = tryPlaceLotNear(lots, occupied, BuildingType.SUBWAY_ENTRANCE, subDistricts[i],
                        subTargets[i][0], subTargets[i][1], sw, sd,
                        facingToward(subTargets[i][0], subTargets[i][1], sqX, sqZ),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 40, false);
                if (sub == null) {
                    // The station square is big (the platform hall is under it): look along the streets too.
                    sub = tryPlaceAlongRoad(lots, occupied, BuildingType.SUBWAY_ENTRANCE, subDistricts[i], roadAnchors,
                            subTargets[i][0], subTargets[i][1], sw, sd, 10, (int) (effectiveRadius * 0.75),
                            gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
                }
                if (sub == null) {
                    // A square this size only just fits between two streets, so the sparse searches above can miss it.
                    sub = placeStationAnywhere(lots, occupied, BuildingType.SUBWAY_ENTRANCE, subDistricts[i],
                            subTargets[i][0], subTargets[i][1], new int[][]{{sw, sd}},
                            facingToward(subTargets[i][0], subTargets[i][1], sqX, sqZ),
                            gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
                }
                if (sub == null) ProjectZero.LOGGER.info("Tier {} subway station {} skipped: no {}x{} spot", tierNum, i, sw, sd);
            }
        }

        // 2b. The third continent's cities are linked by airship (§36f): the dock goes outside the walls, away from the airport.
        if (tierNum >= 3 && continent == Continent.THIRD) {
            int w = com.projectzero.transport.AirshipDock.WIDTH, dep = com.projectzero.transport.AirshipDock.DEPTH;
            double from = Math.atan2(mainDirZ, mainDirX) + Math.PI;
            SettlementPlan.BuildingLot dock = null;
            for (int k = 0; dock == null && k < 3 * 24 * 5; k++) {
                int i = k / 5 % 24, out = 34 + k % 5 * 10;
                double ang = from + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * Math.PI / 12.0;
                int ax = sqX + (int) Math.round(Math.cos(ang) * (effectiveRadius + out));
                int az = sqZ + (int) Math.round(Math.sin(ang) * (effectiveRadius + out));
                dock = tryCommitAirportLot(lots, occupied, BuildingType.AIRSHIP_DOCK, ax, az, w, dep, facingToward(ax, az, sqX, sqZ), k / 120,
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, rng);
            }
            if (dock == null) ProjectZero.LOGGER.info("Tier {} airship dock dropped at ({}, {}): no room outside the walls", tierNum, sqX, sqZ);
        }

        // 2c. A cable car from the edge of its towns and cities up to a peak: the station's back looks at the mountain.
        if (tierNum >= 2 && continent == Continent.THIRD) {
            int w = com.projectzero.transport.CableLine.WIDTH, dep = com.projectzero.transport.CableLine.DEPTH;
            List<int[]> ways = new ArrayList<>();       // {direction, how high the best peak that way is}
            for (Direction up : Direction.Plane.HORIZONTAL) {
                int[] top = com.projectzero.transport.CableSites.summit(sampler, sqX + up.getStepX() * (effectiveRadius + 26),
                        sqZ + up.getStepZ() * (effectiveRadius + 26), sqY, up, List.of());
                if (top != null) ways.add(new int[]{up.get2DDataValue(), top[2]});
            }
            ways.sort((a, b) -> b[1] - a[1]);
            SettlementPlan.BuildingLot station = null;
            for (int k = 0; station == null && k < ways.size() * 3 * 9 * 3; k++) {
                Direction up = Direction.from2DDataValue(ways.get(k / 81)[0]), side = up.getClockWise();
                int along = k % 9, off = (along % 2 == 0 ? 1 : -1) * ((along + 1) / 2) * 16, out = effectiveRadius + 18 + k / 9 % 3 * 12;
                int ax = sqX + up.getStepX() * out + side.getStepX() * off, az = sqZ + up.getStepZ() * out + side.getStepZ() * off;
                station = tryCommitAirportLot(lots, occupied, BuildingType.CABLE_STATION, ax, az, w, dep, up.getOpposite(), k / 27 % 3,
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, rng);
                if (station != null && com.projectzero.transport.CableSites.summit(sampler, ax, az, station.floorY(), up, List.of()) == null) {
                    lots.remove(lots.size() - 1);
                    occupied.remove(occupied.size() - 1);
                    station = null;
                }
            }
            if (station == null) ProjectZero.LOGGER.info("Tier {} cable car dropped at ({}, {}): {} ways up, no room", tierNum, sqX, sqZ, ways.size());
        }

        // 3. Airport: ONLY Tier 4, strictly OUTSIDE the walls! One size, so the standard plane always fits (§36d). It is the
        //    only way to the next continent, so each pass accepts rougher ground, the last one shallow water too.
        if (tierNum == 4) {
            int w = com.projectzero.worldgen.civ.building.Airport.WIDTH, dep = com.projectzero.worldgen.civ.building.Airport.DEPTH;
            double mainAngle = Math.atan2(mainDirZ, mainDirX);
            SettlementPlan.BuildingLot airport = null;
            outer:
            for (int pass = 0; pass < 3; pass++) {
                for (int i = 0; i < 24; i++) {
                    double ang = mainAngle + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * Math.PI / 12.0; // fans out from the main road
                    for (int out = 44; out <= 92; out += 12) {
                        int ax = sqX + (int) Math.round(Math.cos(ang) * (effectiveRadius + out));
                        int az = sqZ + (int) Math.round(Math.sin(ang) * (effectiveRadius + out));
                        Direction face = facingToward(ax, az, sqX, sqZ);
                        // The terminal faces the city; a runway across that direction is the second choice.
                        for (Direction candidateFace : new Direction[]{face, face.getClockWise()}) {
                            airport = tryCommitAirportLot(lots, occupied, BuildingType.AIRPORT, ax, az, w, dep, candidateFace, pass,
                                    gridOriginX, gridOriginZ, gridSize, step, heights, water, rng);
                            if (airport != null) break outer;
                        }
                    }
                }
            }
            if (airport == null) {
                ProjectZero.LOGGER.info("Tier 4 airport dropped at ({}, {}) — no suitable graded strip outside walls", sqX, sqZ);
            } else {
                ProjectZero.LOGGER.info("Tier 4 airport reserved outside walls at {} ({}x{})",
                        airport.centerPos().toShortString(), airport.width(), airport.depth());
            }
        }
    }

    /**
     * Signature buildings of each tier (DESIGN-DOCUMENT §16j). Tier 2: the clock tower on the square, the alchemist
     * by the craft square and row houses along the avenues. Tier 3: City Hall and the auction house by the square,
     * the arena out toward the edge. Tier 4 keeps those and adds the Association's Grand HQ by the square, the
     * grand cathedral and the mana research institute.
     */
    private static void placeTierLandmarks(List<SettlementPlan.BuildingLot> lots, List<int[]> occupied,
                                           CivilizationTier tier, int tierNum, int sqX, int sqZ, int squareR,
                                           double effectiveRadius, double mainDirX, double mainDirZ,
                                           double perpDirX, double perpDirZ, int craftCenterX, int craftCenterZ,
                                           List<BlockPos> roadAnchors,
                                           int gridOriginX, int gridOriginZ, int gridSize, int step, int[] heights,
                                           boolean[] water, byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize,
                                           RandomSource rng) {
        if (tierNum >= 2 && (tier.modern() || tier.continent() == 3)) {
            // A koi garden a short walk from the square (§46). Its own dice, so the rest of the town stays as it was.
            RandomSource dice = RandomSource.create(sqX * 341873128712L ^ sqZ * 132897987541L ^ 0x401F15L);
            SettlementPlan.BuildingLot garden = null;
            for (int k = 0; garden == null && k < 8; k++) {
                double a = Math.atan2(mainDirZ, mainDirX) + Math.PI * (0.75 + k * 0.25), out = squareR + 26 + k / 4 * 16;
                int gx = sqX + (int) Math.round(Math.cos(a) * out), gz = sqZ + (int) Math.round(Math.sin(a) * out);
                garden = tryPlaceLotNear(lots, occupied, BuildingType.KOI_GARDEN, "park", gx, gz, 25, 25, facingToward(gx, gz, sqX, sqZ),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, dice, 20, true);
            }
            if (garden == null) ProjectZero.LOGGER.info("Tier {} koi garden skipped near ({}, {}): no level 25x25 lot", tierNum, sqX, sqZ);
        }
        if (tierNum == 2 && tier.modern()) {
            // A modern borough's landmark is its hall on the square; the alchemist keeps a shop by the craft square.
            tryPlaceAlongRoad(lots, occupied, BuildingType.ALCHEMIST_SHOP, "craft_square", roadAnchors,
                    craftCenterX, craftCenterZ, 11, 9, 10, (int) (effectiveRadius * 0.6),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
            int hx = sqX + (int) Math.round(perpDirX * (squareR + 15));
            int hz = sqZ + (int) Math.round(perpDirZ * (squareR + 15));
            SettlementPlan.BuildingLot hall = tryPlaceLotNear(lots, occupied, BuildingType.CITY_HALL, "market_square",
                    hx, hz, 29, 21, facingToward(hx, hz, sqX, sqZ),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 30, false);
            if (hall == null) {
                tryPlaceAlongRoad(lots, occupied, BuildingType.CITY_HALL, "market_square", roadAnchors, sqX, sqZ, 29, 21,
                        squareR + 4, (int) (effectiveRadius * 0.5),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
            }
            return;
        }
        if (tierNum == 2) {
            int tx = sqX + (int) Math.round(perpDirX * (squareR + 7));
            int tz = sqZ + (int) Math.round(perpDirZ * (squareR + 7));
            SettlementPlan.BuildingLot clock = tryPlaceLotNear(lots, occupied, BuildingType.CLOCK_TOWER, "market_square",
                    tx, tz, 11, 11, facingToward(tx, tz, sqX, sqZ),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 18, true);
            if (clock == null) {
                tryPlaceAlongRoad(lots, occupied, BuildingType.CLOCK_TOWER, "market_square", roadAnchors, sqX, sqZ, 11, 11,
                        squareR + 2, (int) (effectiveRadius * 0.35),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
            }
            int alchemists = Math.max(1, tier.mixFor("alchemist_shop").roll(rng));
            for (int i = 0; i < alchemists; i++) {
                tryPlaceAlongRoad(lots, occupied, BuildingType.ALCHEMIST_SHOP, "craft_square", roadAnchors,
                        craftCenterX, craftCenterZ, 11, 9, 10, (int) (effectiveRadius * 0.6),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
            }
            int rows = tier.mixFor("row_house").roll(rng);
            for (int i = 0; i < rows; i++) {
                tryPlaceAlongRoad(lots, occupied, BuildingType.ROW_HOUSE, "main_avenue", roadAnchors, sqX, sqZ,
                        8 + rng.nextInt(3), 10 + rng.nextInt(2), squareR + 6, (int) (effectiveRadius * 0.7),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
            }
            return;
        }
        if (tierNum < 3) return;

        // A second-continent modern Tier 3–4 city has one quiet pond park within walking distance of its square (§34g, §36b).
        if (tier.modern()) {
            int parkX = sqX + (int) Math.round(mainDirX * 72 + perpDirX * 24);
            int parkZ = sqZ + (int) Math.round(mainDirZ * 72 + perpDirZ * 24);
            SettlementPlan.BuildingLot park = tryPlaceLotNear(lots, occupied, BuildingType.LOTUS_PARK, "park",
                    parkX, parkZ, 27, 23, facingToward(parkX, parkZ, sqX, sqZ),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 48, true);
            if (park == null) {
                ProjectZero.LOGGER.info("Tier {} lotus park skipped near ({}, {}): no level 27x23 lot within 120 blocks", tierNum, sqX, sqZ);
            }
        }

        // City Hall faces the square from one side, the auction house from the other.
        for (int side = -1; side <= 1; side += 2) {
            BuildingType bt = side < 0 ? BuildingType.CITY_HALL : BuildingType.AUCTION_HOUSE;
            if (tierNum == 4 && bt == BuildingType.CITY_HALL) bt = BuildingType.GRAND_HQ; // the capital's seat is the HQ
            int w = bt == BuildingType.AUCTION_HOUSE ? 23 : bt == BuildingType.GRAND_HQ ? 27 : 29;
            int d = bt == BuildingType.AUCTION_HOUSE ? 19 : bt == BuildingType.GRAND_HQ ? 27 : 21;
            int off = squareR + 4 + d / 2;
            int bx = sqX + (int) Math.round(side * perpDirX * off);
            int bz = sqZ + (int) Math.round(side * perpDirZ * off);
            SettlementPlan.BuildingLot lot = tryPlaceLotNear(lots, occupied, bt, "market_square",
                    bx, bz, w, d, facingToward(bx, bz, sqX, sqZ),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 30, false);
            if (lot == null) {
                lot = tryPlaceAlongRoad(lots, occupied, bt, "market_square", roadAnchors, sqX, sqZ, w, d,
                        squareR + 4, (int) (effectiveRadius * 0.45),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
            }
            if (lot == null && (bt == BuildingType.GRAND_HQ || bt == BuildingType.CITY_HALL)) {
                // The seat of the city (City Hall, or the Grand HQ in the capital) is never skipped.
                lot = forcePlaceLot(lots, occupied, bt, "market_square", bx, bz, w, d, facingToward(bx, bz, sqX, sqZ),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
            }
            if (lot == null) ProjectZero.LOGGER.info("Tier {} {} skipped near ({}, {}): no flat {}x{} spot", tierNum, bt.id(), sqX, sqZ, w, d);
        }
        // The arena out toward the edge.
        boolean arena = false;
        for (int k = 0; k < 32 && !arena; k++) {
            double ang = k * Math.PI / 4 + 0.6;
            // The street grid's blocks are smaller than an arena, so it mostly ends up just outside the streets.
            double frac = k < 8 ? 0.55 : k < 16 ? 0.4 : k < 24 ? 0.94 : 1.04;
            double dx = mainDirX * Math.cos(ang) - mainDirZ * Math.sin(ang);
            double dz = mainDirX * Math.sin(ang) + mainDirZ * Math.cos(ang);
            int ax = sqX + (int) Math.round(dx * effectiveRadius * frac);
            int az = sqZ + (int) Math.round(dz * effectiveRadius * frac);
            arena = tryPlaceLotNear(lots, occupied, BuildingType.ARENA, "outskirts", ax, az, 41, 41, facingToward(ax, az, sqX, sqZ),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 30, false) != null;
        }
        if (!arena) ProjectZero.LOGGER.info("Tier {} arena skipped near ({}, {}): no flat 41x41 spot", tierNum, sqX, sqZ);
        if (tierNum < 4) return;
        // Downtown: a cluster of glass towers round the square and along the main avenues (§16j, "big scale").
        int towers = Math.min(40, tier.mixFor("skyscraper").roll(rng)), placed = 0;
        for (int i = 0; i < towers * 3 && placed < towers; i++) {
            int tw = 15 + rng.nextInt(7), td = 15 + rng.nextInt(7);
            if (tryPlaceAlongRoad(lots, occupied, BuildingType.SKYSCRAPER, "main_avenue", roadAnchors, sqX, sqZ, tw, td,
                    squareR + 6, (int) (effectiveRadius * (0.30 + 0.25 * i / Math.max(1, towers * 3))),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng) != null) {
                placed++;
            }
        }
        ProjectZero.LOGGER.info("Tier 4 downtown: {} of {} towers placed", placed, towers);
        // Capital: cathedral and the research institute; City Hall moves out of the square.
        int[][] spots = {
                {(int) Math.round(mainDirX * effectiveRadius * 0.30), (int) Math.round(mainDirZ * effectiveRadius * 0.30)},
                {(int) Math.round(-mainDirX * effectiveRadius * 0.30), (int) Math.round(-mainDirZ * effectiveRadius * 0.30)},
                {(int) Math.round((perpDirX + mainDirX) * effectiveRadius * 0.25), (int) Math.round((perpDirZ + mainDirZ) * effectiveRadius * 0.25)}};
        BuildingType[] capital = {BuildingType.CATHEDRAL, BuildingType.RESEARCH_INSTITUTE, BuildingType.CITY_HALL};
        int[][] sizes = {{27, 47}, {25, 21}, {29, 21}};
        for (int i = 0; i < capital.length; i++) {
            int cx = sqX + spots[i][0], cz = sqZ + spots[i][1];
            if (tryPlaceLotNear(lots, occupied, capital[i], capital[i].defaultDistrict(), cx, cz, sizes[i][0], sizes[i][1],
                    facingToward(cx, cz, sqX, sqZ),
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 40, false) == null) {
                SettlementPlan.BuildingLot lot = tryPlaceAlongRoad(lots, occupied, capital[i], capital[i].defaultDistrict(), roadAnchors, sqX, sqZ,
                        sizes[i][0], sizes[i][1], squareR + 8, (int) (effectiveRadius * 0.6),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
                if (lot == null && capital[i] != BuildingType.CITY_HALL) {
                    lot = forcePlaceLot(lots, occupied, capital[i], capital[i].defaultDistrict(), cx, cz, sizes[i][0], sizes[i][1],
                            facingToward(cx, cz, sqX, sqZ),
                            gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
                }
                if (lot == null) ProjectZero.LOGGER.info("Tier 4 {} skipped near ({}, {})", capital[i].id(), sqX, sqZ);
            }
        }
    }

    /** How far from the square a harbour may lie, past the town's edge. */
    static final int HARBOUR_REACH = 46;

    private static void placeHarbour(TerrainSampler sampler, List<SettlementPlan.BuildingLot> lots, List<int[]> occupied, List<int[]> walls,
                                     int tierNum, int sqX, int sqZ, int effectiveRadius,
                                     int gridOriginX, int gridOriginZ, int gridSize, int step, RandomSource rng) {
        int w = com.projectzero.transport.AirshipDock.WIDTH, d = com.projectzero.transport.AirshipDock.DEPTH;
        int gridMaxX = gridOriginX + (gridSize - 3) * step, gridMaxZ = gridOriginZ + (gridSize - 3) * step;
        int bank = SettlementPlan.BuildingLot.STATION_BANK + 1;
        com.projectzero.transport.SeaLanes.Harbour at = com.projectzero.transport.SeaLanes.harbour(sampler::roughGround, sqX, sqZ,
                50, effectiveRadius + HARBOUR_REACH, h -> {
                    boolean alongZ = h.facing().getAxis() == Direction.Axis.Z;
                    int hx = (alongZ ? w : d) / 2 + bank, hz = (alongZ ? d : w) / 2 + bank;
                    return h.x() - hx > gridOriginX + step && h.x() + hx < gridMaxX && h.z() - hz > gridOriginZ + step && h.z() + hz < gridMaxZ
                            && canReserveRect(occupied, h.x() - hx, h.z() - hz, h.x() + hx, h.z() + hz);
                });
        if (at == null) {
            ProjectZero.LOGGER.info("Tier {} town at ({}, {}) has no harbour: no low shore by deep water", tierNum, sqX, sqZ);
            return;
        }
        boolean alongZ = at.facing().getAxis() == Direction.Axis.Z;
        int hx = (alongZ ? w : d) / 2, hz = (alongZ ? d : w) / 2;
        lots.add(new SettlementPlan.BuildingLot(lots.size(), BuildingType.FERRY_DOCK, "harbour_quarter", at.x(),
                com.projectzero.transport.SeaLanes.QUAY_Y, at.z(), w, d, at.facing(), rng.nextLong()));
        int[] rect = {at.x() - hx, at.z() - hz, at.x() + hx, at.z() + hz};
        occupied.add(rect);
        walls.add(new int[]{rect[0] - bank, rect[1] - bank, rect[2] + bank, rect[3] + bank});
    }

    private static @Nullable SettlementPlan.BuildingLot tryCommitAirportLot(
            List<SettlementPlan.BuildingLot> lots, List<int[]> occupied, BuildingType type,
            int cx, int cz, int w, int d, Direction facing, int pass,
            int gridOriginX, int gridOriginZ, int gridSize, int step,
            int[] heights, boolean[] water, RandomSource rng) {
        int halfX = (facing.getAxis() == Direction.Axis.Z ? w : d) / 2;
        int halfZ = (facing.getAxis() == Direction.Axis.Z ? d : w) / 2;
        int minX = cx - halfX, maxX = cx + halfX;
        int minZ = cz - halfZ, maxZ = cz + halfZ;

        // Must stay inside the sampled height grid
        int gridMaxX = gridOriginX + (gridSize - 2) * step;
        int gridMaxZ = gridOriginZ + (gridSize - 2) * step;
        if (minX < gridOriginX + step || maxX > gridMaxX - step
                || minZ < gridOriginZ + step || maxZ > gridMaxZ - step) {
            return null;
        }
        int bank = SettlementPlan.BuildingLot.STATION_BANK + 1;
        if (!canReserveRect(occupied, minX - bank, minZ - bank, maxX + bank, maxZ + bank)) return null;

        int minH = Integer.MAX_VALUE, maxH = Integer.MIN_VALUE;
        long sumH = 0;
        int samples = 0, wet = 0;
        for (int z = minZ; z <= maxZ; z += 8) {
            for (int x = minX; x <= maxX; x += 8) {
                samples++;
                if (sampleWater(x, z, gridOriginX, gridOriginZ, gridSize, step, water)) {
                    if (pass < 2) return null;
                    wet++;
                    continue;
                }
                int h = heightAtGrid(x, z, gridOriginX, gridOriginZ, gridSize, step, heights);
                minH = Math.min(minH, h);
                maxH = Math.max(maxH, h);
                sumH += h;
            }
        }
        if (samples == wet || wet * 5 > samples * 2) return null;
        // Airport.grade cuts and fills the field level.
        int floorY = (int) Math.round((double) sumH / (samples - wet));
        if (maxH - minH > (pass == 0 ? 14 : pass == 1 ? 26 : 40)
                || floorY - minH > com.projectzero.worldgen.civ.building.Airport.FILL - 3) return null;
        if (floorY < TownRules.MIN_SURFACE_Y || floorY > TownRules.MAX_SURFACE_Y + 34) return null;

        SettlementPlan.BuildingLot lot = new SettlementPlan.BuildingLot(
                lots.size(), type, "outskirts", cx, floorY, cz, w, d, facing, rng.nextLong());
        lots.add(lot);
        occupied.add(new int[]{minX, minZ, maxX, maxZ});
        return lot;
    }

    private static void paintOrganicSquare(byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize,
                                           int cx, int cz, int radius, long seed,
                                           int gridOriginX, int gridOriginZ, int gridSize, int step,
                                           boolean[] water, byte tile) {
        for (int dz = -radius - 2; dz <= radius + 2; dz++) {
            for (int dx = -radius - 2; dx <= radius + 2; dx++) {
                double ang = Math.atan2(dz, dx);
                double wobble = 1.6 * Math.sin(ang * 3.0 + (seed & 7)) + 0.9 * Math.cos(ang * 5.0);
                if (Math.hypot(dx, dz) <= radius + wobble) {
                    int wx = cx + dx, wz = cz + dz;
                    if (!sampleWater(wx, wz, gridOriginX, gridOriginZ, gridSize, step, water)
                            && getTile(tiles, mapOriginX, mapOriginZ, mapSize, wx, wz) != SettlementPlan.TILE_BRIDGE) {
                        setTile(tiles, mapOriginX, mapOriginZ, mapSize, wx, wz, tile);
                    }
                }
            }
        }
    }

    private static int @Nullable [] findGentleHighKnoll(int sqGx, int sqGz, int gridSize, int step,
                                                        double minDist, double maxDist, int sqY,
                                                        int[] heights, boolean[] water, int[] slopes) {
        int[] best = null;
        double bestScore = -Double.MAX_VALUE;
        for (int gz = 3; gz < gridSize - 3; gz++) {
            for (int gx = 3; gx < gridSize - 3; gx++) {
                double dist = Math.hypot((gx - sqGx) * step, (gz - sqGz) * step);
                if (dist < minDist || dist > maxDist) continue;
                int idx = gz * gridSize + gx;
                if (water[idx] || slopes[idx] > Math.max(3, step - 1)) continue;
                double sc = (heights[idx] - sqY) * 3.0 - slopes[idx] * 4.0;
                if (sc > bestScore) {
                    bestScore = sc;
                    best = new int[]{gx, gz};
                }
            }
        }
        return best;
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

    private static void paintPath(TerrainSampler sampler, byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize,
                                  List<int[]> gridPath, int gridOriginX, int gridOriginZ, int gridSize, int step,
                                  boolean[] water, int sqX, int sqZ, int effectiveRadius,
                                  int halfWidth, boolean isMainRoad, List<BlockPos> outAnchors, int[] heights,
                                  List<SettlementPlan.BridgeSpan> outBridges) {
        for (int i = 0; i < gridPath.size() - 1; i++) {
            int x0 = gridOriginX + gridPath.get(i)[0] * step;
            int z0 = gridOriginZ + gridPath.get(i)[1] * step;
            int x1 = gridOriginX + gridPath.get(i + 1)[0] * step;
            int z1 = gridOriginZ + gridPath.get(i + 1)[1] * step;
            int steps = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
            if (steps == 0) continue;

            if (i % 2 == 0) {
                int y = heightAtGrid(x0, z0, gridOriginX, gridOriginZ, gridSize, step, heights);
                if (!sampleWater(x0, z0, gridOriginX, gridOriginZ, gridSize, step, water)) {
                    outAnchors.add(new BlockPos(x0, y, z0));
                }
            }

            for (int s = 0; s <= steps; s++) {
                int wx = x0 + (x1 - x0) * s / steps;
                int wz = z0 + (z1 - z0) * s / steps;
                double distFromSq = Math.hypot(wx - sqX, wz - sqZ);
                boolean approach = isMainRoad && distFromSq > effectiveRadius - 6;
                boolean onWater = sampleWater(wx, wz, gridOriginX, gridOriginZ, gridSize, step, water);
                int r = approach ? Math.max(1, halfWidth - 1) : halfWidth;

                for (int dz = -r; dz <= r; dz++) {
                    for (int dx = -r; dx <= r; dx++) {
                        if (dx * dx + dz * dz > r * r + 1) continue;
                        int px = wx + dx;
                        int pz = wz + dz;
                        byte existing = getTile(tiles, mapOriginX, mapOriginZ, mapSize, px, pz);
                        if (existing == SettlementPlan.TILE_SQUARE || existing == SettlementPlan.TILE_CRAFT_SQUARE) continue;
                        if (existing == SettlementPlan.TILE_BRIDGE) continue;
                        byte paint;
                        if (onWater || sampleWater(px, pz, gridOriginX, gridOriginZ, gridSize, step, water)) {
                            continue; // Water is crossed by a real bridge span (see addBridgeSpans), not a painted blob.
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
        addBridgeSpans(sampler, tiles, mapOriginX, mapOriginZ, mapSize, gridPath, gridOriginX, gridOriginZ, gridSize, step,
                water, heights, isMainRoad, outBridges);
    }

    /**
     * Turns every stretch of {@code gridPath} that crosses water into one straight {@link SettlementPlan.BridgeSpan}
     * from the last dry cell before the water to the first dry cell after it, and paints its deck and railing
     * columns as {@link SettlementPlan#TILE_BRIDGE}. Crossings already bridged by an earlier (wider) road are skipped.
     */
    private static void addBridgeSpans(TerrainSampler sampler, byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize,
                                       List<int[]> gridPath, int gridOriginX, int gridOriginZ, int gridSize, int step,
                                       boolean[] water, int[] heights, boolean isMainRoad,
                                       List<SettlementPlan.BridgeSpan> outBridges) {
        int n = gridPath.size();
        int i = 0;
        while (i < n) {
            int[] c = gridPath.get(i);
            if (!water[c[1] * gridSize + c[0]]) { i++; continue; }
            int s = i;
            while (i < n && water[gridPath.get(i)[1] * gridSize + gridPath.get(i)[0]]) i++;
            int e = i - 1;
            if (s == 0 || e == n - 1) continue; // The road starts or ends in the water: no far bank to reach.
            int[] a = gridPath.get(s - 1);
            int[] b = gridPath.get(e + 1);
            int ax = gridOriginX + a[0] * step, az = gridOriginZ + a[1] * step;
            int bx = gridOriginX + b[0] * step, bz = gridOriginZ + b[1] * step;
            int ay = heights[a[1] * gridSize + a[0]];
            int by = heights[b[1] * gridSize + b[0]];
            int hw = isMainRoad ? 2 : 1;
            boolean dup = false;
            for (SettlementPlan.BridgeSpan o : outBridges) {
                boolean same = (Math.abs(o.ax() - ax) + Math.abs(o.az() - az) <= 8 && Math.abs(o.bx() - bx) + Math.abs(o.bz() - bz) <= 8)
                        || (Math.abs(o.ax() - bx) + Math.abs(o.az() - bz) <= 8 && Math.abs(o.bx() - ax) + Math.abs(o.bz() - az) <= 8);
                if (same) { dup = true; break; }
            }
            if (dup) continue;
            // A bridge can only be built whole: one that runs off the town's map would stop halfway over the water.
            if (!onMap(mapOriginX, mapOriginZ, mapSize, ax, az) || !onMap(mapOriginX, mapOriginZ, mapSize, bx, bz)) continue;
            SettlementPlan.BridgeSpan span = new SettlementPlan.BridgeSpan(ax, ay, az, bx, by, bz, hw, isMainRoad);
            if (!span.walkable()) {
                span = gentlerSpan(sampler, span, worldPath(gridPath, gridOriginX, gridOriginZ, step), s - 1, e + 1, step);
            }
            outBridges.add(span);
            paintSpan(tiles, mapOriginX, mapOriginZ, mapSize, span);
        }
    }

    private static boolean onMap(int mapOriginX, int mapOriginZ, int mapSize, int x, int z) {
        return x >= mapOriginX && z >= mapOriginZ && x < mapOriginX + mapSize && z < mapOriginZ + mapSize;
    }

    private static List<int[]> worldPath(List<int[]> gridPath, int gridOriginX, int gridOriginZ, int step) {
        List<int[]> out = new ArrayList<>(gridPath.size());
        for (int[] c : gridPath) out.add(new int[]{gridOriginX + c[0] * step, gridOriginZ + c[1] * step});
        return out;
    }

    /** How far (blocks) a bridge may run on over dry land to make up a height difference between its banks. */
    private static final int MAX_BRIDGE_RAMP = 24;

    /**
     * The banks of {@code span} differ too much in height for half-block steps: move its ends back along the route over
     * dry land, by as little as does the job, so the deck becomes a ramp. Returns {@code span} if nothing nearby works.
     *
     * @param route  world {x, z} points {@code spacing} blocks apart, with the span's ends at {@code ia} and {@code ib}
     */
    private static SettlementPlan.BridgeSpan gentlerSpan(TerrainSampler sampler, SettlementPlan.BridgeSpan span,
                                                         List<int[]> route, int ia, int ib, int spacing) {
        int maxBack = 0, maxOn = 0;
        int max = MAX_BRIDGE_RAMP / spacing;
        while (maxBack < max && ia - maxBack - 1 >= 0 && dryPoint(sampler, route.get(ia - maxBack - 1))) maxBack++;
        while (maxOn < max && ib + maxOn + 1 < route.size() && dryPoint(sampler, route.get(ib + maxOn + 1))) maxOn++;
        for (int total = 1; total <= max; total++) {
            for (int back = Math.max(0, total - maxOn); back <= Math.min(total, maxBack); back++) {
                int[] a = route.get(ia - back), b = route.get(ib + total - back);
                SettlementPlan.BridgeSpan longer = new SettlementPlan.BridgeSpan(
                        a[0], sampler.surfaceY(a[0], a[1]), a[1], b[0], sampler.surfaceY(b[0], b[1]), b[1],
                        span.halfWidth(), span.stone());
                if (longer.walkable()) return longer;
            }
        }
        return span;
    }

    private static boolean dryPoint(TerrainSampler sampler, int[] p) {
        return !sampler.isWater(p[0], p[1]);
    }

    /**
     * Ways to ramp a street onto a bridge, best first: {blocks of street used, half blocks climbed per block}. The last
     * two are for banks too steep to walk up: whole-block steps, which at least can be jumped.
     */
    private static final int[][] LANDING_RAMPS = {{10, 1}, {16, 1}, {24, 1}, {10, 2}, {16, 2}};

    /**
     * Heights (half blocks) for the paving around each bridge end, so the street climbs onto the deck in half steps
     * instead of the whole-block steps (or worse) of the natural ground. Every column stays as close to the ground as
     * that allows: hills are cut down to it, and dips next to the deck are banked up. See {@link #LANDING_RAMPS}.
     */
    private static Map<Long, Integer> bridgeLandings(TerrainSampler sampler, List<SettlementPlan.BridgeSpan> bridges,
                                                     byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize,
                                                     List<SettlementPlan.BuildingLot> lots) {
        Map<Long, Integer> out = mergedDecks(bridges, tiles, mapOriginX, mapOriginZ, mapSize);
        for (SettlementPlan.BridgeSpan b : bridges) {
            for (int end = 0; end < 2; end++) {
                Map<Long, Integer> ground = new ConcurrentHashMap<>();
                Landing best = null;
                for (int[] ramp : LANDING_RAMPS) {
                    Landing l = landing(sampler, bridges, out, b, end == 0, ramp[0], ramp[1], ground,
                            tiles, mapOriginX, mapOriginZ, mapSize, lots);
                    if (best == null || l.offGround() < best.offGround()) best = l;
                    if (best.offGround() == 0) break;
                }
                best.heights().forEach(out::putIfAbsent);
            }
        }
        return out;
    }

    /** Lowers {@code height} at {@code cols} ({x, z, ...}) until no two neighbours differ by more than {@code rise}. */
    private static void lowerToSteps(Map<Long, Integer> height, List<int[]> cols, int rise) {
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        PriorityQueue<int[]> open = new PriorityQueue<>(Comparator.comparingInt((int[] a) -> a[2]));
        for (int[] c : cols) open.add(new int[]{c[0], c[1], height.get(SettlementPlan.columnKey(c[0], c[1]))});
        while (!open.isEmpty()) {
            int[] c = open.poll();
            if (c[2] > height.get(SettlementPlan.columnKey(c[0], c[1]))) continue;
            for (int[] d : dirs) {
                long key = SettlementPlan.columnKey(c[0] + d[0], c[1] + d[1]);
                Integer h = height.get(key);
                if (h == null || h <= c[2] + rise) continue;
                height.put(key, c[2] + rise);
                open.add(new int[]{c[0] + d[0], c[1] + d[1], c[2] + rise});
            }
        }
    }

    /**
     * Deck heights where bridges run into each other: the higher deck comes down to the lower in half steps. Holds
     * only the columns that differ from their own bridge's {@link SettlementPlan.BridgeSpan#deckHalf}.
     */
    private static Map<Long, Integer> mergedDecks(List<SettlementPlan.BridgeSpan> bridges, byte[] tiles,
                                                  int mapOriginX, int mapOriginZ, int mapSize) {
        Map<Long, Integer> own = new HashMap<>();
        List<int[]> cols = new ArrayList<>();
        for (SettlementPlan.BridgeSpan b : bridges) {
            int m = b.halfWidth() + 5;
            for (int z = Math.min(b.az(), b.bz()) - m; z <= Math.max(b.az(), b.bz()) + m; z++) {
                for (int x = Math.min(b.ax(), b.bx()) - m; x <= Math.max(b.ax(), b.bx()) + m; x++) {
                    if (getTile(tiles, mapOriginX, mapOriginZ, mapSize, x, z) != SettlementPlan.TILE_BRIDGE
                            || SettlementPlan.bridgeAt(bridges, x, z) != b) continue;
                    SettlementPlan.Frame f = b.frame(x, z);
                    if (!f.deck() && !(f.rail() && f.onSpan())) continue;
                    if (own.putIfAbsent(SettlementPlan.columnKey(x, z), b.deckHalf((int) Math.round(f.along()))) == null) {
                        cols.add(new int[]{x, z});
                    }
                }
            }
        }
        Map<Long, Integer> height = new HashMap<>(own);
        lowerToSteps(height, cols, 1);
        height.entrySet().removeIf(e -> e.getValue().equals(own.get(e.getKey())));
        return height;
    }

    /** One bridge end's ramp. {@code offGround} counts the columns where it fails to meet the street beyond it. */
    private record Landing(Map<Long, Integer> heights, int offGround) {}

    private static Landing landing(TerrainSampler sampler, List<SettlementPlan.BridgeSpan> bridges,
                                   Map<Long, Integer> merged, SettlementPlan.BridgeSpan b, boolean atA, int reach, int rise,
                                   Map<Long, Integer> ground, byte[] tiles, int mapOriginX,
                                   int mapOriginZ, int mapSize, List<SettlementPlan.BuildingLot> lots) {
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        int ex = atA ? b.ax() : b.bx(), ez = atA ? b.az() : b.bz();
        int deck = merged.getOrDefault(SettlementPlan.columnKey(ex, ez), 2 * (atA ? b.ay() : b.by()));
        // Walk outward from the end rows of the deck over connected paving.
        Map<Long, Integer> dist = new HashMap<>();
        Deque<int[]> queue = new ArrayDeque<>();
        int m = b.halfWidth() + 4;
        for (int z = ez - m; z <= ez + m; z++) {
            for (int x = ex - m; x <= ex + m; x++) {
                if (getTile(tiles, mapOriginX, mapOriginZ, mapSize, x, z) != SettlementPlan.TILE_BRIDGE
                        || SettlementPlan.bridgeAt(bridges, x, z) != b) continue;
                SettlementPlan.Frame f = b.frame(x, z);
                if (!f.deck() || (atA ? f.along() > 0.5 : f.along() < f.len() - 0.5)) continue;
                dist.put(SettlementPlan.columnKey(x, z), 0);
                queue.add(new int[]{x, z, 0});
            }
        }
        List<int[]> cols = new ArrayList<>(); // {x, z, distance}
        while (!queue.isEmpty()) {
            int[] c = queue.poll();
            if (c[2] >= reach) continue;
            for (int[] d : dirs) {
                int x = c[0] + d[0], z = c[1] + d[1];
                long key = SettlementPlan.columnKey(x, z);
                if (dist.containsKey(key) || !landingColumn(bridges, lots, tiles, mapOriginX, mapOriginZ, mapSize, x, z)) continue;
                dist.put(key, c[2] + 1);
                int[] n = {x, z, c[2] + 1};
                cols.add(n);
                queue.add(n);
            }
        }
        // Reading the generator's surface is the slow part, so read the columns side by side.
        cols.parallelStream().forEach(c -> ground.computeIfAbsent(SettlementPlan.columnKey(c[0], c[1]),
                k -> 2 * sampler.surfaceY(c[0], c[1])));

        // Lower every column until no neighbour is more than one step below it...
        Map<Long, Integer> height = new HashMap<>();
        for (int[] c : cols) {
            long key = SettlementPlan.columnKey(c[0], c[1]);
            height.put(key, Math.min(ground.get(key), deck + rise * c[2]));
        }
        lowerToSteps(height, cols, rise);
        // ...then bank up whatever is still too far below the deck.
        int offGround = 0;
        for (int[] c : cols) {
            long key = SettlementPlan.columnKey(c[0], c[1]);
            int h = Math.max(height.get(key), deck - rise * c[2]);
            height.put(key, h);
            // Paving past the ramp keeps its natural height, so the ramp must be back on the ground beside it.
            if (Math.abs(h - ground.get(key)) <= rise) continue;
            for (int[] d : dirs) {
                int x = c[0] + d[0], z = c[1] + d[1];
                byte t = getTile(tiles, mapOriginX, mapOriginZ, mapSize, x, z);
                if (t != SettlementPlan.TILE_BRIDGE && (isStreetTile(t) || t == SettlementPlan.TILE_FOOTPATH)
                        && !dist.containsKey(SettlementPlan.columnKey(x, z))) {
                    offGround++;
                    break;
                }
            }
        }
        return new Landing(height, offGround);
    }

    /** Paving that may be ramped up to a bridge: streets and paths, and the bare corners beside the deck's end rows. */
    private static boolean landingColumn(List<SettlementPlan.BridgeSpan> bridges, List<SettlementPlan.BuildingLot> lots,
                                         byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize, int x, int z) {
        byte t = getTile(tiles, mapOriginX, mapOriginZ, mapSize, x, z);
        if (t == SettlementPlan.TILE_BRIDGE) {
            SettlementPlan.BridgeSpan b = SettlementPlan.bridgeAt(bridges, x, z);
            if (b == null) return false;
            SettlementPlan.Frame f = b.frame(x, z);
            return f.rail() && !f.onSpan();
        }
        if (t != SettlementPlan.TILE_MAIN_ROAD && t != SettlementPlan.TILE_LANE && t != SettlementPlan.TILE_APPROACH_ROAD
                && t != SettlementPlan.TILE_FOOTPATH && t != SettlementPlan.TILE_STAIR_LANE
                && t != SettlementPlan.TILE_CRAFT_SQUARE) return false;
        // The ground right around a house is graded to its floor, garden paths included; leave those to the grading.
        if (t != SettlementPlan.TILE_FOOTPATH) return true;
        for (SettlementPlan.BuildingLot lot : lots) {
            int[] r = lotRect(lot);
            if (x >= r[0] - SettlementGrading.RING && x <= r[2] + SettlementGrading.RING
                    && z >= r[1] - SettlementGrading.RING && z <= r[3] + SettlementGrading.RING) return false;
        }
        return true;
    }

    /** Paints a bridge's deck and railing columns as {@link SettlementPlan#TILE_BRIDGE}. */
    private static void paintSpan(byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize, SettlementPlan.BridgeSpan b) {
        int ax = b.ax(), az = b.az(), bx = b.bx(), bz = b.bz(), hw = b.halfWidth();
        int minX = Math.min(ax, bx) - hw - 5, maxX = Math.max(ax, bx) + hw + 5;
        int minZ = Math.min(az, bz) - hw - 5, maxZ = Math.max(az, bz) + hw + 5;
        for (int wz = minZ; wz <= maxZ; wz++) {
            for (int wx = minX; wx <= maxX; wx++) {
                SettlementPlan.Frame f = b.frame(wx, wz);
                if (f.along() < -1.0 || f.along() > f.len() + 1.0 || !(f.deck() || f.rail())) continue;
                byte cur = getTile(tiles, mapOriginX, mapOriginZ, mapSize, wx, wz);
                if (cur == SettlementPlan.TILE_SQUARE) continue;
                setTile(tiles, mapOriginX, mapOriginZ, mapSize, wx, wz, SettlementPlan.TILE_BRIDGE);
            }
        }
    }

    /** {axis, fixed coordinate, from, to} in world blocks for a straight grid street painted from {@code seg}. */
    private static int[] streetRecord(int axis, List<int[]> seg, int gridOriginX, int gridOriginZ, int step) {
        int[] a = seg.get(0), b = seg.get(seg.size() - 1);
        if (axis == 0) return new int[]{0, gridOriginZ + a[1] * step, gridOriginX + a[0] * step, gridOriginX + b[0] * step};
        return new int[]{1, gridOriginX + a[0] * step, gridOriginZ + a[1] * step, gridOriginZ + b[1] * step};
    }

    /** Old houses, mills and manors by the tier's mix, no design twice before all have had a turn. */
    private static void placeOldHouses(
            List<SettlementPlan.BuildingLot> lots, List<int[]> occupied, CivilizationTier tier, String paletteId,
            int sqX, int sqZ, int squareR, int radius, List<BlockPos> roads, List<BlockPos> lanes,
            int gridOriginX, int gridOriginZ, int gridSize, int step, int[] heights, boolean[] water,
            byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize, RandomSource rng) {
        List<BlockPos> streets = new ArrayList<>(roads);
        streets.addAll(lanes);
        for (OldTownHouses.Sort sort : OldTownHouses.Sort.values()) {
            int want = tier.mixFor(sort.mix).roll(rng);
            if (want <= 0) continue;
            List<BuildingType> pool = OldTownHouses.pool(sort, tier.tier(), paletteId);
            for (int i = pool.size() - 1; i > 0; i--) Collections.swap(pool, i, rng.nextInt(i + 1));
            boolean mill = sort == OldTownHouses.Sort.MILL;
            int near = squareR + (tier.tier() >= 3 ? 34 : 16), far = (int) (radius * (mill ? 0.94 : tier.walled() ? 0.74 : 0.86));
            for (int i = 0, tries = 0; i < want && tries < want + pool.size(); tries++) {
                BuildingType type = pool.get(tries % pool.size());
                int w = type.baseWidth(), d = type.baseDepth();
                // a point somewhere in the town, then the street nearest to it; mills look for the open edge
                String quarter = tier.tier() < 3 && !mill ? "residential" : type.defaultDistrict();
                double ang = rng.nextDouble() * Math.PI * 2, dist = mill ? far * (0.8 + 0.2 * rng.nextDouble()) : near + rng.nextDouble() * (far - near);
                int px = sqX + (int) Math.round(Math.cos(ang) * dist), pz = sqZ + (int) Math.round(Math.sin(ang) * dist);
                SettlementPlan.BuildingLot lot = tryPlaceAlongRoad(lots, occupied, type, quarter, streets, px, pz, w, d, near, far,
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng);
                if (lot == null) lot = tryPlaceLotNear(lots, occupied, type, quarter, px, pz, w, d, facingToward(px, pz, sqX, sqZ),
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, 24, false);
                if (lot != null) i++;
            }
        }
    }

    private static @Nullable SettlementPlan.BuildingLot tryPlaceAlongRoad(
            List<SettlementPlan.BuildingLot> lots, List<int[]> occupied,
            BuildingType type, String district,
            List<BlockPos> roadPoints, int prefX, int prefZ,
            int w, int d, int minDistFromSq, int maxDistFromSq,
            int gridOriginX, int gridOriginZ, int gridSize, int step, int[] heights, boolean[] water,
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
        int tried = 0;
        for (BlockPos rp : candidates) {
            if (tried++ > 48) break;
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
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, false);
                if (lot != null) return lot;
            }
        }
        return null;
    }

    private static @Nullable SettlementPlan.BuildingLot tryPlaceLotNear(
            List<SettlementPlan.BuildingLot> lots, List<int[]> occupied,
            BuildingType type, String district,
            int targetX, int targetZ, int w, int d, Direction facing,
            int gridOriginX, int gridOriginZ, int gridSize, int step, int[] heights, boolean[] water,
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
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng, allowSquareOverlap);
                if (lot != null) return lot;
            }
        }
        return null;
    }

    /**
     * Task 5 planner-first slope fit:
     * Samples 9 perimeter points; when corners differ by more than 6 blocks, tries turning the building
     * along the terrain contour or shifting slightly before dropping the lot. Sets {@code floorY} close
     * to the lower edge ({@code min(median, min + 3)}) so bare stone foundations stay <= 3 blocks tall.
     */
    private static @Nullable SettlementPlan.BuildingLot tryCommitLot(
            List<SettlementPlan.BuildingLot> lots, List<int[]> occupied,
            BuildingType type, String district,
            int cx, int cz, int w, int d, Direction facing,
            int gridOriginX, int gridOriginZ, int gridSize, int step, int[] heights, boolean[] water,
            byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize, RandomSource rng,
            boolean allowSquareOverlap) {
        return tryCommitLot(lots, occupied, type, district, cx, cz, w, d, facing,
                gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng,
                allowSquareOverlap, -1);
    }

    private static @Nullable SettlementPlan.BuildingLot tryCommitLot(
            List<SettlementPlan.BuildingLot> lots, List<int[]> occupied,
            BuildingType type, String district,
            int cx, int cz, int w, int d, Direction facing,
            int gridOriginX, int gridOriginZ, int gridSize, int step, int[] heights, boolean[] water,
            byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize, RandomSource rng,
            boolean allowSquareOverlap, int slopeOverride) {

        // Try preferred facing first, then contour-rotated facings if slope exceeds limit
        Direction[] facings = (type == BuildingType.GATE_TOWER || type == BuildingType.QUAY || type == BuildingType.WATERMILL)
                ? new Direction[]{facing}
                : new Direction[]{facing, facing.getClockWise(), facing.getCounterClockWise()};

        for (Direction f : facings) {
            SettlementPlan.BuildingLot placed = evaluateAndCommitLot(
                    lots, occupied, type, district, cx, cz, w, d, f,
                    gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng,
                    allowSquareOverlap, slopeOverride);
            if (placed != null) return placed;
        }
        return null;
    }

    private static @Nullable SettlementPlan.BuildingLot evaluateAndCommitLot(
            List<SettlementPlan.BuildingLot> lots, List<int[]> occupied,
            BuildingType type, String district,
            int cx, int cz, int w, int d, Direction facing,
            int gridOriginX, int gridOriginZ, int gridSize, int step, int[] heights, boolean[] water,
            byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize, RandomSource rng,
            boolean allowSquareOverlap, int slopeOverride) {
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
        if (!canReserveRect(occupied, minX - 2, minZ - 2, maxX + 2, maxZ + 2)) {
            return null;
        }

        boolean allowWaterEdge = (type == BuildingType.WATERMILL || type == BuildingType.QUAY);
        boolean allowRoadOverlap = (type == BuildingType.GATE_TOWER);
        int waterCorners = 0;
        for (int z = minZ; z <= maxZ; z += 2) {
            for (int x = minX; x <= maxX; x += 2) {
                if (sampleWater(x, z, gridOriginX, gridOriginZ, gridSize, step, water)) {
                    waterCorners++;
                    int maxW = (type == BuildingType.QUAY) ? 16 : 4;
                    if (!allowWaterEdge || waterCorners > maxW) return null;
                }
                byte t = getTile(tiles, mapOriginX, mapOriginZ, mapSize, x, z);
                if (!allowRoadOverlap && (t == SettlementPlan.TILE_MAIN_ROAD || t == SettlementPlan.TILE_LANE
                        || t == SettlementPlan.TILE_BRIDGE || t == SettlementPlan.TILE_STONE_WALL || t == SettlementPlan.TILE_INNER_WALL
                        || t == SettlementPlan.TILE_APPROACH_ROAD || t == SettlementPlan.TILE_FOOTPATH)) {
                    return null;
                }
                if (!allowSquareOverlap && (t == SettlementPlan.TILE_SQUARE || t == SettlementPlan.TILE_CRAFT_SQUARE)) {
                    return null;
                }
            }
        }
        // Keep clear of bridgeheads (3 blocks) and, except the mill and quays, of the water's edge (2 blocks): the
        // starter shed once landed with a bridge running through it because only the footprint itself was checked.
        if (!allowRoadOverlap) {
            for (int z = minZ - 3; z <= maxZ + 3; z++) {
                for (int x = minX - 3; x <= maxX + 3; x++) {
                    if (x >= minX && x <= maxX && z >= minZ && z <= maxZ) continue;
                    if (getTile(tiles, mapOriginX, mapOriginZ, mapSize, x, z) == SettlementPlan.TILE_BRIDGE) return null;
                    boolean nearRing = x >= minX - 2 && x <= maxX + 2 && z >= minZ - 2 && z <= maxZ + 2;
                    if (!allowWaterEdge && nearRing && ((x + z) & 1) == 0
                            && sampleWater(x, z, gridOriginX, gridOriginZ, gridSize, step, water)) {
                        return null;
                    }
                }
            }
        }

        // 9-point perimeter + center height sample (catches micro-steepness on hills!)
        int[] hs = {
                heightAtGrid(cx, cz, gridOriginX, gridOriginZ, gridSize, step, heights),
                heightAtGrid(minX, minZ, gridOriginX, gridOriginZ, gridSize, step, heights),
                heightAtGrid(maxX, minZ, gridOriginX, gridOriginZ, gridSize, step, heights),
                heightAtGrid(minX, maxZ, gridOriginX, gridOriginZ, gridSize, step, heights),
                heightAtGrid(maxX, maxZ, gridOriginX, gridOriginZ, gridSize, step, heights),
                heightAtGrid(cx, minZ, gridOriginX, gridOriginZ, gridSize, step, heights),
                heightAtGrid(cx, maxZ, gridOriginX, gridOriginZ, gridSize, step, heights),
                heightAtGrid(minX, cz, gridOriginX, gridOriginZ, gridSize, step, heights),
                heightAtGrid(maxX, cz, gridOriginX, gridOriginZ, gridSize, step, heights)
        };
        Arrays.sort(hs);
        int minH = hs[0];
        int medianH = hs[4];
        int maxH = hs[8];
        int delta = maxH - minH;
        int maxAllowedSlope = slopeOverride > 0 ? slopeOverride : (
                type == BuildingType.CIVIC_HALL ? 8
                : (type == BuildingType.KEEP || type == BuildingType.ASSOCIATION_OFFICE
                        || type == BuildingType.TEMPLE || type == BuildingType.TENEMENT
                        || type == BuildingType.TRAIN_STATION || type == BuildingType.TRAIN_HALT || OldTownHouses.is(type)) ? 6
                : (type == BuildingType.SKYSCRAPER || type == BuildingType.GRAND_HQ) ? 12
                : type == BuildingType.ARENA ? 14
                : type == BuildingType.CATHEDRAL ? 10
                : (type.isModern() || type == BuildingType.CLOCK_TOWER) ? 8 : 5);
        if (delta > maxAllowedSlope) return null;
        if (medianH < TownRules.MIN_SURFACE_Y || medianH > TownRules.MAX_SURFACE_Y + 34) return null;

        // Seat floor close to the downhill side (<= 3 blocks above minH) so piers never look like stilts!
        int floorY = Math.max(minH, Math.min(medianH, minH + 3));
        // ...but never below the ground at the front door: a house facing uphill was sunk with its door at the
        // bottom of a stone-walled pit (owner playtest 2026-12-19, the starter shed). The downhill side gets the
        // foundation, berm or walk-out cellar instead.
        if (!type.isTransportLot()) {
            int[] dl0 = type.doorOutsideLocal(w, d);
            BlockPos probe = new SettlementPlan.BuildingLot(lots.size(), type, district, cx, floorY, cz, w, d, facing, 0L)
                    .toWorld(dl0[0], 0, dl0[1] < 0 ? dl0[1] - 1 : dl0[1] + 1);   // two steps out from the door
            int doorGround = heightAtGrid(probe.getX(), probe.getZ(), gridOriginX, gridOriginZ, gridSize, step, heights);
            if (doorGround - 1 > floorY) floorY = Math.min(doorGround - 1, maxH);
        }
        SettlementPlan.BuildingLot candidate = new SettlementPlan.BuildingLot(
                lots.size(), type, district, cx, floorY, cz, w, d, facing, rng.nextLong());

        // Never commit a building whose front door would open straight into another building or stone wall!
        if (!allowRoadOverlap && type != BuildingType.QUAY && type != BuildingType.AIRPORT && type != BuildingType.AIRSHIP_DOCK && type != BuildingType.FERRY_DOCK && type != BuildingType.CABLE_STATION && type != BuildingType.MARKET_STALL) {
            int[] dl = type.doorOutsideLocal(w, d);
            BlockPos doorOut = candidate.toWorld(dl[0], 0, dl[1]);
            int dox = doorOut.getX(), doz = doorOut.getZ();
            if (!canReserveRect(occupied, dox, doz, dox, doz)) return null;
            byte dt = getTile(tiles, mapOriginX, mapOriginZ, mapSize, dox, doz);
            if (dt == SettlementPlan.TILE_STONE_WALL || dt == SettlementPlan.TILE_INNER_WALL
                    || dt == SettlementPlan.TILE_TERRACE_WALL) {
                return null;
            }
            // ... nor a few steps further out: an arriving passenger walked out of a station straight into the
            // town wall two blocks from its door (owner playtest 2026-12-19)
            for (int k = 1; k <= 5; k++) {
                byte at = getTile(tiles, mapOriginX, mapOriginZ, mapSize,
                        dox + facing.getStepX() * k, doz + facing.getStepZ() * k);
                if (at == SettlementPlan.TILE_STONE_WALL || at == SettlementPlan.TILE_INNER_WALL) return null;
            }
        }
        // Stations grade their banks out STATION_BANK blocks round the lot and need room to walk round them:
        // keep the town wall out of that ring.
        if (type == BuildingType.TRAIN_STATION || type == BuildingType.TRAIN_HALT) {
            int m = SettlementPlan.BuildingLot.STATION_BANK;
            for (int z = minZ - m; z <= maxZ + m; z += 2) {
                for (int x = minX - m; x <= maxX + m; x += 2) {
                    byte t = getTile(tiles, mapOriginX, mapOriginZ, mapSize, x, z);
                    if (t == SettlementPlan.TILE_STONE_WALL || t == SettlementPlan.TILE_INNER_WALL) return null;
                }
            }
        }

        lots.add(candidate);
        occupied.add(new int[]{minX, minZ, maxX, maxZ});
        return candidate;
    }

    /**
     * The station on the town's line out (owner pick 2026-12-22: "the track runs on as the real line"). The
     * "_main" lot is set right behind the first cell of the line worldgen lays toward the parent town, its tracks
     * along the line's first straight, so the station's track runs on off the lot as the real line. The lot sits
     * at the line's level and takes the place of the roads and fields under it (they end at the station fence);
     * with a square or deep water in the way the station goes where it always went (tunnel hills), and the
     * line starts in the open. Null when the town has no line out or it bends too soon.
     */
    private static @Nullable SettlementPlan.BuildingLot placeLineStation(
            List<SettlementPlan.BuildingLot> lots, List<int[]> occupied, List<int[]> railGround, BuildingType type, String district,
            Continent continent, int tierNum, boolean fullStation, int townX, int townZ, int planRadius,
            List<SettlementPlan.BridgeSpan> bridges, byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize, RandomSource rng) {
        net.minecraft.server.MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) return null;
        net.minecraft.server.level.ServerLevel level = server.getLevel(continent.dimension());
        if (level == null) return null;
        java.util.Optional<com.projectzero.worldgen.rail.RailLine> found;
        try {
            found = com.projectzero.worldgen.rail.RailNetwork.upLineFrom(level, tierNum, townX, townZ, planRadius);
        } catch (RuntimeException e) {
            ProjectZero.LOGGER.warn("Line station: no line for the town at {}, {}", townX, townZ, e);
            return null;
        }
        if (found.isEmpty() || !found.get().stationStart()) return null;
        com.projectzero.worldgen.rail.RailLine line = found.get();
        String id = com.projectzero.transport.StationTemplate.idFor(continent, tierNum, fullStation)
                + com.projectzero.transport.StationTemplate.LINE_SUFFIX;
        com.projectzero.transport.StationTemplate tpl = com.projectzero.transport.StationTemplate.get(id);
        if (tpl == null || tpl.lineEnd == null) return null;
        int w = tpl.width, d = tpl.depth;
        int dx = line.dirX(0), dz = line.dirZ(0);
        // the open end (local x 0) meets the line, so local +x runs back toward the town, against the line
        Direction facing = dx > 0 ? Direction.SOUTH : dx < 0 ? Direction.NORTH : dz > 0 ? Direction.WEST : Direction.EAST;
        int lzc = tpl.lineEnd[1] + 2;                       // the line's centre runs down the middle of that track
        BlockPos probe = new SettlementPlan.BuildingLot(0, type, district, 0, 0, 0, w, d, facing, 0L).toWorld(0, 0, lzc);
        int cx = line.centreX(0) - dx - probe.getX(), cz = line.centreZ(0) - dz - probe.getZ();
        int floorY = line.startHeight(level) + 1;           // station rails stand one below the lot floor
        SettlementPlan.BuildingLot lot = new SettlementPlan.BuildingLot(lots.size(), type, district, cx, floorY, cz,
                w, d, facing, rng.nextLong());
        net.minecraft.world.level.levelgen.structure.BoundingBox b = lot.worldBounds();
        int m = 2;
        int minX = b.minX() + SettlementPlan.BuildingLot.STATION_BANK - m, maxX = b.maxX() - SettlementPlan.BuildingLot.STATION_BANK + m;
        int minZ = b.minZ() + SettlementPlan.BuildingLot.STATION_BANK - m, maxZ = b.maxZ() - SettlementPlan.BuildingLot.STATION_BANK + m;
        if (!canReserveRect(occupied, minX, minZ, maxX, maxZ)) {
            ProjectZero.LOGGER.info("Line station for the town at {}, {}: a building stands in the way", townX, townZ);
            return null;
        }
        // on land (owner playtest 2026-12-23: the spawn halt stood out in the sea on its own platform): the line's
        // first straight can run off over a bay or a lake, so look at the ground under the lot and keep off water
        // (rough ground is only logged: the lot cuts in or banks up, and in the mountains no other spot fits a
        // station; its level comes from the ground by the town, RailLine.stationLevel)
        {
            net.minecraft.world.level.chunk.ChunkGenerator gen = level.getChunkSource().getGenerator();
            net.minecraft.world.level.levelgen.RandomState rs = level.getChunkSource().randomState();
            int samples = 0, wet = 0, off = 0;
            for (int z = minZ; z <= maxZ; z += 4) {
                for (int x = minX; x <= maxX; x += 4) {
                    int[] g = com.projectzero.worldgen.rail.RailNetwork.noiseGround(gen, level, rs, x, z);
                    samples++;
                    if (g[0] > g[1] + 1) wet++;
                    else if (Math.abs(g[1] - floorY) > 6) off++;
                }
            }
            if (off * 2 > samples) ProjectZero.LOGGER.info("Line station for the town at {}, {}: rough ground, {} of {} spots more than 6 off level {}",
                    townX, townZ, off, samples, floorY);
            if (wet * 100 > samples * 35) {
                ProjectZero.LOGGER.info("Line station for the town at {}, {}: {} of {} spots under the lot in water, {} far off its level",
                        townX, townZ, wet, samples, off);
                return null;
            }
        }
        List<int[]> clear = new ArrayList<>();
        for (int z = b.minZ(); z <= b.maxZ(); z++) {
            for (int x = b.minX(); x <= b.maxX(); x++) {
                byte t = getTile(tiles, mapOriginX, mapOriginZ, mapSize, x, z);
                boolean core = x >= minX && x <= maxX && z >= minZ && z <= maxZ;
                if (t == SettlementPlan.TILE_STONE_WALL || t == SettlementPlan.TILE_INNER_WALL
                        || (core && (t == SettlementPlan.TILE_SQUARE
                        || t == SettlementPlan.TILE_TERRACE_WALL || t == SettlementPlan.TILE_STAIR_LANE
                        || t == SettlementPlan.TILE_QUAY_PROMENADE))) {
                    ProjectZero.LOGGER.info("Line station for the town at {}, {}: tile {} in the way at {}, {}",
                            townX, townZ, t, x, z);
                    return null;
                }
                if ((core || t == SettlementPlan.TILE_PALISADE) && t != SettlementPlan.TILE_NONE) clear.add(new int[]{x, z});
            }
        }
        // the track from the station's end out past the edge of the town
        int[] first = {line.centreX(0), line.centreZ(0)};
        int out = Math.min(com.projectzero.worldgen.rail.RailLine.STATION_RUN, line.firstLegLength() - 1);
        int[] last = {line.centreX(out), line.centreZ(out)};
        int[] track = {Math.min(first[0], last[0]) - 6, Math.min(first[1], last[1]) - 6, Math.max(first[0], last[0]) + 6, Math.max(first[1], last[1]) + 6};
        for (int z = track[1] + 2; z <= track[3] - 2; z++) {
            for (int x = track[0] + 2; x <= track[2] - 2; x++) {
                byte t = getTile(tiles, mapOriginX, mapOriginZ, mapSize, x, z);
                if (t != SettlementPlan.TILE_NONE && t != SettlementPlan.TILE_SQUARE) clear.add(new int[]{x, z});
            }
        }
        // a road's bridge that ran through here goes altogether
        List<SettlementPlan.BridgeSpan> cut = new ArrayList<>();
        for (int[] c : clear) {
            if (getTile(tiles, mapOriginX, mapOriginZ, mapSize, c[0], c[1]) != SettlementPlan.TILE_BRIDGE) continue;
            SettlementPlan.BridgeSpan span = SettlementPlan.bridgeAt(bridges, c[0], c[1]);
            if (span != null && !cut.contains(span)) cut.add(span);
        }
        for (SettlementPlan.BridgeSpan span : cut) {
            int reach = span.halfWidth() + 2;
            for (int z = Math.min(span.az(), span.bz()) - reach; z <= Math.max(span.az(), span.bz()) + reach; z++) {
                for (int x = Math.min(span.ax(), span.bx()) - reach; x <= Math.max(span.ax(), span.bx()) + reach; x++) {
                    if (getTile(tiles, mapOriginX, mapOriginZ, mapSize, x, z) == SettlementPlan.TILE_BRIDGE
                            && SettlementPlan.bridgeAt(bridges, x, z) == span) clear.add(new int[]{x, z});
                }
            }
        }
        bridges.removeAll(cut);
        for (int[] c : clear) {
            int ix = c[0] - mapOriginX, iz = c[1] - mapOriginZ;
            if (ix >= 0 && iz >= 0 && ix < mapSize && iz < mapSize) tiles[iz * mapSize + ix] = SettlementPlan.TILE_NONE;
        }
        lots.add(lot);
        occupied.add(new int[]{minX, minZ, maxX, maxZ});
        occupied.add(track);
        railGround.add(new int[]{b.minX(), b.minZ(), b.maxX(), b.maxZ()});
        railGround.add(track);
        ProjectZero.LOGGER.info("Line station {} for the town at {}, {}: lot at {}, {}, {} facing {}, line out from {}, {}",
                id, townX, townZ, cx, floorY, cz, facing, line.centreX(0), line.centreZ(0));
        return lot;
    }

    /**
     * Station fallback: dense rings from the square out past the town edge, every facing, slope up to 10, each
     * size in order. Same no-road / no-water / no-overlap rules as any lot; only the slope is relaxed.
     */
    private static @Nullable SettlementPlan.BuildingLot placeStationAnywhere(
            List<SettlementPlan.BuildingLot> lots, List<int[]> occupied, BuildingType type, String district,
            int cx, int cz, int[][] sizes, Direction facing,
            int gridOriginX, int gridOriginZ, int gridSize, int step, int[] heights, boolean[] water,
            byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize, RandomSource rng) {
        Direction[] all = {facing, facing.getClockWise(), facing.getOpposite(), facing.getCounterClockWise()};
        // A fixed 220 never left a Tier 4 capital (radius 350 and up), so its station was dropped.
        int maxR = Math.max(220, (int) (gridSize * step * 0.5 * 1.3));
        for (int[] size : sizes) {
            for (int r = 0; r <= maxR; r += 4) {
                int steps = r == 0 ? 1 : Math.max(16, r / 3);
                for (int k = 0; k < steps; k++) {
                    double a = (Math.PI * 2.0 * k) / steps;
                    int tx = cx + (int) Math.round(Math.cos(a) * r);
                    int tz = cz + (int) Math.round(Math.sin(a) * r);
                    for (Direction f : all) {
                        SettlementPlan.BuildingLot lot = evaluateAndCommitLot(lots, occupied, type, district, tx, tz,
                                size[0], size[1], f, gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles,
                                mapOriginX, mapOriginZ, mapSize, rng, false, 10);
                        if (lot != null) return lot;
                    }
                }
            }
        }
        return null;
    }

    /** Fallback placement for essential landmarks (Association, starter sheds, Keep): picks the gentlest dry spot nearby. */
    private static SettlementPlan.BuildingLot forcePlaceLot(
            List<SettlementPlan.BuildingLot> lots, List<int[]> occupied,
            BuildingType type, String district,
            int cx, int cz, int w, int d, Direction facing,
            int gridOriginX, int gridOriginZ, int gridSize, int step, int[] heights, boolean[] water,
            byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize, RandomSource rng) {
        // Before forcing anything, widen the search and accept steeper ground, but never water, roads, bridges or
        // another building. Only if the whole neighbourhood is unusable is the lot dropped on the gentlest spot.
        for (int r = 0; r <= 72; r += 3) {
            int steps = r == 0 ? 1 : Math.max(12, r);
            for (int s = 0; s < steps; s++) {
                double a = (Math.PI * 2.0 * s) / steps;
                int tx = cx + (int) Math.round(Math.cos(a) * r);
                int tz = cz + (int) Math.round(Math.sin(a) * r);
                SettlementPlan.BuildingLot found = tryCommitLot(lots, occupied, type, district, tx, tz, w, d, facing,
                        gridOriginX, gridOriginZ, gridSize, step, heights, water, tiles, mapOriginX, mapOriginZ, mapSize, rng,
                        false, 9);
                if (found != null) return found;
            }
        }
        int bestX = cx, bestZ = cz;
        int bestDelta = Integer.MAX_VALUE;
        int bestFloorY = Math.max(TownRules.MIN_SURFACE_Y, heightAtGrid(cx, cz, gridOriginX, gridOriginZ, gridSize, step, heights));
        int halfX = (facing.getAxis() == Direction.Axis.Z ? w : d) / 2;
        int halfZ = (facing.getAxis() == Direction.Axis.Z ? d : w) / 2;

        for (int r = 0; r <= 24; r += 4) {
            int steps = r == 0 ? 1 : 8;
            for (int s = 0; s < steps; s++) {
                double a = (Math.PI * 2.0 * s) / steps;
                int tx = cx + (int) Math.round(Math.cos(a) * r);
                int tz = cz + (int) Math.round(Math.sin(a) * r);
                if (sampleWater(tx, tz, gridOriginX, gridOriginZ, gridSize, step, water)) continue;
                int h1 = heightAtGrid(tx - halfX, tz - halfZ, gridOriginX, gridOriginZ, gridSize, step, heights);
                int h2 = heightAtGrid(tx + halfX, tz - halfZ, gridOriginX, gridOriginZ, gridSize, step, heights);
                int h3 = heightAtGrid(tx - halfX, tz + halfZ, gridOriginX, gridOriginZ, gridSize, step, heights);
                int h4 = heightAtGrid(tx + halfX, tz + halfZ, gridOriginX, gridOriginZ, gridSize, step, heights);
                int lo = Math.min(Math.min(h1, h2), Math.min(h3, h4));
                int hi = Math.max(Math.max(h1, h2), Math.max(h3, h4));
                int delta = hi - lo;
                if (delta < bestDelta) {
                    bestDelta = delta;
                    bestX = tx;
                    bestZ = tz;
                    bestFloorY = Math.max(TownRules.MIN_SURFACE_Y, Math.min((lo + hi) / 2, lo + 3));
                }
            }
        }
        SettlementPlan.BuildingLot lot = new SettlementPlan.BuildingLot(
                lots.size(), type, district, bestX, bestFloorY, bestZ, w, d, facing, rng.nextLong());
        lots.add(lot);
        occupied.add(new int[]{bestX - halfX - 2, bestZ - halfZ - 2, bestX + halfX + 2, bestZ + halfZ + 2});
        return lot;
    }

    /**
     * True when a prop covering the square of half-size {@code r} around (cx, cz) blocks nothing: every cell is
     * off roads, lanes, stair lanes, footpaths, bridges and walls, out of every lot (plus a 1-block margin), at
     * least 3 blocks from every door front, and the prop keeps a block of space from each {@code avoid} spot.
     * Squares are fine to stand on (people walk around a fountain), carriageways and paths are not.
     */
    private static boolean propAreaClear(int cx, int cz, int r, List<BlockPos> doorFronts, List<int[]> lotRects,
                                         byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize, List<BlockPos> avoid) {
        for (int dz = -r; dz <= r; dz++) {
            for (int dx = -r; dx <= r; dx++) {
                if (!propCellClear(cx + dx, cz + dz, doorFronts, lotRects, tiles, mapOriginX, mapOriginZ, mapSize, List.of(), false)) {
                    return false;
                }
            }
        }
        for (BlockPos a : avoid) {
            if (Math.max(Math.abs(a.getX() - cx), Math.abs(a.getZ() - cz)) <= r + 1) return false;
        }
        return true;
    }

    /** One cell of {@link #propAreaClear}; {@code verge} additionally refuses square paving (for arch piers, bins). */
    private static boolean propCellClear(int x, int z, List<BlockPos> doorFronts, List<int[]> lotRects,
                                         byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize,
                                         List<BlockPos> avoid, boolean verge) {
        if (!lampSpotClear(x, z, doorFronts, lotRects, tiles, mapOriginX, mapOriginZ, mapSize)) return false;
        byte t = getTile(tiles, mapOriginX, mapOriginZ, mapSize, x, z);
        if (t == SettlementPlan.TILE_MAIN_ROAD || t == SettlementPlan.TILE_LANE || t == SettlementPlan.TILE_STAIR_LANE
                || t == SettlementPlan.TILE_APPROACH_ROAD || t == SettlementPlan.TILE_FOOTPATH || t == SettlementPlan.TILE_BRIDGE
                || t == SettlementPlan.TILE_STONE_WALL || t == SettlementPlan.TILE_INNER_WALL || t == SettlementPlan.TILE_TERRACE_WALL
                || t == SettlementPlan.TILE_QUAY_PROMENADE) {
            return false;
        }
        if (verge && (t == SettlementPlan.TILE_SQUARE || t == SettlementPlan.TILE_CRAFT_SQUARE)) return false;
        for (BlockPos a : avoid) {
            if (Math.max(Math.abs(a.getX() - x), Math.abs(a.getZ() - z)) <= 1) return false;
        }
        return true;
    }

    /** A lamp post spot that keeps clear of door fronts, lots and footpaths. */
    private static boolean lampSpotClear(int x, int z, List<BlockPos> doorFronts, List<int[]> lotRects,
                                         byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize) {
        for (BlockPos d : doorFronts) {
            if (Math.max(Math.abs(d.getX() - x), Math.abs(d.getZ() - z)) < 3) return false;
        }
        for (int[] r : lotRects) {
            if (x >= r[0] - 1 && x <= r[2] + 1 && z >= r[1] - 1 && z <= r[3] + 1) return false;
        }
        byte t = getTile(tiles, mapOriginX, mapOriginZ, mapSize, x, z);
        return t != SettlementPlan.TILE_FOOTPATH && t != SettlementPlan.TILE_BRIDGE;
    }

    private static boolean canReserveRect(List<int[]> occupied, int minX, int minZ, int maxX, int maxZ) {
        for (int[] b : occupied) {
            if (minX <= b[2] && maxX >= b[0] && minZ <= b[3] && maxZ >= b[1]) return false;
        }
        return true;
    }

    private static boolean rectHitsWaterOrRoad(int minX, int minZ, int maxX, int maxZ,
                                               int gridOriginX, int gridOriginZ, int gridSize, int step, boolean[] water,
                                               byte[] tiles, int mapOriginX, int mapOriginZ, int mapSize) {
        // Every block: a one-wide footpath slips between samples taken every 2 blocks and was paved over by a field.
        for (int z = minZ - 1; z <= maxZ + 1; z++) {
            for (int x = minX - 1; x <= maxX + 1; x++) {
                if (sampleWater(x, z, gridOriginX, gridOriginZ, gridSize, step, water)) return true;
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
                    if (!water[idx] && slopes[idx] <= 5) return new int[]{x, z};
                }
            }
        }
        return new int[]{clampGrid(gx, gridSize), clampGrid(gz, gridSize)};
    }

    private static List<int[]> findWaterEdgeCells(int sqGx, int sqGz, int gridSize, int step, int effectiveRadius,
                                                  boolean[] water, int[] slopes, int maxCount) {
        List<int[]> found = new ArrayList<>();
        List<double[]> scored = new ArrayList<>();
        for (int gz = 3; gz < gridSize - 3; gz++) {
            for (int gx = 3; gx < gridSize - 3; gx++) {
                int idx = gz * gridSize + gx;
                if (water[idx] || slopes[idx] > 4) continue;
                double d = Math.hypot((gx - sqGx) * step, (gz - sqGz) * step);
                if (d < 28 || d > effectiveRadius * 0.88) continue;
                int[][] nbrs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                for (int[] nb : nbrs) {
                    int wx = gx + nb[0], wz = gz + nb[1];
                    if (water[wz * gridSize + wx]) {
                        scored.add(new double[]{d, gx, gz, wx, wz});
                        break;
                    }
                }
            }
        }
        scored.sort(Comparator.comparingDouble(a -> a[0]));
        for (double[] s : scored) {
            int gx = (int) s[1], gz = (int) s[2];
            boolean spaced = true;
            for (int[] existing : found) {
                if (Math.hypot((gx - existing[0]) * step, (gz - existing[1]) * step) < 28) {
                    spaced = false;
                    break;
                }
            }
            if (spaced) {
                found.add(new int[]{gx, gz, (int) s[3], (int) s[4]});
                if (found.size() >= maxCount) break;
            }
        }
        return found;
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

    private static int heightAtGrid(int wx, int wz, int gridOriginX, int gridOriginZ, int gridSize, int step, int[] heights) {
        double fx = (wx - gridOriginX) / (double) step;
        double fz = (wz - gridOriginZ) / (double) step;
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

    private static boolean sampleWater(int wx, int wz, int gridOriginX, int gridOriginZ, int gridSize, int step, boolean[] water) {
        int ix = Math.max(0, Math.min(gridSize - 1, Math.round((float) (wx - gridOriginX) / step)));
        int iz = Math.max(0, Math.min(gridSize - 1, Math.round((float) (wz - gridOriginZ) / step)));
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
