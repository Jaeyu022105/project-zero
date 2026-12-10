package com.projectzero.worldgen.town;

import com.mojang.serialization.MapCodec;
import com.projectzero.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * Rare multi-chunk Frontier Town worldgen structure (60-80 blocks across, spacing ~48 chunks)
 * placed on flat-ish temperate land, never in Sky Pillars, Tsingy, or oceans
 * (DESIGN-DOCUMENT.md §16a, AGENTS.md worldgen rule).
 */
public class FrontierTownStructure extends Structure {
    public static final MapCodec<FrontierTownStructure> CODEC = simpleCodec(FrontierTownStructure::new);

    public FrontierTownStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        int x = cp.getMiddleBlockX();
        int z = cp.getMiddleBlockZ();

        int centerY = ctx.chunkGenerator().getFirstOccupiedHeight(
                x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        if (centerY < TownRules.MIN_SURFACE_Y || centerY > TownRules.MAX_SURFACE_Y) {
            return Optional.empty();
        }

        // Check flatness across 4 cardinal points using the generator (never level.getBlockState!).
        int minY = centerY;
        int maxY = centerY;
        int sample = 24;
        int[][] offsets = {{sample, 0}, {-sample, 0}, {0, sample}, {0, -sample}};
        for (int[] off : offsets) {
            int sy = ctx.chunkGenerator().getFirstOccupiedHeight(
                    x + off[0], z + off[1], Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
            if (sy < TownRules.MIN_SURFACE_Y || sy > TownRules.MAX_SURFACE_Y) return Optional.empty();
            minY = Math.min(minY, sy);
            maxY = Math.max(maxY, sy);
            // Also verify edge biomes via biomeSource (AGENTS.md worldgen rule).
            Holder<Biome> edgeBiome = ctx.chunkGenerator().getBiomeSource().getNoiseBiome(
                    QuartPos.fromBlock(x + off[0]), QuartPos.fromBlock(sy), QuartPos.fromBlock(z + off[1]),
                    ctx.randomState().sampler());
            if (!isAllowedTemperateBiome(edgeBiome)) return Optional.empty();
        }
        if (maxY - minY > TownRules.FLATNESS_MAX_DELTA + 2) {
            return Optional.empty();
        }

        BlockPos center = new BlockPos(x, centerY, z);
        long townSeed = ctx.seed() ^ ((long) cp.x * 341873128712L) ^ ((long) cp.z * 132897987541L);
        String name = TownRules.TOWN_NAMES.get(Math.floorMod((int) (townSeed ^ (townSeed >>> 19)), TownRules.TOWN_NAMES.size()));
        return Optional.of(new GenerationStub(center, builder ->
                builder.addPiece(new FrontierTownPiece(center, name, townSeed))));
    }

    public static boolean isAllowedTemperateBiome(Holder<Biome> biome) {
        ResourceKey<Biome> key = biome.unwrapKey().orElse(null);
        if (key == null) return false;
        String path = key.location().getPath();
        // Explicitly reject Sky Pillars, Tsingy, oceans, rivers, beaches, ice, and wasteland biomes.
        if (path.contains("sky_pillars") || path.contains("tsingy") || path.contains("ocean")
                || path.contains("river") || path.contains("beach") || path.contains("swamp")
                || path.contains("skyfall") || path.contains("plateau") || path.contains("wastes")
                || path.contains("karst") || path.contains("salt") || path.contains("geyser")
                || path.contains("ice") || path.contains("tundra") || path.contains("peaks")) {
            return false;
        }
        return path.contains("plains") || path.contains("meadow") || path.contains("forest")
                || path.contains("savanna") || path.contains("taiga");
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.FRONTIER_TOWN.get();
    }
}
