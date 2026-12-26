package com.projectzero.sea.swell;

import net.minecraft.util.Mth;

/**
 * The shape of the sea at one moment (DESIGN-DOCUMENT §36l): a sum of long waves that lean into sharp crests (trochoid
 * or "Gerstner" waves). Pure maths, the same on both sides and, line for line, in {@code shaders/core/swell.vsh}: what a
 * hull feels is what the eye sees. The sheet always lies on or over the still water of the blocks, never under it, save
 * in a {@link Whirl}, where the blocks' water is taken out ({@link WhirlService}).
 *
 * <p>Points of the sheet are named by where they rest ("rest" x and z); the waves carry them round in circles.
 */
public final class Swell {
    /** Half heights of the waves now. */
    public final double[] amp = new double[SwellRules.WAVES];
    /** What the sheet is lifted by so that its troughs stay over the blocks, and how softly it is held there. */
    public double lift, soft;
    /** How steep the sheet is on the whole, and how many times that a crest has to be to break. */
    public double steep, breaks;
    public double time;
    /** The whirlpool in this sea; shut unless something opens it. */
    public final Whirl whirl = new Whirl();

    /** @param rough 0 fair to 1 storm; {@code share} scales the lot; {@code time} in ticks */
    public Swell set(double rough, double share, double time) {
        double power = 0, slope = 0;
        for (int i = 0; i < amp.length; i++) {
            amp[i] = Mth.lerp(rough, SwellRules.FAIR[i], SwellRules.STORM[i]) * share;
            power += amp[i] * amp[i] * 0.5;
            slope += Mth.square(amp[i] * SwellRules.PINCH * SwellRules.K[i]) * 0.5;
        }
        double rms = Math.sqrt(power);
        lift = rms * 2.1;
        soft = Math.max(1.0E-4, rms * 0.5);
        steep = Math.max(1.0E-4, Math.sqrt(slope));
        // fair weather has a white cap here and there, a storm is white all over
        breaks = Mth.lerp(rough, 2.45, 1.0) + (1 - Math.min(1, share)) * 0.4;
        this.time = time;
        return this;
    }

    public double phase(int i, double x, double z) {
        return SwellRules.K[i] * (SwellRules.DX[i] * x + SwellRules.DZ[i] * z) - SwellRules.OMEGA[i] * time;
    }

    /** Where the point that rests at x, z is now: into {@code out} its shift in x, its height over still water, its shift in z. */
    public void displace(double x, double z, double open, double[] out) {
        open *= whirl.calm(x, z);
        double sx = 0, sy = 0, sz = 0;
        for (int i = 0; i < amp.length; i++) {
            double p = phase(i, x, z), c = Math.cos(p) * amp[i] * SwellRules.PINCH;
            sy += Math.sin(p) * amp[i];
            sx += SwellRules.DX[i] * c;
            sz += SwellRules.DZ[i] * c;
        }
        out[0] = sx * open;
        out[1] = held(sy + lift) * open + whirl.dip(x, z);
        out[2] = sz * open;
    }

    /** Softly keeps a height from going under zero. */
    private double held(double y) {
        return 0.5 * (y + Math.sqrt(y * y + soft * soft));
    }

    /** Height of the sea over still water at world x, z. {@code rest} (may be null) gets the resting x and z of that spot. */
    public double height(double x, double z, double open, double[] rest) {
        if (open <= 0) {
            if (rest != null) {
                rest[0] = x;
                rest[1] = z;
            }
            return 0;
        }
        double[] d = new double[3];
        double qx = x, qz = z;
        for (int i = 0; i < 4; i++) {
            displace(qx, qz, open, d);
            qx = x - d[0];
            qz = z - d[2];
        }
        displace(qx, qz, open, d);
        if (rest != null) {
            rest[0] = qx;
            rest[1] = qz;
        }
        return d[1];
    }

    /** How hard the sea breaks at a resting place: 0 nowhere near it, 1 a crest folding over. */
    public double breaking(double qx, double qz, double open) {
        double xx = 0, zz = 0, xz = 0;
        for (int i = 0; i < amp.length; i++) {
            double s = Math.sin(phase(i, qx, qz)) * amp[i] * SwellRules.PINCH * SwellRules.K[i];
            xx += SwellRules.DX[i] * SwellRules.DX[i] * s;
            zz += SwellRules.DZ[i] * SwellRules.DZ[i] * s;
            xz += SwellRules.DX[i] * SwellRules.DZ[i] * s;
        }
        double folded = 1 - (1 - xx) * (1 - zz) + xz * xz;
        return Mth.clamp((folded / steep - breaks) / 0.9, 0, 1) * open;
    }
}
