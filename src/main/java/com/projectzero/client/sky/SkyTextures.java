package com.projectzero.client.sky;

import com.mojang.blaze3d.platform.NativeImage;
import com.projectzero.ProjectZero;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Soft cloud and glow textures, drawn in code at first use so they stay smooth at any size (no pixel art to
 * match here: these are light, not blocks). The cloud atlas holds four 128-pixel cells:
 * 0 a round cauliflower puff, 1 a lumpier puff, 2 a flat ragged sheet (cloud bellies, the cloud sea),
 * 3 a wispy streak (cirrus). {@link #GLOW} is a soft round falloff for the sun halo.
 */
final class SkyTextures {
    private SkyTextures() {}

    static final ResourceLocation CLOUDS = ProjectZero.id("dynamic/sky_clouds");
    static final ResourceLocation GLOW = ProjectZero.id("dynamic/sky_glow");
    private static boolean made;

    static void ensure() {
        if (made) return;
        made = true;
        var tm = Minecraft.getInstance().getTextureManager();
        DynamicTexture clouds = new DynamicTexture(cloudAtlas());
        tm.register(CLOUDS, clouds);
        clouds.setFilter(true, false);
        DynamicTexture glow = new DynamicTexture(glow());
        tm.register(GLOW, glow);
        glow.setFilter(true, false);
    }

    /** UV of an atlas cell's corner (cells are half the atlas each way). */
    static float u0(int cell) { return (cell & 1) * 0.5F; }
    static float v0(int cell) { return (cell >> 1) * 0.5F; }

    private static NativeImage cloudAtlas() {
        int n = 128;
        NativeImage img = new NativeImage(n * 2, n * 2, true);
        for (int cell = 0; cell < 4; cell++) {
            int ox = (cell & 1) * n, oy = (cell >> 1) * n;
            for (int y = 0; y < n; y++) {
                for (int x = 0; x < n; x++) {
                    float px = (x + 0.5F) / n * 2F - 1F, py = (y + 0.5F) / n * 2F - 1F;
                    float a, v;
                    switch (cell) {
                        case 0 -> {
                            float r = Mth.sqrt(px * px + py * py);
                            float edge = r + (fbm(px * 2.6F + 3F, py * 2.6F, 4) - 0.5F) * 0.55F;
                            a = smooth(1.0F, 0.35F, edge) * (0.78F + 0.22F * fbm(px * 6F, py * 6F + 9F, 3));
                            v = 0.86F + 0.14F * fbm(px * 5F + 1F, py * 5F, 3);
                        }
                        case 1 -> {
                            float r = Mth.sqrt(px * px * 0.9F + py * py * 1.15F);
                            float edge = r + (fbm(px * 3.4F + 11F, py * 3.4F + 5F, 4) - 0.5F) * 0.8F;
                            a = smooth(1.0F, 0.3F, edge) * (0.7F + 0.3F * fbm(px * 7F + 4F, py * 7F, 3));
                            v = 0.84F + 0.16F * fbm(px * 6F, py * 6F + 2F, 3);
                        }
                        case 2 -> {
                            float r = Mth.sqrt(px * px + py * py);
                            float edge = r + (fbm(px * 2.2F + 21F, py * 2.2F + 7F, 5) - 0.5F) * 0.9F;
                            a = smooth(1.0F, 0.2F, edge) * (0.45F + 0.55F * fbm(px * 4F + 13F, py * 4F + 3F, 4));
                            v = 0.9F + 0.1F * fbm(px * 8F, py * 8F, 2);
                        }
                        default -> {
                            // Long thin streaks along x, frayed.
                            float band = (float) Math.exp(-(py * py) * 5F);
                            float streak = fbm(px * 1.2F + 31F, py * 9F, 4);
                            float ends = smooth(1.0F, 0.55F, Math.abs(px));
                            a = band * ends * Mth.clamp((streak - 0.32F) * 2.2F, 0F, 1F);
                            v = 0.95F;
                        }
                    }
                    int ai = Mth.clamp((int) (a * 255F), 0, 255), vi = Mth.clamp((int) (v * 255F), 0, 255);
                    img.setPixelRGBA(ox + x, oy + y, (ai << 24) | (vi << 16) | (vi << 8) | vi);
                }
            }
        }
        return img;
    }

    private static NativeImage glow() {
        int n = 64;
        NativeImage img = new NativeImage(n, n, true);
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                float px = (x + 0.5F) / n * 2F - 1F, py = (y + 0.5F) / n * 2F - 1F;
                float r = Math.min(1F, Mth.sqrt(px * px + py * py));
                float a = (float) (Math.pow(1F - r, 2.2) * 0.75 + Math.pow(1F - r, 7.0) * 0.25);
                int ai = Mth.clamp((int) (a * 255F), 0, 255);
                img.setPixelRGBA(x, y, (ai << 24) | 0xFFFFFF);
            }
        }
        return img;
    }

    static float smooth(float a, float b, float x) {
        float t = Mth.clamp((x - a) / (b - a), 0F, 1F);
        return t * t * (3F - 2F * t);
    }

    // ---- value noise ----

    static float hash(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (float) 0xFFFFFF;
    }

    static float noise(float x, float y) {
        int ix = Mth.floor(x), iy = Mth.floor(y);
        float fx = x - ix, fy = y - iy;
        fx = fx * fx * (3F - 2F * fx);
        fy = fy * fy * (3F - 2F * fy);
        float a = hash(ix, iy), b = hash(ix + 1, iy), c = hash(ix, iy + 1), d = hash(ix + 1, iy + 1);
        return Mth.lerp(fy, Mth.lerp(fx, a, b), Mth.lerp(fx, c, d));
    }

    /** Fractal noise in 0..1. */
    static float fbm(float x, float y, int octaves) {
        float sum = 0F, amp = 0.5F, norm = 0F;
        for (int i = 0; i < octaves; i++) {
            sum += noise(x, y) * amp;
            norm += amp;
            float nx = x * 1.97F + y * 0.31F + 17.3F;
            y = y * 1.97F - x * 0.31F + 5.1F;
            x = nx;
            amp *= 0.5F;
        }
        return sum / norm;
    }
}
