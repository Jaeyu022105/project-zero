package com.projectzero.farview;

import com.projectzero.ProjectZero;
import com.projectzero.worldgen.civ.CivilizationStructure;
import com.projectzero.worldgen.town.FrontierTownStructure;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The landmarks of our own, and the game's villages, temples and portals, that will stand on land nobody has been to (DESIGN-DOCUMENT §43): the World Trees, ruins,
 * temples and the great builds. Where each may stand is settled by the grid of its set, and whether it does by the game's
 * own look at the site; both are asked here just as the game will ask. Towns are left to {@link FarTowns}.
 */
final class FarBuilds {
    /** Farthest a build reaches from the chunk it starts in. */
    private static final int REACH = 176;
    /** This high over its ground a build is a landmark: it is drawn in detail from much further off. */
    private static final int TALL = 24;

    private record Site(int set, long chunk) {}

    private record Set(RandomSpreadStructurePlacement placement, List<StructureSet.StructureSelectionEntry> entries, boolean ours) {}

    /** The game's own that stand above the ground and the sea. */
    private static boolean showsOfTheGame(@Nullable ResourceLocation id) {
        return id != null && id.getNamespace().equals("minecraft") && (id.getPath().startsWith("village") || id.getPath().startsWith("ruined_portal")
                || java.util.Set.of("pillager_outpost", "desert_pyramid", "igloo", "jungle_pyramid", "swamp_hut", "mansion", "shipwreck_beached").contains(id.getPath()));
    }

    private final java.util.Set<Structure> hidden = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    private final ServerLevel level;
    private final List<Set> sets = new ArrayList<>();
    private final Map<Site, Optional<StructureStart>> known = new ConcurrentHashMap<>();

    FarBuilds(ServerLevel level) {
        this.level = level;
        var names = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (Holder<StructureSet> h : level.getChunkSource().getGeneratorState().possibleStructureSets()) {
            StructureSet s = h.value();
            if (!(s.placement() instanceof RandomSpreadStructurePlacement p)) continue;
            boolean ours = s.structures().stream().allMatch(e -> {
                Structure x = e.structure().value();
                ResourceLocation id = names.getKey(x);
                return id != null && id.getNamespace().equals(ProjectZero.MOD_ID) && !(x instanceof CivilizationStructure) && !(x instanceof FrontierTownStructure);
            });
            if (!ours) s.structures().forEach(e -> {
                if (!showsOfTheGame(names.getKey(e.structure().value()))) hidden.add(e.structure().value());
            });
            if (ours || s.structures().stream().anyMatch(e -> !hidden.contains(e.structure().value()))) sets.add(new Set(p, s.structures(), ours));
        }
    }

    /** Everything that could reach into the area. Looks at sites not looked at before, which takes some milliseconds each. */
    List<StructureStart> near(int x0, int z0, int x1, int z1) {
        List<StructureStart> out = new ArrayList<>();
        for (int n = 0; n < sets.size(); n++) {
            RandomSpreadStructurePlacement p = sets.get(n).placement;
            int s = p.spacing();
            for (int gz = Math.floorDiv(z0 - REACH >> 4, s); gz <= Math.floorDiv(z1 + REACH >> 4, s); gz++) {
                for (int gx = Math.floorDiv(x0 - REACH >> 4, s); gx <= Math.floorDiv(x1 + REACH >> 4, s); gx++) {
                    ChunkPos c = p.getPotentialStructureChunk(level.getSeed(), gx * s, gz * s);
                    if (c.getMiddleBlockX() < x0 - REACH || c.getMiddleBlockX() > x1 + REACH || c.getMiddleBlockZ() < z0 - REACH || c.getMiddleBlockZ() > z1 + REACH) continue;
                    start(n, c).ifPresent(b -> {
                        if (b.getBoundingBox().intersects(x0, z0, x1, z1)) out.add(b);
                    });
                }
            }
        }
        return out;
    }

    private Optional<StructureStart> start(int set, ChunkPos c) {
        Site k = new Site(set, c.toLong());
        Optional<StructureStart> s = known.get(k);
        if (s == null) known.put(k, s = look(sets.get(set), c));
        return s;
    }

    /** As ChunkGenerator.createStructures picks one of a set. */
    private Optional<StructureStart> look(Set set, ChunkPos c) {
        var state = level.getChunkSource().getGeneratorState();
        try {
            if (!set.placement.isStructureChunk(state, c.x, c.z)) return Optional.empty();
            List<StructureSet.StructureSelectionEntry> left = new ArrayList<>(set.entries);
            WorldgenRandom r = new WorldgenRandom(new LegacyRandomSource(0L));
            r.setLargeFeatureSeed(state.getLevelSeed(), c.x, c.z);
            int all = left.stream().mapToInt(StructureSet.StructureSelectionEntry::weight).sum();
            while (!left.isEmpty()) {
                int i = 0;
                if (left.size() > 1) {
                    int dice = r.nextInt(all);
                    while ((dice -= left.get(i).weight()) >= 0) i++;
                }
                StructureSet.StructureSelectionEntry e = left.remove(i);
                all -= e.weight();
                Structure x = e.structure().value();
                ChunkGenerator gen = level.getChunkSource().getGenerator();
                if (!mayStand(x, c)) continue;
                StructureStart s = x.generate(level.registryAccess(), gen, gen.getBiomeSource(), level.getChunkSource().randomState(), level.getStructureManager(),
                        state.getLevelSeed(), c, 0, level, x.biomes()::contains);
                if (s.isValid()) return hidden.contains(x) ? Optional.empty() : Optional.of(s);
            }
        } catch (RuntimeException e) {
            ProjectZero.LOGGER.warn("Far view: could not look at the site of a build at {}", c, e);
        }
        return Optional.empty();
    }

    /** Whether its biome is near at all: far quicker than looking for a site first, as the game does. */
    private boolean mayStand(Structure x, ChunkPos c) {
        var state = level.getChunkSource().randomState();
        ChunkGenerator gen = level.getChunkSource().getGenerator();
        for (int k = 0; k < 9; k++) {
            int bx = c.getMiddleBlockX() + (k % 3 - 1) * 28, bz = c.getMiddleBlockZ() + (k / 3 - 1) * 28;
            int y = com.projectzero.worldgen.GroundHeights.corner(gen, bx & ~3, bz & ~3, level, state);
            if (y == Integer.MIN_VALUE || x.biomes().contains(gen.getBiomeSource().getNoiseBiome(bx >> 2, Math.max(y, level.getSeaLevel()) >> 2, bz >> 2, state.sampler()))) return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- landmarks

    /** A build to be seen from far away. {@code high} is how much of it stands over its ground, {@code finest} the finest level it is owed. */
    record Mark(BoundingBox box, int high, int finest, String name) {}

    /** Legs and rails are 2 or 3 blocks wide: on wider cells than this level's a bridge falls apart into loose beams. */
    private static final int BRIDGE_LEVEL = 2;

    /** Part of a railway bridge. */
    void bridge(BoundingBox box, int drop) {
        marks.add(new Mark(box, Mth.clamp(drop + 12, 24, 40), BRIDGE_LEVEL, "railway bridge"));
    }

    private final java.util.Set<Site> asked = ConcurrentHashMap.newKeySet();
    private final List<Mark> marks = new java.util.concurrent.CopyOnWriteArrayList<>();

    List<Mark> marks() { return marks; }

    /** Looks at one more site near the place, nearest first. False when all within reach are known. */
    boolean lookNext(int x, int z, int reach) {
        Site best = null;
        double near = reach;
        for (int n = 0; n < sets.size(); n++) {
            // none of the game's own is tall enough to stand out from so far
            if (!sets.get(n).ours) continue;
            RandomSpreadStructurePlacement p = sets.get(n).placement;
            int s = p.spacing();
            for (int gz = Math.floorDiv(z - reach >> 4, s); gz <= Math.floorDiv(z + reach >> 4, s); gz++) {
                for (int gx = Math.floorDiv(x - reach >> 4, s); gx <= Math.floorDiv(x + reach >> 4, s); gx++) {
                    ChunkPos c = p.getPotentialStructureChunk(level.getSeed(), gx * s, gz * s);
                    double d = Math.hypot(c.getMiddleBlockX() - x, c.getMiddleBlockZ() - z);
                    Site k = new Site(n, c.toLong());
                    if (d < near && !asked.contains(k)) {
                        near = d;
                        best = k;
                    }
                }
            }
        }
        if (best == null) return false;
        asked.add(best);
        start(best.set, new ChunkPos(best.chunk)).ifPresent(s -> {
            BoundingBox b = s.getBoundingBox();
            int ground = com.projectzero.worldgen.GroundHeights.top(level.getChunkSource().getGenerator(), Mth.floor((b.minX() + b.maxX()) / 2F), Mth.floor((b.minZ() + b.maxZ()) / 2F),
                    net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, level, level.getChunkSource().randomState());
            if (b.maxY() - ground >= TALL && b.getXSpan() < 400 && b.getZSpan() < 400) {
                ResourceLocation id = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(s.getStructure());
                marks.add(new Mark(b, b.maxY() - ground, 0, id == null ? "?" : id.getPath()));
            }
        });
        return true;
    }
}
