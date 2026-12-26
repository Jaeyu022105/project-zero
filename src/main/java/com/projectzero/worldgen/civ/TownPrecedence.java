package com.projectzero.worldgen.civ;

import com.projectzero.ProjectZero;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps towns of different tiers off each other (DESIGN-DOCUMENT §16i): the smaller one looks for other land. Every tier
 * has its own placement grid and its towns settle up to {@link CivilizationStructure#maxShift} blocks from their cell's
 * start chunk, so the game's own exclusion zones, which compare start chunks, let a market town settle on a capital's
 * airport (its houses stood on the plane, 2026-12-26). They also only look one tier up, and the slice index never read them.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TownPrecedence {
    private TownPrecedence() {}

    private record Grid(int tier, RandomSpreadStructurePlacement placement, @org.jetbrains.annotations.Nullable HolderSet<Biome> biomes) {}

    private static volatile Registry<StructureSet> sets;
    private static final Map<Continent, List<Grid>> GRIDS = new ConcurrentHashMap<>();
    /** Open land between two towns. */
    private static final int BETWEEN = 48;

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        sets = event.getServer().registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        GRIDS.clear();
    }

    /** How far a town's ground may reach from its centre, with what it builds outside its walls (docks, the airport). */
    private static int reach(int tier) {
        return switch (tier) {
            case 0 -> 0;                 // a landmark: it brings its own size
            case 1 -> 110;
            case 2 -> 230;
            case 3 -> 390;
            default -> 590;
        };
    }

    private static List<Grid> grids(ChunkGenerator generator) {
        Registry<StructureSet> all = sets;
        if (all == null) return List.of();
        return GRIDS.computeIfAbsent(Continent.of(generator), c -> {
            List<Grid> out = new ArrayList<>();
            var land = generator.getBiomeSource().possibleBiomes();
            for (StructureSet set : all) {
                if (!(set.placement() instanceof RandomSpreadStructurePlacement p)) continue;
                for (StructureSet.StructureSelectionEntry e : set.structures()) {
                    if (e.structure().value() instanceof CivilizationStructure civ && civ.biomes().stream().anyMatch(land::contains)) {
                        out.add(new Grid(civ.tierNumber(), p, civ.biomes()));
                    }
                }
            }
            return out;
        });
    }

    /** The higher towns that a town of {@code tier} settling within {@code shift} blocks of (x, z) would have to stay clear of. */
    static List<int[]> higherTowns(int tier, int x, int z, int shift, long townSeed, ChunkGenerator generator,
                                   LevelHeightAccessor heights, RandomState rs) {
        List<int[]> out = new ArrayList<>();
        for (Grid g : grids(generator)) {
            if (g.tier() <= tier) continue;
            int apart = reach(tier) + reach(g.tier()) + BETWEEN;
            int far = shift + CivilizationStructure.maxShift(g.tier()) + apart, spacing = g.placement().spacing();
            int cx = x >> 4, cz = z >> 4, r = (far >> 4) + 1;
            for (int i = Math.floorDiv(cx - r, spacing); i <= Math.floorDiv(cx + r, spacing); i++) {
                for (int j = Math.floorDiv(cz - r, spacing); j <= Math.floorDiv(cz + r, spacing); j++) {
                    ChunkPos cp = g.placement().getPotentialStructureChunk(Continent.of(generator).worldSeed(townSeed), i * spacing, j * spacing);
                    if (Math.hypot(cp.getMiddleBlockX() - x, cp.getMiddleBlockZ() - z) > far) continue;
                    Optional<CivilizationStructure.SiteCenter> c = CivilizationStructure.findCenter(g.tier(), cp, townSeed, generator, heights, rs, g.biomes());
                    c.ifPresent(s -> out.add(new int[]{s.x(), s.z(), apart}));
                }
            }
        }
        return out;
    }

    static boolean clear(List<int[]> higher, int x, int z) {
        for (int[] h : higher) if (Math.hypot(h[0] - x, h[1] - z) < h[2]) return false;
        return true;
    }

    /** Whether a hamlet at (x, z) leaves room for the bigger towns round it. */
    public static boolean roomForHamlet(int x, int z, long townSeed, ChunkGenerator generator, LevelHeightAccessor heights, RandomState rs) {
        return clear(higherTowns(1, x, z, 0, townSeed, generator, heights, rs), x, z);
    }

    /** Whether a big landmark reaching {@code half} blocks from (x, z) stays clear of every town of any tier (DESIGN-DOCUMENT §41). */
    public static boolean roomForBuild(int x, int z, int half, long worldSeed, ChunkGenerator generator, LevelHeightAccessor heights, RandomState rs) {
        for (int[] h : higherTowns(0, x, z, half, Continent.of(generator).townSeed(worldSeed), generator, heights, rs)) {
            if (Math.hypot(h[0] - x, h[1] - z) < h[2] + half) return false;
        }
        return true;
    }
}
