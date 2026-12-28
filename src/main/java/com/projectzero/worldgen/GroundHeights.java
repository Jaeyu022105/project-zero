package com.projectzero.worldgen;

import com.projectzero.ProjectZero;
import net.minecraft.core.QuartPos;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.SoftReference;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * The generator's ground height at a column, without a chunk: the same answer as
 * {@link ChunkGenerator#getBaseHeight}, many times faster.
 *
 * <p>Vanilla answers one column by building a whole {@link NoiseChunk}: it copies and re-links the entire terrain
 * formula, fills every noise (ore veins and deep caves too) from bedrock to the sky, then keeps one number. Our site
 * searches ask for tens of thousands of columns, and that made a new world wait two minutes for its first town and
 * railway (owner playtest 2026-12-23). Here each thread links the formula once and keeps it, works from the sky down,
 * and stops at the ground, sharing the corner values neighbouring columns have in common. The formula, the aquifer
 * and the interpolation are the game's own, so the terrain read here is exactly the terrain that generates;
 * {@code /pz terrain verify} compares the two.
 *
 * <p>Anything it doesn't recognise (another mod's generator, a changed game class) falls back to vanilla's way.
 */
public final class GroundHeights {
    private GroundHeights() {}

    private static volatile boolean broken;
    private static final ThreadLocal<SoftReference<Column>[]> PER_THREAD = ThreadLocal.withInitial(GroundHeights::slots);

    @SuppressWarnings("unchecked")
    private static SoftReference<Column>[] slots() {
        return new SoftReference[4];          // the four continents
    }

    /** Same as {@link ChunkGenerator#getFirstOccupiedHeight}: the y of the top block. */
    public static int top(ChunkGenerator gen, int x, int z, Heightmap.Types type, LevelHeightAccessor h, RandomState rs) {
        return base(gen, x, z, type, h, rs) - 1;
    }

    /** Same as {@link ChunkGenerator#getBaseHeight}: one above the top block. */
    public static int base(ChunkGenerator gen, int x, int z, Heightmap.Types type, LevelHeightAccessor h, RandomState rs) {
        boolean surface = type == Heightmap.Types.WORLD_SURFACE_WG;
        if (surface || type == Heightmap.Types.OCEAN_FLOOR_WG) {
            Column c = column(gen, h, rs);
            if (c != null) return surface ? c.surface(x, z) : c.floor(x, z);
        }
        return gen.getBaseHeight(x, z, type, h, rs);
    }

    /**
     * One above the highest solid block at a corner of the noise grid (x and z multiples of 4), or
     * {@link Integer#MIN_VALUE} where the quick way is off. Reads the corner's own values only and skips caves near the
     * surface and hill lakes, so it is several times cheaper still: for land seen from far away (DESIGN-DOCUMENT §43).
     */
    public static int corner(ChunkGenerator gen, int x, int z, LevelHeightAccessor h, RandomState rs) {
        return corner(gen, x, z, h, rs, Integer.MIN_VALUE);
    }

    /** The same when the ground close by is at {@code near}: looks there first, and so misses only what hangs high over it. */
    public static int corner(ChunkGenerator gen, int x, int z, LevelHeightAccessor h, RandomState rs, int near) {
        Column c = column(gen, h, rs);
        return c == null ? Integer.MIN_VALUE : c.corner(x, z, near);
    }

    /**
     * The ground anywhere in a noise cell, as the game blends it: one above the highest solid block below {@code high},
     * or {@code low} if there is none over that. Knows the small caves too, where they open to the sky. {@code more} is
     * what a build adds to the ground round it.
     */
    public static int between(ChunkGenerator gen, int x, int z, LevelHeightAccessor h, RandomState rs, int high, int low, @Nullable DensityFunction more) {
        Column c = column(gen, h, rs);
        return c == null ? Integer.MIN_VALUE : c.between(x, z, high, low, more);
    }

    private static @Nullable Column column(ChunkGenerator gen, LevelHeightAccessor h, RandomState rs) {
        if (broken || gen.getClass() != NoiseBasedChunkGenerator.class) return null;
        SoftReference<Column>[] slots = PER_THREAD.get();
        for (int i = 0; i < slots.length; i++) {
            Column c = slots[i] == null ? null : slots[i].get();
            if (c == null || !c.fits(rs, h)) continue;
            if (i > 0) {
                SoftReference<Column> first = slots[0];
                slots[0] = slots[i];
                slots[i] = first;
            }
            return c;
        }
        try {
            Column c = new Column(((NoiseBasedChunkGenerator) gen).generatorSettings().value(), h, rs);
            slots[3] = slots[2];
            slots[2] = slots[1];
            slots[1] = slots[0];
            slots[0] = new SoftReference<>(c);
            return c;
        } catch (ReflectiveOperationException | RuntimeException e) {
            broken = true;
            ProjectZero.LOGGER.warn("Fast ground heights are off, using the game's slower ones", e);
            return null;
        }
    }

    /** The terrain formula linked for one thread. */
    private static final class Column {
        private static final int COLUMNS = 4096;

        private final RandomState rs;
        private final NoiseSettings noise;
        private final int minHeight, maxHeight;
        private final int cellW, cellH, cells, minCell, minY, seaLevel;
        private final BlockState air = Blocks.AIR.defaultBlockState();
        private final Point point = new Point();
        /** The whole density, and the part of it that alone caps it (its other half, small caves, can only lower it). */
        private final DensityFunction density, cap;
        /** Never below the density, and far cheaper: over 0 it says nothing, at 0 or less the block is not ground. */
        private final @Nullable DensityFunction ceiling;
        private final DensityFunction preliminary;
        private final Probe probe;
        private final NoiseRouter router;
        private final Aquifer.FluidPicker fluids;
        private final boolean aquifers;
        private final Aquifer[] aquiferCache = new Aquifer[16];
        private final long[] aquiferKeys = new long[16];
        private final int[] prelimMax = new int[256];
        private final long[] prelimMaxKeys = new long[256];
        private int lastX, lastZ, lastSurface, lastFloor;
        private boolean hasLast, hasFloor;

        Column(NoiseGeneratorSettings s, LevelHeightAccessor h, RandomState rs) throws ReflectiveOperationException {
            this.rs = rs;
            this.minHeight = h.getMinBuildHeight();
            this.maxHeight = h.getMaxBuildHeight();
            this.noise = s.noiseSettings().clampToHeightAccessor(h);
            this.cellW = noise.getCellWidth();
            this.cellH = noise.getCellHeight();
            this.minY = noise.minY();
            this.minCell = Math.floorDiv(minY, cellH);
            this.cells = Math.floorDiv(noise.height(), cellH);
            this.seaLevel = s.seaLevel();
            this.aquifers = s.isAquifersEnabled();
            if (cellW != 4 || cells <= 0) throw new IllegalStateException("cell width " + cellW + ", " + cells + " cells");
            Aquifer.FluidStatus lava = new Aquifer.FluidStatus(-54, Blocks.LAVA.defaultBlockState());
            Aquifer.FluidStatus sea = new Aquifer.FluidStatus(seaLevel, s.defaultFluid());
            int lavaBelow = Math.min(-54, seaLevel);
            this.fluids = (x, y, z) -> y < lavaBelow ? lava : sea;

            Linker link = new Linker();
            NoiseRouter r = rs.router();
            DensityFunction zero = DensityFunctions.zero();
            this.density = r.finalDensity().mapAll(link);
            this.preliminary = r.initialDensityWithoutJaggedness().mapAll(link);
            this.router = new NoiseRouter(r.barrierNoise().mapAll(link), r.fluidLevelFloodednessNoise().mapAll(link),
                    r.fluidLevelSpreadNoise().mapAll(link), r.lavaNoise().mapAll(link), zero, zero, zero,
                    r.erosion().mapAll(link), r.depth().mapAll(link), zero, zero, zero, zero, zero, zero);
            if (link.failure != null) throw link.failure;
            SkyLinker sky = new SkyLinker();
            DensityFunction ceiling = r.finalDensity().mapAll(sky);
            this.ceiling = link(sky.failure == null && sky.found ? ceiling : null);
            this.cap = "MIN".equals(String.valueOf(property(density, "type")))
                    && property(density, "argument1") instanceof DensityFunction a ? a : density;
            this.probe = new Probe(new NoiseGeneratorSettings(s.noiseSettings(), s.defaultBlock(), s.defaultFluid(),
                    s.noiseRouter(), s.surfaceRule(), s.spawnTarget(), s.seaLevel(), s.disableMobGeneration(), false, false,
                    s.useLegacyRandomSource()));
            Arrays.fill(aquiferKeys, Long.MIN_VALUE);
            Arrays.fill(prelimMaxKeys, Long.MIN_VALUE);
        }

        boolean fits(RandomState rs, LevelHeightAccessor h) {
            return this.rs == rs && minHeight == h.getMinBuildHeight() && maxHeight == h.getMaxBuildHeight();
        }

        int surface(int x, int z) {
            if (!hasLast || lastX != x || lastZ != z) {
                lastX = x;
                lastZ = z;
                hasFloor = false;
                lastSurface = scan(x, z, maxCellTop(), false);
                hasLast = true;
            }
            return lastSurface;
        }

        int floor(int x, int z) {
            int s = surface(x, z);
            if (!hasFloor) {
                lastFloor = scan(x, z, s - 1, true);
                hasFloor = true;
            }
            return lastFloor;
        }

        private int maxCellTop() {
            return (minCell + cells) * cellH - 1;
        }

        /** One above the first block at or below {@code fromY} that is not air (or, for the floor, that is solid). */
        private int scan(int x, int z, int fromY, boolean solidOnly) {
            Point p = point;
            p.x = x;
            p.z = z;
            p.qx = Math.floorDiv(x, cellW);
            p.qz = Math.floorDiv(z, cellW);
            p.fx = Math.floorMod(x, cellW) / (double) cellW;
            p.fz = Math.floorMod(z, cellW) / (double) cellW;
            Aquifer aquifer = null;
            int calm = calmAbove(x, z);
            for (int y = fromY; y >= minY; y--) {
                if (ceiling != null && Math.floorMod(y, cellH) == cellH - 1 && y - cellH + 1 >= calm
                        && openSky(p, Math.floorDiv(y, cellH) - minCell)) {
                    y -= cellH - 1;
                    continue;
                }
                p.y = y;
                p.cell = Math.floorDiv(y, cellH) - minCell;
                p.fy = Math.floorMod(y, cellH) / (double) cellH;
                double d = cap.compute(p);
                if (d > 0.0) {
                    if (cap != density) d = density.compute(p);
                    if (d > 0.0) return y + 1;
                } else if (y >= calm) {
                    continue;                  // open sky: nothing but the sea's own level reaches up here
                }
                if (aquifer == null) aquifer = aquifer(x, z);
                BlockState st = aquifer.computeSubstance(p, d);
                // An aquifer wall is solid where density and pressure add up: only then the exact density matters
                if (st == null && cap != density) st = aquifer.computeSubstance(p, density.compute(p));
                if (st == null || (!solidOnly && !st.isAir())) return y + 1;
            }
            return minHeight;
        }

        private final Corner bare = new Corner();

        /** The ground at a noise corner: between two layers of the noise it runs straight. */
        int corner(int x, int z, int near) {
            int qx = Math.floorDiv(x, cellW), qz = Math.floorDiv(z, cellW);
            bare.x = qx * cellW;
            bare.z = qz * cellW;
            double above = Double.NaN;
            int from = cells;
            if (near != Integer.MIN_VALUE) {
                from = Mth.clamp(Math.floorDiv(near, cellH) - minCell + 3, 0, cells);
                // inside the hill: up to where it ends
                while (from < cells && (ceiling == null || ceilingAt(qx, qz, from))) {
                    bare.y = (from + minCell) * cellH;
                    if (cap.compute(bare) <= 0.0) break;
                    from++;
                }
            }
            for (int layer = from; layer >= 0; layer--) {
                if (ceiling != null && !ceilingAt(qx, qz, layer)) {
                    above = Double.NaN;
                    continue;
                }
                bare.y = (layer + minCell) * cellH;
                double d = cap.compute(bare);
                if (d > 0.0) {
                    if (above != above) {
                        if (layer == cells) return maxHeight;
                        bare.y += cellH;
                        above = Math.min(cap.compute(bare), 0.0);
                    }
                    return (layer + minCell) * cellH + Math.max(1, Mth.ceil(d / (d - above) * cellH));
                }
                above = d;
            }
            return minHeight;
        }

        int between(int x, int z, int high, int low, @Nullable DensityFunction more) {
            Point p = point;
            p.x = x;
            p.z = z;
            p.qx = Math.floorDiv(x, cellW);
            p.qz = Math.floorDiv(z, cellW);
            p.fx = Math.floorMod(x, cellW) / (double) cellW;
            p.fz = Math.floorMod(z, cellW) / (double) cellW;
            for (int y = Math.min(high, maxCellTop() + 1) - 1; y >= low; y--) {
                p.y = y;
                p.cell = Math.floorDiv(y, cellH) - minCell;
                p.fy = Math.floorMod(y, cellH) / (double) cellH;
                if (more != null) {
                    if (density.compute(p) + more.compute(p) > 0.0) return y + 1;
                } else if (cap.compute(p) > 0.0 && (cap == density || density.compute(p) > 0.0)) return y + 1;
            }
            return low;
        }

        /** True when no corner of the column's cell can hold ground, whatever the noise there. */
        private boolean openSky(Point p, int cell) {
            for (int i = 0; i < 4; i++) {
                int qx = p.qx + (i & 1), qz = p.qz + (i >> 1);
                if (ceilingAt(qx, qz, cell) || ceilingAt(qx, qz, cell + 1)) return false;
            }
            return true;
        }

        private final long[] ceilingKeys = new long[COLUMNS];
        /** Per corner column and layer: 0 not known, 1 may hold ground, 2 cannot. */
        private final byte[][] ceilings = new byte[COLUMNS][];
        private final Corner ceilingAt = new Corner();

        private boolean ceilingAt(int qx, int qz, int layer) {
            long k = ChunkPos.asLong(qx, qz);
            int i = slot(qx, qz, COLUMNS);
            byte[] v = ceilings[i];
            if (v == null) v = ceilings[i] = new byte[cells + 1];
            else if (ceilingKeys[i] != k) Arrays.fill(v, (byte) 0);
            ceilingKeys[i] = k;
            if (v[layer] == 0) {
                ceilingAt.x = qx * cellW;
                ceilingAt.z = qz * cellW;
                ceilingAt.y = (layer + minCell) * cellH;
                v[layer] = (byte) (ceiling.compute(ceilingAt) > 0.0 ? 1 : 2);
            }
            return v[layer] == 1;
        }

        /**
         * From this y up, every aquifer near the column is the plain sea level one (vanilla's own rule: its centre is
         * more than 20 above the rough surface there), so a block without density is air.
         */
        private int calmAbove(int x, int z) {
            if (!aquifers) return Math.max(seaLevel, minY);
            int gx = Math.floorDiv(x - 5, 16), gz = Math.floorDiv(z - 5, 16);
            long top = Math.max(Math.max(roughTop(gx, gz), roughTop(gx + 1, gz)),
                    Math.max(roughTop(gx, gz + 1), roughTop(gx + 1, gz + 1)));
            // lowest aquifer centre looked at from y is at (floor((y + 1) / 12) - 1) * 12
            long y = (Math.floorDiv(top + 20, 12L) + 2) * 12 - 1;
            return (int) Math.min(Integer.MAX_VALUE, Math.max(seaLevel, y));
        }

        /** Highest rough surface under any place an aquifer centre of this 16 x 16 grid cell can be (its first 10 blocks). */
        private int roughTop(int gx, int gz) {
            long k = ChunkPos.asLong(gx, gz);
            int i = slot(gx, gz, prelimMax.length);
            if (prelimMaxKeys[i] == k) return prelimMax[i];
            int best = Integer.MIN_VALUE;
            for (int dx = 0; dx <= 8; dx += 4) {
                for (int dz = 0; dz <= 8; dz += 4) {
                    best = Math.max(best, probe.preliminarySurfaceLevel((gx << 4) + dx, (gz << 4) + dz));
                }
            }
            prelimMaxKeys[i] = k;
            prelimMax[i] = best;
            return best;
        }

        private Aquifer aquifer(int x, int z) {
            if (!aquifers) return aquiferCache[0] != null ? aquiferCache[0] : (aquiferCache[0] = Aquifer.createDisabled(fluids));
            ChunkPos c = new ChunkPos(x >> 4, z >> 4);
            int i = slot(c.x, c.z, aquiferCache.length);
            if (aquiferCache[i] == null || aquiferKeys[i] != c.toLong()) {
                aquiferCache[i] = Aquifer.create(probe, c, router, rs.aquiferRandom(), minY, noise.height(), fluids);
                aquiferKeys[i] = c.toLong();
            }
            return aquiferCache[i];
        }

        /** The block being asked about: where it is, and where in its noise cell. */
        private static final class Point implements DensityFunction.FunctionContext {
            int x, y, z, qx, qz, cell;
            double fx, fy, fz;

            @Override public int blockX() { return x; }
            @Override public int blockY() { return y; }
            @Override public int blockZ() { return z; }
        }

        /** A corner of a noise cell. */
        private static final class Corner implements DensityFunction.FunctionContext {
            int x, y, z;

            @Override public int blockX() { return x; }
            @Override public int blockY() { return y; }
            @Override public int blockZ() { return z; }
        }

        /** Stands in for the chunk the aquifer asks for the rough surface; it never holds any noise of its own. */
        private final class Probe extends NoiseChunk {
            private final long[] keys = new long[COLUMNS];
            private final int[] levels = new int[COLUMNS];
            private final Corner at = new Corner();

            Probe(NoiseGeneratorSettings plain) {
                super(1, rs, 0, 0, noise, NoBeard.INSTANCE, plain, fluids, Blender.empty());
                Arrays.fill(keys, Long.MIN_VALUE);
            }

            @Override
            public int preliminarySurfaceLevel(int bx, int bz) {
                int qx = QuartPos.fromBlock(bx), qz = QuartPos.fromBlock(bz);
                long k = ChunkPos.asLong(qx, qz);
                int i = slot(qx, qz, keys.length);
                if (keys[i] == k) return levels[i];
                at.x = QuartPos.toBlock(qx);
                at.z = QuartPos.toBlock(qz);
                int level = Integer.MAX_VALUE;
                for (int y = minY + noise.height(); y >= minY; y -= cellH) {
                    at.y = y;
                    if (preliminary.compute(at) > 0.390625) {
                        level = y;
                        break;
                    }
                }
                keys[i] = k;
                levels[i] = level;
                return level;
            }
        }

        private enum NoBeard implements DensityFunctions.BeardifierOrMarker {
            INSTANCE;

            @Override public double compute(DensityFunction.FunctionContext c) { return 0.0; }
            @Override public double minValue() { return 0.0; }
            @Override public double maxValue() { return 0.0; }
        }

        // -------------------------------------------------------------- the formula's caches

        /** Swaps the formula's cache markers for ones that live as long as this column reader does. */
        private final class Linker implements DensityFunction.Visitor {
            private final Map<DensityFunction, DensityFunction> done = new HashMap<>();
            @Nullable ReflectiveOperationException failure;

            @Override
            public DensityFunction apply(DensityFunction f) {
                if (f instanceof Wide w) return w.inner;
                String kind = f.getClass().getSimpleName();
                if (!kind.equals("Marker") && !kind.equals("HolderHolder")) return f;
                DensityFunction known = done.get(f);
                if (known != null) return known;
                DensityFunction out = f;
                try {
                    if (kind.equals("HolderHolder")) {
                        out = (DensityFunction) ((net.minecraft.core.Holder<?>) property(f, "function")).value();
                    } else {
                        DensityFunction inner = (DensityFunction) property(f, "wrapped");
                        out = switch (String.valueOf(property(f, "type"))) {
                            case "Interpolated" -> new Interpolated(inner);
                            case "FlatCache" -> new Flat(inner);
                            case "Cache2D" -> new Last(inner, true);
                            case "CacheOnce" -> new Last(inner, false);
                            case "CacheAllInCell" -> inner;
                            default -> throw new NoSuchMethodException("unknown cache " + f);
                        };
                    }
                } catch (ReflectiveOperationException e) {
                    failure = e;
                } catch (NullPointerException | ClassCastException e) {
                    failure = new ReflectiveOperationException("unexpected terrain formula part " + kind, e);
                }
                done.put(f, out);
                return out;
            }
        }

        private @Nullable DensityFunction link(@Nullable DensityFunction f) {
            return f == null ? null : f.mapAll(new Linker());
        }

        /**
         * Rewrites the density into one that is never lower but needs no 3D noise in the open sky. The game's 3D noise
         * adds up octaves of at most 2 each, weighted to a sum of 1, so it never passes {@link #NOISE_MAX}; every step
         * after it (add, scale by a positive number, quarter the negatives) keeps the order. A minimum can only be
         * lowered by its second half (cave mouths, small caves), which is dropped, and where the formula turns to its
         * cave branch (thick ground) the answer is "may hold ground".
         */
        private static final class SkyLinker implements DensityFunction.Visitor {
            private static final double NOISE_MAX = 2.0;
            private final Map<DensityFunction, DensityFunction> done = new HashMap<>();
            @Nullable ReflectiveOperationException failure;
            boolean found;

            @Override
            public DensityFunction apply(DensityFunction f) {
                DensityFunction known = done.get(f);
                if (known != null) return known;
                DensityFunction out = f;
                try {
                    switch (f.getClass().getSimpleName()) {
                        case "BlendedNoise" -> {
                            found = true;
                            out = DensityFunctions.constant(NOISE_MAX);
                        }
                        case "HolderHolder" -> out = (DensityFunction) ((net.minecraft.core.Holder<?>) property(f, "function")).value();
                        case "Ap2" -> {
                            if ("MIN".equals(String.valueOf(property(f, "type")))) out = (DensityFunction) property(f, "argument1");
                        }
                        case "RangeChoice" -> out = new Wide(DensityFunctions.rangeChoice((DensityFunction) property(f, "input"),
                                (Double) property(f, "minInclusive"), (Double) property(f, "maxExclusive"),
                                (DensityFunction) property(f, "whenInRange"), DensityFunctions.constant(1.0e6)));
                        default -> { }
                    }
                } catch (ReflectiveOperationException e) {
                    failure = e;
                } catch (NullPointerException | ClassCastException e) {
                    failure = new ReflectiveOperationException("unexpected terrain formula part", e);
                }
                done.put(f, out);
                return out;
            }
        }

        private abstract static class Wrapped implements DensityFunction {
            final DensityFunction inner;

            Wrapped(DensityFunction inner) {
                this.inner = inner;
            }

            @Override public void fillArray(double[] out, ContextProvider p) { p.fillAllDirectly(out, this); }
            @Override public DensityFunction mapAll(Visitor v) { return v.apply(this); }
            @Override public double minValue() { return inner.minValue(); }
            @Override public double maxValue() { return inner.maxValue(); }
            @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return inner.codec(); }
        }

        /**
         * Says it may be anything. The game compares the ranges of the two halves of a minimum as it is put together, and
         * writes the whole formula to the log, half a megabyte for every thread, if they can't meet; with the caves'
         * formula replaced by a constant they can't. Gone again once the formula is linked.
         */
        private static final class Wide extends Wrapped {
            Wide(DensityFunction inner) { super(inner); }

            @Override public double compute(FunctionContext at) { return inner.compute(at); }
            @Override public DensityFunction mapAll(Visitor v) { return v.apply(new Wide(inner.mapAll(v))); }
            @Override public double minValue() { return Double.NEGATIVE_INFINITY; }
            @Override public double maxValue() { return Double.POSITIVE_INFINITY; }
        }

        /** Noise worked out at cell corners and blended between them, as the game's own chunk does. */
        private final class Interpolated extends Wrapped {
            private final long[] keys = new long[COLUMNS];
            private final double[][] values = new double[COLUMNS][];
            private final Corner at = new Corner();

            Interpolated(DensityFunction inner) {
                super(inner);
                Arrays.fill(keys, Long.MIN_VALUE);
            }

            private double[] corners(int qx, int qz) {
                long k = ChunkPos.asLong(qx, qz);
                int i = slot(qx, qz, COLUMNS);
                double[] v = values[i];
                if (v == null) v = values[i] = new double[cells + 1];
                if (keys[i] != k) {
                    keys[i] = k;
                    Arrays.fill(v, Double.NaN);
                }
                return v;
            }

            private double corner(double[] v, int qx, int qz, int layer) {
                double d = v[layer];
                if (d == d) return d;
                at.x = qx * cellW;
                at.z = qz * cellW;
                at.y = (layer + minCell) * cellH;
                return v[layer] = inner.compute(at);
            }

            // the point's cell, kept between the eight heights of one cell
            private int lx = Integer.MIN_VALUE, lz, lc;
            private double n000, n100, n010, n110, n001, n101, n011, n111;

            @Override
            public double compute(FunctionContext c) {
                if (c != point) return inner.compute(c);
                Point p = point;
                if (p.qx != lx || p.qz != lz || p.cell != lc) {
                    int x = p.qx, z = p.qz, y = p.cell;
                    double[] v00 = corners(x, z);
                    n000 = corner(v00, x, z, y);
                    n010 = corner(v00, x, z, y + 1);
                    double[] v10 = corners(x + 1, z);
                    n100 = corner(v10, x + 1, z, y);
                    n110 = corner(v10, x + 1, z, y + 1);
                    double[] v01 = corners(x, z + 1);
                    n001 = corner(v01, x, z + 1, y);
                    n011 = corner(v01, x, z + 1, y + 1);
                    double[] v11 = corners(x + 1, z + 1);
                    n101 = corner(v11, x + 1, z + 1, y);
                    n111 = corner(v11, x + 1, z + 1, y + 1);
                    lx = x;
                    lz = z;
                    lc = y;
                }
                return Mth.lerp3(p.fx, p.fy, p.fz, n000, n100, n010, n110, n001, n101, n011, n111);
            }
        }

        /** A value that only depends on x and z, kept per 4 x 4 blocks. */
        private final class Flat extends Wrapped {
            private final long[] keys = new long[COLUMNS];
            private final double[] values = new double[COLUMNS];
            private final Corner at = new Corner();

            Flat(DensityFunction inner) {
                super(inner);
                Arrays.fill(keys, Long.MIN_VALUE);
            }

            @Override
            public double compute(FunctionContext c) {
                int x = c.blockX(), z = c.blockZ();
                // off the 4-block grid only the asked column's own cell is snapped to it (as in a one-cell chunk)
                if (((x | z) & 3) != 0 && c != point) return inner.compute(c);
                int qx = x >> 2, qz = z >> 2;
                long k = ChunkPos.asLong(qx, qz);
                int i = slot(qx, qz, keys.length);
                if (keys[i] == k) return values[i];
                at.x = qx << 2;
                at.z = qz << 2;
                at.y = 0;
                double v = inner.compute(at);
                keys[i] = k;
                return values[i] = v;
            }
        }

        /** Remembers the last place asked about (the formula reads some parts several times for one block). */
        private static final class Last extends Wrapped {
            private final boolean flat;
            private int x, y, z;
            private double value;
            private boolean has;

            Last(DensityFunction inner, boolean flat) {
                super(inner);
                this.flat = flat;
            }

            @Override
            public double compute(FunctionContext c) {
                int bx = c.blockX(), by = c.blockY(), bz = c.blockZ();
                if (has && x == bx && z == bz && (flat || y == by)) return value;
                double v = inner.compute(c);
                x = bx;
                y = by;
                z = bz;
                has = true;
                return value = v;
            }
        }
    }

    /** Places in a square whose side is the root of {@code size}, a power of 4, never take each other's slot. */
    private static int slot(int x, int z, int size) {
        int half = Integer.numberOfTrailingZeros(size) / 2, side = (1 << half) - 1;
        return (x & side) << half | z & side;
    }

    /** Reads a record part of one of the game's density functions; those classes are not public to other packages. */
    private static @Nullable Object property(DensityFunction f, String name) throws ReflectiveOperationException {
        Method m;
        try {
            m = f.getClass().getMethod(name);
        } catch (NoSuchMethodException e) {
            return null;
        }
        m.setAccessible(true);
        return m.invoke(f);
    }
}
