package com.projectzero.worldgen.rail;

import com.projectzero.ProjectZero;
import com.projectzero.transport.TrainNetwork;
import com.projectzero.worldgen.civ.CivilizationStructure;
import com.projectzero.worldgen.civ.CivilizationTier;
import com.projectzero.worldgen.civ.CivilizationTierRegistry;
import com.projectzero.worldgen.civ.SettlementPlanner;
import com.projectzero.worldgen.continent.Continent;
import com.projectzero.worldgen.town.FrontierTownStructure;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The overland railway that joins every town to the network (DESIGN-DOCUMENT §16f, 2026-12-19).
 *
 * <p>Each town with a station links to its nearest town one tier up (Frontier Town → Market Town → City → Capital),
 * the same lines the ticket windows sell, so following the track always leads to the next stop and every town is
 * on one network. Pure placement math: town sites come from the structure sets' spread (the same cells the towns
 * use) plus the cheap site score, never a chunk read, so any worldgen thread can ask which lines cross its chunk.
 *
 * <p>A line runs from the station on its town's edge into the line out of the town it leads to ({@link RailRoute}),
 * round every other town, with a level, gently graded bed on embankments, cuttings, bridges and tunnels
 * ({@link RailLineBuilder}).
 */
public final class RailNetwork {
    private RailNetwork() {}

    /** A town on the network: its tier, centre and the radius the line stops short at. */
    public record Town(int tier, int x, int z, int radius, String key) {}

    /** Longest line from a town of this tier to its parent (blocks). */
    private static int maxLink(int tier) {
        return switch (tier) {
            // Long enough to reach the town the ticket window sells (most cells hold no town, so the next one up is
            // often 5-10 km off); a halt whose line never left the town looked like a dead end (owner 2026-12-19).
            // Raised 2026-12-20: towns stay far apart by design (reached by train, not on foot), and in rough or exotic
            // country the next town up can be 10+ km off; a line must still reach it.
            // Town spacing doubled the same day (owner: 3,000 blocks is an easy walk), so these are about 2.5 cells
            // of the parent tier (3k/5k/7.7k/12.8k-block cells for Tiers 1-4), kept as short as that allows: every
            // region of new land works out all lines that could cross it, and longer reach scores many more sites.
            case 1 -> 13000;
            case 2 -> 16000;
            default -> 24000;
        };
    }

    public static final int REGION_CHUNKS = 64;

    /** Everything worked out for one continent: each has its own towns and lines, on its own grid. */
    private static final class Net {
        final Continent continent;
        final Map<String, Optional<Town>> sites = new ConcurrentHashMap<>();
        final Map<String, Optional<RailLine>> parentLines = new ConcurrentHashMap<>();
        final Map<Long, List<RailLine>> regions = new ConcurrentHashMap<>();
        /** Towns that are not on the structure grid (the spawn Frontier Town), added when they are built. */
        final List<Town> extra = new CopyOnWriteArrayList<>();
        /** The spawn town while it is being planned: other towns' lines must already go round it. */
        volatile @Nullable Town planned;
        /** Counts up when a new town changes what lines have to go round, so no line worked out before is kept. */
        volatile int epoch;
        /** Sites being scored right now, so two threads that need the same cell wait for one check. */
        final Map<String, java.util.concurrent.CompletableFuture<Optional<Town>>> sitesPending = new ConcurrentHashMap<>();
        /** Regions being worked out right now: every other worldgen thread that needs one waits for that one run. */
        final Map<Long, java.util.concurrent.CompletableFuture<List<RailLine>>> regionsPending = new ConcurrentHashMap<>();
        /** Regions a train has asked for ({@link #knownOrAsk}). */
        final Set<Long> wanted = ConcurrentHashMap.newKeySet();
        /** Regions whose work has been handed to {@link #planner()} and has not finished. */
        final Set<Long> regionsAsked = ConcurrentHashMap.newKeySet();
        /** Chunks generated while their region was still being worked out: they get their track laid live after. */
        final Map<Long, Set<Long>> missed = new java.util.HashMap<>();
        final RailSiteStore store;
        volatile boolean storeLoaded;

        Net(Continent continent) {
            this.continent = continent;
            this.store = new RailSiteStore(continent);
        }
    }

    private static final Map<Continent, Net> NETS = new ConcurrentHashMap<>();

    private static Net net(ServerLevel level) {
        return NETS.computeIfAbsent(Continent.orFirst(level), Net::new);
    }

    public static void clear() {
        for (Net n : NETS.values()) n.store.close(n.sites);
        NETS.clear();
        WARMING.clear();
        ROUTES.clear();
    }

    /** Adds a town that is not on the structure grid and forgets every cached region so it is linked in. */
    public static void addTown(ServerLevel level, Town t) {
        Net rail = net(level);
        for (Town e : rail.extra) if (e.key().equals(t.key())) return;
        synchronized (rail.regions) {
            rail.extra.add(t);
            rail.epoch++;
            rail.regions.clear();
            // the lines already go round it if it was planned before; if not they do now, as they will after a restart
            Town p = rail.planned;
            if (p == null || p.x() != t.x() || p.z() != t.z() || p.radius() != t.radius()) dropLines(rail, t);
            rail.planned = null;
        }
        ROUTES.clear();
    }

    /** Forgets the lines that a new town would have changed: those that were ever drawn through it, and those into them. */
    private static void dropLines(Net rail, Town t) {
        rail.epoch++;
        RailRoute.Obstacle o = obstacle(t);
        Set<RailLine> gone = new java.util.HashSet<>();
        for (Optional<RailLine> l : rail.parentLines.values()) {
            if (l.isPresent() && l.get().tried.stream().anyMatch(way -> meets(way, o))) gone.add(l.get());
        }
        boolean more = !gone.isEmpty();
        while (more) {
            more = false;
            for (Optional<RailLine> l : rail.parentLines.values()) {
                if (l.isPresent() && (gone.contains(l.get().joins) || l.get().kept.stream().anyMatch(gone::contains))) more |= gone.add(l.get());
            }
        }
        rail.parentLines.values().removeIf(l -> l.isPresent() && gone.contains(l.get()));
        rail.parentLines.remove(t.key());
    }

    private static RailRoute.Obstacle obstacle(Town t) {
        return new RailRoute.Obstacle(t.x(), t.z(), t.radius() + 8, true);
    }

    // ------------------------------------------------------------------ the towns

    private record Grid(int tier, RandomSpreadStructurePlacement placement, @Nullable HolderSet<Biome> biomes) {}

    private static List<Grid> grids(ServerLevel level) {
        List<Grid> out = new ArrayList<>();
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        for (Holder<StructureSet> h : state.possibleStructureSets()) {
            StructureSet set = h.value();
            if (!(set.placement() instanceof RandomSpreadStructurePlacement p)) continue;
            for (StructureSet.StructureSelectionEntry e : set.structures()) {
                Structure s = e.structure().value();
                if (s instanceof CivilizationStructure civ) out.add(new Grid(civ.tierNumber(), p, s.biomes()));
                else if (s instanceof FrontierTownStructure) out.add(new Grid(1, p, s.biomes()));
            }
        }
        return out;
    }

    private static @Nullable Grid grid(List<Grid> grids, int tier) {
        for (Grid g : grids) if (g.tier() == tier) return g;
        return null;
    }


    /** The saved site checks for this world, read once (they are pure functions of the seed and the rules). */
    private static void loadStore(ServerLevel level) {
        Net rail = net(level);
        if (rail.storeLoaded) return;
        StringBuilder b = new StringBuilder("4;");           // counts up when the check itself changes
        for (Grid g : grids(level)) {
            b.append(g.tier()).append('/').append(g.placement().spacing()).append('/').append(g.placement().separation())
                    .append('/').append(g.biomes() == null ? "*" : g.biomes().size()).append(';');
        }
        rail.store.load(level, b.toString(), rail.sites);
        rail.storeLoaded = true;
    }

    /** The town on the given grid cell, or empty when the cell's site would not hold one. */
    private static Optional<Town> site(ServerLevel level, Grid g, int cellX, int cellZ) {
        Net rail = net(level);
        loadStore(level);
        String key = g.tier() + ":" + cellX + ":" + cellZ;
        Optional<Town> cached = rail.sites.get(key);
        if (cached != null) return cached;
        java.util.concurrent.CompletableFuture<Optional<Town>> mine = new java.util.concurrent.CompletableFuture<>();
        java.util.concurrent.CompletableFuture<Optional<Town>> running = rail.sitesPending.putIfAbsent(key, mine);
        if (running != null) return running.join();
        try {
            cached = rail.sites.get(key);
            Optional<Town> t = cached != null ? cached : scoreCell(level, g, cellX, cellZ, key);
            mine.complete(t);
            return t;
        } catch (RuntimeException | Error e) {
            mine.completeExceptionally(e);
            throw e;
        } finally {
            rail.sitesPending.remove(key, mine);
        }
    }

    private static Optional<Town> scoreCell(ServerLevel level, Grid g, int cellX, int cellZ, String key) {
        Net rail = net(level);
        Optional<Town> t = Optional.empty();
        try {
            long seed = level.getChunkSource().getGeneratorState().getLevelSeed();
            int spacing = g.placement().spacing();
            ChunkPos cp = g.placement().getPotentialStructureChunk(seed, cellX * spacing, cellZ * spacing);
            CivilizationTier tier = CivilizationTierRegistry.tier(rail.continent, g.tier());
            ChunkGenerator gen = level.getChunkSource().getGenerator();
            RandomState rs = level.getChunkSource().randomState();
            int x = cp.getMiddleBlockX(), z = cp.getMiddleBlockZ();
            // the game leaves a town out whose spot lies too close to another kind's (the set's exclusion zone): a line
            // once led to a station in an empty field
            boolean ok = tier.implemented()
                    && g.placement().isStructureChunk(level.getChunkSource().getGeneratorState(), cp.x, cp.z);
            if (ok && g.tier() == 1) {
                SettlementPlanner.SiteScore score = SettlementPlanner.scoreSite(
                        SettlementPlanner.fromGenerator(gen, level, rs), x, z, tier.maxDiameter() / 2);
                ok = score.suitable();
                if (ok && g.biomes() != null) {
                    Holder<Biome> b = gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x),
                            QuartPos.fromBlock(score.centerY()), QuartPos.fromBlock(z), rs.sampler());
                    ok = g.biomes().contains(b);
                }
                ok = ok && com.projectzero.worldgen.civ.TownPrecedence.roomForHamlet(x, z, rail.continent.townSeed(seed), gen, level, rs);
            } else if (ok) {
                // Same settled centre the structure itself uses (it may sit off the cell's start chunk)
                Optional<CivilizationStructure.SiteCenter> c = CivilizationStructure.findCenter(
                        g.tier(), cp, rail.continent.townSeed(seed), gen, level, rs, g.biomes());
                ok = c.isPresent();
                if (ok) {
                    x = c.get().x();
                    z = c.get().z();
                }
            }
            if (ok) t = Optional.of(new Town(g.tier(), x, z, tier.maxDiameter() / 2 + 24, "t" + key));
        } catch (RuntimeException e) {
            ProjectZero.LOGGER.warn("Rail network: site check failed for {}", key, e);
        }
        if (rail.sites.putIfAbsent(key, t) == null) rail.store.noteNew(rail.sites);
        return t;
    }

    /**
     * The nearest town of a tier between {@code minDist} and {@code maxDist} blocks away, from the site checks alone:
     * no chunk is loaded, so it is safe off the server thread.
     */
    public static @Nullable Town nearestTown(ServerLevel level, int tier, int x, int z, double minDist, int maxDist) {
        return nearest(level, grids(level), tier, x, z, minDist, maxDist);
    }

    private static @Nullable Town nearest(ServerLevel level, List<Grid> grids, int tier, int x, int z, int maxDist) {
        return nearest(level, grids, tier, x, z, 0, maxDist);
    }

    private static @Nullable Town nearest(ServerLevel level, List<Grid> grids, int tier, int x, int z, double minDist, int maxDist) {
        Grid g = grid(grids, tier);
        if (g == null) return null;
        int spacing = g.placement().spacing() * 16;
        int r = maxDist / spacing + 1;
        int ocx = Math.floorDiv(x, spacing), ocz = Math.floorDiv(z, spacing);
        Town best = null;
        double bestD = maxDist;
        // Ring by ring outward, so a near town ends the search before the far cells are scored: each cell's site
        // search costs real noise sampling, and most lines find their town in the first two rings.
        for (int ring = 0; ring <= r; ring++) {
            // Every town of this ring lies at least (ring - 1) cells away, less how far a town may settle off its cell.
            if (best != null && (ring - 1) * (double) spacing - CivilizationStructure.MAX_SHIFT_BLOCKS > bestD) break;
            List<int[]> cells = new ArrayList<>();
            for (int dz = -ring; dz <= ring; dz++) {
                for (int dx = -ring; dx <= ring; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == ring) cells.add(new int[]{ocx + dx, ocz + dz});
                }
            }
            // All of a ring is needed before the next one, so its cells are scored side by side: the first town of a
            // new world waits for this search while the loading screen shows (owner playtest 2026-12-23).
            List<Optional<Town>> found = cells.parallelStream().map(c -> site(level, g, c[0], c[1])).toList();
            for (Optional<Town> t : found) {
                if (t.isEmpty()) continue;
                double d = Math.hypot(t.get().x() - x, t.get().z() - z);
                if (d >= minDist && d < bestD) {
                    bestD = d;
                    best = t.get();
                }
            }
        }
        return best;
    }

    /**
     * The nearest town of a tier that will really be built with a station, so the track and the ticket window agree on
     * where a line goes. The site check alone passes towns whose plan is turned down later or has no room for a
     * station: the spawn town's track led to one while its tickets were for another (2026-12-24). With none in reach,
     * the nearest site of any kind. Only market towns (Tier 2) are checked: a city's plan takes 2-5 s, and the first
     * region of a new world would take three times as long for the odd city without a station.
     */
    private static @Nullable Town nearestServed(ServerLevel level, List<Grid> grids, int tier, int x, int z, double from, int maxDist) {
        Town first = null;
        while (true) {
            Town t = nearest(level, grids, tier, x, z, from, maxDist);
            if (t == null) return first;
            if (first == null) first = t;
            if (tier > 2 || served(level, grids, t)) return t;
            from = Math.hypot(t.x() - x, t.z() - z) + 1;
        }
    }

    private static boolean served(ServerLevel level, List<Grid> grids, Town t) {
        Net rail = net(level);
        String key = "served:" + t.key();
        Optional<Town> known = rail.sites.get(key);
        if (known == null) {
            known = plan(level, grids, t).filter(s -> TrainNetwork.findTrainLot(s.plan()) != null).map(s -> t);
            if (rail.sites.putIfAbsent(key, known) == null) rail.store.noteNew(rail.sites);
        }
        return known.isPresent();
    }

    /**
     * Whether a town gets the line that was worked out for it: not when its own plan is turned down after all, or the
     * line would lead from an empty field (seed 7 had one, 2026-12-25). Asked once its line is known, since the plan
     * needs it. Only market towns, as in {@link #nearestServed}.
     */
    private static boolean comesAbout(ServerLevel level, List<Grid> grids, Town t) {
        return t.tier() != 2 || !t.key().startsWith("t") || served(level, grids, t);
    }

    /** A line this near a town's edge passes by it: a stopover there bears the town's name. */
    static final int PASSES = 700;

    /** The towns a line along {@code corners} goes by without calling at their own stations. */
    private static List<Town> passes(ServerLevel level, List<Grid> grids, List<int[]> corners, Town child, Town parent) {
        Net rail = net(level);
        List<Town> out = new ArrayList<>(rail.extra);
        if (rail.planned != null) out.add(rail.planned);
        for (Grid g : grids) {
            int reach = CivilizationTierRegistry.tier(rail.continent, g.tier()).maxDiameter() / 2 + PASSES
                    + (g.tier() > 1 ? CivilizationStructure.MAX_SHIFT_BLOCKS : 0), spacing = g.placement().spacing();
            for (ChunkPos c : candidates(level, g.placement(), corners, reach)) {
                site(level, g, Math.floorDiv(c.x, spacing), Math.floorDiv(c.z, spacing)).ifPresent(out::add);
            }
        }
        out.removeIf(t -> at(t, child) || at(t, parent)
                || !meets(corners, new RailRoute.Obstacle(t.x(), t.z(), t.radius() + PASSES, true)));
        return out;
    }

    /** The name a town has or will have, from its place alone. */
    static String nameOf(ServerLevel level, Town t) {
        String[] k = t.key().split(":");
        if (k.length != 3) {
            StringBuilder b = new StringBuilder();
            for (String w : k[k.length - 1].split("[_ ]")) {
                if (!w.isEmpty()) b.append(b.isEmpty() ? "" : " ").append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
            }
            return b.toString();
        }
        Grid g = grid(grids(level), t.tier());
        if (g == null) return "the next town";
        long seed = level.getChunkSource().getGeneratorState().getLevelSeed();
        int spacing = g.placement().spacing();
        ChunkPos cp = g.placement().getPotentialStructureChunk(seed, Integer.parseInt(k[1]) * spacing, Integer.parseInt(k[2]) * spacing);
        Continent land = net(level).continent;
        long town = t.tier() > 1 ? CivilizationStructure.townSeedFor(land.townSeed(seed), t.tier(), cp)
                : land.townSeed(seed) ^ ((long) cp.x * 341873128712L) ^ ((long) cp.z * 132897987541L);
        List<String> names = com.projectzero.worldgen.town.TownRules.names(land);
        return names.get(Math.floorMod((int) (town ^ (town >>> 19)), names.size()));
    }

    /** The full plan of a Tier 2+ town on the grid, the same one the structure builds. */
    private static Optional<CivilizationStructure.EvaluatedSite> plan(ServerLevel level, List<Grid> grids, Town t) {
        String[] k = t.key().split(":");
        Grid g = grid(grids, t.tier());
        if (g == null || k.length != 3) return Optional.empty();
        long seed = level.getChunkSource().getGeneratorState().getLevelSeed();
        int spacing = g.placement().spacing();
        ChunkPos cp = g.placement().getPotentialStructureChunk(seed, Integer.parseInt(k[1]) * spacing, Integer.parseInt(k[2]) * spacing);
        return CivilizationStructure.evaluateSite(t.tier(), cp, net(level).continent.townSeed(seed),
                level.getChunkSource().getGenerator(), level, level.getChunkSource().randomState(), g.biomes());
    }

    /** The planned town the line out of the town near (x, z) leads to, if it has a station: what its tickets are for. */
    public static Optional<CivilizationStructure.EvaluatedSite> stationUp(ServerLevel level, int x, int z) {
        return lineOut(level, x, z).filter(l -> !l.terminus()).flatMap(l -> plan(level, grids(level), l.to))
                .filter(s -> TrainNetwork.findTrainLot(s.plan()) != null);
    }

    /** The plan of a Tier 2+ town on the grid, wherever it is. Slow: for {@link #planner()} only. */
    public static Optional<CivilizationStructure.EvaluatedSite> plan(ServerLevel level, Town t) {
        return plan(level, grids(level), t);
    }

    /** The plan and name of a town of any tier on the grid, or empty when it will not be built. Slow, like {@link #plan}. */
    public static Optional<FrontierTownStructure.Site> planned(ServerLevel level, Town t) {
        if (t.tier() > 1) {
            return plan(level, t).map(s -> new FrontierTownStructure.Site(s.plan(), s.anchor(), s.townName()));
        }
        String[] k = t.key().split(":");
        Grid g = grid(grids(level), 1);
        if (g == null || k.length != 3) return Optional.empty();
        long seed = level.getChunkSource().getGeneratorState().getLevelSeed();
        int spacing = g.placement().spacing();
        ChunkPos cp = g.placement().getPotentialStructureChunk(seed, Integer.parseInt(k[1]) * spacing, Integer.parseInt(k[2]) * spacing);
        return FrontierTownStructure.evaluate(level.getChunkSource().getGenerator(), level, level.getChunkSource().randomState(), seed, cp);
    }

    /** Parent towns looked at, from the nearest, for a line with room for the child's station. */
    private static final int PARENTS_TRIED = 4;
    /** How often a line is drawn again round something new it was found to run into. */
    private static final int REROUTES = 24;

    /**
     * The line out of a town: into the line out of the nearest town one tier up, so that every line ends at a station
     * or runs into another one (owner 2026-12-25). A town with none in reach, like a capital, gets a short line of
     * its own that ends at buffers and that the smaller towns' lines run into.
     */
    private static Optional<RailLine> parentLine(ServerLevel level, List<Grid> grids, Town child) {
        Net rail = net(level);
        Optional<RailLine> cached = rail.parentLines.get(child.key());
        if (cached != null) return cached;
        int epoch = rail.epoch;
        RailLine line = null;
        Town parent = child.tier() >= 4 ? null : nearestServed(level, grids, child.tier() + 1, child.x(), child.z(), 0, maxLink(child.tier()));
        // a town so placed that no line to it has room for this town's station: the next one, rather than a station
        // in a pit of its own off the line (owner playtest 2026-12-25)
        Town next = parent;
        for (int tried = 0; line == null && next != null && tried < PARENTS_TRIED; tried++) {
            RailLine up = parentLine(level, grids, next).orElse(null);
            if (up != null && up.stationStart()) line = routed(level, grids, child, next, up);
            double past = Math.hypot(next.x() - child.x(), next.z() - child.z()) + 1;
            if (line == null) next = nearestServed(level, grids, child.tier() + 1, child.x(), child.z(), past, maxLink(child.tier()));
        }
        if (line == null && parent != null) {
            ProjectZero.LOGGER.info("Rail network: no way out of {} ({}, {}) into another line", child.key(), child.x(), child.z());
            line = RailLine.between(level, child, parent);
        }
        if (line == null) {
            int length = child.tier() >= 3 ? 900 : 420;
            Set<RailRoute.Obstacle> others = new java.util.LinkedHashSet<>();
            List<List<int[]>> tried = new ArrayList<>();
            for (int[] way : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int far = child.radius() + length;
                tried.add(List.of(new int[]{child.x(), child.z()}, new int[]{child.x() + way[0] * far, child.z() + way[1] * far}));
                others.addAll(passed(level, grids, tried.get(tried.size() - 1), child, child, true, true));
            }
            line = RailRoute.terminus(level, child, length, List.copyOf(others));
            line.tried.addAll(tried);
        }
        synchronized (rail.regions) {
            if (rail.epoch != epoch) return Optional.of(line);
            Optional<RailLine> first = rail.parentLines.putIfAbsent(child.key(), Optional.of(line));
            return first != null ? first : Optional.of(line);
        }
    }

    /** The way into {@code up} round everything on it, looked up only where the line really passes. */
    private static @Nullable RailLine routed(ServerLevel level, List<Grid> grids, Town child, Town parent, RailLine up) {
        Set<RailRoute.Obstacle> found = new java.util.LinkedHashSet<>();
        RailRoute way = new RailRoute(level, child, parent, up);
        List<List<int[]>> tried = new ArrayList<>();
        Set<RailLine> others = new java.util.LinkedHashSet<>();
        for (int give = 0; give < 5; give++) {               // towns come first when not all of it can be had
            boolean structures = give < 3;
            if (!structures) found.removeIf(o -> !o.town());
            // another town right on this one's edge: the line has to leave past it
            Set<RailRoute.Obstacle> close = new java.util.HashSet<>();
            if (give == 4) for (RailRoute.Obstacle o : found) {
                if (Math.hypot(o.x() - child.x(), o.z() - child.z()) < o.radius() + child.radius() + RailLine.STATION_RUN) close.add(o);
            }
            found.removeAll(close);
            RailLine line = null;
            for (int k = 0; k < REROUTES; k++) {
                line = way.find(List.copyOf(found), List.copyOf(others), Math.min(give, 2));
                if (line != null) tried.add(line.corners);
                boolean more = false;
                if (line != null) for (RailRoute.Obstacle o : passed(level, grids, line.corners, child, parent, structures, true)) more |= !close.contains(o) && found.add(o);
                if (line != null) more |= others.addAll(relatives(level, grids, line.corners, child, parent));
                if (!more) break;
            }
            if (line != null) {
                line.tried.addAll(tried);
                line.kept.addAll(others);
                line.passes.addAll(passes(level, grids, line.corners, child, parent));
                line.passUnder(passed(level, List.of(), line.corners, child, parent, true, false));
                return line;
            }
        }
        return null;
    }

    /**
     * The lines that come into the same line as this town's will, or into the line that one runs into: those are the
     * ones it could get in the way of; and the lines that one goes on along. Every town gives way to bigger ones and to those nearer the town they
     * share, the spawn town to all, so each line can be worked out by itself and always comes out the same.
     */
    private static List<RailLine> relatives(ServerLevel level, List<Grid> grids, List<int[]> corners, Town child, Town parent) {
        List<Town> towns = new ArrayList<>();
        double own = upward(level, grids, child);
        for (Town t : hangingOn(level, grids, corners, parent)) {
            double d = upward(level, grids, t);
            boolean first = !child.key().startsWith("t") || d < own || d == own && t.key().compareTo(child.key()) < 0;
            if (first && !at(t, child)) towns.add(t);
        }
        RailLine first = parentLine(level, grids, parent).orElse(null);
        for (RailLine up = first; up != null && !up.terminus(); up = up.joins) {
            for (Town t : hangingOn(level, grids, corners, up.to)) if (!at(t, up.from)) towns.add(t);
        }
        // a city's line to its capital may come by here even if this town's own city goes to another one (2026-12-26:
        // one ran past the front of a market town's station)
        if (child.tier() < 3) for (Town t : citiesBy(level, grids, corners)) {
            if (!at(t, parent) && towns.stream().noneMatch(o -> at(o, t))) towns.add(t);
        }
        // and the lines into those, of towns that come before this one
        for (int i = 0; i < towns.size(); i++) {
            Town t = towns.get(i);
            if (t.tier() - 1 > child.tier()) towns.addAll(hangingOn(level, grids, corners, t));
        }
        List<RailLine> out = new ArrayList<>();
        for (RailLine l = first == null ? null : first.joins; l != null; l = l.joins) out.add(l);
        for (Town t : towns) {
            Optional<RailLine> l = parentLine(level, grids, t).filter(o -> !o.terminus());
            if (l.isPresent() && comesAbout(level, grids, t)) out.add(l.get());
        }
        return out;
    }

    /** How far a town is from the nearest bigger one: towns of a size take their turn by it, wherever their lines end. */
    private static double upward(ServerLevel level, List<Grid> grids, Town t) {
        Town p = nearestServed(level, grids, t.tier() + 1, t.x(), t.z(), 0, maxLink(t.tier()));
        return p == null ? Double.MAX_VALUE : Math.hypot(t.x() - p.x(), t.z() - p.z());
    }

    /** Whether a line along {@code corners} comes into the country between two towns, where their own line will run. */
    private static boolean between(List<int[]> corners, int x, int z, Town b, int room) {
        for (int i = 0; i + 1 < corners.size(); i++) {
            int[] p = corners.get(i), q = corners.get(i + 1);
            if (apart(p[0], q[0], x, b.x()) < room && apart(p[1], q[1], z, b.z()) < room) return true;
        }
        return false;
    }

    /** The gap between two stretches of an axis, below 0 where they overlap. */
    private static int apart(int a, int b, int c, int d) {
        return Math.max(Math.min(a, b) - Math.max(c, d), Math.min(c, d) - Math.max(a, b));
    }

    /** How far outside the box round its two towns a line may wander. */
    private static final int LINE_ROOM = 600;
    /** The same for one that has to go a long way round a sea or other lines. */
    private static final int WANDER = 4 * LINE_ROOM;

    /** The towns whose nearest bigger town is {@code parent} and whose line to it may come near one along {@code corners}. */
    private static List<Town> hangingOn(ServerLevel level, List<Grid> grids, List<int[]> corners, Town parent) {
        int tier = parent.tier() - 1, reach = maxLink(tier);
        Grid g = grid(grids, tier);
        if (g == null) return List.of();
        long seed = level.getChunkSource().getGeneratorState().getLevelSeed();
        int spacing = g.placement().spacing(), cell = spacing * 16;
        int room = WANDER + (tier > 1 ? CivilizationStructure.MAX_SHIFT_BLOCKS : 0);
        List<int[]> cells = new ArrayList<>();
        for (int cz = Math.floorDiv(parent.z() - reach, cell); cz <= Math.floorDiv(parent.z() + reach, cell); cz++) {
            for (int cx = Math.floorDiv(parent.x() - reach, cell); cx <= Math.floorDiv(parent.x() + reach, cell); cx++) {
                // where the cell's town would be is known at once; whether there is one takes a look at the land
                ChunkPos c = g.placement().getPotentialStructureChunk(seed, cx * spacing, cz * spacing);
                if (between(corners, c.getMiddleBlockX(), c.getMiddleBlockZ(), parent, room)) cells.add(new int[]{cx, cz});
            }
        }
        List<Town> out = new ArrayList<>();
        for (Optional<Town> t : cells.parallelStream().map(c -> site(level, g, c[0], c[1])).toList()) {
            if (t.isEmpty() || !between(corners, t.get().x(), t.get().z(), parent, WANDER)) continue;
            Town p = nearestServed(level, grids, parent.tier(), t.get().x(), t.get().z(), 0, reach);
            if (p != null && !at(p, parent)) {              // it may have had to go to its next choice
                p = nearestServed(level, grids, parent.tier(), t.get().x(), t.get().z(),
                        Math.hypot(p.x() - t.get().x(), p.z() - t.get().z()) + 1, reach);
            }
            if (p != null && at(p, parent)) out.add(t.get());
        }
        out.sort(java.util.Comparator.comparing(Town::key));
        return out;
    }

    /** How far from a line the cities are looked for whose own lines may cross it. */
    private static final int CITY_REACH = 12000;

    /** The cities whose way to their capital, whichever that is, may come near a line along {@code corners}. */
    private static List<Town> citiesBy(ServerLevel level, List<Grid> grids, List<int[]> corners) {
        Grid g = grid(grids, 3);
        if (g == null) return List.of();
        int x0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
        for (int[] c : corners) {
            x0 = Math.min(x0, c[0]);
            z0 = Math.min(z0, c[1]);
            x1 = Math.max(x1, c[0]);
            z1 = Math.max(z1, c[1]);
        }
        int cell = g.placement().spacing() * 16;
        List<int[]> cells = new ArrayList<>();
        for (int cz = Math.floorDiv(z0 - CITY_REACH, cell); cz <= Math.floorDiv(z1 + CITY_REACH, cell); cz++) {
            for (int cx = Math.floorDiv(x0 - CITY_REACH, cell); cx <= Math.floorDiv(x1 + CITY_REACH, cell); cx++) cells.add(new int[]{cx, cz});
        }
        List<Town> out = new ArrayList<>();
        for (Optional<Town> t : cells.parallelStream().map(c -> site(level, g, c[0], c[1])).toList()) {
            if (t.isEmpty()) continue;
            Town up = nearestServed(level, grids, 4, t.get().x(), t.get().z(), 0, maxLink(3));
            if (up != null && between(corners, t.get().x(), t.get().z(), up, LINE_ROOM)) out.add(t.get());
        }
        out.sort(java.util.Comparator.comparing(Town::key));
        return out;
    }

    /** The towns (and other structures) that a line along {@code corners} would run into. */
    private static List<RailRoute.Obstacle> passed(ServerLevel level, List<Grid> grids, List<int[]> corners, Town child, Town parent,
                                                   boolean structures, boolean deep) {
        List<RailRoute.Obstacle> out = new ArrayList<>();
        Net rail = net(level);
        List<Town> towns = new ArrayList<>(rail.extra);
        Town planned = rail.planned;
        if (planned != null) towns.add(planned);
        for (Grid g : grids) {
            int reach = CivilizationTierRegistry.tier(rail.continent, g.tier()).maxDiameter() / 2 + 40
                    + (g.tier() > 1 ? CivilizationStructure.MAX_SHIFT_BLOCKS : 0);
            for (ChunkPos c : candidates(level, g.placement(), corners, reach)) {
                int spacing = g.placement().spacing();
                site(level, g, Math.floorDiv(c.x, spacing), Math.floorDiv(c.z, spacing)).ifPresent(towns::add);
            }
        }
        for (Town t : towns) {
            if (at(t, child) || at(t, parent)) continue;
            RailRoute.Obstacle o = obstacle(t);
            if (meets(corners, o)) out.add(o);
        }
        if (!structures) return out;
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        ChunkGenerator gen = level.getChunkSource().getGenerator();
        RandomState rs = level.getChunkSource().randomState();
        for (Holder<StructureSet> h : state.possibleStructureSets()) {
            if (!(h.value().placement() instanceof RandomSpreadStructurePlacement p)) continue;
            int radius = 0;
            for (StructureSet.StructureSelectionEntry e : h.value().structures()) radius = Math.max(radius, room(e.structure(), deep));
            if (radius == 0) continue;
            for (ChunkPos c : candidates(level, p, corners, radius)) {
                RailRoute.Obstacle o = new RailRoute.Obstacle(c.getMiddleBlockX(), c.getMiddleBlockZ(), radius, false);
                if (!meets(corners, o) || !p.isStructureChunk(state, c.x, c.z)) continue;
                // high up, where the biome is the surface's whatever the ground: looking the ground up takes far longer
                Holder<Biome> b = gen.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(o.x()), QuartPos.fromBlock(200),
                        QuartPos.fromBlock(o.z()), rs.sampler());
                for (StructureSet.StructureSelectionEntry e : h.value().structures()) {
                    if (!e.structure().value().biomes().contains(b)) continue;
                    out.add(o);
                    break;
                }
            }
        }
        return out;
    }

    private static boolean at(Town a, Town b) {
        return a.key().equals(b.key()) || Math.hypot(a.x() - b.x(), a.z() - b.z()) < 48;
    }

    private static boolean meets(List<int[]> corners, RailRoute.Obstacle o) {
        for (int i = 0; i + 1 < corners.size(); i++) {
            int[] a = corners.get(i), b = corners.get(i + 1);
            if (RailRoute.hits(a[0], a[1], b[0], b[1], o)) return true;
        }
        return false;
    }

    /** The one spot of every cell of a structure's grid that lies within {@code reach} of a line along {@code corners}. */
    private static Set<ChunkPos> candidates(ServerLevel level, RandomSpreadStructurePlacement p, List<int[]> corners, int reach) {
        long seed = level.getChunkSource().getGeneratorState().getLevelSeed();
        int cell = p.spacing() * 16;
        Set<ChunkPos> out = new java.util.LinkedHashSet<>();
        for (int i = 0; i + 1 < corners.size(); i++) {
            int[] a = corners.get(i), b = corners.get(i + 1);
            for (int cz = Math.floorDiv(Math.min(a[1], b[1]) - reach, cell); cz <= Math.floorDiv(Math.max(a[1], b[1]) + reach, cell); cz++) {
                for (int cx = Math.floorDiv(Math.min(a[0], b[0]) - reach, cell); cx <= Math.floorDiv(Math.max(a[0], b[0]) + reach, cell); cx++) {
                    ChunkPos c = p.getPotentialStructureChunk(seed, cx * p.spacing(), cz * p.spacing());
                    if (RailRoute.hits(a[0], a[1], b[0], b[1],
                            new RailRoute.Obstacle(c.getMiddleBlockX(), c.getMiddleBlockZ(), reach, false))) out.add(c);
                }
            }
        }
        return out;
    }

    /**
     * How much room a structure takes up around its middle, 0 for one a line need not mind. The {@code deep} ones reach
     * far down or stand high over the land, and lines go round them; the others stand on the ground, and lines pass
     * under them, so as not to wind from one village to the next.
     */
    private static int room(Holder<Structure> h, boolean deep) {
        Structure s = h.value();
        if (s instanceof CivilizationStructure || s instanceof FrontierTownStructure) return 0;
        net.minecraft.resources.ResourceLocation id = h.unwrapKey().map(net.minecraft.resources.ResourceKey::location).orElse(null);
        if (id == null) return 0;
        String name = id.getPath();
        if (id.getNamespace().equals("minecraft")) {
            if (name.startsWith("village")) return deep ? 0 : 84;
            return switch (name) {
                case "mansion" -> deep ? 0 : 64;
                case "pillager_outpost" -> deep ? 0 : 50;
                case "jungle_pyramid", "igloo", "swamp_hut" -> deep ? 0 : 32;
                case "monument" -> deep ? 50 : 0;
                case "desert_pyramid" -> deep ? 32 : 0;
                default -> 0;                              // underground, wrecks, or too small to matter
            };
        }
        if (name.endsWith("world_tree")) return deep ? com.projectzero.worldgen.WorldTreeShape.REACH + 12 : 0;
        if (name.equals("tiered_hollow")) return deep ? 126 : 0;
        if (name.equals("dwarven_hold")) return deep ? 128 : 0;
        if (name.equals("elven_hamlet")) return deep ? 46 : 0;
        if (name.equals("glass_hollow") || name.equals("scalding_gate")) return deep ? 80 : 0;
        if (s.step() != net.minecraft.world.level.levelgen.GenerationStep.Decoration.SURFACE_STRUCTURES) return 0;
        if (name.startsWith("fernfall_gorge") || name.equals("chainpit") || name.equals("broken_span") || name.equals("thornkeep")) return deep ? 66 : 0;
        if (s instanceof com.projectzero.worldgen.landmark.LandmarkStructure big && big.room() > 46) return deep ? big.room() : 0;
        return deep ? 46 : 0;
    }

    /** The line from this town to its parent town one tier up, if there is one in reach. */
    public static Optional<RailLine> lineFor(ServerLevel level, Town child) {
        return parentLine(level, grids(level), child);
    }

    /**
     * For a town plan: the line out of the town of this tier centred near (x, z), toward its parent, as worldgen
     * lays it (the plan sets its station on the line's first straight). The town is looked up on its grid, or
     * among the added towns; a town on neither (the spawn town, planned before it is added) is taken as centred
     * at (x, z) with the line stopping {@code planRadius} + 24 out, as {@link RailEvents} adds it.
     */
    public static Optional<RailLine> upLineFrom(ServerLevel level, int tier, int x, int z, int planRadius) {
        Net rail = net(level);
        List<Grid> grids = grids(level);
        for (Town t : rail.extra) {
            if (t.tier() == tier && Math.hypot(t.x() - x, t.z() - z) < 48) return parentLine(level, grids, t);
        }
        Town own = nearest(level, grids, tier, x, z, 160);
        if (own == null) {
            own = new Town(tier, x, z, planRadius + 24, "plan:" + tier + ":" + x + ":" + z);
            synchronized (rail.regions) {
                if (!own.equals(rail.planned)) {
                    rail.planned = own;
                    dropLines(rail, own);
                }
            }
        }
        return parentLine(level, grids, own);
    }

    /** One line of a route; {@code reversed} when the train runs it from the parent's end to the child's. */
    public record Match(RailLine line, boolean reversed) {}

    /** Routes already worked out, by the two towns' places; an empty list: no track joins them. */
    private static final Map<String, List<Match>> ROUTES = new ConcurrentHashMap<>();
    private static final Set<String> WARMING = ConcurrentHashMap.newKeySet();

    private static String routeKey(ServerLevel level, int ax, int az, int bx, int bz) {
        return net(level).continent + ":" + (ax >> 6) + ":" + (az >> 6) + ">" + (bx >> 6) + ":" + (bz >> 6);
    }

    /**
     * Works out (off the server thread) the lines a train takes from one town to another, so it can leave as soon as
     * everyone sits: a cold search scores dozens of sites and can take most of a minute.
     */
    public static void warmRoute(ServerLevel level, int ax, int az, int bx, int bz) {
        String key = routeKey(level, ax, az, bx, bz);
        if (ROUTES.containsKey(key) || !WARMING.add(key)) return;
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                route(level, ax, az, bx, bz);
            } catch (RuntimeException e) {
                ProjectZero.LOGGER.warn("Rail network: working out a route failed", e);
            } finally {
                WARMING.remove(key);     // a failed search may be tried again
            }
        }, planner());
    }

    /** The route if it has been worked out (empty: no track joins the towns), else null. Cheap. */
    public static @Nullable List<Match> routeIfReady(ServerLevel level, int ax, int az, int bx, int bz) {
        return ROUTES.get(routeKey(level, ax, az, bx, bz));
    }

    /** The line out of the town near (x, z), wherever it leads. */
    public static Optional<RailLine> lineOut(ServerLevel level, int x, int z) {
        List<Grid> grids = grids(level);
        for (Town t : net(level).extra) if (Math.hypot(t.x() - x, t.z() - z) < 400) return parentLine(level, grids, t);
        for (int tier = Continent.orFirst(level).railFrom(); tier <= 4; tier++) {
            Town t = nearest(level, grids, tier, x, z, 400);
            if (t != null) return parentLine(level, grids, t);
        }
        return Optional.empty();
    }

    /**
     * The laid lines that join the towns centred near {@code a} and {@code b}, in travel order, for the ride along
     * them (DESIGN-DOCUMENT §16f). Every town has one line, to its town one tier up, so a train climbs from both
     * towns until they meet: a neighbour on the same small tier is reached through the town both hang on. Empty when
     * the two are on networks that never meet. Slow when cold: not for the server thread.
     */
    public static List<Match> route(ServerLevel level, int ax, int az, int bx, int bz) {
        String key = routeKey(level, ax, az, bx, bz);
        List<Match> done = ROUTES.get(key);
        if (done != null) return done;
        List<Grid> grids = grids(level);
        List<Match> out = new ArrayList<>();
        Town a = townAt(level, grids, ax, az), b = townAt(level, grids, bx, bz);
        if (a != null && b != null) {
            List<RailLine> upA = climb(level, grids, a), upB = climb(level, grids, b);
            search:
            for (int i = 0; i <= upA.size(); i++) {
                Town t = i == 0 ? a : upA.get(i - 1).to;
                for (int j = 0; j <= upB.size(); j++) {
                    Town u = j == 0 ? b : upB.get(j - 1).to;
                    if (!t.key().equals(u.key()) && Math.hypot(t.x() - u.x(), t.z() - u.z()) > 48) continue;
                    for (int k = 0; k < i; k++) out.add(new Match(upA.get(k), false));
                    for (int k = j - 1; k >= 0; k--) out.add(new Match(upB.get(k), true));
                    break search;
                }
            }
        }
        for (Match m : out) {
            m.line().heights(level);
            if (m.line().joins != null) m.line().joins.heights(level);
        }
        out = List.copyOf(out);
        ROUTES.put(key, out);
        return out;
    }

    /** The town whose centre is nearest to (x, z), within 400 blocks. */
    private static @Nullable Town townAt(ServerLevel level, List<Grid> grids, int x, int z) {
        Town best = null;
        double bestD = 400;
        for (Town t : net(level).extra) {     // the spawn town
            double d = Math.hypot(t.x() - x, t.z() - z);
            if (d < bestD) {
                bestD = d;
                best = t;
            }
        }
        for (int tier = Continent.orFirst(level).railFrom(); tier <= 4; tier++) {
            Town t = nearest(level, grids, tier, x, z, 400);
            if (t == null) continue;
            double d = Math.hypot(t.x() - x, t.z() - z);
            if (d < bestD) {
                bestD = d;
                best = t;
            }
        }
        return best;
    }

    /** The lines from this town up to the last town they lead to. */
    private static List<RailLine> climb(ServerLevel level, List<Grid> grids, Town from) {
        List<RailLine> out = new ArrayList<>();
        Town t = from;
        while (t.tier() < 4) {
            Optional<RailLine> l = parentLine(level, grids, t);
            if (l.isEmpty() || l.get().length() < 2 || l.get().terminus()) break;
            out.add(l.get());
            t = l.get().to;
        }
        return out;
    }

    // ------------------------------------------------------------------ which lines cross a chunk

    /**
     * For worldgen: the lines near a chunk if its region is worked out, else null after starting the work off
     * the generating thread. A chunk that gets null is remembered, and once the region is known its track is laid
     * live ({@link RailEvents#queueLive}). A new world's first region took minutes and held "Preparing spawn" the
     * whole time (owner playtest 2026-12-21); now nothing waits on it.
     */
    public static @Nullable List<RailLine> linesNearIfReady(ServerLevel level, ChunkPos chunk) {
        Net rail = net(level);
        int rx = Math.floorDiv(chunk.x, REGION_CHUNKS), rz = Math.floorDiv(chunk.z, REGION_CHUNKS);
        long rk = ChunkPos.asLong(rx, rz);
        if (rail.regions.containsKey(rk)) return linesNear(level, chunk);
        synchronized (rail.missed) {
            if (rail.regions.containsKey(rk)) return linesNear(level, chunk);
            rail.missed.computeIfAbsent(rk, k -> new java.util.HashSet<>()).add(chunk.toLong());
        }
        if (rail.regionsAsked.add(rk)) {
            java.util.concurrent.CompletableFuture.runAsync(() -> {
                try {
                    List<RailLine> lines = linesNear(level, new ChunkPos(rx * REGION_CHUNKS, rz * REGION_CHUNKS));
                    for (RailLine l : lines) l.heights(level);
                    Set<Long> missed = null;
                    rail.regionsAsked.remove(rk);           // from here a new town's chunks may ask again
                    while (missed == null) {
                        linesNear(level, new ChunkPos(rx * REGION_CHUNKS, rz * REGION_CHUNKS));
                        synchronized (rail.missed) {
                            lines = rail.regions.get(rk);
                            if (lines != null) {            // else a town was added meanwhile: once more
                                missed = rail.missed.remove(rk);
                                if (missed == null) return;
                            }
                        }
                    }
                    if (lines.isEmpty()) return;
                    List<RailLine> all = lines;
                    Set<Long> waiting = missed;
                    level.getServer().execute(() -> {
                        for (long ck : waiting) {
                            ChunkPos c = new ChunkPos(ck);
                            int x0 = c.getMinBlockX(), z0 = c.getMinBlockZ();
                            for (RailLine l : all) {
                                if (l.touches(x0 - RailLineBuilder.REACH, z0 - RailLineBuilder.REACH,
                                        x0 + 15 + RailLineBuilder.REACH, z0 + 15 + RailLineBuilder.REACH)) {
                                    RailEvents.queueLive(level, l, ck);
                                }
                            }
                        }
                    });
                } catch (RuntimeException e) {
                    rail.regionsAsked.remove(rk);
                    ProjectZero.LOGGER.warn("Rail network: region {},{} failed", rx, rz, e);
                }
            }, planner());
        }
        return null;
    }

    /** Whether no line runs within {@code m} blocks of here; false too while the lines hereabouts are not worked out. */
    public static boolean clearOfLines(ServerLevel level, BlockPos at, int m) {
        List<RailLine> region = net(level).regions.get(ChunkPos.asLong(Math.floorDiv(at.getX() >> 4, REGION_CHUNKS),
                Math.floorDiv(at.getZ() >> 4, REGION_CHUNKS)));
        if (region == null) return !com.projectzero.worldgen.continent.Continent.isContinent(level);
        for (RailLine l : region) if (l.near(at.getX() - 8, at.getZ() - 8, m - 8)) return false;
        return true;
    }

    /** The lines of a chunk's region when they are worked out already, else none; never starts any work. */
    public static List<RailLine> known(ServerLevel level, int chunkX, int chunkZ) {
        List<RailLine> r = net(level).regions.get(ChunkPos.asLong(Math.floorDiv(chunkX, REGION_CHUNKS), Math.floorDiv(chunkZ, REGION_CHUNKS)));
        return r == null ? List.of() : r;
    }

    /**
     * {@link #known}, but starts the work off the server thread where nothing is known yet: in land that was made
     * before the server last started nobody else asks.
     */
    public static List<RailLine> knownOrAsk(ServerLevel level, int chunkX, int chunkZ) {
        Net rail = net(level);
        long rk = ChunkPos.asLong(Math.floorDiv(chunkX, REGION_CHUNKS), Math.floorDiv(chunkZ, REGION_CHUNKS));
        List<RailLine> r = rail.regions.get(rk);
        if (r != null) return r;
        if (rail.wanted.add(rk)) {
            java.util.concurrent.CompletableFuture.runAsync(() -> linesNear(level, new ChunkPos(chunkX, chunkZ)), planner())
                    .whenComplete((v, e) -> rail.wanted.remove(rk));
        }
        return List.of();
    }

    public static List<RailLine> linesNear(ServerLevel level, ChunkPos chunk) {
        Net rail = net(level);
        long rk = ChunkPos.asLong(Math.floorDiv(chunk.x, REGION_CHUNKS), Math.floorDiv(chunk.z, REGION_CHUNKS));
        List<RailLine> region = rail.regions.get(rk);
        if (region == null) {
            // One run per region. Spawn generation asks for the same region from a dozen worker threads at once,
            // and each used to work the whole region out itself, all fighting over the same cores.
            java.util.concurrent.CompletableFuture<List<RailLine>> mine = new java.util.concurrent.CompletableFuture<>();
            java.util.concurrent.CompletableFuture<List<RailLine>> running = rail.regionsPending.putIfAbsent(rk, mine);
            if (running != null) {
                region = running.join();
            } else {
                try {
                    region = rail.regions.get(rk);
                    while (region == null) {
                        // A town added while the region was being worked out is not in the answer: kept, it left the
                        // spawn town's line cut off where its first chunks ended (2026-12-24). Work it out again.
                        int epoch = rail.epoch;
                        List<RailLine> found = computeRegion(level, Math.floorDiv(chunk.x, REGION_CHUNKS), Math.floorDiv(chunk.z, REGION_CHUNKS));
                        synchronized (rail.regions) {
                            if (rail.epoch != epoch) continue;
                            rail.regions.putIfAbsent(rk, found);
                        }
                        region = found;
                    }
                    mine.complete(region);
                } catch (RuntimeException | Error e) {
                    mine.completeExceptionally(e);
                    throw e;
                } finally {
                    rail.regionsPending.remove(rk, mine);
                }
            }
        }
        int x0 = chunk.getMinBlockX(), z0 = chunk.getMinBlockZ();
        List<RailLine> out = null;
        for (RailLine l : region) {
            if (l.touches(x0 - RailLineBuilder.REACH, z0 - RailLineBuilder.REACH,
                    x0 + 15 + RailLineBuilder.REACH, z0 + 15 + RailLineBuilder.REACH)) {
                if (out == null) out = new ArrayList<>(1);
                out.add(l);
            }
        }
        return out == null ? List.of() : out;
    }

    private static List<RailLine> computeRegion(ServerLevel level, int rx, int rz) {
        Net rail = net(level);
        long t0 = System.nanoTime();
        int bx0 = rx * REGION_CHUNKS * 16, bz0 = rz * REGION_CHUNKS * 16;
        int bx1 = bx0 + REGION_CHUNKS * 16 - 1, bz1 = bz0 + REGION_CHUNKS * 16 - 1;
        int m = RailLineBuilder.REACH + 8;
        List<Grid> grids = grids(level);
        List<RailLine> out = new ArrayList<>();
        List<Grid> cellGrid = new ArrayList<>();
        List<int[]> cells = new ArrayList<>();
        for (int tier = Continent.orFirst(level).railFrom(); tier <= 4; tier++) {
            Grid g = grid(grids, tier);
            if (g == null) continue;
            int spacing = g.placement().spacing() * 16;
            int reach = tier == 4 ? 3000 : maxLink(tier);      // a capital's own line is short
            for (int cz = Math.floorDiv(bz0 - reach, spacing); cz <= Math.floorDiv(bz1 + reach, spacing); cz++) {
                for (int cx = Math.floorDiv(bx0 - reach, spacing); cx <= Math.floorDiv(bx1 + reach, spacing); cx++) {
                    cellGrid.add(g);
                    cells.add(new int[]{cx, cz});
                }
            }
        }
        // Every site check is pure noise sampling (no chunks), so they run side by side on all cores: the first
        // region of a new world scores a couple of hundred sites and took over two minutes on one thread.
        List<Town> children = new ArrayList<>();
        List<Optional<Town>> found = parallel(cells.size(), i -> site(level, cellGrid.get(i), cells.get(i)[0], cells.get(i)[1]));
        for (Optional<Town> t : found) t.ifPresent(children::add);
        for (Town t : rail.extra) children.add(t);
        // only those whose way to the next town up can come through here: every line looks at its neighbours' lines,
        // and those of a town 20 km off need not be known yet
        List<Boolean> comes = parallel(children.size(), i -> {
            Town c = children.get(i);
            if (c.tier() == 4) return true;
            Town up = nearestServed(level, grids, c.tier() + 1, c.x(), c.z(), 0, maxLink(c.tier()));
            int room = WANDER;
            return up == null || apart(c.x(), up.x(), bx0, bx1) < room && apart(c.z(), up.z(), bz0, bz1) < room;
        });
        for (int i = children.size() - 1; i >= 0; i--) if (!comes.get(i)) children.remove(i);
        // and each child's parent search (more site checks, shared and never done twice) the same way
        parallel(children.size(), i -> parentLine(level, grids, children.get(i)));
        for (Town child : children) {
            // a line can only cross the region if its box (two legs) does
            Optional<RailLine> l = parentLine(level, grids, child);
            if (l.isPresent() && l.get().touches(bx0 - m, bz0 - m, bx1 + m, bz1 + m) && comesAbout(level, grids, child)) out.add(l.get());
        }
        long ms = (System.nanoTime() - t0) / 1_000_000L;
        if (ms > 200) ProjectZero.LOGGER.info("Rail network: region {},{} worked out in {} ms ({} lines)", rx, rz, ms, out.size());
        return out;
    }

    /**
     * For {@code /pz train survey}: every line that comes within {@code reach} blocks of a spot, one a row, with what
     * is wrong with any of them, and a row of totals. Slow: for {@link #planner()} only.
     */
    public static List<String> survey(ServerLevel level, int x, int z, int reach) {
        List<Grid> grids = grids(level);
        Set<RailLine> lines = new java.util.LinkedHashSet<>();
        for (int rz = Math.floorDiv(z - reach >> 4, REGION_CHUNKS); rz <= Math.floorDiv(z + reach >> 4, REGION_CHUNKS); rz++) {
            for (int rx = Math.floorDiv(x - reach >> 4, REGION_CHUNKS); rx <= Math.floorDiv(x + reach >> 4, REGION_CHUNKS); rx++) {
                lines.addAll(linesNear(level, new ChunkPos(rx * REGION_CHUNKS, rz * REGION_CHUNKS)));
                lines.addAll(net(level).regions.getOrDefault(ChunkPos.asLong(rx, rz), List.of()));
            }
        }
        List<String> out = new ArrayList<>();
        List<RailLine> all = List.copyOf(lines);
        int unbuilt = 0, stops = 0, noStation = 0, portals = 0, crossings = 0, inTowns = 0, inStructures = 0, blocks = 0, hidden = 0, water = 0, tube = 0, awash = 0;
        for (int i = 0; i < all.size(); i++) {
            RailLine l = all.get(i);
            StringBuilder b = new StringBuilder(l.from.key() + " (" + l.from.x() + ", " + l.from.z() + ") to "
                    + (l.terminus() ? "buffers" : l.to.key()) + ", " + l.length() + " blocks, " + (l.corners.size() - 1) + " legs from "
                    + l.cx[0] + ", " + l.cz[0]);
            if (l.from.tier() > 1 && l.from.key().startsWith("t") && plan(level, grids, l.from).isEmpty()) {
                unbuilt++;
                b.append(", TOWN NEVER BUILT");
            }
            if (!l.stationStart()) {
                noStation++;
                b.append(", NO STATION");
            }
            if (!l.terminus() && !l.joinsLine()) {
                portals++;
                b.append(", PORTAL");
            }
            for (RailRoute.Obstacle o : passed(level, grids, l.corners, l.from, l.to, true, true)) {
                if (o.town()) inTowns++;
                else inStructures++;
                b.append(o.town() ? ", THROUGH TOWN " : ", through structure ").append(o.x()).append(' ').append(o.z());
            }
            for (int k = 0; k < all.size(); k++) {
                int[] at = k == i || all.get(k) == l.joins || all.get(k).joins == l ? null : l.crosses(level, all.get(k));
                if (at == null) continue;
                if (k > i) crossings++;
                b.append(", MEETS ").append(all.get(k).from.key()).append(" at ").append(at[0]).append(' ').append(at[1]);
            }
            for (RailPlan.Section s : l.plan(level).sections) {
                blocks += s.length();
                if (s.kind == RailPlan.TUNNEL) hidden += s.length();
                if (s.kind == RailPlan.TUBE) tube += s.length();
            }
            water += l.plan(level).overWater();
            int low = l.plan(level).awash();
            if (low > 0) b.append(", AWASH for ").append(low).append(" from ").append(l.plan(level).awashAt());
            awash += low;
            for (RailHalt h : l.halts(level)) {
                stops++;
                b.append(", halt ").append(h.name()).append(" at ").append(h.at(0, 5, h.y() + 2).toShortString());
            }
            out.add(b.toString());
        }
        out.add(all.size() + " lines, " + blocks + " blocks (" + hidden + " underground, " + (water - tube) + " over water, " + tube + " under water), " + stops + " halts; from towns never built " + unbuilt
                + ", without a station " + noStation + ", ending at a portal " + portals + ", through towns " + inTowns + ", through structures " + inStructures
                + ", meeting each other " + crossings
                + ", at the water's surface " + awash);
        return out;
    }

    // ------------------------------------------------------------------ working sites out side by side

    private static volatile java.util.concurrent.ExecutorService planner;

    /**
     * Two plain threads that work out regions and lines. Never the game's background pool: a worker there that waits
     * for the site checks passes the time with other queued work, and when that was a second request for the region
     * it was itself working out, it waited for itself for good. The region never got its track (the spawn town's line
     * stopped 390 blocks out) and the game lost most of its chunk workers with it (2026-12-24).
     */
    public static java.util.concurrent.ExecutorService planner() {
        java.util.concurrent.ExecutorService p = planner;
        if (p == null) {
            synchronized (RailNetwork.class) {
                p = planner;
                if (p == null) {
                    java.util.concurrent.atomic.AtomicInteger id = new java.util.concurrent.atomic.AtomicInteger();
                    p = planner = java.util.concurrent.Executors.newFixedThreadPool(2, r -> {
                        Thread t = new Thread(r, "PZ-RailPlanner-" + id.incrementAndGet());
                        t.setDaemon(true);
                        t.setPriority(Thread.MIN_PRIORITY);
                        return t;
                    });
                }
            }
        }
        return p;
    }

    private static volatile java.util.concurrent.ForkJoinPool pool;

    /**
     * A pool of its own (worldgen workers are busy generating chunks), on half the cores at low priority (fewer in play, see {@link #playing}): nothing
     * waits on it any more (chunks get their track laid live once a region is known), and running it on every core
     * but one starved chunk generation and, in single player, the client's own chunk building and frames.
     */
    private static java.util.concurrent.ForkJoinPool pool() {
        java.util.concurrent.ForkJoinPool p = pool;
        if (p == null) {
            synchronized (RailNetwork.class) {
                p = pool;
                if (p == null) {
                    int n = threads();
                    java.util.concurrent.atomic.AtomicInteger id = new java.util.concurrent.atomic.AtomicInteger();
                    p = new java.util.concurrent.ForkJoinPool(n, fjp -> {
                        java.util.concurrent.ForkJoinWorkerThread t =
                                java.util.concurrent.ForkJoinPool.defaultForkJoinWorkerThreadFactory.newThread(fjp);
                        t.setName("PZ-RailSites-" + id.incrementAndGet());
                        t.setDaemon(true);
                        t.setPriority(Thread.MIN_PRIORITY);
                        return t;
                    }, null, false);
                    pool = p;
                }
            }
        }
        return p;
    }

    private static volatile boolean playing;

    /**
     * Fewer threads while somebody plays. They run at the lowest priority, but still share the cores and the memory
     * with the picture, and on the owner's six cores the background work kept the processor full for minutes (2026-12-28).
     * Making a new world, before anybody is in it, keeps them all.
     */
    static void playing(boolean now) {
        playing = now;
        java.util.concurrent.ForkJoinPool p = pool;
        if (p != null) p.setParallelism(threads());
    }

    private static int threads() {
        int cores = Runtime.getRuntime().availableProcessors();
        return Math.max(1, playing ? Math.min(2, cores / 4) : (cores - 1) / 2);
    }

    /** Runs {@code job} for 0..n-1 on the site pool and waits; results in order. */
    @SuppressWarnings("unchecked")
    private static <T> List<T> parallel(int n, java.util.function.IntFunction<T> job) {
        Object[] out = new Object[n];
        if (n == 1) {
            out[0] = job.apply(0);
        } else if (n > 1) {
            pool().submit(() -> java.util.stream.IntStream.range(0, n).parallel().forEach(i -> out[i] = job.apply(i))).join();
        }
        List<T> list = new ArrayList<>(n);
        for (Object o : out) list.add((T) o);
        return list;
    }

    /** Ground height the noise generator gives a column (no chunk needed). */
    public static int[] noiseGround(ChunkGenerator gen, LevelHeightAccessor h, RandomState rs, int x, int z) {
        int surface = com.projectzero.worldgen.GroundHeights.base(gen, x, z, Heightmap.Types.WORLD_SURFACE_WG, h, rs);
        int floor = com.projectzero.worldgen.GroundHeights.base(gen, x, z, Heightmap.Types.OCEAN_FLOOR_WG, h, rs);
        return new int[]{surface, floor};
    }
}
