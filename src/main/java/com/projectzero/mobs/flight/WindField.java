package com.projectzero.mobs.flight;

import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The air the dragons fly through (owner 2026-12-19: "no wind resistance", "the way the wings and tails interact
 * with the air"). A slow prevailing wind that turns over the day, gusts that roll across the land, and choppy
 * turbulence, stronger the higher you fly and in storms. Deterministic from the game time and position, so the
 * rider's client (which moves the mount) and the server agree closely enough without syncing anything.
 */
public final class WindField {
    private WindField() {}

    /** Prevailing wind at full strength, blocks per tick of drift on an open-winged flyer. */
    public static final double BASE_DRIFT = 0.012;
    /** Extra drift in the strongest gust, blocks per tick. */
    public static final double GUST_DRIFT = 0.02;

    /** 0..~2.4: how windy it is at this height and weather (1 = a breezy clear day well above the trees). */
    public static double strength(Level level, double y) {
        double h = Mth.clamp((y - level.getSeaLevel()) / 110.0, 0.0, 1.6);
        double alt = 0.35 + 0.65 * Math.min(1.0, h) + 0.25 * Math.max(0.0, h - 1.0);
        double weather = 1.0 + level.getRainLevel(1.0F) * 0.6 + level.getThunderLevel(1.0F) * 0.9;
        return alt * weather;
    }

    /** Direction the wind blows towards (unit, horizontal), turning slowly over about ten minutes. */
    public static Vec3 direction(Level level) {
        double t = level.getGameTime() / 12000.0 * Math.PI * 2.0;
        double a = t + Math.sin(t * 0.37) * 1.3;
        return new Vec3(Math.cos(a), 0.0, Math.sin(a));
    }

    /** 0..1 gust strength rolling across the land with the wind: a gust passes every few seconds. */
    public static double gust(Level level, double x, double z, double partial) {
        double t = (level.getGameTime() + partial) * 0.045;
        Vec3 d = direction(level);
        double along = (x * d.x + z * d.z) * 0.02;
        double n = noise(along - t, (x * d.z - z * d.x) * 0.012, 3.1);
        return Mth.clamp((n - 0.42) * 2.2, 0.0, 1.0);
    }

    /** The wind's push on an open-winged flyer at this spot, blocks per tick. */
    public static Vec3 drift(Level level, Vec3 pos) {
        double s = strength(level, pos.y);
        double g = gust(level, pos.x, pos.z, 0.0);
        return direction(level).scale(s * (BASE_DRIFT + GUST_DRIFT * g));
    }

    /**
     * Turbulence felt by the body, three smooth values in -1..1 (pitch, roll, yaw bumps), choppier in gusts.
     * {@code seed} keeps two dragons flying side by side from bumping in step.
     */
    public static Vec3 turbulence(Level level, Vec3 pos, int seed, float partial) {
        double t = (level.getGameTime() + partial) * 0.11;
        double px = pos.x * 0.05, pz = pos.z * 0.05;
        double a = noise(t + px, pz, seed * 0.7 + 1.3) * 2.0 - 1.0;
        double b = noise(t * 1.3 - pz, px, seed * 0.7 + 7.9) * 2.0 - 1.0;
        double c = noise(t * 0.8 + pz, -px, seed * 0.7 + 13.1) * 2.0 - 1.0;
        return new Vec3(a, b, c);
    }

    // ---- smooth value noise
    private static double noise(double x, double y, double z) {
        int ix = Mth.floor(x), iy = Mth.floor(y), iz = Mth.floor(z);
        double fx = x - ix, fy = y - iy, fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        fz = fz * fz * (3 - 2 * fz);
        double c000 = hash(ix, iy, iz), c100 = hash(ix + 1, iy, iz), c010 = hash(ix, iy + 1, iz), c110 = hash(ix + 1, iy + 1, iz);
        double c001 = hash(ix, iy, iz + 1), c101 = hash(ix + 1, iy, iz + 1), c011 = hash(ix, iy + 1, iz + 1), c111 = hash(ix + 1, iy + 1, iz + 1);
        double x00 = Mth.lerp(fx, c000, c100), x10 = Mth.lerp(fx, c010, c110);
        double x01 = Mth.lerp(fx, c001, c101), x11 = Mth.lerp(fx, c011, c111);
        return Mth.lerp(fz, Mth.lerp(fy, x00, x10), Mth.lerp(fy, x01, x11));
    }

    private static double hash(int x, int y, int z) {
        long h = x * 374761393L + y * 668265263L + z * 2147483647L;
        h = (h ^ (h >>> 13)) * 1274126177L;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (double) 0xFFFFFF;
    }
}
