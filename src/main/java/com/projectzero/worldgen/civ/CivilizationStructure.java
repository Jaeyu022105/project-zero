package com.projectzero.worldgen.civ;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.projectzero.registry.ModStructures;
import com.projectzero.worldgen.town.FrontierTownStructure;
import com.projectzero.worldgen.town.TownRules;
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
 * <p>TODO(continents): enforce one Tier 4 Kingdom Capital per continent dimension once §16g continents exist.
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
    }

    public static double minOriginDist(int tierNumber) {
        return switch (tierNumber) {
            case 2 -> 900.0;
            case 3 -> 1600.0;
            default -> 2400.0;
        };
    }

    static long townSeedFor(long worldSeed, int tierNumber, ChunkPos startChunk) {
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
        CivilizationTier tier = CivilizationTierRegistry.tier(tierNumber);
        if (!tier.implemented()) {
            return Optional.empty();
        }

        int x = startChunk.getMiddleBlockX();
        int z = startChunk.getMiddleBlockZ();

        // Never place a Tier 2-4 city right on top of the Tier 1 spawn town near world origin
        if (Math.hypot(x, z) < minOriginDist(tierNumber)) {
            return Optional.empty();
        }

        SiteKey siteKey = new SiteKey(worldSeed, tierNumber, startChunk.x, startChunk.z);
        if (REJECTED_SITES.contains(siteKey)) {
            return Optional.empty();
        }

        SettlementPlanner.TerrainSampler sampler = SettlementPlanner.fromGenerator(
                generator, heightAccessor, randomState);

        // Fast site check across the tier's footprint radius (zero chunk loading)
        SettlementPlanner.SiteScore score = SettlementPlanner.scoreSite(sampler, x, z, tier.maxDiameter() / 2);
        if (!score.suitable()) {
            rememberRejected(siteKey);
            return Optional.empty();
        }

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

        BlockPos anchor = new BlockPos(x, score.centerY(), z);
        String name = TownRules.TOWN_NAMES.get(
                Math.floorMod((int) (townSeed ^ (townSeed >>> 19)), TownRules.TOWN_NAMES.size()));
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
                ctx.seed(),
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
