package com.projectzero.client.manners;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.projectzero.ProjectZero;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.lwjgl.opengl.GL11;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Where the eyes are on a skin and what colours they have (§47), worked out from the picture itself, so it holds for
 * every townsperson and for any skin a player brings: a white pixel with a coloured one beside it, on both halves of the
 * face. A skin without such eyes (a mask, a helmet, plain dots) gets blinking only if it has a clear pair of dots, or nothing.
 */
public final class FaceMap {
    /** One eye: columns {@code x0..x1} and rows {@code y0..y1} of the 8 by 8 face, both ends included. */
    public record Eye(int x0, int x1, int y0, int y1, int iris, int irisColor, int white, int lid, boolean moves) {}

    public final List<Eye> eyes;
    /** Our own skins all have the mouth in the same place. */
    public final boolean mouth;

    private FaceMap(List<Eye> eyes, boolean mouth) {
        this.eyes = eyes;
        this.mouth = mouth;
    }

    private static final FaceMap NONE = new FaceMap(List.of(), false);
    private static final class Entry { FaceMap map; long readAt; int reads; }
    private static final Map<ResourceLocation, Entry> MAPS = new HashMap<>();

    public static void clear() { MAPS.clear(); }

    public static FaceMap of(ResourceLocation skin) {
        boolean ours = skin.getNamespace().equals(ProjectZero.MOD_ID);
        Entry e = MAPS.computeIfAbsent(skin, k -> new Entry());
        long now = net.minecraft.Util.getMillis();
        // A player's skin arrives from the network some time after the player does: look again a few times.
        if (e.map == null || !ours && e.reads < 5 && now - e.readAt > 1500L * e.reads * e.reads) {
            e.map = ours ? fromFile(skin) : fromCard(skin);
            e.readAt = now;
            e.reads++;
        }
        return e.map;
    }

    private static FaceMap fromFile(ResourceLocation skin) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(skin); NativeImage img = NativeImage.read(in)) {
            return read(img, true);
        } catch (Exception e) {
            return NONE;
        }
    }

    private static FaceMap fromCard(ResourceLocation skin) {
        AbstractTexture tex = Minecraft.getInstance().getTextureManager().getTexture(skin);
        RenderSystem.bindTexture(tex.getId());
        int w = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
        int h = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        if (w < 64 || h < 32 || w > 1024 || w % 64 != 0) return NONE;
        try (NativeImage img = new NativeImage(w, h, false)) {
            img.downloadTexture(0, false);
            return read(img, false);
        } catch (Exception e) {
            return NONE;
        }
    }

    // ---- reading; colours are 0xRRGGBB, -1 for a pixel the hat layer covers ----

    private static FaceMap read(NativeImage img, boolean ours) {
        int k = img.getWidth() / 64;
        if (k != 1 && k != 2 && k != 4 && k != 8) return NONE;
        int[][] face = new int[8][8];
        for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) {
            int c = img.getPixelRGBA((8 + x) * k + k / 2, (8 + y) * k + k / 2);       // ABGR
            int hat = img.getPixelRGBA((40 + x) * k + k / 2, (8 + y) * k + k / 2) >>> 24;
            face[y][x] = hat > 100 ? -1 : (c & 0xFF) << 16 | c & 0xFF00 | c >> 16 & 0xFF;
        }
        List<Eye> found = new ArrayList<>();
        for (int y : new int[]{4, 3, 5, 2}) {
            Eye right = eye(face, y, false), left = eye(face, y, true);
            if (right != null) found.add(right);
            if (left != null) found.add(left);
            if (!found.isEmpty()) break;
        }
        if (found.isEmpty()) dots(face, found);
        return new FaceMap(List.copyOf(found), ours && face[6][3] >= 0 && face[6][4] >= 0 && !found.isEmpty());
    }

    /** A white pixel and an iris beside it on one half of the face. */
    private static Eye eye(int[][] face, int y, boolean leftHalf) {
        int lid = skinAt(face, y, leftHalf);
        if (lid < 0) return null;
        for (int i = 0; i < 4; i++) {
            int x = leftHalf ? 7 - i : i;
            if (!white(face[y][x], lid)) continue;
            for (int d : leftHalf ? new int[]{-1, 1} : new int[]{1, -1}) {
                int ix = x + d;
                if (ix < 0 || ix > 7 || leftHalf != ix > 3) continue;
                int c = face[y][ix];
                if (c < 0 || white(c, lid) || far(c, lid) < 60) continue;
                int y1 = y, y0 = y;
                // tall eyes: the same again one row down or up
                if (y < 6 && same(face[y + 1][x], face[y][x]) && far(face[y + 1][ix], lid) > 60 && face[y + 1][ix] >= 0) y1++;
                else if (y > 2 && same(face[y - 1][x], face[y][x]) && face[y - 1][ix] >= 0 && far(face[y - 1][ix], lid) > 60) y0--;
                return new Eye(Math.min(x, ix), Math.max(x, ix), y0, y1, ix, c, face[y][x], lid, true);
            }
        }
        return null;
    }

    /** Eyes that are only a dark pixel each, mirrored. */
    private static void dots(int[][] face, List<Eye> out) {
        for (int y : new int[]{4, 3, 5}) for (int x : new int[]{2, 1}) {
            int a = face[y][x], b = face[y][7 - x], lid = skinAt(face, y, false);
            if (a < 0 || b < 0 || lid < 0 || far(a, b) > 40 || light(a) > light(lid) - 35 || far(a, lid) < 70) continue;
            if (far(face[y][3], face[y][4]) > 60) continue;
            out.add(new Eye(x, x, y, y, x, a, a, lid, false));
            out.add(new Eye(7 - x, 7 - x, y, y, 7 - x, b, b, lid, false));
            return;
        }
    }

    /** The skin beside the nose at this height, else the cheek below the eye. */
    private static int skinAt(int[][] face, int y, boolean leftHalf) {
        int nose = face[y][leftHalf ? 4 : 3];
        int cheek = y < 7 ? face[y + 1][leftHalf ? 5 : 2] : -1;
        if (nose < 0) return cheek;
        if (cheek < 0) return nose;
        // between the eyes there may be a mask or a scar: skin is the warmer one
        return warmth(nose) >= warmth(cheek) - 25 ? nose : cheek;
    }

    private static int r(int c) { return c >> 16 & 0xFF; }
    private static int g(int c) { return c >> 8 & 0xFF; }
    private static int b(int c) { return c & 0xFF; }
    private static int light(int c) { return (r(c) * 3 + g(c) * 5 + b(c) * 2) / 10; }
    private static int warmth(int c) { return r(c) - b(c); }
    private static int far(int a, int c) { return Math.abs(r(a) - r(c)) + Math.abs(g(a) - g(c)) + Math.abs(b(a) - b(c)); }
    private static boolean same(int a, int c) { return a >= 0 && far(a, c) < 45; }

    private static boolean white(int c, int lid) {
        if (c < 0) return false;
        int hi = Math.max(r(c), Math.max(g(c), b(c))), lo = Math.min(r(c), Math.min(g(c), b(c)));
        return lo > 170 && hi - lo < 45 && far(c, lid) > 50;
    }

    /** The colour a little darker or lighter. */
    public static int shade(int c, float f) {
        return Mth.clamp((int) (r(c) * f), 0, 255) << 16 | Mth.clamp((int) (g(c) * f), 0, 255) << 8 | Mth.clamp((int) (b(c) * f), 0, 255);
    }
}
