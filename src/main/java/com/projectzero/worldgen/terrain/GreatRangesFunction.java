package com.projectzero.worldgen.terrain;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * {@code projectzero:great_ranges}: mountain ranges ({@link RangeShape}) as a density function, to be added to a
 * terrain's depth. It depends on x and z only (wrap it in {@code flat_cache}) and is 0 where no range stands.
 *
 * <ul>
 *   <li>{@code noise}: one plain octave ({@code firstOctave 0, amplitudes [1]}); its name decides where the ranges run.</li>
 *   <li>{@code mass}: where ranges may stand and how high, 0..1, read every {@value #GRID} blocks and smoothed. Default 1
 *       everywhere.</li>
 *   <li>{@code blocks_per_depth}: how many blocks one unit of depth is worth in the terrain it is added to.</li>
 *   <li>{@code top}: no crest rises further than this above the land; they round off over the last quarter, so the
 *       world's ceiling never slices them flat.</li>
 *   <li>the rest: {@link RangeShape.Settings}, in blocks.</li>
 * </ul>
 */
public record GreatRangesFunction(NoiseHolder noise, DensityFunction mass, double blocksPerDepth, double wavelength,
                                  double height, double foot, double gullyDepth, double gullyWavelength,
                                  double flank, double crag, double top)
        implements DensityFunction.SimpleFunction, RangeShape.Hollowed {
    public static final KeyDispatchDataCodec<GreatRangesFunction> CODEC = KeyDispatchDataCodec.of(
            RecordCodecBuilder.<GreatRangesFunction>mapCodec(i -> i.group(
                    NoiseHolder.CODEC.fieldOf("noise").forGetter(GreatRangesFunction::noise),
                    DensityFunction.HOLDER_HELPER_CODEC.optionalFieldOf("mass", DensityFunctions.constant(1.0)).forGetter(GreatRangesFunction::mass),
                    Codec.DOUBLE.optionalFieldOf("blocks_per_depth", 173.0).forGetter(GreatRangesFunction::blocksPerDepth),
                    Codec.DOUBLE.optionalFieldOf("wavelength", 2300.0).forGetter(GreatRangesFunction::wavelength),
                    Codec.DOUBLE.optionalFieldOf("height", 600.0).forGetter(GreatRangesFunction::height),
                    Codec.DOUBLE.optionalFieldOf("foot", 0.19).forGetter(GreatRangesFunction::foot),
                    Codec.DOUBLE.optionalFieldOf("gully_depth", 74.0).forGetter(GreatRangesFunction::gullyDepth),
                    Codec.DOUBLE.optionalFieldOf("gully_wavelength", 290.0).forGetter(GreatRangesFunction::gullyWavelength),
                    Codec.DOUBLE.optionalFieldOf("flank", 0.34).forGetter(GreatRangesFunction::flank),
                    Codec.DOUBLE.optionalFieldOf("crag", 0.0).forGetter(GreatRangesFunction::crag),
                    Codec.DOUBLE.optionalFieldOf("top", 1.0E6).forGetter(GreatRangesFunction::top)
            ).apply(i, GreatRangesFunction::new)));

    private RangeShape.Settings settings() {
        return new RangeShape.Settings(wavelength, height, foot, gullyDepth, gullyWavelength, flank, crag);
    }

    // ---- where ranges may stand, without the climate's fine crumple

    /** Distance between the points the climate is read at. Finer than this it only crumples the slopes and misleads the gullies. */
    private static final int GRID = 192;
    private static final int REMEMBERED = 4096;

    /** The climate's answers at grid points, kept per thread: neighbouring columns ask for the same sixteen. */
    private static final class Points {
        final NormalNoise[] of = new NormalNoise[REMEMBERED];
        final int[] x = new int[REMEMBERED], z = new int[REMEMBERED];
        final double[] mass = new double[REMEMBERED];
        // whole columns too: a terrain's depth, factor and jaggedness each ask for the same one
        final NormalNoise[] columnOf = new NormalNoise[REMEMBERED];
        final int[] columnX = new int[REMEMBERED], columnZ = new int[REMEMBERED];
        final double[] column = new double[REMEMBERED];
    }

    private static final ThreadLocal<Points> POINTS = ThreadLocal.withInitial(Points::new);

    private double point(Points p, int gx, int gz) {
        int i = RangeShape.hash(gx, gz) & REMEMBERED - 1;
        NormalNoise world = noise.noise();
        if (p.of[i] != world || p.x[i] != gx || p.z[i] != gz) {
            p.mass[i] = mass.compute(new SinglePointContext(gx * GRID, 0, gz * GRID));
            p.x[i] = gx;
            p.z[i] = gz;
            p.of[i] = world;
        }
        return p.mass[i];
    }

    /** The mass between the grid points, as one smooth surface (a cubic B-spline). */
    private double mass(int x, int z) {
        Points p = POINTS.get();
        int gx = Math.floorDiv(x, GRID), gz = Math.floorDiv(z, GRID);
        double fx = Math.floorMod(x, GRID) / (double) GRID, fz = Math.floorMod(z, GRID) / (double) GRID, sum = 0.0;
        for (int j = -1; j <= 2; j++) {
            double row = 0.0;
            for (int i = -1; i <= 2; i++) row += point(p, gx + i, gz + j) * weight(i, fx);
            sum += row * weight(j, fz);
        }
        return sum;
    }

    private static double weight(int i, double t) {
        return switch (i) {
            case -1 -> (1 - t) * (1 - t) * (1 - t) / 6.0;
            case 0 -> (3 * t * t * t - 6 * t * t + 4) / 6.0;
            case 1 -> (-3 * t * t * t + 3 * t * t + 3 * t + 1) / 6.0;
            default -> t * t * t / 6.0;
        };
    }

    // ----

    @Override
    public double compute(FunctionContext at) {
        NormalNoise world = noise.noise();
        if (world == null) return 0.0;          // not bound to a world yet
        Points p = POINTS.get();
        int x = at.blockX(), z = at.blockZ(), i = RangeShape.hash(x, z) & REMEMBERED - 1;
        if (p.columnOf[i] != world || p.columnX[i] != x || p.columnZ[i] != z) {
            p.column[i] = column(x, z);
            p.columnX[i] = x;
            p.columnZ[i] = z;
            p.columnOf[i] = world;
        }
        return p.column[i];
    }

    private double column(int x, int z) {
        double h = RangeShape.height(noise, settings(), this::mass, x, z);
        double round = top * 0.25;
        if (h > top - round) h = top - round * Math.exp((top - round - h) / round);
        // the slope meets the land sharply, but not in one step
        return (h >= 14.0 ? h : h <= -14.0 ? 0.0 : RangeShape.sq(h + 14.0) / 56.0) / blocksPerDepth;
    }

    @Override
    public double hollow(int x, int z) {
        if (noise.noise() == null) return 0.0;
        double[] out = new double[1];
        RangeShape.height(noise, settings(), this::mass, x, z, out);
        return out[0];
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new GreatRangesFunction(visitor.visitNoise(noise), mass.mapAll(visitor), blocksPerDepth,
                wavelength, height, foot, gullyDepth, gullyWavelength, flank, crag, top));
    }

    @Override
    public double minValue() {
        return 0.0;
    }

    @Override
    public double maxValue() {
        return Math.min(top, height * 1.8 + gullyDepth * 2.0) / blocksPerDepth;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
