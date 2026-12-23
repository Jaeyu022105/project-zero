package com.projectzero.worldgen.civ;

import com.projectzero.worldgen.town.FrontierTownStructure;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * {@code /pz town sites <tier> [cells]}: for every placement cell around the world origin, says whether a town of
 * that tier settles there and, when not, why (biome, height, water, slope, too few lots). Reads only the generator's
 * noise heightmap and biome source, like the structure itself. Used to tune site fill rate (DESIGN-DOCUMENT §16i).
 */
public final class CivSiteScan {
    private CivSiteScan() {}

    public record Result(List<String> lines, int cells, int towns) {}

    public static Result run(ServerLevel level, int tierNumber, int cellsOut) {
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        RandomSpreadStructurePlacement placement = null;
        HolderSet<Biome> biomes = null;
        for (Holder<StructureSet> h : state.possibleStructureSets()) {
            StructureSet set = h.value();
            if (!(set.placement() instanceof RandomSpreadStructurePlacement p)) continue;
            for (StructureSet.StructureSelectionEntry e : set.structures()) {
                Structure s = e.structure().value();
                boolean match = (s instanceof CivilizationStructure civ && civ.tierNumber() == tierNumber)
                        || (tierNumber == 1 && s instanceof FrontierTownStructure);
                if (match) {
                    placement = p;
                    biomes = s.biomes();
                }
            }
        }
        List<String> lines = new ArrayList<>();
        if (placement == null) {
            lines.add("No placement for tier " + tierNumber);
            return new Result(lines, 0, 0);
        }
        long seed = state.getLevelSeed();
        long townSeed = Continent.orFirst(level).townSeed(seed);
        ChunkGenerator gen = level.getChunkSource().getGenerator();
        RandomState rs = level.getChunkSource().randomState();
        SettlementPlanner.TerrainSampler sampler = SettlementPlanner.fromGenerator(gen, level, rs);
        CivilizationTier tier = CivilizationTierRegistry.tier(Continent.orFirst(level), tierNumber);
        int radius = tier.maxDiameter() / 2;
        int spacing = placement.spacing();
        int cells = 0, towns = 0;
        for (int cz = -cellsOut; cz < cellsOut; cz++) {
            for (int cx = -cellsOut; cx < cellsOut; cx++) {
                cells++;
                ChunkPos cp = placement.getPotentialStructureChunk(seed, cx * spacing, cz * spacing);
                int x = cp.getMiddleBlockX(), z = cp.getMiddleBlockZ();
                SettlementPlanner.SiteScore s = SettlementPlanner.scoreSite(sampler, x, z, radius);
                String why = reason(s, gen, rs, biomes, x, z);
                String settled = "-";
                if (tierNumber >= 2) {
                    Optional<CivilizationStructure.EvaluatedSite> site = CivilizationStructure.evaluateSite(
                            tierNumber, cp, townSeed, gen, level, rs, biomes);
                    if (site.isPresent()) {
                        towns++;
                        settled = "TOWN at " + site.get().anchor().getX() + "," + site.get().anchor().getZ()
                                + " lots=" + site.get().plan().lots.size();
                    } else {
                        Optional<CivilizationStructure.SiteCenter> c = CivilizationStructure.cachedCenter(townSeed, tierNumber, cp);
                        settled = c == null ? "none (not searched)" : c.isEmpty() ? "none (no land)"
                                : "none (too few lots at " + c.get().x() + "," + c.get().z() + ")";
                    }
                }
                lines.add(String.format("cell %d,%d start %d,%d d=%.0f  centre: %s  -> %s",
                        cx, cz, x, z, Math.hypot(x, z), why, settled));
            }
        }
        return new Result(lines, cells, towns);
    }

    private static String reason(SettlementPlanner.SiteScore s, ChunkGenerator gen, RandomState rs,
                                 @Nullable HolderSet<Biome> biomes, int x, int z) {
        int surf = Math.max(com.projectzero.worldgen.GroundHeights.top(gen, x, z, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG,
                net.minecraft.world.level.LevelHeightAccessor.create(-64, 384), rs), 63);
        Holder<Biome> b = gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(surf + 1),
                QuartPos.fromBlock(z), rs.sampler());
        String name = b.unwrapKey().map(k -> k.location().getPath()).orElse("?");
        String head = name + " y" + surf;
        if (s.score() == 40000.0) return head + " [biome-or-water at centre]";
        if (s.score() == 50000.0) return head + " [height]";
        String r = String.format("%s slope=%.1f score=%.0f %s", head, s.avgSlope(), s.score(), s.suitable() ? "OK" : "[unsuitable]");
        if (biomes != null && !biomes.contains(b)) r += " [not in tier biomes]";
        return r;
    }
}
