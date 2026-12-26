package com.projectzero.worldgen.civ;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.projectzero.registry.ModStructures;
import com.projectzero.worldgen.town.FrontierTownStructure;
import com.projectzero.worldgen.town.TownRules;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Worldgen structure for Civilization Tiers 2–4 (Market Town, City, Kingdom Capital; DESIGN-DOCUMENT.md §16a, §16i).
 *
 * <p>Uses the exact same {@link SettlementPlanner} and {@link SettlementStructurePieces} pipeline as
 * Tier 1 {@link FrontierTownStructure}, never spawns near the origin spawn town, skips unsuitable sites
 * rather than forcing them, and shares {@link #evaluateSite} with {@link CivilizationSiteIndex} so
 * chunks beyond vanilla's 8-chunk structure-reference reach generate seamlessly via
 * {@link CivilizationSliceFeature}.
 *
 * <p>TODO(continents): a capital still comes from random spread; §36 wants exactly one per continent.
 */
public class CivilizationStructure extends Structure {
    public static final MapCodec<CivilizationStructure> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            settingsCodec(inst),
            Codec.intRange(2, 4).fieldOf("tier").forGetter(s -> s.tierNumber)
    ).apply(inst, CivilizationStructure::new));

    /** Result of validating a candidate Tier 2–4 start chunk. Shared by structure &amp; slice index. */
    public record EvaluatedSite(
            int tierNumber,
            ChunkPos startChunk,
            BlockPos anchor,
            String townName,
            long townSeed,
            SettlementPlan plan
    ) {}

    private record SiteKey(long worldSeed, int tier, int cx, int cz) {}

    private static final int MAX_REJECTED_CACHE = 4096;
    private static final Set<SiteKey> REJECTED_SITES = ConcurrentHashMap.newKeySet();

    /**
     * Site fill rate (owner 2026-12-20, DESIGN-DOCUMENT §16i): towns stay one per placement cell, thousands of blocks
     * apart and reached by train, but a cell no longer gives up when its one candidate chunk lands on salt flats, tsingy,
     * sea or a hillside. Its town settles on the nearest good land within {@link #maxShift} of the start chunk (a third
     * of the tier's cell separation, so two neighbouring towns always stay at least a third of a separation apart).
     */
    public static int maxShift(int tierNumber) {
        return switch (tierNumber) {
            case 2 -> 768;
            case 3 -> 1024;
            case 4 -> 1280;
            default -> 0;
        };
    }
    public static final int MAX_SHIFT_BLOCKS = 1280;
    public static int maxShiftChunks(int tierNumber) {
        return (maxShift(tierNumber) + 15) / 16;
    }
    private static final int SHIFT_GRID = 192;
    private static final int CORE_SITE_RADIUS = 220;
    /** Candidates scored in full (each ~150 noise-height samples); cheap biome checks pick which ones. */
    private static final int MAX_FULL_SCORES = 3;
    /** Candidates given the nine-height look (each ~18 noise columns); the rest of the grid only gets a biome look. */
    private static final int MAX_ROUGH_LOOKS = 8;

    private static boolean townBiomeNear(ChunkGenerator generator, RandomState rs, @Nullable HolderSet<Biome> allowed,
                                         int x, int z) {
        for (int y : new int[]{72, 96}) {
            Holder<Biome> b = generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y),
                    QuartPos.fromBlock(z), rs.sampler());
            if (FrontierTownStructure.isAllowedTemperateBiome(b) && (allowed == null || allowed.contains(b))) return true;
        }
        return false;
    }

    private static boolean roughlyBuildable(SettlementPlanner.TerrainSampler sampler, int x, int z, int radius) {
        int r = (int) (radius * 0.6);
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE, wet = 0;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                int wx = x + i * r, wz = z + j * r;
                int h = sampler.surfaceY(wx, wz);
                if (sampler.isWater(wx, wz)) {
                    if (i == 0 && j == 0) return false;
                    wet++;
                    continue;
                }
                lo = Math.min(lo, h);
                hi = Math.max(hi, h);
            }
        }
        return wet <= 2 && hi - lo <= 40;
    }

    /** Where a cell's town settles: its centre and ground height. */
    public record SiteCenter(int x, int z, int y) {}

    private static final int MAX_CENTER_CACHE = 8192;
    private static final java.util.Map<SiteKey, Optional<SiteCenter>> CENTERS = new ConcurrentHashMap<>();

    private final int tierNumber;

    public CivilizationStructure(StructureSettings settings, int tierNumber) {
        super(settings);
        this.tierNumber = tierNumber;
    }

    public int tierNumber() {
        return tierNumber;
    }

    public static void clearSiteCache() {
        REJECTED_SITES.clear();
        CENTERS.clear();
    }

    /** The centre already worked out for this cell's start chunk, or null if nobody has asked yet. */
    static @Nullable Optional<SiteCenter> cachedCenter(long worldSeed, int tierNumber, ChunkPos startChunk) {
        return CENTERS.get(new SiteKey(worldSeed, tierNumber, startChunk.x, startChunk.z));
    }

    /**
     * Where the town of the cell whose start chunk is {@code startChunk} settles, or empty when no land within
     * {@link #maxShift} suits it. Grid points round the start chunk, nearest first, pass a cheap biome look before
     * the full {@link SettlementPlanner#scoreSite}; the first suitable one wins (at most {@link #MAX_FULL_SCORES}
     * full scores). Pure function of the seed and the generator, cached per cell, so the structure,
     * the slice index and the rail network always agree. {@code worldSeed} is the continent's town seed
     * ({@link Continent#townSeed}) here and in every method below. Tier 1 is not shifted (its own spawn search).
     */
    public static Optional<SiteCenter> findCenter(
            int tierNumber,
            ChunkPos startChunk,
            long worldSeed,
            ChunkGenerator generator,
            LevelHeightAccessor heightAccessor,
            RandomState randomState,
            @Nullable HolderSet<Biome> allowedBiomes) {
        SiteKey key = new SiteKey(worldSeed, tierNumber, startChunk.x, startChunk.z);
        Optional<SiteCenter> cached = CENTERS.get(key);
        if (cached != null) return cached;
        CivilizationTier tier = CivilizationTierRegistry.tier(Continent.of(generator), tierNumber);
        SettlementPlanner.TerrainSampler sampler = SettlementPlanner.fromGenerator(generator, heightAccessor, randomState);
        // Cities and capitals judge their core, not their whole 600-900 block footprint: almost no land that size is
        // flat, and their outskirts already terrace, wall off at cliffs and drop lots that do not fit.
        int radius = Math.min(tier.maxDiameter() / 2, CORE_SITE_RADIUS);
        int sx = startChunk.getMiddleBlockX(), sz = startChunk.getMiddleBlockZ();
        int shift = maxShift(tierNumber);
        // A bigger town's land is taken: this one settles elsewhere, or not at all.
        java.util.List<int[]> higher = TownPrecedence.higherTowns(tierNumber, sx, sz, shift, worldSeed, generator, heightAccessor, randomState);
        SiteCenter best = null;
        // The islands' towns live by the sea (§36m): first only land with a harbour in reach, then any.
        boolean isles = Continent.of(generator) == Continent.FOURTH;
        for (int round = isles ? 0 : 1; best == null && round < 2; round++) {
        boolean harbour = round == 0;
        int fullScores = 0, roughLooks = 0;
        for (int[] o : offsets(shift, harbour ? SHIFT_GRID / 2 : SHIFT_GRID)) {
            int x = sx + o[0], z = sz + o[1];
            if (Math.hypot(x, z) < minOriginDist(tierNumber)) continue;
            if (!TownPrecedence.clear(higher, x, z)) continue;
            if (harbour && !byTheSea(sampler, x, z, tier.minDiameter() * 2 / 5 + SettlementPlanner.HARBOUR_REACH)) continue;
            // Cheap first look: a town biome at lowland or hill height (no height sampling).
            if (!townBiomeNear(generator, randomState, allowedBiomes, x, z)) continue;
            // Second cheap look: nine heights across the core, dry and not too broken.
            if (++roughLooks > (harbour ? 2 * MAX_ROUGH_LOOKS : MAX_ROUGH_LOOKS)) break;
            if (!roughlyBuildable(sampler, x, z, radius)) continue;
            SettlementPlanner.SiteScore s = SettlementPlanner.scoreSite(sampler, x, z, radius);
            fullScores++;
            if (s.suitable()) {
                boolean ok = true;
                if (allowedBiomes != null) {
                    Holder<Biome> b = generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x),
                            QuartPos.fromBlock(s.centerY()), QuartPos.fromBlock(z), randomState.sampler());
                    ok = allowedBiomes.contains(b);
                }
                if (ok) {
                    best = new SiteCenter(x, z, s.centerY());
                    break;
                }
            }
            if (fullScores >= (harbour ? 2 * MAX_FULL_SCORES : MAX_FULL_SCORES)) break;
        }
        }
        Optional<SiteCenter> out = Optional.ofNullable(best);
        if (CENTERS.size() >= MAX_CENTER_CACHE) CENTERS.clear();
        CENTERS.putIfAbsent(key, out);
        return out;
    }

    /** Grid points within reach, nearest first (ties keep a fixed order, so the result is a pure function). */
    private static java.util.List<int[]> offsets(int shift, int grid) {
        int n = shift / grid;
        java.util.List<int[]> offsets = new java.util.ArrayList<>();
        for (int i = -n; i <= n; i++) {
            for (int j = -n; j <= n; j++) {
                int dx = i * grid, dz = j * grid;
                if (dx * dx + dz * dz <= shift * shift) offsets.add(new int[]{dx, dz, dx * dx + dz * dz});
            }
        }
        offsets.sort(java.util.Comparator.comparingInt(o -> o[2]));
        return offsets;
    }

    /** Low ground with a shore in reach where a harbour fits (§36m). */
    private static boolean byTheSea(SettlementPlanner.TerrainSampler sampler, int x, int z, int reach) {
        double here = sampler.roughGround(x, z);
        if (here < TownRules.MIN_SURFACE_Y || here > 112) return false;
        boolean sea = false;
        for (int i = 0; i < 16 && !sea; i++) {
            double a = i * Math.PI / 8;
            sea = sampler.roughGround(x + (int) (Math.cos(a) * reach), z + (int) (Math.sin(a) * reach)) < 56;
        }
        return sea && com.projectzero.transport.SeaLanes.harbour(sampler::roughGround, x, z, 60, reach, h -> true) != null;
    }

    public static double minOriginDist(int tierNumber) {
        return switch (tierNumber) {
            case 2 -> 900.0;
            case 3 -> 1600.0;
            default -> 2400.0;
        };
    }

    public static long townSeedFor(long worldSeed, int tierNumber, ChunkPos startChunk) {
        return worldSeed
                ^ ((long) startChunk.x * 341873128712L)
                ^ ((long) startChunk.z * 132897987541L)
                ^ ((long) tierNumber * 9973L);
    }

    static boolean isKnownRejected(long worldSeed, int tierNumber, ChunkPos startChunk) {
        return REJECTED_SITES.contains(new SiteKey(worldSeed, tierNumber, startChunk.x, startChunk.z));
    }

    /**
     * Single source of truth for whether {@code startChunk} hosts a valid Tier 2–4 civilization.
     * Called by both {@link #findGenerationPoint} and {@link CivilizationSiteIndex} so the structure
     * and the beyond-reach slice feature can never disagree. Reads only the generator's noise heightmap
     * and biome source (zero chunk loading).
     */
    public static Optional<EvaluatedSite> evaluateSite(
            int tierNumber,
            ChunkPos startChunk,
            long worldSeed,
            ChunkGenerator generator,
            LevelHeightAccessor heightAccessor,
            RandomState randomState,
            @Nullable HolderSet<Biome> allowedBiomes) {
        CivilizationTier tier = CivilizationTierRegistry.tier(Continent.of(generator), tierNumber);
        if (!tier.implemented()) {
            return Optional.empty();
        }

        // Never place a Tier 2-4 city right on top of the Tier 1 spawn town near world origin (no shift reaches it)
        if (Math.hypot(startChunk.getMiddleBlockX(), startChunk.getMiddleBlockZ())
                < minOriginDist(tierNumber) - maxShift(tierNumber)) {
            return Optional.empty();
        }

        SiteKey siteKey = new SiteKey(worldSeed, tierNumber, startChunk.x, startChunk.z);
        if (REJECTED_SITES.contains(siteKey)) {
            return Optional.empty();
        }

        SettlementPlanner.TerrainSampler sampler = SettlementPlanner.fromGenerator(
                generator, heightAccessor, randomState);

        // Best land within reach of the cell (fast site checks, zero chunk loading)
        Optional<SiteCenter> center = findCenter(tierNumber, startChunk, worldSeed, generator, heightAccessor,
                randomState, allowedBiomes);
        if (center.isEmpty()) {
            rememberRejected(siteKey);
            return Optional.empty();
        }
        int x = center.get().x();
        int z = center.get().z();

        long townSeed = townSeedFor(worldSeed, tierNumber, startChunk);
        SettlementPlan plan = SettlementPlanner.plan(sampler, x, z, townSeed, tier);
        int minRequiredLots = Math.max(24, tier.minBuildings() / 2);
        if (plan.lots.size() < minRequiredLots) {
            rememberRejected(siteKey);
            return Optional.empty();
        }

        // Exact same biome check vanilla Structure.isValidBiome runs at stub.position() (plan.squareCenter)
        if (allowedBiomes != null) {
            Holder<Biome> stubBiome = generator.getBiomeSource().getNoiseBiome(
                    QuartPos.fromBlock(plan.squareCenter.getX()),
                    QuartPos.fromBlock(plan.squareCenter.getY()),
                    QuartPos.fromBlock(plan.squareCenter.getZ()),
                    randomState.sampler());
            if (!allowedBiomes.contains(stubBiome)) {
                rememberRejected(siteKey);
                return Optional.empty();
            }
        }

        BlockPos anchor = new BlockPos(x, center.get().y(), z);
        String name = TownRules.names(Continent.of(generator)).get(
                Math.floorMod((int) (townSeed ^ (townSeed >>> 19)), TownRules.names(Continent.of(generator)).size()));
        return Optional.of(new EvaluatedSite(tierNumber, startChunk, anchor, name, townSeed, plan));
    }

    private static void rememberRejected(SiteKey key) {
        if (REJECTED_SITES.size() >= MAX_REJECTED_CACHE) {
            REJECTED_SITES.clear();
        }
        REJECTED_SITES.add(key);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        Optional<EvaluatedSite> evaluated = evaluateSite(
                tierNumber,
                ctx.chunkPos(),
                Continent.of(ctx.chunkGenerator()).townSeed(ctx.seed()),
                ctx.chunkGenerator(),
                ctx.heightAccessor(),
                ctx.randomState(),
                this.biomes());
        if (evaluated.isEmpty()) {
            return Optional.empty();
        }
        EvaluatedSite site = evaluated.get();
        SettlementPlan plan = site.plan();
        return Optional.of(new GenerationStub(plan.squareCenter, builder -> {
            builder.addPiece(new SettlementStructurePieces.TerrainPiece(plan, site.anchor(), site.townName()));
            for (SettlementPlan.BuildingLot lot : plan.lots) {
                builder.addPiece(new SettlementStructurePieces.BuildingPiece(lot, plan.paletteId));
            }
        }));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.CIVILIZATION.get();
    }
}
