package com.projectzero.worldgen.terrain;

import net.minecraft.world.level.levelgen.DensityFunction;
import org.jetbrains.annotations.Nullable;

/**
 * The shape of a great mountain range (DESIGN-DOCUMENT §36e, §45), as pure maths on one noise: long warped crests with tall
 * peaks and low passes, spurs between them, and gullies that run down every slope and branch on the way, the way water
 * cuts real mountains. Column by column, so it needs no neighbours and costs a few microseconds.
 *
 * <p>How the gullies work: the slope of the plain range is measured first. Waves are then laid across that slope, so
 * their troughs run straight downhill. Each finer set of waves follows the slope the coarser ones left, which turns it
 * into the sides of the bigger gullies, and that is what makes them branch.
 */
public final class RangeShape {
    private RangeShape() {}

    /** Where ranges may stand and how high: 0 none, 1 full height. */
    @FunctionalInterface
    public interface Mass {
        double at(int x, int z);
    }

    /**
     * @param wavelength      distance from one crest to the next, in blocks
     * @param height          about how high the tallest crests stand above the land they rise from, in blocks
     * @param foot            how much of the range's foot is sunk under the land, 0..1; more leaves wider valleys
     * @param gullyDepth      how deep the widest gullies cut, in blocks
     * @param gullyWavelength distance between the widest gullies, in blocks; the terrain grid loses anything under ~24
     * @param flank           how wide a range is from crest to foot, in wavelengths; less makes it steeper
     * @param crag            0 smooth rounded crests, 1 narrow ones that frost has broken into teeth and notches
     */
    public record Settings(double wavelength, double height, double foot, double gullyDepth, double gullyWavelength,
                           double flank, double crag) {
        public Settings(double wavelength, double height, double foot, double gullyDepth, double gullyWavelength) {
            this(wavelength, height, foot, gullyDepth, gullyWavelength, 0.34, 0.0);
        }
    }

    /** Land that knows where its gullies run, for the snow, loose rock and trees that follow them ({@link Hollows}). */
    public interface Hollowed {
        /** About -1 on the rib between two gullies, 1 in the bed of one, 0 away from the ranges. */
        double hollow(int x, int z);
    }

    private static final int STEP = 8;

    /** Height of the range above the land at a column, in blocks. Below 0 the range's foot is under the ground. */
    public static double height(DensityFunction.NoiseHolder noise, Settings s, Mass mass, int x, int z) {
        return height(noise, s, mass, x, z, null);
    }

    /** As above; {@code hollow[0]} becomes about -1 on the rib between two gullies and 1 in the bed of one. */
    public static double height(DensityFunction.NoiseHolder noise, Settings s, Mass mass, int x, int z, double @Nullable [] hollow) {
        if (hollow != null) hollow[0] = 0.0;
        double h = plain(noise, s, mass, x, z);
        if (h < -30.0) return h;
        double gx = (plain(noise, s, mass, x + STEP, z) - h) / STEP;
        double gz = (plain(noise, s, mass, x, z + STEP) - h) / STEP;
        double fade = smooth(-15.0, 60.0, h);
        if (fade <= 0.0) return h;
        double steepness = Math.sqrt(gx * gx + gz * gz);
        double amp = s.gullyDepth, wave = s.gullyWavelength, cut = 0.0;
        double[] wavesum = new double[2];
        double bed = 0.0, share = 0.0;
        for (int octave = 0; octave < 4; octave++) {
            double steep = Math.sqrt(gx * gx + gz * gz) + 1e-6;
            double across = Math.min(1.0, steep * 1.3) * 1.1 / steep;
            gully(x / wave, z / wave, -gz * across, gx * across, wavesum);
            double deep = Math.min(1.0, steep * 1.25) * amp * fade;
            cut += (wavesum[0] - 0.35) * deep;
            bed -= wavesum[0] * deep;
            share += deep;
            double side = wavesum[1] * deep * 2.0 * Math.PI / wave * 0.9;
            double nx = gx - gz * across * side, nz = gz + gx * across * side;
            gx = nx;
            gz = nz;
            amp *= 0.5 - 0.06 * s.crag;
            wave *= 0.5;
        }
        if (hollow != null && share > 1.0) hollow[0] = bed / share * smooth(0.25, 0.7, Math.min(1.0, steepness));
        return h + cut;
    }

    /** The range before water has worked on it. */
    private static double plain(DensityFunction.NoiseHolder noise, Settings s, Mass mass, int x, int z) {
        double m = mass.at(x, z);
        double sunk = -s.foot * s.height;
        return m <= 0.0 ? sunk : (crests(noise, x, z, s.wavelength, s.flank, s.crag) - s.foot) * s.height * Math.min(m, 1.5) + sunk * (1.0 - Math.min(m, 1.0));
    }

    /** 0 far from any crest to about 1 on the tallest ones. */
    private static double crests(DensityFunction.NoiseHolder noise, double x, double z, double wave, double wide, double crag) {
        double u = x / wave, v = z / wave;
        double wx = n(noise, u * 1.1, v * 1.1, 5) * 0.30 + n(noise, u * 2.9, v * 2.9, 11) * 0.08;
        double wz = n(noise, u * 1.1, v * 1.1, 17) * 0.30 + n(noise, u * 2.9, v * 2.9, 23) * 0.08;
        u += wx;
        v += wz;
        double main = 1.0 - Math.sqrt(sq(crestDistance(noise, u, v, 31, 0.2 - 0.16 * crag)) + 0.0002 + 0.0012 * crag) / wide;
        double spur = 1.0 - Math.sqrt(sq(crestDistance(noise, u * 2.6, v * 2.6, 47, 0.2 - 0.1 * crag)) + 0.0004 + 0.0030 * crag) / 0.42;
        main = Math.max(0.0, main);
        spur = Math.max(0.0, spur);
        // tall crests and low passes
        double tall = 0.5 + 0.42 * n(noise, u * 1.3, v * 1.3, 59) + 0.42 * n(noise, u * 4.3, v * 4.3, 71);
        if (crag > 0.0) {
            // frost breaks a crest into teeth and notches; none of it reaches the lower slopes
            double teeth = 1.0 - 2.0 * Math.abs(n(noise, u * 9.7, v * 9.7, 83)) + 0.5 * n(noise, u * 21.0, v * 21.0, 97);
            tall += crag * 0.20 * teeth * smooth(0.45, 0.95, main);
        }
        tall = Math.max(0.0, Math.min(1.15, tall));
        double flank = 0.5 * main + 0.5 * Math.pow(main, 2.6);    // steepens toward the crest
        return flank * (0.42 + 0.62 * tall) + 0.27 * Math.pow(spur, 1.5) * (0.25 + 0.75 * main) * (1.0 - 0.55 * main);
    }

    /** How far the nearest zero line of the noise is, in wavelengths, so every range gets flanks of the same width. */
    private static double crestDistance(DensityFunction.NoiseHolder noise, double u, double v, int channel, double flat) {
        final double e = 0.03;
        double a = n(noise, u, v, channel);
        double ax = (n(noise, u + e, v, channel) - a) / e, az = (n(noise, u, v + e, channel) - a) / e;
        return Math.abs(a) / Math.sqrt(ax * ax + az * az + flat);
    }

    /** Waves across the given direction, blended from jittered cells; out[0] the wave, out[1] its slope. */
    private static void gully(double px, double pz, double dx, double dz, double[] out) {
        int ix = (int) Math.floor(px), iz = (int) Math.floor(pz);
        double fx = px - ix, fz = pz - iz, c = 0.0, s = 0.0, weight = 0.0;
        for (int i = -1; i < 3; i++) {
            for (int j = -1; j < 3; j++) {
                int h = hash(ix + i, iz + j);
                double ox = i - fx + ((h & 255) / 255.0 - 0.5) * 0.8, oz = j - fz + ((h >> 8 & 255) / 255.0 - 0.5) * 0.8;
                double w = Math.exp(-(ox * ox + oz * oz) * 2.2);
                double phase = (ox * dx + oz * dz) * 2.0 * Math.PI;
                c += Math.cos(phase) * w;
                s += Math.sin(phase) * w;
                weight += w;
            }
        }
        out[0] = c / weight;
        out[1] = s / weight;
    }

    /** One octave of the noise, about -1..1. A channel is another, unrelated part of the same noise. */
    static double n(DensityFunction.NoiseHolder noise, double u, double v, int channel) {
        return noise.getValue(u + channel * 1031.7, 0.0, v - channel * 723.3) * 1.25;
    }

    static int hash(int x, int z) {
        int h = x * 374761393 + z * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        h = (h ^ h >>> 16) * -2048144789;
        return h ^ h >>> 15;
    }

    static double sq(double v) {
        return v * v;
    }

    static double smooth(double a, double b, double v) {
        double t = Math.max(0.0, Math.min(1.0, (v - a) / (b - a)));
        return t * t * (3.0 - 2.0 * t);
    }
}
