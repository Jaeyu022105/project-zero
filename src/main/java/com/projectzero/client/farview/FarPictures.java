package com.projectzero.client.farview;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;

import java.util.concurrent.ConcurrentHashMap;

/**
 * The blocks' own textures for the far land (DESIGN-DOCUMENT §43), 16 x 16 pixels each in one texture of 16 x 16
 * pictures. They hold only how much each pixel differs from the block's average, so that a face keeps its colour and
 * the picture can fade out with the distance. A vertex names its picture in its alpha, which leaves room for 251; what
 * comes after that stays plain.
 */
final class FarPictures {
    private FarPictures() {}

    /** Below it alpha means water and windows (FarMesher). */
    static final int FIRST = 4, PLAIN = 255;
    private static final int PIXELS = 16, SIDE = 256, LEVELS = 4;

    private static final ConcurrentHashMap<Long, Integer> INDEX = new ConcurrentHashMap<>();
    private static final byte[] DATA = new byte[SIDE * SIDE * 3];
    private static int used = FIRST, texture = -1;
    private static volatile boolean changed = true;

    static {
        java.util.Arrays.fill(DATA, (byte) 128);
    }

    /** A sprite brought to 16 x 16: red, green, blue 0 to 255 and how solid each pixel is. Its first frame, if it moves. */
    static double[][] look(TextureAtlasSprite sprite) {
        NativeImage img = sprite.contents().getOriginalImage();
        int w = sprite.contents().width(), h = sprite.contents().height();
        double[][] out = new double[PIXELS * PIXELS][4];
        for (int i = 0; i < out.length; i++) {
            int px = i % PIXELS, py = i / PIXELS;
            int x0 = px * w / PIXELS, x1 = Math.max(x0 + 1, (px + 1) * w / PIXELS), y0 = py * h / PIXELS, y1 = Math.max(y0 + 1, (py + 1) * h / PIXELS);
            double[] p = out[i];
            for (int y = y0; y < y1; y++) {
                for (int x = x0; x < x1; x++) {
                    int c = img.getPixelRGBA(x, y);
                    double a = (c >>> 24) / 255.0;
                    p[0] += (c & 255) * a;
                    p[1] += (c >> 8 & 255) * a;
                    p[2] += (c >> 16 & 255) * a;
                    p[3] += a;
                }
            }
            if (p[3] > 0) for (int k = 0; k < 3; k++) p[k] /= p[3];
            p[3] /= (x1 - x0) * (y1 - y0);
        }
        return out;
    }

    /** Keeps the picture of a block's top or side and says where. The same block has the same place for good. */
    static int index(int block, boolean top, double[][] picture) {
        synchronized (DATA) {
            int at = INDEX.computeIfAbsent((long) block << 1 | (top ? 1 : 0), k -> used < PLAIN ? used++ : PLAIN);
            if (at == PLAIN) return PLAIN;
            double[] mean = new double[3];
            for (double[] p : picture) for (int k = 0; k < 3; k++) mean[k] += p[k] / picture.length;
            for (int i = 0; i < picture.length; i++) {
                int to = ((at / 16 * PIXELS + i / PIXELS) * SIDE + at % 16 * PIXELS + i % PIXELS) * 3;
                for (int k = 0; k < 3; k++) DATA[to + k] = (byte) (int) Mth.clamp(picture[i][k] / Math.max(4, mean[k]) * 128 + 0.5, 0, 255);
            }
            changed = true;
            return at;
        }
    }

    /** On the drawing thread; brings the texture up to date first. */
    static int texture() {
        if (!changed && texture != -1) return texture;
        byte[] data;
        synchronized (DATA) {
            data = DATA.clone();
            changed = false;
        }
        if (texture == -1) {
            texture = TextureUtil.generateTextureId();
            TextureUtil.prepareImage(texture, LEVELS, SIDE, SIDE);
        }
        GlStateManager._bindTexture(texture);
        for (int level = 0, n = SIDE; level <= LEVELS; level++, n /= 2) {
            if (level > 0) data = half(data, n * 2);
            try (NativeImage img = new NativeImage(n, n, false)) {
                for (int i = 0; i < n * n; i++) {
                    img.setPixelRGBA(i % n, i / n, 0xFF000000 | (data[i * 3 + 2] & 255) << 16 | (data[i * 3 + 1] & 255) << 8 | data[i * 3] & 255);
                }
                img.upload(level, 0, 0, 0, 0, n, n, false, true, false, false);
            }
        }
        return texture;
    }

    private static byte[] half(byte[] d, int n) {
        int m = n / 2;
        byte[] out = new byte[m * m * 3];
        for (int i = 0; i < out.length; i++) {
            int c = i % 3, x = i / 3 % m * 2, y = i / 3 / m * 2, sum = 2;
            for (int k = 0; k < 4; k++) sum += d[((y + k / 2) * n + x + k % 2) * 3 + c] & 255;
            out[i] = (byte) (sum / 4);
        }
        return out;
    }
}
