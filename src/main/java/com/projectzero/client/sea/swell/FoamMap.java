package com.projectzero.client.sea.swell;

import com.mojang.blaze3d.platform.NativeImage;
import com.projectzero.sea.swell.SeaService;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Mth;

import java.util.Arrays;

/**
 * How much foam lies on the sea round the camera (DESIGN-DOCUMENT §36l): one number for every half block, stamped by
 * hulls, wings and splashes, thinning out by itself; costs nothing while there is none. Breaking crests are the shader's. It is kept by the
 * resting place of the water, so foam rides the waves instead of sliding over them. Wraps round at its edges.
 */
public final class FoamMap {
    private FoamMap() {}

    public static final int SIZE = 512;
    public static final float BLOCKS = SIZE / 2F;
    private static final int MASK = SIZE - 1, HALF = SIZE / 2;

    private static final float[] FOAM = new float[SIZE * SIZE];
    private static DynamicTexture texture;
    private static int midX = Integer.MIN_VALUE, midZ;
    /** Ticks until the last foam there can be is gone; the picture is empty at 0. */
    private static int left;
    private static final int LONGEST = 190;
    private static final double[] REST = new double[2];

    static void clear() {
        Arrays.fill(FOAM, 0F);
        left = Math.min(left, 1);
        midX = Integer.MIN_VALUE;
    }

    /** Foam at world x, z on the sheet: {@code radius} blocks round, {@code strength} 0..1 in its middle. */
    public static void stamp(SeaService.Sea sea, double x, double z, double radius, float strength) {
        if (midX == Integer.MIN_VALUE) return;
        left = LONGEST;
        double open = sea.cover.open(x, z);
        sea.swell.height(x, z, open, REST);
        double cx = REST[0] * 2, cz = REST[1] * 2, r = Math.max(1.0, radius * 2);
        for (int tz = Mth.floor(cz - r); tz <= Mth.ceil(cz + r); tz++) {
            for (int tx = Mth.floor(cx - r); tx <= Mth.ceil(cx + r); tx++) {
                if (Math.abs(tx - midX) >= HALF || Math.abs(tz - midZ) >= HALF) continue;
                double d = Math.hypot(tx + 0.5 - cx, tz + 0.5 - cz) / r;
                if (d >= 1) continue;
                int k = (tz & MASK) * SIZE + (tx & MASK);
                float v = (float) (strength * Math.min(1, (1 - d) * 2));
                if (FOAM[k] < v) FOAM[k] = v;
            }
        }
    }

    static void tick(double camX, double camZ) {
        follow(Mth.floor(camX * 2), Mth.floor(camZ * 2));
        if (left == 0) return;
        left--;
        // strong foam breaks up quickly, the last lace lies about for a while
        for (int i = 0; i < FOAM.length; i++) {
            float f = FOAM[i];
            if (f > 0F) FOAM[i] = f < 0.012F ? 0F : f - 0.0022F - f * 0.009F;
        }
        if (left == 0) Arrays.fill(FOAM, 0F);
        upload();
    }

    private static void follow(int x, int z) {
        if (midX == Integer.MIN_VALUE || Math.abs(x - midX) >= SIZE || Math.abs(z - midZ) >= SIZE) {
            Arrays.fill(FOAM, 0F);
            midX = x;
            midZ = z;
            return;
        }
        if (left == 0) {
            midX = x;
            midZ = z;
            return;
        }
        while (midX != x) {
            int s = Integer.signum(x - midX);
            midX += s;
            int col = (s > 0 ? midX + HALF - 1 : midX - HALF) & MASK;
            for (int r = 0; r < SIZE; r++) FOAM[r * SIZE + col] = 0F;
        }
        while (midZ != z) {
            int s = Integer.signum(z - midZ);
            midZ += s;
            int row = ((s > 0 ? midZ + HALF - 1 : midZ - HALF) & MASK) * SIZE;
            Arrays.fill(FOAM, row, row + SIZE, 0F);
        }
    }

    private static void upload() {
        if (texture == null) {
            texture = new DynamicTexture(new NativeImage(NativeImage.Format.RGBA, SIZE, SIZE, true));
            SeaSheet.repeat(texture);
        }
        NativeImage img = texture.getPixels();
        if (img == null) return;
        for (int z = 0, i = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++, i++) img.setPixelRGBA(x, z, 0xFF000000 | (int) (FOAM[i] * 255F));
        }
        com.projectzero.client.water.WaterLook.upload(texture);
    }

    static int id() {
        if (texture == null) upload();
        return texture.getId();
    }
}
