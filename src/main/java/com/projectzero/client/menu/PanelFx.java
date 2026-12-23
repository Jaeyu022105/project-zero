package com.projectzero.client.menu;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.projectzero.ProjectZero;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.lwjgl.opengl.GL30;

import java.io.IOException;

import static com.projectzero.client.menu.Ease.*;

/**
 * Draws a System window as a flat picture standing in 3D space, and gives it its entrance and exit: a line
 * of light unfolds into the window while it glitches into place; on the way out it folds back into the line
 * or breaks into shards. Coordinates are GUI pixels; the depth axis points at the viewer.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PanelFx {
    private PanelFx() {}

    private static final float FOV = (float) Math.toRadians(40);
    private static ShaderInstance shader;

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ProjectZero.id("system_panel"),
                    DefaultVertexFormat.POSITION_TEX), s -> shader = s);
        } catch (IOException | RuntimeException ex) {
            ProjectZero.LOGGER.warn("System panels: could not load the panel shader; windows open without animation", ex);
        }
    }

    public static boolean ready() {
        return shader != null;
    }

    public static float seconds() {
        return (net.minecraft.Util.getMillis() % 3_600_000L) / 1000F;
    }

    // ---------------------------------------------------------------- 3D space over the GUI

    static float eyeDistance(float guiHeight) {
        return guiHeight / 2F / (float) Math.tan(FOV / 2F);
    }

    /** Perspective whose z = 0 plane matches GUI pixels exactly. Pair with {@link #end3d}. */
    static void begin3d(float w, float h) {
        float d = eyeDistance(h);
        use(new Matrix4f().perspective(FOV, w / h, 1F, 6000F).translate(0F, 0F, -d).scale(1F, -1F, 1F).translate(-w / 2F, -h / 2F, 0F));
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
    }

    /** Swaps in {@code projection} with an empty model-view matrix. */
    static void use(Matrix4f projection) {
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(projection, VertexSorting.DISTANCE_TO_ORIGIN);
        Matrix4fStack mv = RenderSystem.getModelViewStack();
        mv.pushMatrix();
        mv.identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    static void end3d() {
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    // ---------------------------------------------------------------- pictures

    static RenderTarget target(RenderTarget old, int w, int h, boolean depth) {
        if (old == null) {
            old = new com.mojang.blaze3d.pipeline.TextureTarget(w, h, depth, Minecraft.ON_OSX);
            old.setClearColor(0F, 0F, 0F, 0F);
            old.setFilterMode(GL30.GL_LINEAR);
        } else if (old.width != w || old.height != h) {
            old.resize(w, h, Minecraft.ON_OSX);
            old.setFilterMode(GL30.GL_LINEAR);
        }
        return old;
    }

    /** Copies the colours of {@code from} to {@code to} (same size) and leaves the main target bound. */
    static void copy(RenderTarget from, RenderTarget to) {
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, from.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, from.width, from.height, 0, 0, to.width, to.height,
                GL30.GL_COLOR_BUFFER_BIT, GL30.GL_NEAREST);
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        Minecraft.getInstance().getMainRenderTarget().bindWrite(false);
    }

    // ---------------------------------------------------------------- the window

    /** How a window leaves. */
    public enum Exit { LINE, SHARDS }

    /** One window's place and state for this frame. {@code open} and {@code close} run from 0 to 1. */
    static final class Pose {
        float cx, cy, w, h;
        float open = 1F, close = 0F;
        Exit exit = Exit.LINE;
        float tilt = 0F, lean = 0F;
        float time;
        boolean solid;

        float line() { return exit == Exit.LINE ? 1F : 0F; }

        /** Window-local pixels (origin in the middle) to GUI pixels. */
        Matrix4f matrix() {
            float turn = mix(tilt == 0F ? .35F : .9F, tilt, out(seg(open, .1F, .75F)));
            return new Matrix4f().translate(cx, cy, 0F).rotateX(-lean).rotateY(turn + (tilt == 0F ? 0F : sin(time * .7F) * .035F));
        }

        float scaleX() {
            return out(seg(open, 0F, .18F)) * (1F - line() * smooth(seg(close, .6F, .95F)));
        }

        float scaleY() {
            return Math.max(.004F, back(seg(open, .16F, .5F)) * (1F - line() * smooth(seg(close, .15F, .6F))));
        }

        float glitch() {
            float g = open < 1F ? (1F - seg(open, .3F, .75F)) * .16F : 0F;
            if (!solid && rnd((int) (time * 1.3F)) > .82F && time % .77F < .1F) g += .03F;
            if (close > 0F) g += .1F * sin(close * Mth_PI);
            return g;
        }

        float flash() {
            return (1F - seg(open, .3F, .75F)) * .32F + (close > 0F ? seg(close, 0F, .12F) * (1F - seg(close, .12F, .4F)) * .7F : 0F);
        }
    }

    private static final float Mth_PI = (float) Math.PI;

    /**
     * Draws the part of {@code tex} given by {@code u0..v1} (v runs up) on a rectangle of the window, in
     * window-local pixels, lifted {@code z} toward the viewer. Call inside {@link #begin3d}.
     */
    static void picture(int tex, float u0, float v0, float u1, float v1, Pose p, Matrix4f m,
                        float x, float y, float w, float h, float z, float alpha, float extraFlash) {
        if (shader == null || alpha <= 0F) return;
        float sx = p.scaleX(), sy = p.scaleY(), glitch = p.glitch();
        shader.setSampler("PanelSampler", tex);
        shader.safeGetUniform("Region").set(u0, v0, u1, v1);
        shader.safeGetUniform("PanelSize").set(w, h);
        shader.safeGetUniform("Time").set(p.time % 600F);
        shader.safeGetUniform("Glitch").set(glitch);
        shader.safeGetUniform("Split").set(glitch * .09F);
        shader.safeGetUniform("Flash").set(p.flash() + extraFlash);
        shader.safeGetUniform("Dissolve").set(p.exit == Exit.SHARDS && p.close > 0F ? mix(-.05F, 1.02F, seg(p.close, .12F, .55F)) : -1F);
        shader.safeGetUniform("Alpha").set(alpha);
        shader.safeGetUniform("Solid").set(p.solid ? 1F : 0F);
        RenderSystem.setShader(() -> shader);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        float l = x * sx, r = (x + w) * sx, t = y * sy, o = (y + h) * sy;
        b.addVertex(m, l, t, z).setUv(0F, 0F);
        b.addVertex(m, l, o, z).setUv(0F, 1F);
        b.addVertex(m, r, o, z).setUv(1F, 1F);
        b.addVertex(m, r, t, z).setUv(1F, 0F);
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.defaultBlendFunc();
    }

    /** The two bars of light the window unfolds from, and the corner brackets that snap on at the end. */
    static void lights(Pose p, Matrix4f m) {
        BufferBuilder b = quads();
        float sx = p.scaleX(), sy = p.scaleY();
        float light = p.exit == Exit.LINE && p.close > 0F ? smooth(seg(p.close, .05F, .3F)) : 1F - smooth(seg(p.open, .42F, .7F));
        if (p.close >= .95F) light *= 1F - seg(p.close, .95F, 1F);
        if (light > 0F) {
            float hw = (p.w / 2F + 15F) * sx, y = sy * (p.h / 2F + 2F);
            for (int s = -1; s <= 1; s += 2) {
                quad(b, m, -hw, s * y - 3F, hw, s * y + 3F, 1F, argb(.22F * light, 0x3FD0FF));
                quad(b, m, -hw, s * y - 1F, hw, s * y + 1F, 1F, argb(light, 0xD8F7FF));
            }
        }
        if (sy > .5F) {
            float fly = 1F - back(seg(p.open, .42F, .72F)) + (p.exit == Exit.SHARDS ? seg(p.close, 0F, .35F) * 1.5F : 0F);
            float a = seg(p.open, .42F, .55F) - seg(p.close, .1F, .4F) * 1.2F;
            if (a > 0F) for (int cx = -1; cx <= 1; cx += 2) for (int cy = -1; cy <= 1; cy += 2) {
                float x = cx * (p.w / 2F + 3F + fly * 40F), y = cy * (p.h / 2F * sy + 3F + fly * 40F);
                for (int d = 0; d < 4; d++) {
                    int c = d == 3 ? argb(a, 0xFFFFFF) : argb(a * .5F, 0x2A9FD0);
                    float z = 6F + d * 2.2F;
                    quad(b, m, Math.min(x, x - cx * 20F), y - 1F, Math.max(x, x - cx * 20F), y + 1F, z, c);
                    quad(b, m, x - 1F, Math.min(y, y - cy * 20F), x + 1F, Math.max(y, y - cy * 20F), z, c);
                }
            }
        }
        draw(b);
    }

    /** Bits of a broken window flying to a point (GUI pixels). */
    static void shards(Pose p, float toX, float toY) {
        if (p.exit != Exit.SHARDS || p.close <= 0F || p.close >= 1F) return;
        BufferBuilder b = quads();
        Matrix4f m = new Matrix4f();
        for (int i = 0; i < 520; i++) {
            float a = rnd(i), r2 = rnd(i + 999), c = rnd(i + 555);
            float start = .12F + a * .43F, k = seg(p.close, start, start + .42F);
            if (k <= 0F || k >= 1F) continue;
            float e = k * k * k, pop = sin(Math.min(1F, k * 2F) * Mth_PI / 2F) * 26F;
            float x = mix(p.cx + (r2 - .5F) * (p.w + pop * 2F), toX, e);
            float y = mix(p.cy + (c - .5F) * (p.h + pop * 2F) - sin(k * Mth_PI) * 50F * (a - .5F), toY, e);
            float s = (2.2F + a * 5F) * (1F - e * .75F) / 2F;
            m.identity().translate(x, y, 40F * sin(k * Mth_PI) * r2).rotateXYZ(k * 7F * a, k * 9F * c, k * 4F * (a - .3F));
            quad(b, m, -s, -s, s, s, 0F, argb(.9F, mixRgb(0x1FA8E6, 0xDDF6FF, c)));
        }
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        draw(b);
        RenderSystem.defaultBlendFunc();
    }

    // ---------------------------------------------------------------- small drawing helpers

    static BufferBuilder quads() {
        return Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
    }

    static void quad(BufferBuilder b, Matrix4f m, float x0, float y0, float x1, float y1, float z, int color) {
        b.addVertex(m, x0, y0, z).setColor(color);
        b.addVertex(m, x0, y1, z).setColor(color);
        b.addVertex(m, x1, y1, z).setColor(color);
        b.addVertex(m, x1, y0, z).setColor(color);
    }

    static void draw(BufferBuilder b) {
        MeshData mesh = b.build();
        if (mesh == null) return;
        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(mesh);
    }

    static int argb(float alpha, int rgb) {
        return ((int) (Math.max(0F, Math.min(1F, alpha)) * 255F) << 24) | (rgb & 0xFFFFFF);
    }

    static int mixRgb(int a, int b, float k) {
        int r = (int) mix(a >> 16 & 255, b >> 16 & 255, k), g = (int) mix(a >> 8 & 255, b >> 8 & 255, k), l = (int) mix(a & 255, b & 255, k);
        return r << 16 | g << 8 | l;
    }
}
