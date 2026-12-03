package com.projectzero.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Smooth HUD shapes (discs, rings, slanted bars, arrows, lines) drawn as plain colored triangles,
 * so circles and slants stay clean at any GUI scale instead of stair-stepping on the GUI pixel grid.
 * Each call flushes {@link GuiGraphics}' batched text and fills first, so draw order is kept.
 */
public final class HudShapes {
    private HudShapes() {}

    /** Maps a screen offset from a disc's center to a texture UV. */
    public interface UvMap {
        /** Writes {u, v} for the screen offset (sx, sy) into {@code out}. */
        void uv(float sx, float sy, float[] out);
    }

    // ---- low level ----

    private static BufferBuilder colorBuffer(GuiGraphics g) {
        g.flush();
        return Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
    }

    private static void drawColor(BufferBuilder b) {
        MeshData mesh = b.build();
        if (mesh == null) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(mesh);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void vertex(BufferBuilder b, Matrix4f m, float x, float y, int argb) {
        b.addVertex(m, x, y, 0F).setColor((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, (argb >>> 24) & 255);
    }

    private static void tri(BufferBuilder b, Matrix4f m, float x1, float y1, float x2, float y2,
                            float x3, float y3, int argb) {
        vertex(b, m, x1, y1, argb);
        vertex(b, m, x2, y2, argb);
        vertex(b, m, x3, y3, argb);
    }

    private static void quad(BufferBuilder b, Matrix4f m, float x1, float y1, float x2, float y2,
                             float x3, float y3, float x4, float y4, int argb) {
        tri(b, m, x1, y1, x2, y2, x3, y3, argb);
        tri(b, m, x1, y1, x3, y3, x4, y4, argb);
    }

    // ---- shapes ----

    /** Filled circle. */
    public static void disc(GuiGraphics g, float cx, float cy, float r, int argb) {
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = colorBuffer(g);
        int seg = segments(r);
        for (int i = 0; i < seg; i++) {
            double a0 = i * Math.PI * 2 / seg, a1 = (i + 1) * Math.PI * 2 / seg;
            tri(b, m, cx, cy, cx + (float) Math.cos(a0) * r, cy + (float) Math.sin(a0) * r,
                    cx + (float) Math.cos(a1) * r, cy + (float) Math.sin(a1) * r, argb);
        }
        drawColor(b);
    }

    /** Ring between two radii. */
    public static void ring(GuiGraphics g, float cx, float cy, float rIn, float rOut, int argb) {
        ringClipped(g, cx, cy, rIn, rOut, argb, cx, cy, Float.MAX_VALUE);
    }

    /** Ring whose segments are only drawn where they sit inside the clip circle (clipCx, clipCy, clipR). */
    public static void ringClipped(GuiGraphics g, float cx, float cy, float rIn, float rOut, int argb,
                                   float clipCx, float clipCy, float clipR) {
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = colorBuffer(g);
        int seg = segments(rOut);
        float clipSq = clipR == Float.MAX_VALUE ? Float.MAX_VALUE : clipR * clipR;
        for (int i = 0; i < seg; i++) {
            double a0 = i * Math.PI * 2 / seg, a1 = (i + 1) * Math.PI * 2 / seg;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            if (clipSq != Float.MAX_VALUE) {
                double mid = (a0 + a1) / 2;
                float mx = cx + (float) Math.cos(mid) * rOut - clipCx;
                float my = cy + (float) Math.sin(mid) * rOut - clipCy;
                if (mx * mx + my * my > clipSq) continue;
            }
            quad(b, m, cx + c0 * rIn, cy + s0 * rIn, cx + c0 * rOut, cy + s0 * rOut,
                    cx + c1 * rOut, cy + s1 * rOut, cx + c1 * rIn, cy + s1 * rIn, argb);
        }
        drawColor(b);
    }

    /**
     * Parallelogram leaning right ("/"): the top edge is shifted {@code slant} pixels right of the bottom edge.
     * (x, y) is the bottom-left corner's x and the top edge's y.
     */
    public static void slant(GuiGraphics g, float x, float y, float w, float h, float slant, int argb) {
        if (w <= 0F || h <= 0F) return;
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = colorBuffer(g);
        quad(b, m, x + slant, y, x + slant + w, y, x + w, y + h, x, y + h, argb);
        drawColor(b);
    }

    /** Straight line of the given width. */
    public static void line(GuiGraphics g, float x1, float y1, float x2, float y2, float width, int argb) {
        float dx = x2 - x1, dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 1.0E-4F) return;
        float nx = -dy / len * width / 2F, ny = dx / len * width / 2F;
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = colorBuffer(g);
        quad(b, m, x1 + nx, y1 + ny, x2 + nx, y2 + ny, x2 - nx, y2 - ny, x1 - nx, y1 - ny, argb);
        drawColor(b);
    }

    /**
     * Bold chevron arrow centered on (cx, cy), pointing along {@code angle} (radians, 0 = up, clockwise).
     * Drawn as a dark shadow, then a bright outline, then the fill, so it reads on any terrain.
     */
    public static void arrow(GuiGraphics g, float cx, float cy, float angle, float size,
                             int fill, int outline, int shadow) {
        // Unit chevron pointing up: tip, right wing, notch, left wing.
        float[] shape = {0F, -1F, 0.72F, 0.85F, 0F, 0.42F, -0.72F, 0.85F};
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = colorBuffer(g);
        if ((shadow >>> 24) != 0) chevron(b, m, shape, cx + 0.6F, cy + 0.9F, angle, size + 1.6F, shadow);
        chevron(b, m, shape, cx, cy, angle, size + 1.6F, outline);
        chevron(b, m, shape, cx, cy + 0.15F, angle, size, fill);
        drawColor(b);
    }

    private static void chevron(BufferBuilder b, Matrix4f m, float[] s, float cx, float cy, float angle,
                                float size, int argb) {
        float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
        float[] p = new float[8];
        for (int i = 0; i < 4; i++) {
            float x = s[i * 2] * size, y = s[i * 2 + 1] * size;
            p[i * 2] = cx + x * cos - y * sin;
            p[i * 2 + 1] = cy + x * sin + y * cos;
        }
        tri(b, m, p[0], p[1], p[2], p[3], p[4], p[5], argb);
        tri(b, m, p[0], p[1], p[4], p[5], p[6], p[7], argb);
    }

    /** Small filled diamond (waypoints, objectives). */
    public static void diamond(GuiGraphics g, float cx, float cy, float r, int fill, int outline) {
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = colorBuffer(g);
        float o = r + 1.2F;
        quad(b, m, cx, cy - o, cx + o, cy, cx, cy + o, cx - o, cy, outline);
        quad(b, m, cx, cy - r, cx + r, cy, cx, cy + r, cx - r, cy, fill);
        drawColor(b);
    }

    /** Small outward-pointing triangle on a map edge, for things beyond the map's range. */
    public static void edgePointer(GuiGraphics g, float x, float y, float angle, float size, int fill, int outline) {
        float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = colorBuffer(g);
        for (int layer = 0; layer < 2; layer++) {
            float s = layer == 0 ? size + 1.3F : size;
            int c = layer == 0 ? outline : fill;
            // Tip points outward along +angle (0 = right, standard atan2 angle).
            float tx = x + cos * s, ty = y + sin * s;
            float lx = x - cos * s * 0.6F - sin * s * 0.9F, ly = y - sin * s * 0.6F + cos * s * 0.9F;
            float rx = x - cos * s * 0.6F + sin * s * 0.9F, ry = y - sin * s * 0.6F - cos * s * 0.9F;
            tri(b, m, tx, ty, lx, ly, rx, ry, c);
        }
        drawColor(b);
    }

    /**
     * Textured disc: {@code texture} is sampled through {@code uvMap}, so the image can be rotated, offset or
     * scaled freely while the outline stays a perfect circle. Tinted white with the given alpha (0 to 255).
     */
    public static void texturedDisc(GuiGraphics g, ResourceLocation texture, float cx, float cy, float r,
                                    UvMap uvMap, int alpha) {
        g.flush();
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
        int seg = Math.max(48, segments(r));
        float[] uv = new float[2];
        float[] center = new float[2];
        uvMap.uv(0F, 0F, center);
        for (int i = 0; i < seg; i++) {
            double a0 = i * Math.PI * 2 / seg, a1 = (i + 1) * Math.PI * 2 / seg;
            float x0 = (float) Math.cos(a0) * r, y0 = (float) Math.sin(a0) * r;
            float x1 = (float) Math.cos(a1) * r, y1 = (float) Math.sin(a1) * r;
            b.addVertex(m, cx, cy, 0F).setUv(center[0], center[1]).setColor(255, 255, 255, alpha);
            uvMap.uv(x0, y0, uv);
            b.addVertex(m, cx + x0, cy + y0, 0F).setUv(uv[0], uv[1]).setColor(255, 255, 255, alpha);
            uvMap.uv(x1, y1, uv);
            b.addVertex(m, cx + x1, cy + y1, 0F).setUv(uv[0], uv[1]).setColor(255, 255, 255, alpha);
        }
        MeshData mesh = b.build();
        if (mesh == null) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        BufferUploader.drawWithShader(mesh);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static int segments(float r) {
        return Math.max(24, Math.min(128, Math.round(r * 1.6F)));
    }
}
