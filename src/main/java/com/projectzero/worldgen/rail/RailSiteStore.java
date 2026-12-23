package com.projectzero.worldgen.rail;

import com.projectzero.ProjectZero;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.LevelResource;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Keeps the rail network's town-site checks on disk, per world and continent, so they are worked out once instead of on every
 * launch (2026-12-22 profile: scoring sites, pure noise sampling, was most of the mod's own work while new land
 * loaded, and it all ran again each time the world was opened).
 *
 * <p>A site check is a pure function of the seed and the worldgen code, so a saved answer is the same answer.
 * The file carries a fingerprint of the seed, the town grids' spacing and the classes that score sites; when any
 * of them changes (a new rule, new town spacing) the file is ignored and rebuilt, never trusted stale.
 */
final class RailSiteStore {
    /** The overworld keeps the plain name; other continents add theirs. */
    private final String file;

    RailSiteStore(Continent continent) {
        this.file = continent == Continent.FIRST ? "projectzero_rail_sites.txt"
                : "projectzero_rail_sites_" + continent.number() + ".txt";
    }

    /** Classes whose rules decide a site; editing any of them throws the saved answers away. */
    private static final List<String> RULE_CLASSES = List.of(
            "com/projectzero/worldgen/rail/RailNetwork.class",
            "com/projectzero/worldgen/GroundHeights.class",
            "com/projectzero/worldgen/civ/SettlementPlanner.class",
            "com/projectzero/worldgen/civ/CivilizationStructure.class",
            "com/projectzero/worldgen/civ/CivilizationTierRegistry.class",
            "com/projectzero/worldgen/civ/CivilizationTier.class",
            "com/projectzero/worldgen/town/FrontierTownStructure.class",
            "com/projectzero/worldgen/continent/Continent.class",
            "com/projectzero/worldgen/continent/ContinentBiomeSource.class");

    private Path path;
    private String fingerprint;
    private int unsaved;

    /** Loads the saved sites into {@code into} the first time a world asks; later calls do nothing. */
    synchronized void load(ServerLevel level, String grids, Map<String, Optional<RailNetwork.Town>> into) {
        if (path != null) return;
        path = level.getServer().getWorldPath(LevelResource.ROOT).resolve("data").resolve(file);
        fingerprint = fingerprint(level.getChunkSource().getGeneratorState().getLevelSeed(), grids);
        unsaved = 0;
        if (!Files.isRegularFile(path)) return;
        try {
            List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
            if (lines.isEmpty() || !lines.get(0).equals(fingerprint)) {
                ProjectZero.LOGGER.info("Rail network: worldgen rules changed since the saved site checks; working them out again");
                return;
            }
            int n = 0;
            for (int i = 1; i < lines.size(); i++) {
                String[] p = lines.get(i).split(" ");
                if (p.length == 1) {
                    into.putIfAbsent(p[0], Optional.empty());
                } else if (p.length == 6) {
                    into.putIfAbsent(p[0], Optional.of(new RailNetwork.Town(Integer.parseInt(p[1]), Integer.parseInt(p[2]),
                            Integer.parseInt(p[3]), Integer.parseInt(p[4]), p[5])));
                } else {
                    continue;
                }
                n++;
            }
            ProjectZero.LOGGER.info("Rail network: {} saved site checks loaded", n);
        } catch (IOException | RuntimeException e) {
            ProjectZero.LOGGER.warn("Rail network: could not read {}; working sites out again", path, e);
        }
    }

    /** Notes a new answer; saves now and then so a crash keeps most of the work. */
    void noteNew(Map<String, Optional<RailNetwork.Town>> sites) {
        boolean save;
        synchronized (this) {
            save = path != null && ++unsaved >= 64;
        }
        if (save) save(sites);
    }

    synchronized void save(Map<String, Optional<RailNetwork.Town>> sites) {
        if (path == null || unsaved == 0) return;
        try {
            Files.createDirectories(path.getParent());
            Path tmp = path.resolveSibling(file + ".tmp");
            try (BufferedWriter w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                w.write(fingerprint);
                w.newLine();
                for (Map.Entry<String, Optional<RailNetwork.Town>> e : new HashMap<>(sites).entrySet()) {
                    w.write(e.getKey());
                    if (e.getValue().isPresent()) {
                        RailNetwork.Town t = e.getValue().get();
                        w.write(" " + t.tier() + " " + t.x() + " " + t.z() + " " + t.radius() + " " + t.key());
                    }
                    w.newLine();
                }
            }
            Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            unsaved = 0;
        } catch (IOException | RuntimeException e) {
            ProjectZero.LOGGER.warn("Rail network: could not save site checks to {}", path, e);
        }
    }

    /** Saves what is pending and forgets the world (server stopping). */
    synchronized void close(Map<String, Optional<RailNetwork.Town>> sites) {
        save(sites);
        path = null;
        fingerprint = null;
        unsaved = 0;
    }

    private static String fingerprint(long seed, String grids) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(Long.toString(seed).getBytes(StandardCharsets.UTF_8));
            md.update(grids.getBytes(StandardCharsets.UTF_8));
            for (String c : RULE_CLASSES) {
                try (InputStream in = RailSiteStore.class.getClassLoader().getResourceAsStream(c)) {
                    if (in == null) return "unhashed-" + System.nanoTime();   // never matches: always recompute
                    md.update(in.readAllBytes());
                }
            }
            StringBuilder b = new StringBuilder("v1-");
            for (byte x : md.digest()) b.append(String.format("%02x", x));
            return b.toString();
        } catch (Exception e) {
            return "unhashed-" + System.nanoTime();
        }
    }
}
