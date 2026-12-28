package com.projectzero.client.water;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import net.minecraft.util.Mth;

import java.util.Random;

/**
 * The wind on water as one picture that repeats: red and green the slope along x and z, blue the height, alpha froth.
 * It is made once from waves that fit into it a whole number of times, and has smaller copies for the distance, where
 * the ripples melt into each other instead of flickering.
 */
final class Ripples {
    private Ripples() {}

    private static final int SIZE = 256, LEVELS = 6;
    private static int id;

    static int id() {
        if (id == 0) make();
        return id;
    }

    private static void make() {
        Random rnd = new Random(71);
        float[] sx = new float[SIZE * SIZE], sz = new float[SIZE * SIZE], h = new float[SIZE * SIZE];
        for (int n = 0; n < 72; n++) {
            // more long ones than short, most of them within a third of a turn of the wind
            double len = 1.5 * Math.pow(17, Math.pow(rnd.nextDouble(), 1.4)), dir = rnd.nextGaussian() * 0.85;
            int kx = (int) Math.round(Math.cos(dir) * len), kz = (int) Math.round(Math.sin(dir) * len);
            if (kx == 0 && kz == 0) continue;
            double k = Math.hypot(kx, kz), amp = Math.pow(k, -1.55), phase = rnd.nextDouble() * Math.PI * 2;
            for (int z = 0, i = 0; z < SIZE; z++) {
                for (int x = 0; x < SIZE; x++, i++) {
                    float p = (float) ((kx * x + kz * z) * 2 * Math.PI / SIZE + phase);
                    // crests a little sharper than troughs
                    float s = Mth.sin(p), c = Mth.cos(p);
                    float slope = (float) (amp * (c + 0.35F * 2 * s * c));
                    h[i] += (float) (amp * (s + 0.35F * s * s));
                    sx[i] += slope * kx;
                    sz[i] += slope * kz;
                }
            }
        }
        level(sx);
        level(sz);
        level(h);
        float[] froth = froth(rnd);
        float[][] now = {sx, sz, h, froth};
        id = TextureUtil.generateTextureId();
        TextureUtil.prepareImage(id, LEVELS - 1, SIZE, SIZE);
        for (int l = 0, size = SIZE; l < LEVELS; l++, size /= 2) {
            try (NativeImage img = new NativeImage(NativeImage.Format.RGBA, size, size, false)) {
                for (int i = 0; i < size * size; i++) {
                    img.setPixelRGBA(i % size, i / size, part(now[3][i]) << 24 | part(0.5F + now[2][i] / 6) << 16 | part(0.5F + now[1][i] / 6) << 8 | part(0.5F + now[0][i] / 6));
                }
                img.upload(l, 0, 0, 0, 0, size, size, true, false, false, false);
            }
            for (int c = 0; c < 4; c++) now[c] = half(now[c], size);
        }
        WaterLook.repeat(id);
        GlStateManager._texParameter(3553, 10241, 9987); // GL_TEXTURE_MIN_FILTER = GL_LINEAR_MIPMAP_LINEAR
        GlStateManager._texParameter(3553, 10240, 9729); // GL_TEXTURE_MAG_FILTER = GL_LINEAR
    }

    /** Mean 0, spread 1. */
    private static void level(float[] a) {
        double sum = 0, square = 0;
        for (float v : a) {
            sum += v;
            square += v * v;
        }
        double mean = sum / a.length, dev = Math.sqrt(square / a.length - mean * mean);
        for (int i = 0; i < a.length; i++) a[i] = (float) ((a[i] - mean) / dev);
    }

    /** Broken patches and streaks. Each value is as common as any other, so "over 1 - x" covers a share x of the water. */
    private static float[] froth(Random rnd) {
        float[] a = new float[SIZE * SIZE];
        float amp = 1F;
        for (int cells = 8; cells <= 128; cells *= 2, amp *= 0.62F) {
            float[] g = new float[cells * cells];
            for (int i = 0; i < g.length; i++) g[i] = rnd.nextFloat();
            for (int z = 0, i = 0; z < SIZE; z++) {
                for (int x = 0; x < SIZE; x++, i++) {
                    float u = (float) x * cells / SIZE, v = (float) z * cells / SIZE;
                    int iu = (int) u, iv = (int) v;
                    float fu = u - iu, fv = v - iv;
                    fu = fu * fu * (3 - 2 * fu);
                    fv = fv * fv * (3 - 2 * fv);
                    float n = Mth.lerp(fv, Mth.lerp(fu, g[iv * cells + iu], g[iv * cells + (iu + 1) % cells]),
                            Mth.lerp(fu, g[(iv + 1) % cells * cells + iu], g[(iv + 1) % cells * cells + (iu + 1) % cells]));
                    a[i] += amp * (1 - Math.abs(2 * n - 1));
                }
            }
        }
        Integer[] order = new Integer[a.length];
        for (int i = 0; i < order.length; i++) order[i] = i;
        java.util.Arrays.sort(order, (p, q) -> Float.compare(a[p], a[q]));
        float[] out = new float[a.length];
        for (int i = 0; i < order.length; i++) out[order[i]] = (float) i / order.length;
        return out;
    }

    private static float[] half(float[] a, int size) {
        int s = size / 2;
        float[] out = new float[s * s];
        for (int z = 0; z < s; z++) {
            for (int x = 0; x < s; x++) {
                int i = z * 2 * size + x * 2;
                out[z * s + x] = (a[i] + a[i + 1] + a[i + size] + a[i + size + 1]) / 4;
            }
        }
        return out;
    }

    private static int part(float v) { return Mth.clamp(Math.round(v * 255), 0, 255); }
}
