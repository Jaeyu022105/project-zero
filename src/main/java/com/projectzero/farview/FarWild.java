package com.projectzero.farview;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.drake.nest.WyrmNestFeature;
import com.projectzero.worldgen.FloatingIslandFeature;
import com.projectzero.worldgen.KarstIsletFeature;
import com.projectzero.worldgen.KarstSeaArchFeature;
import com.projectzero.worldgen.KarstTowerFeature;
import com.projectzero.worldgen.SeaStackFeature;
import com.projectzero.worldgen.SkyArchFeature;
import com.projectzero.worldgen.SkyFragmentFeature;
import com.projectzero.worldgen.StoneSpireFeature;
import com.projectzero.worldgen.civ.CivilizationSliceFeature;
import com.projectzero.worldgen.civ.SettlementPlan;
import com.projectzero.worldgen.civ.SettlementStructurePieces;
import com.projectzero.worldgen.rail.RailLine;
import com.projectzero.worldgen.rail.RailLineBuilder;
import com.projectzero.worldgen.rail.RailLineFeature;
import com.projectzero.worldgen.rail.RailNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.feature.DiskFeature;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.ToIntFunction;

/**
 * Land nobody has been to with everything on it that the game will put there (DESIGN-DOCUMENT §43): it runs the biomes'
 * own features, the landmarks, towns and railways over a {@link FarCanvas}, chunk by chunk, with the very dice the game
 * will throw. What no one sees from afar (ores, caves, grass) is left out; every feature has dice of its own, so that
 * changes nothing for the others. One for each thread.
 */
final class FarWild {
    /** Blocks along a side of the land made in one go, and how much more of it is known around that. */
    static final int PATCH = 128, EDGE = 4, SIDE = PATCH + 2 * EDGE;

    private static final Set<String> UNSEEN = Set.of("ore", "scattered_ore", "spring_feature", "freeze_top_layer", "monster_room", "geode", "seagrass",
            "kelp", "sea_pickle", "coral_tree", "coral_claw", "coral_mushroom", "underwater_magma", "multiface_growth", "sculk_patch", "vines",
            "dripstone_cluster", "large_dripstone", "pointed_dripstone", "fossil",
            "waterlogged_vegetation_patch", "root_system", "bonus_chest", "disk", "replace_single_block", "block_column", "nether_forest_vegetation",
            // these only choose; what they choose from is looked at by itself
            "random_selector", "simple_random_selector", "random_boolean_selector");
    /** Those of ours that build nothing to be seen from afar, or do more to the world than place blocks. */
    private static final Set<String> OURS_UNSEEN = Set.of("bloodmoon_grass", "brine_reeds", "firefly_bush", "fairy_ring", "bone_remains");

    private record Step(List<PlacedFeature> features, ToIntFunction<PlacedFeature> index) {}

    /** Shared by the threads of a level. */
    static final class Plan {
        final List<Step> steps = new ArrayList<>();
        final Map<Integer, List<Structure>> structures = new HashMap<>();
        /** What went wrong before is not tried again. */
        final Map<Object, Integer> failed = new ConcurrentHashMap<>();
        final FarBuilds builds;
        final FarTowns towns;

        Plan(ServerLevel level, FarBuilds builds, FarTowns towns) {
            this.builds = builds;
            this.towns = towns;
            ChunkGenerator gen = level.getChunkSource().getGenerator();
            for (var s : FeatureSorter.buildFeaturesPerStep(List.copyOf(gen.getBiomeSource().possibleBiomes()), b -> gen.getBiomeGenerationSettings(b).features(), true)) {
                steps.add(new Step(s.features(), s.indexMapping()));
            }
            for (Structure s : level.registryAccess().registryOrThrow(Registries.STRUCTURE)) structures.computeIfAbsent(s.step().ordinal(), k -> new ArrayList<>()).add(s);
        }

        private final Map<PlacedFeature, Integer> sorts = new ConcurrentHashMap<>();

        /** 0 for nothing to see, 1 for small things like trees, 2 for rocks that stand out for kilometres, 3 for a railway, 4 for a town, 5 for patches of sand and clay. */
        int sort(PlacedFeature f) {
            return sorts.computeIfAbsent(f, k -> {
                int most = 0;
                for (ConfiguredFeature<?, ?> c : f.getFeatures().toList()) {
                    Feature<?> x = c.feature();
                    ResourceLocation id = BuiltInRegistries.FEATURE.getKey(x);
                    int s = x instanceof RailLineFeature ? 3 : x instanceof CivilizationSliceFeature ? 4 : x instanceof DiskFeature ? 5
                            : x instanceof StoneSpireFeature || x instanceof SeaStackFeature || x instanceof KarstTowerFeature || x instanceof KarstIsletFeature
                            || x instanceof KarstSeaArchFeature || x instanceof SkyArchFeature || x instanceof FloatingIslandFeature || x instanceof SkyFragmentFeature ? 2
                            // nests hold their beasts, and hardly show
                            : id == null || x instanceof WyrmNestFeature || (id.getNamespace().equals("minecraft") ? UNSEEN : OURS_UNSEEN).contains(id.getPath()) ? 0 : 1;
                    most = Math.max(most, s);
                }
                return most;
            });
        }
    }

    private final ServerLevel level;
    private final ChunkGenerator gen;
    private final FarGround land;
    private final Plan plan;
    private final WorldgenRandom random = new WorldgenRandom(new XoroshiroRandomSource(1L));

    FarWild(ServerLevel level, FarGround land, Plan plan) {
        this.level = level;
        this.gen = level.getChunkSource().getGenerator();
        this.land = land;
        this.plan = plan;
    }

    // ---------------------------------------------------------------- one piece of land

    /** The columns of a patch, with {@link #EDGE} more on every side. {@code backwards} grows its chunks in the other order, to see what hangs on that. */
    FarCells patch(int px, int pz, boolean backwards) {
        int x0 = px * PATCH, z0 = pz * PATCH, chunks = PATCH / 16;
        FarCanvas c = new FarCanvas(level, land, (x0 >> 4) - 1, (z0 >> 4) - 1, chunks + 2);
        decorate(c, true, backwards, c::biomeOn);
        FarCells out = FarColumns.read(c.part(x0 - EDGE, z0 - EDGE), SIDE);
        finish(c, out, x0 - EDGE, z0 - EDGE);
        return out;
    }

    /** What the reading of blocks alone doesn't tell: snow. */
    private void finish(FarCanvas c, FarCells out, int x0, int z0) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < out.size; i++) {
            int x = x0 + i % SIDE, z = z0 + i / SIDE;
            if (out.depth[i] > 0) {
                if (out.layers[i] == null && c.biomeOn(x, z).value().coldEnoughToSnow(p.set(x, out.ground[i] + 1, z))) {
                    out.groundBlock[i] = Block.getId(net.minecraft.world.level.block.Blocks.ICE.defaultBlockState());
                    out.depth[i] = 0;
                }
                continue;
            }
            if (c.biomeOn(x, z).value().coldEnoughToSnow(p.set(x, out.peak(i) + 1, z))) out.flags[i] |= FarCells.SNOW;
        }
    }

    /** The big rocks, landmarks and railways of a wide tile, over ground and woods worked out the coarse way. */
    void over(FarCells c, Holder<Biome>[] biome, int x0, int z0, int side, int step, int middle) {
        int cx = x0 >> 4, cz = z0 >> 4, chunks = Mth.ceil(side * step / 16.0) + 1;
        FarCanvas v = new FarCanvas(level, land, cx - 1, cz - 1, chunks + 2);
        if (!decorate(v, false, false, (x, z) -> biome[Mth.clamp(Math.floorDiv(z - z0, step), 0, side - 1) * side + Mth.clamp(Math.floorDiv(x - x0, step), 0, side - 1)])) return;
        for (int j = 0; j < side; j++) {
            for (int i = 0; i < side; i++) {
                int x = x0 + i * step + middle, z = z0 + j * step + middle, k = j * side + i;
                if ((c.flags[k] & FarCells.REAL) != 0 || v.bare(x, z)) continue;
                int n = 3;
                FarCells one = FarColumns.read(v.part(x - 1, z - 1), n);
                boolean snow = (c.flags[k] & FarCells.SNOW) != 0;
                int was = c.biome[k];
                c.copy(k, one, 4);
                c.biome[k] = was;
                if (snow) c.flags[k] |= FarCells.SNOW;
            }
        }
        decks(c, v, x0, z0, side, step);
    }

    /** A bridge's deck is narrower than such a cell and would be there or not by chance: the cells along the track all show it. */
    private void decks(FarCells c, FarCanvas v, int x0, int z0, int side, int step) {
        int last = side * step;
        java.util.BitSet done = new java.util.BitSet();
        java.util.Set<RailLine> lines = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (int k = 0; k < 4; k++) lines.addAll(RailNetwork.known(level, x0 + (k & 1) * last >> 4, z0 + (k >> 1) * last >> 4));
        for (RailLine line : lines) {
            if (!line.touches(x0, z0, x0 + last, z0 + last)) continue;
            for (int[] b : line.bridgesIfReady()) {
                for (int n = b[0]; n <= b[1]; n++) {
                    int x = line.cx[n], z = line.cz[n], i = Math.floorDiv(x - x0, step), j = Math.floorDiv(z - z0, step), k = j * side + i;
                    if (i < 0 || j < 0 || i >= side || j >= side || done.get(k) || (c.flags[k] & FarCells.REAL) != 0 || v.bare(x, z)) continue;
                    done.set(k);
                    int was = c.biome[k];
                    c.copy(k, FarColumns.read(v.part(x - 1, z - 1), 3), 4);
                    c.biome[k] = was;
                }
            }
        }
    }

    // ---------------------------------------------------------------- as ChunkGenerator.applyBiomeDecoration does it

    /** True if anything was placed. {@code all} is false for the big things only. */
    private boolean decorate(FarCanvas c, boolean all, boolean backwards, BiFunction<Integer, Integer, Holder<Biome>> biome) {
        List<StructureStart> starts = plan.builds.near(c.x0, c.z0, c.x0 + c.side, c.z0 + c.side);
        List<SettlementPlan> towns = plan.towns.near(c.x0, c.z0, c.x0 + c.side, c.z0 + c.side);
        c.references = (p, g) -> {
            for (StructureStart s : starts) if (s.getBoundingBox().intersects(p.getMinBlockX(), p.getMinBlockZ(), p.getMaxBlockX(), p.getMaxBlockZ())) g.touches(s.getStructure(), s.getChunkPos());
        };
        boolean any = false;
        @SuppressWarnings("unchecked") Set<Holder<Biome>>[] biomes = new Set[c.chunks * c.chunks];
        for (int z = 0; z < c.chunks; z++) {
            for (int x = 0; x < c.chunks; x++) {
                Set<Holder<Biome>> here = biomes[z * c.chunks + x] = new HashSet<>(4);
                if (all) for (int k = 0; k < 4; k++) here.add(biome.apply(c.x0 + x * 16 + 4 + (k & 1) * 8, c.z0 + z * 16 + 4 + (k >> 1) * 8));
                else here.add(biome.apply(c.x0 + x * 16 + 8, c.z0 + z * 16 + 8));
            }
        }
        Set<Holder<Biome>> around = new HashSet<>();
        TreeSet<Integer> indexes = new TreeSet<>();
        for (int k = 0; k < c.chunks * c.chunks; k++) {
            int i = backwards ? c.chunks * c.chunks - 1 - k : k, x = i % c.chunks, z = i / c.chunks;
            around.clear();
            for (int dz = Math.max(0, z - 1); dz <= Math.min(c.chunks - 1, z + 1); dz++) {
                for (int dx = Math.max(0, x - 1); dx <= Math.min(c.chunks - 1, x + 1); dx++) around.addAll(biomes[dz * c.chunks + dx]);
            }
            any |= chunk(c, new ChunkPos(c.cx0 + x, c.cz0 + z), around, indexes, starts, towns, all);
        }
        return any;
    }

    private boolean chunk(FarCanvas c, ChunkPos p, Set<Holder<Biome>> biomes, TreeSet<Integer> indexes, List<StructureStart> starts, List<SettlementPlan> towns, boolean all) {
        boolean any = false;
        BlockPos at = SectionPos.of(p, level.getMinSection()).origin();
        long dice = random.setDecorationSeed(level.getSeed(), at.getX(), at.getZ());
        BoundingBox box = new BoundingBox(p.getMinBlockX(), level.getMinBuildHeight() + 1, p.getMinBlockZ(), p.getMaxBlockX(), level.getMaxBuildHeight() - 1, p.getMaxBlockZ());
        int ores = GenerationStep.Decoration.UNDERGROUND_ORES.ordinal();
        for (int step = 0; step < Math.max(plan.steps.size(), GenerationStep.Decoration.values().length); step++) {
            for (StructureStart s : starts) {
                if (s.getStructure().step().ordinal() != step || !s.getBoundingBox().intersects(box)) continue;
                random.setFeatureSeed(dice, plan.structures.get(step).indexOf(s.getStructure()), step);
                try {
                    s.placeInChunk(c, level.structureManager(), gen, random, box, p);
                } catch (RuntimeException e) {
                    failed(s.getStructure(), e);
                }
                any = true;
            }
            if (step >= plan.steps.size() || step > ores && step <= GenerationStep.Decoration.FLUID_SPRINGS.ordinal() || step == GenerationStep.Decoration.UNDERGROUND_STRUCTURES.ordinal() || step == GenerationStep.Decoration.STRONGHOLDS.ordinal()) continue;
            Step here = plan.steps.get(step);
            indexes.clear();
            for (Holder<Biome> b : biomes) {
                var lists = gen.getBiomeGenerationSettings(b).features();
                if (step < lists.size()) for (Holder<PlacedFeature> f : lists.get(step)) {
                    int sort = plan.sort(f.value());
                    // the patches round the water are among the ores, which nobody sees
                    if (step == ores || sort == 5 ? all && sort == 5 : sort > (all ? 0 : 1)) indexes.add(here.index.applyAsInt(f.value()));
                }
            }
            for (int i : indexes) {
                PlacedFeature f = here.features.get(i);
                if (plan.failed.getOrDefault(f, 0) > 3) continue;
                try {
                    switch (plan.sort(f)) {
                        case 3 -> any |= rails(c, p);
                        case 4 -> any |= all && town(c, p, box, towns);
                        default -> {
                            random.setFeatureSeed(dice, i, step);
                            any |= f.placeWithBiomeCheck(c, gen, random, at);
                        }
                    }
                } catch (RuntimeException e) {
                    failed(f, e);
                }
            }
        }
        return any;
    }

    private void failed(Object what, RuntimeException e) {
        if (plan.failed.merge(what, 1, Integer::sum) == 1) ProjectZero.LOGGER.warn("Far view: {} can't be shown from afar", what, e);
    }

    /** Lines already worked out; {@link FarService} asks for the others in good time. */
    private boolean rails(FarCanvas c, ChunkPos p) {
        boolean any = false;
        for (RailLine line : RailNetwork.known(level, p.x, p.z)) {
            if (!line.touches(p.getMinBlockX() - RailLineBuilder.REACH, p.getMinBlockZ() - RailLineBuilder.REACH,
                    p.getMaxBlockX() + RailLineBuilder.REACH, p.getMaxBlockZ() + RailLineBuilder.REACH)) continue;
            RailLineBuilder.build(c, level, line, p.getMinBlockX(), p.getMinBlockZ(), false);
            any = true;
        }
        return any;
    }

    private boolean town(FarCanvas c, ChunkPos p, BoundingBox box, List<SettlementPlan> towns) {
        boolean any = false;
        for (SettlementPlan t : towns) {
            if (!t.fullBounds().intersects(box)) continue;
            any = true;
            SettlementStructurePieces.placeTerrainSlice(c, t, t.squareCenter, "", t.seed, t.tier, box, p);
            for (SettlementPlan.BuildingLot lot : t.lots) {
                if (lot.worldBounds().intersects(box)) SettlementStructurePieces.placeBuildingSlice(c, lot, t.paletteId, box);
            }
        }
        return any;
    }
}
