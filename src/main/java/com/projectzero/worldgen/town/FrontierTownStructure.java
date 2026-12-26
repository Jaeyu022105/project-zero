package com.projectzero.worldgen.town;

import com.mojang.serialization.MapCodec;
import com.projectzero.ProjectZero;
import com.projectzero.registry.ModStructures;
import com.projectzero.worldgen.civ.CivilizationTier;
import com.projectzero.worldgen.civ.CivilizationTierRegistry;
import com.projectzero.worldgen.civ.SettlementPlan;
import com.projectzero.worldgen.civ.SettlementPlanner;
import com.projectzero.worldgen.civ.SettlementStructurePieces;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * Terrain-integrated v2 Tier 1 Frontier Town worldgen structure (160–220 blocks across, 35–50 buildings,
 * spacing driven by {@link CivilizationTierRegistry}, placed piece-by-piece so chunk generation stays fast;
 * DESIGN-DOCUMENT.md §16a, AGENTS.md worldgen rule).
 */
public class FrontierTownStructure extends Structure {
    /** A plan with fewer buildings than this is no town, and the site stays empty. */
    public static final int MIN_LOTS = 20;

    public static final MapCodec<FrontierTownStructure> CODEC = simpleCodec(FrontierTownStructure::new);

    public FrontierTownStructure(StructureSettings settings) {
        super(settings);
    }

    /** A small town that will really be built, and its name. */
    public record Site(SettlementPlan plan, BlockPos anchor, String name) {}

    /** The town that starts in this chunk, or empty when its land will not hold one. Never loads a chunk. */
    public static Optional<Site> evaluate(net.minecraft.world.level.chunk.ChunkGenerator gen, net.minecraft.world.level.LevelHeightAccessor heights,
                                          net.minecraft.world.level.levelgen.RandomState rs, long seed, ChunkPos cp) {
        int x = cp.getMiddleBlockX();
        int z = cp.getMiddleBlockZ();
        Continent continent = Continent.of(gen);
        CivilizationTier tier1 = CivilizationTierRegistry.tier(continent, 1);
        SettlementPlanner.TerrainSampler sampler = SettlementPlanner.fromGenerator(gen, heights, rs);

        // Fast site check via generator heightmap & biomeSource (never forces chunk loads!)
        SettlementPlanner.SiteScore score = SettlementPlanner.scoreSite(sampler, x, z, tier1.maxDiameter() / 2);
        if (!score.suitable()
                || !com.projectzero.worldgen.civ.TownPrecedence.roomForHamlet(x, z, continent.townSeed(seed), gen, heights, rs)) {
            return Optional.empty();
        }

        long townSeed = continent.townSeed(seed) ^ ((long) cp.x * 341873128712L) ^ ((long) cp.z * 132897987541L);
        SettlementPlan plan = SettlementPlanner.plan(sampler, x, z, townSeed, tier1);
        if (plan.lots.size() < MIN_LOTS) {
            return Optional.empty();
        }

        String name = TownRules.names(continent).get(Math.floorMod((int) (townSeed ^ (townSeed >>> 19)), TownRules.names(continent).size()));
        return Optional.of(new Site(plan, new BlockPos(x, score.centerY(), z), name));
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        return evaluate(ctx.chunkGenerator(), ctx.heightAccessor(), ctx.randomState(), ctx.seed(), ctx.chunkPos())
                .map(site -> new GenerationStub(site.plan().squareCenter, builder -> {
                    // 1. Chunk-clipped terrain overlay piece (roads, bridges, square, terraced farms, hedges, props)
                    builder.addPiece(new SettlementStructurePieces.TerrainPiece(site.plan(), site.anchor(), site.name()));
                    // 2. ONE lightweight piece per planned building lot (fast chunk-by-chunk building!)
                    for (SettlementPlan.BuildingLot lot : site.plan().lots) {
                        builder.addPiece(new SettlementStructurePieces.BuildingPiece(lot, site.plan().paletteId));
                    }
                }));
    }

    /** Land the other continents' towns stand on (the first continent's list is by name, below). */
    private static final TagKey<Biome> CONTINENT_TWO_TOWNS = TagKey.create(Registries.BIOME,
            ProjectZero.id("has_structure/continent_two_town"));

    private static final TagKey<Biome> CONTINENT_THREE_TOWNS = TagKey.create(Registries.BIOME,
            ProjectZero.id("has_structure/continent_three_town"));

    private static final TagKey<Biome> CONTINENT_FOUR_TOWNS = TagKey.create(Registries.BIOME,
            ProjectZero.id("has_structure/continent_four_town"));

    public static boolean isAllowedTemperateBiome(Holder<Biome> biome) {
        if (biome.is(CONTINENT_TWO_TOWNS) || biome.is(CONTINENT_THREE_TOWNS) || biome.is(CONTINENT_FOUR_TOWNS)) return true;
        ResourceKey<Biome> key = biome.unwrapKey().orElse(null);
        if (key == null) return false;
        String path = key.location().getPath();
        // Explicitly reject Sky Pillars, Tsingy, oceans, rivers, beaches, swamps, ice, peaks, and wastelands.
        if (path.contains("sky_pillars") || path.contains("tsingy") || path.contains("ocean")
                || path.contains("river") || path.contains("beach") || path.contains("swamp")
                || path.contains("marsh") || path.contains("skyfall") || path.contains("plateau")
                || path.contains("wastes") || path.contains("karst") || path.contains("salt")
                || path.contains("geyser") || path.contains("ice") || path.contains("tundra")
                || path.contains("peaks") || path.contains("mountain") || path.contains("badlands")) {
            return false;
        }
        // Not the Elderwood (owner playtest 2026-12-14): its giant trees tower over and into a village.
        if (path.contains("elderwood")) return false;
        return path.contains("plains") || path.contains("meadow") || path.contains("forest")
                || path.contains("savanna") || path.contains("taiga");
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.FRONTIER_TOWN.get();
    }
}
