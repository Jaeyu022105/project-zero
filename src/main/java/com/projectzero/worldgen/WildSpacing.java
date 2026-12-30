package com.projectzero.worldgen;

import com.projectzero.ProjectZero;
import com.projectzero.worldgen.civ.SettlementPlanner;
import com.projectzero.worldgen.civ.TownPrecedence;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps the builds of the wild apart (DESIGN-DOCUMENT §47, owner 2026-12-28: "some structures are too common when in fact
 * should be rare ... and some even spawn right next to each other"). Every set of structures has a grid of its own and
 * the game never compares two grids, so thirty of them, each sparse, made a crowded land. Here every site has a rank;
 * a build stands only if none of a higher rank stands within {@link #APART} of it ({@link #ALIKE} for another of its own
 * kind), and never at a town or a village.
 *
 * <p>The answer hangs on the seed alone, never on which chunk is made first, so the game, the far view, the railways
 * and the footpaths all come to the same one.
 */
public final class WildSpacing {
    private WildSpacing() {}

    /** Open land between the middles of two builds of different kinds, and of the same kind, in blocks. */
    public static final int APART = 1200, ALIKE = 4000;
    /** Open land between a build's edge and the edge of a town, and between a build's edge and one of the game's own. */
    private static final int FROM_TOWN = 160, FROM_VANILLA = 220;
    private static final int HAMLET = 110;

    /**
     * Who goes first where several could stand: world bosses' lairs that few places suit, then the lairs that suit much
     * land, then the great builds, and last what fits nearly anywhere and would crowd out the rest.
     */
    private static final java.util.Set<String>
            SCARCE = java.util.Set.of("dead_world_tree", "chainpit", "scalding_gate", "mire_hydra_temple", "mismane_den", "marblewidow_garden", "mistfall_cave",
                    "upturned_palms", "moon_gate", "sleepers_spring", "whale_grove", "white_causeway"),
            LAIRS = java.util.Set.of("world_tree", "glass_hollow", "hall_of_ares", "hall_of_hel", "hall_of_poseidon", "hall_of_thor", "spirewreck", "chained_edge", "unfinished_spire"),
            COMMON = java.util.Set.of("broken_span", "hidden_ruins", "thornkeep", "tiered_hollow", "fernfall_gorge", "rimewatch", "hanging_cloister", "lantern_pagoda", "cragperch");

    private static long precedence(String set) {
        return SCARCE.contains(set) ? 3 : LAIRS.contains(set) ? 2 : COMMON.contains(set) ? 0 : 1;
    }

    private static final java.util.Set<String> VANILLA = java.util.Set.of("villages", "pillager_outposts", "woodland_mansions", "desert_pyramids", "jungle_temples");

    private record Grid(String name, int index, RandomSpreadStructurePlacement placement, List<WildBuild> builds, int half, long precedence) {}

    private record Other(RandomSpreadStructurePlacement placement, List<HolderSet<Biome>> biomes) {}

    /** The grids of one continent, and what is known of their sites. */
    private static final class Land {
        final List<Grid> grids = new ArrayList<>();
        final Map<Structure, Grid> of = new IdentityHashMap<>();
        final List<Other> vanilla = new ArrayList<>();
        final List<RandomSpreadStructurePlacement> hamlets = new ArrayList<>();
        final Map<Long, Boolean> suits = new ConcurrentHashMap<>(), room = new ConcurrentHashMap<>(), hamletAt = new ConcurrentHashMap<>();
    }

    private static final Map<ChunkGenerator, Land> LANDS = Collections.synchronizedMap(new WeakHashMap<>());

    private static Land land(Structure.GenerationContext ctx) {
        return LANDS.computeIfAbsent(ctx.chunkGenerator(), gen -> {
            Land out = new Land();
            var biomes = gen.getBiomeSource().possibleBiomes();
            Registry<StructureSet> sets = ctx.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
            for (var entry : sets.entrySet().stream().sorted(java.util.Comparator.comparing(e -> e.getKey().location().toString())).toList()) {
                StructureSet set = entry.getValue();
                if (!(set.placement() instanceof RandomSpreadStructurePlacement p)) continue;
                List<Structure> here = set.structures().stream().map(e -> e.structure().value()).filter(s -> s.biomes().stream().anyMatch(biomes::contains)).toList();
                if (here.isEmpty()) continue;
                String name = entry.getKey().location().getPath();
                if (entry.getKey().location().getNamespace().equals("minecraft")) {
                    if (VANILLA.contains(name)) out.vanilla.add(new Other(p, here.stream().map(Structure::biomes).toList()));
                    continue;
                }
                if (here.get(0) instanceof com.projectzero.worldgen.town.FrontierTownStructure) out.hamlets.add(p);
                List<WildBuild> builds = here.stream().filter(WildBuild.class::isInstance).map(WildBuild.class::cast).toList();
                if (builds.isEmpty()) continue;
                Grid g = new Grid(name, out.grids.size(), p, builds, builds.stream().mapToInt(WildBuild::halfWidth).max().orElse(32), precedence(name));
                out.grids.add(g);
                for (WildBuild b : builds) out.of.put(b, g);
            }
            return out;
        });
    }

    /** Whether the build may stand in this chunk, whose land is known to suit it. */
    static boolean mayStand(WildBuild build, Structure.GenerationContext ctx) {
        Land land = land(ctx);
        Grid mine = land.of.get(build);
        return mine == null || hasRoom(land, mine, ctx.chunkPos(), ctx);
    }

    private record Rival(Grid grid, ChunkPos at, long rank) {}

    /**
     * Nobody of a higher rank stands too near, nor a town. Rivals are asked the same in turn; ranks only climb on that
     * way, and the highest are asked first, so it is a short one. What was once worked out is kept.
     */
    private static boolean hasRoom(Land land, Grid mine, ChunkPos at, Structure.GenerationContext ctx) {
        long key = key(mine, at);
        Boolean known = land.room.get(key);
        if (known != null) return known;
        boolean room = room(land, mine, at, ctx);
        if (land.room.size() > 200_000) land.room.clear();
        land.room.put(key, room);
        return room;
    }

    private static boolean room(Land land, Grid mine, ChunkPos at, Structure.GenerationContext ctx) {
        if (nearVanilla(land, ctx, at, mine.half) || nearHamlet(land, ctx, at, mine.half)) return false;
        long rank = rank(mine, ctx.seed(), at);
        List<Rival> rivals = new ArrayList<>();
        for (Grid g : land.grids) {
            int apart = g == mine ? ALIKE : Math.max(APART, mine.half + g.half + FROM_TOWN);
            for (ChunkPos c : sites(g.placement, ctx.seed(), at, apart)) {
                long r = rank(g, ctx.seed(), c);
                if (r > rank) rivals.add(new Rival(g, c, r));
            }
        }
        rivals.sort(java.util.Comparator.comparingLong(Rival::rank).reversed());
        for (Rival r : rivals) if (suits(land, r.grid, r.at, ctx) && hasRoom(land, r.grid, r.at, ctx)) return false;
        // last, since finding a town's place is slow the first time
        return clearOfTowns(ctx, at, mine.half);
    }

    private static long key(Grid g, ChunkPos c) {
        return c.toLong() * 0x9E3779B97F4A7C15L + g.index;
    }

    private static boolean clearOfTowns(Structure.GenerationContext ctx, ChunkPos at, int half) {
        int x = at.getMiddleBlockX(), z = at.getMiddleBlockZ(), reach = half + FROM_TOWN;
        // the spawn town is planned before it is on any grid
        Continent continent = Continent.of(ctx.chunkGenerator());
        for (int dx = -reach; dx <= reach; dx += reach / 2) for (int dz = -reach; dz <= reach; dz += reach / 2) {
            if (SettlementPlanner.findCachedPlanCovering(continent, x + dx, z + dz) != null) return false;
        }
        return TownPrecedence.roomForBuild(x, z, reach, ctx.seed(), ctx.chunkGenerator(), ctx.heightAccessor(), ctx.randomState());
    }

    /** Every spot of a grid within so many blocks of a chunk. */
    private static List<ChunkPos> sites(RandomSpreadStructurePlacement p, long seed, ChunkPos at, int blocks) {
        List<ChunkPos> out = new ArrayList<>();
        int s = p.spacing(), r = (blocks >> 4) + 1;
        for (int gx = Math.floorDiv(at.x - r, s); gx <= Math.floorDiv(at.x + r, s); gx++) {
            for (int gz = Math.floorDiv(at.z - r, s); gz <= Math.floorDiv(at.z + r, s); gz++) {
                ChunkPos c = p.getPotentialStructureChunk(seed, gx * s, gz * s);
                if (Math.hypot(c.x - at.x, c.z - at.z) * 16 < blocks) out.add(c);
            }
        }
        return out;
    }

    /** Which of two sites goes first; as good as never the same for two of them. */
    private static long rank(Grid g, long seed, ChunkPos c) {
        long h = seed ^ c.toLong() * 0x9E3779B97F4A7C15L ^ (g.name.hashCode() * 0x632BE59BD9B4E019L);
        h = (h ^ h >>> 32) * 0xD6E8FEB86659FD93L;
        h ^= h >>> 29;
        return (h & 0x1FFFFFFFFFFFFFFFL) | g.precedence << 61;
    }

    private static Holder<Biome> biomeHigh(Structure.GenerationContext ctx, int x, int z) {
        return ctx.biomeSource().getNoiseBiome(x >> 2, 200 >> 2, z >> 2, ctx.randomState().sampler());
    }

    /** Whether the land of a site would suit one of its set's builds, whoever else wants the place. */
    private static boolean suits(Land land, Grid g, ChunkPos c, Structure.GenerationContext ctx) {
        long key = key(g, c);
        Boolean known = land.suits.get(key);
        if (known != null) return known;
        boolean yes = false;
        for (WildBuild b : g.builds) {
            // its biome must be about: cliffs and summits settle some way off the chunk
            boolean about = false;
            for (int k = 0; k < 25 && !about; k++) {
                about = b.biomes().contains(biomeHigh(ctx, c.getMiddleBlockX() + (k % 5 - 2) * 28, c.getMiddleBlockZ() + (k / 5 - 2) * 28));
            }
            if (!about) continue;
            if (b.landSuits(new Structure.GenerationContext(ctx.registryAccess(), ctx.chunkGenerator(), ctx.biomeSource(), ctx.randomState(),
                    ctx.structureTemplateManager(), ctx.seed(), c, ctx.heightAccessor(), b.biomes()::contains))) {
                yes = true;
                break;
            }
        }
        if (land.suits.size() > 200_000) land.suits.clear();
        land.suits.put(key, yes);
        return yes;
    }

    /** One of the game's own big builds could stand close by: its grid and the biome only, so this errs on the safe side. */
    private static boolean nearVanilla(Land land, Structure.GenerationContext ctx, ChunkPos at, int half) {
        for (Other o : land.vanilla) {
            for (ChunkPos c : sites(o.placement, ctx.seed(), at, half + FROM_VANILLA)) {
                if (!o.placement.applyAdditionalChunkRestrictions(c.x, c.z, ctx.seed())) continue;
                Holder<Biome> b = biomeHigh(ctx, c.getMiddleBlockX(), c.getMiddleBlockZ());
                for (HolderSet<Biome> s : o.biomes) if (s.contains(b)) return true;
            }
        }
        return false;
    }

    private static boolean nearHamlet(Land land, Structure.GenerationContext ctx, ChunkPos at, int half) {
        for (RandomSpreadStructurePlacement p : land.hamlets) {
            for (ChunkPos c : sites(p, ctx.seed(), at, half + HAMLET + FROM_TOWN)) {
                if (land.hamletAt.computeIfAbsent(c.toLong(), k -> SettlementPlanner.scoreSite(
                        SettlementPlanner.fromGenerator(ctx.chunkGenerator(), ctx.heightAccessor(), ctx.randomState()),
                        c.getMiddleBlockX(), c.getMiddleBlockZ(), HAMLET).suitable())) return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- counting

    /** Every site in a square around the origin whose land suits its build, and whether it really stands. Slow: never on the server thread. */
    static List<String> census(net.minecraft.server.level.ServerLevel level, int radius) {
        var source = level.getChunkSource();
        var state = source.getGeneratorState();
        ChunkGenerator gen = source.getGenerator();
        var names = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        List<String> out = Collections.synchronizedList(new ArrayList<>());
        List<Runnable> work = new ArrayList<>();
        for (Holder<StructureSet> h : state.possibleStructureSets()) {
            if (!(h.value().placement() instanceof RandomSpreadStructurePlacement p)) continue;
            String set = h.unwrapKey().map(k -> k.location().toString()).orElse("?");
            boolean ours = set.startsWith(ProjectZero.MOD_ID);
            if (!ours && h.value().structures().stream().noneMatch(e -> e.structure().value().step() == net.minecraft.world.level.levelgen.GenerationStep.Decoration.SURFACE_STRUCTURES)) continue;
            for (ChunkPos c : sites(p, state.getLevelSeed(), new ChunkPos(0, 0), radius)) {
                work.add(() -> {
                    if (!p.applyAdditionalChunkRestrictions(c.x, c.z, state.getLevelSeed())) return;
                    for (StructureSet.StructureSelectionEntry e : h.value().structures()) {
                        Structure s = e.structure().value();
                        var ctx = new Structure.GenerationContext(level.registryAccess(), gen, gen.getBiomeSource(), source.randomState(),
                                level.getStructureManager(), state.getLevelSeed(), c, level, s.biomes()::contains);
                        String what = "";
                        if (s instanceof WildBuild b) {
                            boolean about = false;
                            for (int k = 0; k < 25 && !about; k++) about = s.biomes().contains(biomeHigh(ctx, c.getMiddleBlockX() + (k % 5 - 2) * 28, c.getMiddleBlockZ() + (k / 5 - 2) * 28));
                            if (!about || !b.landSuits(ctx)) continue;
                            what = b.halfWidth() + "," + (mayStand(b, ctx) ? 1 : 0);
                        } else if (s instanceof com.projectzero.worldgen.civ.CivilizationStructure civ) {
                            var at = com.projectzero.worldgen.civ.CivilizationStructure.findCenter(civ.tierNumber(), c, Continent.of(gen).townSeed(state.getLevelSeed()), gen, level, source.randomState(), s.biomes());
                            if (at.isEmpty()) continue;
                            out.add(set + "," + names.getKey(s) + "," + at.get().x() + "," + at.get().z() + ",0,1");
                            break;
                        } else if (s instanceof com.projectzero.worldgen.town.FrontierTownStructure) {
                            if (!SettlementPlanner.scoreSite(SettlementPlanner.fromGenerator(gen, level, source.randomState()), c.getMiddleBlockX(), c.getMiddleBlockZ(), HAMLET).suitable()) continue;
                            what = HAMLET + ",1";
                        } else {
                            if (!s.biomes().contains(biomeHigh(ctx, c.getMiddleBlockX(), c.getMiddleBlockZ()))) continue;
                            what = "24,1";
                        }
                        out.add(set + "," + names.getKey(s) + "," + c.getMiddleBlockX() + "," + c.getMiddleBlockZ() + "," + what);
                        break;
                    }
                });
            }
        }
        work.parallelStream().forEach(r -> {
            try {
                r.run();
            } catch (RuntimeException e) {
                ProjectZero.LOGGER.warn("[pz wild census] a site failed", e);
            }
        });
        return new ArrayList<>(out);
    }
}
