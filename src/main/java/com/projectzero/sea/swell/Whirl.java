package com.projectzero.sea.swell;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A whirlpool in the moving sea (DESIGN-DOCUMENT §36o): a funnel the sheet of water sinks into, and the current that
 * runs round it and in. Pure maths, the same on both sides and, line for line, in {@code shaders/core/swell}.
 */
public final class Whirl {
    /** Half width of the flat bottom, where whatever opened it lies. */
    public static final double THROAT = 8.0;
    /** Ridges that wind down the wall, and how high they stand. */
    public static final int RIDGES = 3;
    public static final double RIDGE = 0.55;
    /** How tightly they wind. */
    public static final double WIND = 2.6;
    /** The water is taken out this far under the sheet, so that no block shows through a ridge. */
    static final double MARGIN = 0.95;

    public double x, z;
    /** Half width at the brim and depth at the bottom when it is wide open, blocks. */
    public double radius = 56, depth = 28;
    /** 0 shut to 1 wide open, now, a tick ago, and where it is going. */
    public float open, openBefore, want;
    /** What the opening changes by in a tick. */
    public float pace = 0.01F;
    /** How hard the current pulls; 1 is what a ship under full sail can just leave from half way down. */
    public float pull = 1F;
    /** How far the water has turned, radians. */
    public double turned;

    public void tick() {
        openBefore = open;
        open = open < want ? Math.min(want, open + pace) : Math.max(want, open - pace);
        turned = (turned + 0.02 + 0.05 * open) % (Math.PI * 2);
    }

    public boolean shut() { return open <= 0 && want <= 0; }

    /** 1 at the bottom to 0 at the brim, by distance from the middle. */
    public double fall(double r) {
        double s = 1 - Mth.clamp((r - THROAT) / (radius - THROAT), 0, 1);
        return s * s;
    }

    /** What the sheet of water is moved by at a place, blocks; never above 0 by more than a ridge. */
    public double dip(double px, double pz) {
        double dx = px - x, dz = pz - z, r2 = dx * dx + dz * dz;
        if (open <= 0 || r2 >= radius * radius) return 0;
        double r = Math.sqrt(r2), f = fall(r);
        double ridge = Math.sin(RIDGES * (Math.atan2(dz, dx) - turned) + WIND * RIDGES * Math.log(Math.max(r, 2)));
        return -depth * open * f + ridge * RIDGE * open * 4 * f * (1 - f);
    }

    /** What is left of the waves there: the funnel's wall is smooth. */
    public double calm(double px, double pz) {
        double dx = px - x, dz = pz - z, r2 = dx * dx + dz * dz;
        if (open <= 0 || r2 >= radius * radius) return 1;
        double s = 1 - Math.sqrt(r2) / radius;
        return 1 - Math.min(1, open * 1.5) * Math.min(1, s * 2.2) * 0.92;
    }

    /** How the water runs there, blocks a tick: round, and in. */
    public Vec3 current(double px, double pz) {
        double dx = px - x, dz = pz - z, r = Math.sqrt(dx * dx + dz * dz);
        double reach = radius * 1.15;
        if (open <= 0 || r >= reach || r < 0.5) return Vec3.ZERO;
        double s = 1 - r / reach;
        // fastest just outside the throat, and still in the very middle
        double core = Math.min(1, r / (THROAT * 1.4));
        double round = (0.10 + 0.55 * s) * core * open * Math.min(1, s * 4);
        double in = (0.03 + 0.26 * s * s) * core * open * pull * Math.min(1, s * 4);
        double ux = dx / r, uz = dz / r;
        return new Vec3(-uz * round - ux * in, 0, ux * round - uz * in);
    }
}
