package com.projectzero.client.menu;

import net.minecraft.util.Mth;

/** Timing curves for the System windows and the opening screens. */
final class Ease {
    private Ease() {}

    /** Where {@code t} is between {@code a} and {@code b}, 0 to 1. */
    static float seg(float t, float a, float b) {
        return Mth.clamp((t - a) / (b - a), 0F, 1F);
    }

    static float smooth(float x) {
        x = Mth.clamp(x, 0F, 1F);
        return x * x * (3F - 2F * x);
    }

    static float out(float x) {
        float k = 1F - Mth.clamp(x, 0F, 1F);
        return 1F - k * k * k;
    }

    /** Shoots a little past the end and settles back. */
    static float back(float x) {
        float k = Mth.clamp(x, 0F, 1F) - 1F;
        return 1F + 2.2F * k * k * k + 1.2F * k * k;
    }

    static float mix(float a, float b, float k) {
        return a + (b - a) * k;
    }

    static float sin(float x) {
        return (float) Math.sin(x);
    }

    static float cos(float x) {
        return (float) Math.cos(x);
    }

    /** A fixed "random" number per index, 0 to 1. */
    static float rnd(int n) {
        double s = Math.sin(n * 127.1 + 3.7) * 43758.5453;
        return (float) (s - Math.floor(s));
    }
}
