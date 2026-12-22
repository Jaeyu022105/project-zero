package com.projectzero.nature;

import java.util.Arrays;

/**
 * The motion of one rope bridge deck (DESIGN-DOCUMENT §35e): a row of columns tied to their neighbours like a
 * stretched rope, so a push at one spot runs along the deck as a wave and dies out. Each column can dip, swing sideways
 * and lean. Columns that rest on something never move. Offsets are in blocks and degrees from the resting shape.
 * Plain arrays and no Minecraft types, ticked once per game tick.
 */
public final class RopeBridgeSim {
    /** Pull toward the neighbours. Below 0.5 the wave stays stable at one step a tick. */
    public static final float TENSION = 0.34F;
    /** Pull back to rest, and the share of speed kept each tick. */
    public static final float STIFFNESS = 0.05F, KEEP = 0.90F;
    public static final float MAX_DIP = 0.20F, MAX_LIFT = 0.09F, MAX_SIDE = 0.14F, MAX_LEAN = 6F;

    private final boolean[] fixed;
    /** One row per kind of motion: dip, side, lean. */
    private final float[][] at, before, speed, push;
    private static final float[] LOW = {-MAX_DIP, -MAX_SIDE, -MAX_LEAN}, HIGH = {MAX_LIFT, MAX_SIDE, MAX_LEAN};

    public RopeBridgeSim(boolean[] fixed) {
        int n = fixed.length;
        this.fixed = fixed.clone();
        at = new float[3][n];
        before = new float[3][n];
        speed = new float[3][n];
        push = new float[3][n];
    }

    public int columns() { return fixed.length; }

    /** Takes over the motion of a deck of the same length (one of its blocks changed). */
    public void copyMotion(RopeBridgeSim o) {
        for (int k = 0; k < 3; k++) for (int i = 0; i < fixed.length; i++) {
            if (fixed[i]) continue;
            at[k][i] = o.at[k][i];
            before[k][i] = o.before[k][i];
            speed[k][i] = o.speed[k][i];
        }
    }

    /** A load at a point along the deck (in columns), shared by the two nearest columns. Lasts for one tick. */
    public void load(float where, float down, float side, float lean) {
        spread(push[0], where, -down);
        spread(push[1], where, side);
        spread(push[2], where, lean);
    }

    /** Wind on every column: a slow swing that travels along the deck. */
    public void wind(double time, float strength) {
        if (strength <= 0) return;
        for (int i = 0; i < fixed.length; i++) {
            float gust = 0.65F + 0.35F * (float) Math.sin(time * 0.013 + i * 0.05);
            push[1][i] += strength * gust * (float) Math.sin(time * 0.085 + i * 0.12);
            push[2][i] += strength * 22F * gust * (float) Math.sin(time * 0.085 + i * 0.12 - 0.7);
            push[0][i] += strength * 0.35F * gust * (float) Math.sin(time * 0.17 + i * 0.45);
        }
    }

    private void spread(float[] row, float where, float amount) {
        int i = (int) Math.floor(where);
        float f = where - i;
        if (i >= 0 && i < row.length) row[i] += amount * (1 - f);
        if (i + 1 >= 0 && i + 1 < row.length) row[i + 1] += amount * f;
    }

    public void tick() {
        int n = fixed.length;
        for (int k = 0; k < 3; k++) {
            float[] a = at[k], b = before[k], v = speed[k], p = push[k];
            System.arraycopy(a, 0, b, 0, n);
            for (int i = 0; i < n; i++) {
                if (fixed[i]) continue;
                float left = i > 0 ? b[i - 1] : 0, right = i < n - 1 ? b[i + 1] : 0;
                v[i] = (v[i] + TENSION * (left - 2 * b[i] + right) - STIFFNESS * b[i] + p[i]) * KEEP;
                a[i] = b[i] + v[i];
                if (a[i] < LOW[k] || a[i] > HIGH[k]) {
                    a[i] = Math.max(LOW[k], Math.min(HIGH[k], a[i]));
                    v[i] *= -0.2F;
                }
            }
            Arrays.fill(p, 0);
        }
    }

    public void still() {
        for (float[][] set : new float[][][]{at, before, speed, push}) for (float[] row : set) Arrays.fill(row, 0);
    }

    public float dip(int i, float partial) { return read(0, i, partial); }
    public float side(int i, float partial) { return read(1, i, partial); }
    public float lean(int i, float partial) { return read(2, i, partial); }

    /** Tilt along the deck, in blocks of height per column. */
    public float slope(int i, float partial) { return (dip(i + 1, partial) - dip(i - 1, partial)) * 0.5F; }

    /** Speed of the deck here this tick (dip, side): what shakes the ropes. */
    public float dipStep(int i) { return i < 0 || i >= fixed.length ? 0 : at[0][i] - before[0][i]; }
    public float sideStep(int i) { return i < 0 || i >= fixed.length ? 0 : at[1][i] - before[1][i]; }

    private float read(int k, int i, float partial) {
        if (i < 0 || i >= fixed.length) return 0;
        return before[k][i] + (at[k][i] - before[k][i]) * partial;
    }
}
