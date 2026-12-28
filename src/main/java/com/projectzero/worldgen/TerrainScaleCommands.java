package com.projectzero.worldgen;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.projectzero.ProjectZero;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.storage.LevelResource;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * {@code /pz terrain scale [radius] [step]}: measures the generated terrain around the caller from the noise alone
 * (no chunks are generated), so the terrain scale can be checked against the owner's reference clips with numbers:
 * height range and spread, how tall hills rise within 512-block windows, how much land sits above the tree line, and
 * how much is under water. Also writes a shaded height map PNG to {@code <world>/pz_terrain/} for review.
 */
public final class TerrainScaleCommands {
    private TerrainScaleCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz").requires(s -> s.hasPermission(2))
                .then(Commands.literal("wild").then(Commands.literal("census")
                        .executes(c -> census(c, 8000))
                        .then(Commands.argument("radius", IntegerArgumentType.integer(1000, 30000))
                                .executes(c -> census(c, IntegerArgumentType.getInteger(c, "radius"))))))
                .then(Commands.literal("terrain").then(Commands.literal("probe").executes(TerrainScaleCommands::probe))
                        .then(Commands.literal("verify").executes(TerrainScaleCommands::verify))
                        .then(Commands.literal("scale")
                        .executes(c -> run(c, 1024, 8))
                        .then(Commands.argument("radius", IntegerArgumentType.integer(64, 4096))
                                .executes(c -> run(c, IntegerArgumentType.getInteger(c, "radius"), 8))
                                .then(Commands.argument("step", IntegerArgumentType.integer(2, 64))
                                        .executes(c -> run(c, IntegerArgumentType.getInteger(c, "radius"),
                                                IntegerArgumentType.getInteger(c, "step"))))))));
    }

    /** Counts the builds of the wild and the towns around the origin, without making any chunk: {@code <world>/pz_terrain/wild_<dimension>.csv}. */
    private static int census(CommandContext<CommandSourceStack> c, int radius) {
        CommandSourceStack src = c.getSource();
        ServerLevel level = src.getLevel();
        long t0 = System.currentTimeMillis();
        java.util.concurrent.CompletableFuture.supplyAsync(() -> WildSpacing.census(level, radius), net.minecraft.Util.backgroundExecutor())
                .whenCompleteAsync((lines, error) -> {
                    if (error != null) {
                        ProjectZero.LOGGER.warn("[pz wild census] failed", error);
                        return;
                    }
                    Path file = level.getServer().getWorldPath(LevelResource.ROOT).resolve("pz_terrain").resolve("wild_" + level.dimension().location().getPath() + ".csv");
                    try {
                        Files.createDirectories(file.getParent());
                        Files.write(file, lines);
                    } catch (IOException e) {
                        ProjectZero.LOGGER.warn("[pz wild census] could not write {}", file, e);
                    }
                    long stand = lines.stream().filter(l -> l.startsWith(ProjectZero.MOD_ID) && l.endsWith(",1")).count();
                    String line = String.format("census: %d of our sites hold something within %d blocks, %d ms, %s", stand, radius, System.currentTimeMillis() - t0, file.getFileName());
                    ProjectZero.LOGGER.info("[pz wild census] {}", line);
                    src.sendSuccess(() -> Component.literal(line), false);
                }, level.getServer());
        return 1;
    }

    /**
     * Checks {@link GroundHeights} against the game's own height reader on random columns (some spread over the
     * continent, some side by side, as a town plan reads them) and reports how long each took.
     */
    private static int verify(CommandContext<CommandSourceStack> c) {
        CommandSourceStack src = c.getSource();
        ServerLevel level = src.getLevel();
        ChunkGenerator gen = level.getChunkSource().getGenerator();
        RandomState rs = level.getChunkSource().randomState();
        java.util.Random rng = new java.util.Random(level.getSeed() ^ System.nanoTime());
        Heightmap.Types[] types = {Heightmap.Types.WORLD_SURFACE_WG, Heightmap.Types.OCEAN_FLOOR_WG};
        int columns = 0, wrong = 0;
        long fast = 0, game = 0;
        for (int spot = 0; spot < 400; spot++) {
            int x0 = rng.nextInt(40001) - 20000, z0 = rng.nextInt(40001) - 20000;
            for (int i = 0; i < 12; i++, columns++) {
                int x = x0 + rng.nextInt(48), z = z0 + rng.nextInt(48);
                for (Heightmap.Types t : types) {
                    long t0 = System.nanoTime();
                    int a = GroundHeights.base(gen, x, z, t, level, rs);
                    long t1 = System.nanoTime();
                    int b = gen.getBaseHeight(x, z, t, level, rs);
                    game += System.nanoTime() - t1;
                    fast += t1 - t0;
                    if (a == b) continue;
                    if (wrong++ < 20) ProjectZero.LOGGER.warn("[pz terrain verify] {} at {}, {}: {} but the game says {}", t, x, z, a, b);
                }
            }
        }
        String line = String.format("verify: %d columns, %d heights differ, %.3f ms a column (the game's own: %.3f ms)",
                columns, wrong, fast / 1e6 / columns, game / 1e6 / columns);
        ProjectZero.LOGGER.info("[pz terrain verify] {}", line);
        src.sendSuccess(() -> Component.literal(line), false);
        return wrong == 0 ? 1 : 0;
    }

    /** Prints the noise router's climate/shape values and the terrain height at the caller's column. */
    private static int probe(CommandContext<CommandSourceStack> c) {
        CommandSourceStack src = c.getSource();
        ServerLevel level = src.getLevel();
        ChunkGenerator gen = level.getChunkSource().getGenerator();
        RandomState rs = level.getChunkSource().randomState();
        int x = (int) Math.floor(src.getPosition().x), z = (int) Math.floor(src.getPosition().z);
        var router = rs.router();
        var ctx = new net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext(x, 64, z);
        String line = String.format("probe %d %d: height %d, continents %.3f, erosion %.3f, ridges %.3f, depth@64 %.3f",
                x, z, GroundHeights.top(gen, x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, rs),
                router.continents().compute(ctx), router.erosion().compute(ctx), router.ridges().compute(ctx),
                router.depth().compute(ctx));
        StringBuilder sb = new StringBuilder(line);
        for (String id : new String[]{"river_mask", "lake_basin", "great_ranges", "rolling_hills"}) {
            var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.NOISE,
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("projectzero", id));
            try {
                sb.append(String.format(", %s %.3f", id, rs.getOrCreateNoise(key).getValue(x, 0, z)));
            } catch (RuntimeException e) {
                sb.append(", ").append(id).append(" ?");
            }
        }
        String full = sb.toString();
        ProjectZero.LOGGER.info("[pz terrain probe] {}", full);
        src.sendSuccess(() -> Component.literal(full), false);
        return 1;
    }

    private static int run(CommandContext<CommandSourceStack> c, int radius, int step) {
        CommandSourceStack src = c.getSource();
        ServerLevel level = src.getLevel();
        ChunkGenerator gen = level.getChunkSource().getGenerator();
        RandomState rs = level.getChunkSource().randomState();
        int cx = (int) Math.floor(src.getPosition().x), cz = (int) Math.floor(src.getPosition().z);
        int n = radius * 2 / step + 1;
        int[][] h = new int[n][n];
        long t0 = System.nanoTime();
        // GroundHeights keeps its state per thread, so the rows can be shared out
        java.util.stream.IntStream.range(0, n).parallel().forEach(iz -> {
            for (int ix = 0; ix < n; ix++) {
                h[iz][ix] = GroundHeights.top(gen, cx - radius + ix * step, cz - radius + iz * step,
                        Heightmap.Types.OCEAN_FLOOR_WG, level, rs);
            }
        });
        long ms = (System.nanoTime() - t0) / 1_000_000L;
        int sea = gen.getSeaLevel();

        int[] all = new int[n * n];
        int k = 0;
        double sum = 0;
        int under = 0, over150 = 0, over200 = 0, over250 = 0, over300 = 0;
        for (int[] row : h) {
            for (int v : row) {
                all[k++] = v;
                sum += v;
                if (v < sea) under++;
                if (v >= 150) over150++;
                if (v >= 200) over200++;
                if (v >= 250) over250++;
                if (v >= 300) over300++;
            }
        }
        Arrays.sort(all);
        double mean = sum / all.length;
        double var = 0;
        for (int v : all) var += (v - mean) * (v - mean);
        double sd = Math.sqrt(var / all.length);

        // Relief of land above sea level in 512-block windows (half-overlapping): typical "hill height" one sees from a hill.
        int win = Math.max(2, 512 / step), half = Math.max(1, win / 2);
        java.util.List<Integer> reliefs = new java.util.ArrayList<>();
        for (int z0 = 0; z0 + win <= n; z0 += half) {
            for (int x0 = 0; x0 + win <= n; x0 += half) {
                int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE, land = 0;
                for (int z = z0; z < z0 + win; z++) {
                    for (int x = x0; x < x0 + win; x++) {
                        int v = h[z][x];
                        if (v < sea) continue;
                        land++;
                        lo = Math.min(lo, v);
                        hi = Math.max(hi, v);
                    }
                }
                if (land > win * win * 0.8) reliefs.add(hi - lo);
            }
        }
        reliefs.sort(null);
        String relief = reliefs.isEmpty() ? "n/a (mostly water)"
                : "median " + reliefs.get(reliefs.size() / 2) + ", p90 " + reliefs.get((int) (reliefs.size() * 0.9))
                + ", max " + reliefs.get(reliefs.size() - 1) + " over " + reliefs.size() + " windows";

        double cells = all.length / 100.0;
        String report = String.format(
                "Terrain %d..%d around (%d, %d), step %d, %d samples in %d ms%n"
                        + "  height min %d, p10 %d, median %d, p90 %d, p99 %d, max %d, mean %.1f, sd %.1f (sea %d)%n"
                        + "  under water %.1f%%, >=150 %.1f%%, >=200 %.1f%%, >=250 %.1f%%, >=300 %.1f%%%n"
                        + "  land relief per 512-block window: %s",
                -radius, radius, cx, cz, step, all.length, ms,
                all[0], all[all.length / 10], all[all.length / 2], all[all.length * 9 / 10], all[all.length * 99 / 100],
                all[all.length - 1], mean, sd, sea,
                under / cells, over150 / cells, over200 / cells, over250 / cells, over300 / cells, relief);
        ProjectZero.LOGGER.info("[pz terrain scale] seed {}\n{}", level.getSeed(), report);
        for (String line : report.split("\\R")) src.sendSuccess(() -> Component.literal(line), false);

        try {
            Path dir = level.getServer().getWorldPath(LevelResource.ROOT).resolve("pz_terrain");
            Files.createDirectories(dir);
            Path out = dir.resolve("terrain_" + level.getSeed() + "_" + cx + "_" + cz + "_r" + radius + ".png");
            ImageIO.write(shade(h, sea, step), "png", out.toFile());
            src.sendSuccess(() -> Component.literal("  map: " + out.toAbsolutePath()), false);
            Path biomes = dir.resolve("biomes_" + level.getSeed() + "_" + cx + "_" + cz + "_r" + radius + ".png");
            String shares = biomeMap(level, h, cx - radius, cz - radius, step, biomes);
            src.sendSuccess(() -> Component.literal("  biomes: " + shares), false);
        } catch (IOException | RuntimeException e) {
            ProjectZero.LOGGER.warn("Could not write terrain map", e);
        }
        return 1;
    }

    /** Draws which biome lies at each sampled column (its grass colour, or a colour from its name) and lists the shares. */
    private static String biomeMap(ServerLevel level, int[][] h, int x0, int z0, int step, Path out) throws IOException {
        var source = level.getChunkSource().getGenerator().getBiomeSource();
        var sampler = level.getChunkSource().randomState().sampler();
        int n = h.length;
        BufferedImage img = new BufferedImage(n, n, BufferedImage.TYPE_INT_RGB);
        java.util.Map<String, Integer> count = new java.util.HashMap<>();
        for (int iz = 0; iz < n; iz++) {
            for (int ix = 0; ix < n; ix++) {
                var biome = source.getNoiseBiome((x0 + ix * step) >> 2, h[iz][ix] >> 2, (z0 + iz * step) >> 2, sampler);
                String name = biome.unwrapKey().map(k -> k.location().getPath()).orElse("?");
                count.merge(name, 1, Integer::sum);
                img.setRGB(ix, iz, java.awt.Color.HSBtoRGB((name.hashCode() * 0x9E3779B9 >>> 16) / 65536F,
                        0.45F + (name.hashCode() * 0x5BD1E995 >>> 30) * 0.15F, 0.55F + (name.hashCode() * 0x1B873593 >>> 30) * 0.13F));
            }
        }
        ImageIO.write(img, "png", out.toFile());
        return count.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue())
                .map(e -> String.format("%s %.1f%%", e.getKey(), 100.0 * e.getValue() / (n * n)))
                .collect(java.util.stream.Collectors.joining(", "));
    }

    /** Height colours (water, lowland greens, upland browns, rock, snow) with hill shading from the north-west. */
    private static BufferedImage shade(int[][] h, int sea, int step) {
        int n = h.length;
        BufferedImage img = new BufferedImage(n, n, BufferedImage.TYPE_INT_RGB);
        for (int z = 0; z < n; z++) {
            for (int x = 0; x < n; x++) {
                int v = h[z][x];
                int[] c;
                if (v < sea) {
                    double d = Math.min(1, (sea - v) / 40.0);
                    c = new int[]{(int) (70 - 40 * d), (int) (120 - 60 * d), (int) (190 - 60 * d)};
                } else if (v < 100) c = lerp(new int[]{88, 140, 70}, new int[]{70, 120, 55}, (v - sea) / 37.0);
                else if (v < 160) c = lerp(new int[]{70, 120, 55}, new int[]{130, 120, 80}, (v - 100) / 60.0);
                else if (v < 230) c = lerp(new int[]{130, 120, 80}, new int[]{135, 130, 125}, (v - 160) / 70.0);
                else c = lerp(new int[]{135, 130, 125}, new int[]{245, 245, 250}, Math.min(1, (v - 230) / 60.0));
                if (v >= sea && x > 0 && z > 0) {
                    double slope = ((h[z][x] - h[z - 1][x - 1]) / (double) step) * 0.9;
                    double f = Math.max(0.55, Math.min(1.35, 1.0 + slope));
                    for (int i = 0; i < 3; i++) c[i] = (int) Math.max(0, Math.min(255, c[i] * f));
                }
                img.setRGB(x, z, (c[0] << 16) | (c[1] << 8) | c[2]);
            }
        }
        return img;
    }

    private static int[] lerp(int[] a, int[] b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new int[]{(int) (a[0] + (b[0] - a[0]) * t), (int) (a[1] + (b[1] - a[1]) * t), (int) (a[2] + (b[2] - a[2]) * t)};
    }
}
