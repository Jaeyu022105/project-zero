package com.projectzero.client.mount;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.mobs.wyvern.WyvernRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;

/**
 * The taming meter floating over a calmed wild wyvern or drake (owner 2026-12-14: taming should be a visual,
 * not chat text). One rune pip per feeding it needs, lit amber as it eats; under them a thin band that drains
 * while the calm lasts. It fades in near the player and is gone once the beast is tamed or its calm breaks.
 */
public final class TamingMeter {
    private TamingMeter() {}

    private static final float PIP_R = 4.6F;      // outer radius of a pip, in nameplate pixels
    private static final float RING = 1.2F;       // outline width
    private static final float PIP_GAP = 3.0F;
    private static final int OUTLINE = 0x1E1410;
    private static final int LIT = 0xF0B442;
    private static final int LIT_CORE = 0xFFE7A0;
    private static final int UNLIT = 0x3A332C;
    private static final int BAND_BACK = 0x1E1410;
    private static final int BAND = 0x86D9C9;

    /** Whether a wild beast with this state shows the meter. */
    public static boolean shows(boolean tamed, int trust, int calmTicks) {
        return !tamed && (calmTicks > 0 || trust > 0);
    }

    public static void render(PoseStack ps, MultiBufferSource buffers, Entity entity, float above,
                              int trust, int required, int calmTicks, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || required <= 0) return;
        double d2 = mc.player.distanceToSqr(entity);
        if (d2 > 28.0 * 28.0) return;
        float alpha = (float) Mth.clamp((28.0 - Math.sqrt(d2)) / 6.0, 0.0, 1.0);
        if (calmTicks <= 0) alpha *= 0.55F;   // fed before, but the calm is gone: dim until subdued again
        if (alpha <= 0.02F) return;

        ps.pushPose();
        ps.translate(0.0F, above, 0.0F);
        ps.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        float s = 0.03F * Mth.clamp((float) Math.sqrt(d2) / 8.0F, 1.0F, 2.2F);   // stays readable further off
        ps.scale(s, -s, s);
        Matrix4f m = ps.last().pose();
        VertexConsumer vc = buffers.getBuffer(RenderType.textBackground());
        int light = 0xF000F0;

        int shown = Math.min(required, 12);
        float step = PIP_R * 2.0F + PIP_GAP;
        float width = shown * step - PIP_GAP;
        float x0 = -width * 0.5F + PIP_R;
        float pulse = 0.5F + 0.5F * Mth.sin((entity.tickCount + partialTick) * 0.25F);
        for (int i = 0; i < shown; i++) {
            float cx = x0 + i * step;
            boolean lit = i < trust;
            // Outline ring, then the fill (no overlap, so no depth fight).
            diamondRing(vc, m, cx, 0.0F, PIP_R, PIP_R - RING, argb(OUTLINE, alpha * 0.9F), light);
            float inner = PIP_R - RING;
            if (lit) {
                diamond(vc, m, cx, 0.0F, inner, inner * 0.45F, argb(LIT, alpha), light);
                diamond(vc, m, cx, 0.0F, inner * 0.45F, 0.0F, argb(LIT_CORE, alpha), light);
            } else {
                // The next pip to fill breathes, so the player sees what feeding does.
                float a = i == trust && calmTicks > 0 ? 0.55F + 0.35F * pulse : 0.55F;
                diamond(vc, m, cx, 0.0F, inner, 0.0F, argb(UNLIT, alpha * a), light);
            }
        }

        // Calm band.
        float frac = Mth.clamp(calmTicks / (float) WyvernRules.TAME_CALM_TICKS, 0.0F, 1.0F);
        float by = PIP_R + 3.0F, bh = 2.0F, bx0 = -width * 0.5F, bx1 = width * 0.5F;
        float split = Mth.lerp(frac, bx0, bx1);
        if (frac > 0.0F) quad(vc, m, bx0, by, split, by + bh, argb(BAND, alpha), light);
        if (frac < 1.0F) quad(vc, m, split, by, bx1, by + bh, argb(BAND_BACK, alpha * 0.7F), light);
        ps.popPose();
    }

    private static int argb(int rgb, float a) {
        return ((int) (Mth.clamp(a, 0.0F, 1.0F) * 255.0F) << 24) | (rgb & 0xFFFFFF);
    }

    /** A diamond band between radius r (outer) and r0 (inner); r0 = 0 is a solid diamond. */
    private static void diamond(VertexConsumer vc, Matrix4f m, float cx, float cy, float r, float r0, int c, int light) {
        if (r0 <= 0.0F) {
            vert4(vc, m, cx, cy - r, cx + r, cy, cx, cy + r, cx - r, cy, c, light);
        } else {
            diamondRing(vc, m, cx, cy, r, r0, c, light);
        }
    }

    private static void diamondRing(VertexConsumer vc, Matrix4f m, float cx, float cy, float r, float r0, int c, int light) {
        float[][] o = {{cx, cy - r}, {cx + r, cy}, {cx, cy + r}, {cx - r, cy}};
        float[][] in = {{cx, cy - r0}, {cx + r0, cy}, {cx, cy + r0}, {cx - r0, cy}};
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            vert4(vc, m, o[i][0], o[i][1], o[j][0], o[j][1], in[j][0], in[j][1], in[i][0], in[i][1], c, light);
        }
    }

    private static void quad(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, int c, int light) {
        vert4(vc, m, x0, y0, x1, y0, x1, y1, x0, y1, c, light);
    }

    /** One quad, both windings (seen from either side whatever the culling). */
    private static void vert4(VertexConsumer vc, Matrix4f m, float ax, float ay, float bx, float by,
                              float cx, float cy, float dx, float dy, int c, int light) {
        int a = c >>> 24, r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
        vc.addVertex(m, ax, ay, 0.0F).setColor(r, g, b, a).setLight(light);
        vc.addVertex(m, bx, by, 0.0F).setColor(r, g, b, a).setLight(light);
        vc.addVertex(m, cx, cy, 0.0F).setColor(r, g, b, a).setLight(light);
        vc.addVertex(m, dx, dy, 0.0F).setColor(r, g, b, a).setLight(light);
        vc.addVertex(m, dx, dy, 0.0F).setColor(r, g, b, a).setLight(light);
        vc.addVertex(m, cx, cy, 0.0F).setColor(r, g, b, a).setLight(light);
        vc.addVertex(m, bx, by, 0.0F).setColor(r, g, b, a).setLight(light);
        vc.addVertex(m, ax, ay, 0.0F).setColor(r, g, b, a).setLight(light);
    }
}
