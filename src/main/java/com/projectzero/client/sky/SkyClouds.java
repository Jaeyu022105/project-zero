package com.projectzero.client.sky;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Arrays;

/**
 * Layered overworld clouds (owner, 2026-12-19: "clouds can be thick to thin and have multiple layers"),
 * replacing the vanilla box clouds. Four layers, low to high:
 * <ol>
 *   <li><b>Cloud sea</b> (about y 150-170): flat stacked sheets filling the valleys on some mornings and
 *       after rain, so the high peaks stand out of it. Drifts slowly.</li>
 *   <li><b>Cumulus</b> (base about y 360, much lower in rain): soft puffs that are thin flat wisps where the
 *       noise is weak and grow into tall towers where it is strong; in storms they reach 150 blocks tall.
 *       Each cell has a flat darker belly so they read as solid from below.</li>
 *   <li><b>Altocumulus</b> (about y 340): thin patchy flakes, more on unsettled days.</li>
 *   <li><b>Cirrus</b> (about y 430): long faint streaks along the wind that catch the dawn and dusk colour.</li>
 * </ol>
 * In rain and storms a grey deck of flat sheets closes the sky at the cumulus base, so the sky reads as
 * overcast with towers hanging under and rising out of it.
 * Puffs are camera-facing sprites shaded per vertex: the side toward the sun or moon and the tops are lit,
 * the bellies take {@link SkyState#SHADE}, and thin edges glow when you look toward the light. Far clouds
 * melt into the fog colour, near ones fade so the camera can fly through them. Everything is sorted back to
 * front and drawn in one batch. FAST clouds draw fewer, simpler puffs; OFF draws none.
 */
public final class SkyClouds {
    private SkyClouds() {}

    private static final int BILLBOARD = 0, FLAT = 1, STREAK = 2;
    private static final float DECK_CELL = 56F, CU_CELL = 40F, SEA_CELL = 48F, ALTO_CELL = 64F, CI_CELL = 150F;
    private static final float ALTO_Y = 490F, CI_Y = 580F;

    // Struct-of-arrays draw list.
    private static int count;
    private static float[] px = new float[4096], py = new float[4096], pz = new float[4096];
    private static float[] size = new float[4096], size2 = new float[4096], alpha = new float[4096], lift = new float[4096], rot = new float[4096];
    private static byte[] kind = new byte[4096], tex = new byte[4096];
    private static long[] order = new long[4096];

    private static final float[] GLOW = new float[3];
    private static final Vector3f AU = new Vector3f(), AV = new Vector3f(), TMP = new Vector3f();

    // ---- the cloud fields (shared with the in-cloud fog test) ----

    /** Noise level above which a share {@code cover} of the sky is cloud (the fractal noise sits near 0.5 ± 0.11). */
    private static float threshold(float cover) {
        return 0.5F + (0.5F - cover) * 0.42F;
    }

    /** Cumulus density 0..1 at cloud-space (x, z). */
    static float cumulusDensity(float x, float z) {
        float e = SkyState.evolve;
        float n = SkyTextures.fbm(x / 560F + e * 0.9F, z / 560F - e * 0.6F, 4);
        float detail = SkyTextures.fbm(x / 150F - e * 2F, z / 150F + 7F, 2);
        n = n * 0.82F + detail * 0.18F;
        return Mth.clamp((n - threshold(SkyState.coverage)) / 0.16F, 0F, 1F);
    }

    /** How tall cumulus grow here, in blocks: thin sheets in some regions, towers in others. */
    static float cumulusHeight(float x, float z, float d) {
        float tall = SkyTextures.fbm(x / 1500F + 40F, z / 1500F - SkyState.evolve * 0.3F, 2);
        float k = SkyTextures.smooth(0.33F, 0.72F, tall);
        return SkyState.cloudThickness * d * (0.22F + 1.15F * k);
    }

    static float seaDensity(float x, float z) {
        float n = SkyTextures.fbm(x / 420F + 300F, z / 420F + SkyState.evolve * 0.5F, 4);
        return Mth.clamp((n - 0.42F) / 0.2F, 0F, 1F) * SkyState.seaStrength;
    }

    static float altoDensity(float x, float z) {
        float cov = 0.18F + 0.22F * (0.5F + 0.5F * (float) Math.sin(SkyState.evolve * 0.9 + 0.7)) + SkyState.rain * 0.25F;
        float n = SkyTextures.fbm(x / 320F + 90F, z / 320F - SkyState.evolve, 3) * 0.7F
                + SkyTextures.fbm(x / 70F, z / 70F + 33F, 2) * 0.3F;
        return Mth.clamp((n - threshold(cov)) / 0.12F, 0F, 1F);
    }

    static float cirrusDensity(float x, float z) {
        float cov = 0.3F + 0.25F * (0.5F + 0.5F * (float) Math.sin(SkyState.evolve * 0.61 + 2.2)) - SkyState.thunder * 0.3F;
        float n = SkyTextures.fbm(x / 900F - 70F, z / 900F + SkyState.evolve * 0.4F, 3);
        return Mth.clamp((n - threshold(cov)) / 0.15F, 0F, 1F);
    }

    /** How deep in cloud a point is (0..1), for the white-out fog when you fly through one. */
    static float densityAt(double x, double y, double z) {
        float best = 0F;
        float cx = (float) (x - SkyState.windOffX), cz = (float) (z - SkyState.windOffZ);
        float d = cumulusDensity(cx, cz);
        if (d > 0.05F) {
            float base = SkyState.cloudBase, top = base + cumulusHeight(cx, cz, d) + 10F * d;
            if (y > base - 4 && y < top) {
                float edge = (float) Math.min(y - (base - 4), top - y) / 8F;
                best = Math.max(best, d * Mth.clamp(edge, 0F, 1F));
            }
        }
        float wet = Math.max(SkyState.rain, SkyState.thunder);
        if (wet > 0.05F && y > SkyState.cloudBase && y < SkyState.cloudBase + 12F) best = Math.max(best, wet * 0.8F);
        float sx = (float) (x - SkyState.windOffX * 0.4), sz = (float) (z - SkyState.windOffZ * 0.4);
        float s = seaDensity(sx, sz);
        if (s > 0.05F && y < SkyState.seaY + 2 && y > SkyState.seaY - 26) {
            best = Math.max(best, s * Mth.clamp((float) (SkyState.seaY + 2 - y) / 6F, 0F, 1F));
        }
        return Mth.clamp(best * 1.3F, 0F, 1F) * (1F - CloudMarks.openAt(x, y, z));
    }

    // ---- drawing ----

    /** Called from {@link OverworldSkyEffects#renderClouds}; false lets vanilla draw its own. */
    public static boolean render(ClientLevel level, float partial, double camX, double camY, double camZ, Matrix4f view) {
        if (!SkyState.cloudsOn(level)) return false;
        Minecraft mc = Minecraft.getInstance();
        CloudStatus status = mc.options.getCloudsType();
        if (status == CloudStatus.OFF) return true;
        boolean fancy = status == CloudStatus.FANCY;
        Camera camera = mc.gameRenderer.getMainCamera();
        SkyState.update(level, partial, camera.getPosition());

        float chunks = mc.options.getEffectiveRenderDistance();
        float range = Mth.clamp(chunks * 16F * 2.6F, 320F, 960F) * (fancy ? 1F : 0.7F);
        float far = Math.max(chunks * 64F * 0.9F, 200F);
        count = 0;

        buildSea(camX, camZ, range, fancy);
        buildDeck(camX, camZ, range, fancy);
        buildCumulus(camX, camZ, range, fancy);
        buildAlto(camX, camZ, range * 1.2F, fancy);
        buildCirrus(camX, camZ, range * 1.6F);
        if (count == 0) return true;

        // Back to front.
        for (int i = 0; i < count; i++) {
            float dx = px[i] - (float) camX, dy = py[i] - (float) camY, dz = pz[i] - (float) camZ;
            float d2 = dx * dx + dy * dy + dz * dz;
            order[i] = ((long) Float.floatToIntBits(d2) << 32) | i;
        }
        Arrays.sort(order, 0, count);

        SkyTextures.ensure();
        net.minecraft.client.renderer.FogRenderer.levelFogColor();
        float[] fog = RenderSystem.getShaderFogColor();
        float fogR = fog[0], fogG = fog[1], fogB = fog[2];
        Vector3f left = camera.getLeftVector(), up = camera.getUpVector(), look = camera.getLookVector();

        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int o = count - 1; o >= 0; o--) {
            int i = (int) order[o];
            float rx = px[i] - (float) camX, ry = py[i] - (float) camY, rz = pz[i] - (float) camZ;
            float dist = Mth.sqrt(rx * rx + ry * ry + rz * rz);
            float s = size[i], s2 = size2[i];
            if (rx * look.x + ry * look.y + rz * look.z < -s * 1.5F) continue;   // behind the camera
            float horiz = Mth.sqrt(rx * rx + rz * rz);
            float a = alpha[i];
            float lim = kind[i] == STREAK ? range * 1.6F : kind[i] == FLAT && py[i] > ALTO_Y - 20 ? range * 1.2F : range;
            a *= 1F - SkyTextures.smooth(lim * 0.72F, lim, horiz);
            a *= SkyTextures.smooth(s * 0.25F, s * 1.4F, dist);
            a *= 1F - CloudMarks.openAt(px[i], py[i], pz[i]);
            if (a < 0.01F) continue;
            float haze = SkyTextures.smooth(lim * 0.2F, lim * 1.05F, horiz) * 0.88F;
            // Beyond the far clip plane: pull in along the view ray and shrink to match, like a sky dome.
            if (dist > far) {
                float k = far / dist;
                rx *= k; ry *= k; rz *= k; s *= k; s2 *= k;
            }
            float vx = rx / Math.max(dist, 1F), vy = ry / Math.max(dist, 1F), vz = rz / Math.max(dist, 1F);
            float toward = Math.max(0F, vx * SkyState.LIGHT_DIR.x + vy * SkyState.LIGHT_DIR.y + vz * SkyState.LIGHT_DIR.z);
            float glowEdge = (float) Math.pow(toward, 6) * (0.4F + 0.6F * SkyState.day + 0.3F * SkyState.dusk);
            if (CloudMarks.lit()) {
                GLOW[0] = GLOW[1] = GLOW[2] = 0F;
                CloudMarks.lightAt(px[i], py[i], pz[i], level.getGameTime() + partial, GLOW);
                glowEdge += Math.max(GLOW[0], GLOW[2]) * 1.5F / Math.max(0.2F, SkyState.LIGHT.z);
            }
            switch (kind[i]) {
                case BILLBOARD -> {
                    float c = Mth.cos(rot[i]), sn = Mth.sin(rot[i]);
                    AU.set(left).mul(c).add(TMP.set(up).mul(sn)).mul(s);
                    AV.set(up).mul(c).sub(TMP.set(left).mul(sn)).mul(s);
                    if (fancy) {
                        for (int gy = -1; gy < 1; gy++) for (int gx = -1; gx < 1; gx++) {
                            vert(buf, view, rx, ry, rz, gx, gy, i, a, glowEdge, haze, fogR, fogG, fogB);
                            vert(buf, view, rx, ry, rz, gx, gy + 1, i, a, glowEdge, haze, fogR, fogG, fogB);
                            vert(buf, view, rx, ry, rz, gx + 1, gy + 1, i, a, glowEdge, haze, fogR, fogG, fogB);
                            vert(buf, view, rx, ry, rz, gx + 1, gy, i, a, glowEdge, haze, fogR, fogG, fogB);
                        }
                    } else {
                        vert(buf, view, rx, ry, rz, -1, -1, i, a, glowEdge, haze, fogR, fogG, fogB);
                        vert(buf, view, rx, ry, rz, -1, 1, i, a, glowEdge, haze, fogR, fogG, fogB);
                        vert(buf, view, rx, ry, rz, 1, 1, i, a, glowEdge, haze, fogR, fogG, fogB);
                        vert(buf, view, rx, ry, rz, 1, -1, i, a, glowEdge, haze, fogR, fogG, fogB);
                    }
                }
                case FLAT, STREAK -> {
                    float c = Mth.cos(rot[i]), sn = Mth.sin(rot[i]);
                    AU.set(c * s, 0, sn * s);
                    AV.set(-sn * s2, 0, c * s2);
                    boolean above = ry < 0;
                    // Seen from above a sheet shows its sunlit top; from below its shaded belly.
                    float lit = above ? 0.55F + 0.4F * Math.max(0F, SkyState.LIGHT_DIR.y) : lift[i];
                    float r = col(SkyState.SHADE.x, SkyState.LIGHT.x, lit, glowEdge, haze, fogR);
                    float g = col(SkyState.SHADE.y, SkyState.LIGHT.y, lit, glowEdge, haze, fogG);
                    float b = col(SkyState.SHADE.z, SkyState.LIGHT.z, lit, glowEdge, haze, fogB);
                    float u0 = SkyTextures.u0(tex[i]), v0 = SkyTextures.v0(tex[i]);
                    flatVert(buf, view, rx, ry, rz, -1, -1, u0, v0, r, g, b, a);
                    flatVert(buf, view, rx, ry, rz, -1, 1, u0, v0 + 0.5F, r, g, b, a);
                    flatVert(buf, view, rx, ry, rz, 1, 1, u0 + 0.5F, v0 + 0.5F, r, g, b, a);
                    flatVert(buf, view, rx, ry, rz, 1, -1, u0 + 0.5F, v0, r, g, b, a);
                }
                default -> {}
            }
        }
        MeshData mesh = buf.build();
        if (mesh == null) return true;

        RenderTarget clouds = Minecraft.useShaderTransparency() ? mc.levelRenderer.getCloudsTarget() : null;
        if (clouds != null) clouds.bindWrite(false);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, SkyTextures.CLOUDS);
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE,
                com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        BufferUploader.drawWithShader(mesh);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        if (clouds != null) mc.getMainRenderTarget().bindWrite(false);
        return true;
    }

    private static float col(float shade, float light, float lit, float glow, float haze, float fog) {
        float c = shade + (light - shade) * Mth.clamp(lit, 0F, 1F) + light * glow * 0.55F;
        return Math.min(1F, c + (fog - c) * haze);
    }

    private static void vert(BufferBuilder buf, Matrix4f view, float cx, float cy, float cz, int gx, int gy, int i,
                             float a, float glow, float haze, float fr, float fg, float fb) {
        float ox = AU.x * gx + AV.x * gy, oy = AU.y * gx + AV.y * gy, oz = AU.z * gx + AV.z * gy;
        float len = Mth.sqrt(ox * ox + oy * oy + oz * oz);
        float side = 0.5F, rim = 0F;
        if (len > 1e-4F) {
            side = 0.5F + 0.5F * (ox * SkyState.LIGHT_DIR.x + oy * SkyState.LIGHT_DIR.y + oz * SkyState.LIGHT_DIR.z) / len;
            // Tops lit, bottoms shaded, whatever way the sprite is turned.
            side = side * 0.75F + (0.5F + 0.5F * oy / len) * 0.25F;
            rim = 1F;
        }
        float lit = 0.1F + side * 0.5F + lift[i] * 0.5F;
        float g = glow * rim;
        float r = col(SkyState.SHADE.x, SkyState.LIGHT.x, lit, g, haze, fr);
        float gr = col(SkyState.SHADE.y, SkyState.LIGHT.y, lit, g, haze, fg);
        float b = col(SkyState.SHADE.z, SkyState.LIGHT.z, lit, g, haze, fb);
        float u = SkyTextures.u0(tex[i]) + (gx + 1) * 0.25F, v = SkyTextures.v0(tex[i]) + (1 - gy) * 0.25F;
        buf.addVertex(view, cx + ox, cy + oy, cz + oz).setUv(u, v).setColor(r, gr, b, a);
    }

    private static void flatVert(BufferBuilder buf, Matrix4f view, float cx, float cy, float cz, int gx, int gy,
                                 float u, float v, float r, float g, float b, float a) {
        buf.addVertex(view, cx + AU.x * gx + AV.x * gy, cy, cz + AU.z * gx + AV.z * gy).setUv(u, v).setColor(r, g, b, a);
    }

    // ---- layer builders ----

    private static void buildCumulus(double camX, double camZ, float range, boolean fancy) {
        float base = SkyState.cloudBase;
        double ox = SkyState.windOffX, oz = SkyState.windOffZ;
        int r = Mth.ceil(range / CU_CELL);
        int ci = Mth.floor((camX - ox) / CU_CELL), cj = Mth.floor((camZ - oz) / CU_CELL);
        for (int i = ci - r; i <= ci + r; i++) {
            for (int j = cj - r; j <= cj + r; j++) {
                float cx = (i + 0.5F) * CU_CELL, cz = (j + 0.5F) * CU_CELL;
                double wx = cx + ox, wz = cz + oz;
                if (Mth.square(wx - camX) + Mth.square(wz - camZ) > range * range) continue;
                float d = cumulusDensity(cx, cz);
                if (d < 0.03F) continue;
                float h = cumulusHeight(cx, cz, d);
                float thick = SkyTextures.smooth(4F, 45F, h);   // 0 = a thin flat wisp, 1 = a full heap
                int n = 1 + Math.round(d * (3F + h / 14F));
                n = Math.min(n, fancy ? 8 : 3);
                for (int k = 0; k < n; k++) {
                    float r1 = h(i, j, k, 1), r2 = h(i, j, k, 2), r3 = h(i, j, k, 3), r4 = h(i, j, k, 4);
                    float dx = (r1 - 0.5F) * CU_CELL * 1.05F, dz = (r2 - 0.5F) * CU_CELL * 1.05F;
                    float centre = 1F - Mth.clamp(Mth.sqrt(dx * dx + dz * dz) / (CU_CELL * 0.62F), 0F, 1F);
                    float s = (12F + 14F * r3) * (0.55F + 0.6F * d) * (0.8F + 0.3F * thick);
                    float y = base + s * 0.4F * (0.4F + 0.6F * thick) + h * r4 * Math.max(0.2F, centre);
                    float a = (0.42F + 0.5F * d) * (0.5F + 0.5F * thick);
                    add(BILLBOARD, (float) (wx + dx), y, (float) (wz + dz), s, s, a,
                            Mth.clamp((y - base) / (h + s), 0F, 1F), r1 * Mth.TWO_PI, r4 < 0.5F ? 0 : 1);
                }
                // A flat belly under every cell so the cloud reads as one mass from below.
                float bs = CU_CELL * (0.55F + 0.35F * d);
                add(FLAT, (float) wx, base + 1.5F, (float) wz, bs, bs * (0.8F + 0.3F * h(i, j, 9, 5)),
                        0.5F * d * (0.5F + 0.5F * thick), 0.05F, h(i, j, 9, 6) * Mth.TWO_PI, 2);
            }
        }
    }

    /** Rain and storms close the sky with a grey deck under and between the cumulus. */
    private static void buildDeck(double camX, double camZ, float range, boolean fancy) {
        float wet = Math.max(SkyState.rain, SkyState.thunder);
        if (wet < 0.04F) return;
        double ox = SkyState.windOffX, oz = SkyState.windOffZ;
        float base = SkyState.cloudBase;
        int r = Mth.ceil(range / DECK_CELL);
        int ci = Mth.floor((camX - ox) / DECK_CELL), cj = Mth.floor((camZ - oz) / DECK_CELL);
        int layers = fancy ? 2 : 1;
        for (int i = ci - r; i <= ci + r; i++) {
            for (int j = cj - r; j <= cj + r; j++) {
                float cx = (i + 0.5F) * DECK_CELL, cz = (j + 0.5F) * DECK_CELL;
                double wx = cx + ox, wz = cz + oz;
                if (Mth.square(wx - camX) + Mth.square(wz - camZ) > range * range) continue;
                float n = SkyTextures.fbm(cx / 260F + 500F, cz / 260F - SkyState.evolve * 1.5F, 3);
                float a = wet * (0.42F + 0.5F * SkyTextures.smooth(0.35F, 0.65F, n));
                for (int l = 0; l < layers; l++) {
                    float s = DECK_CELL * (0.85F + 0.25F * h(i, j, l, 3));
                    float jx = (h(i, j, l, 1) - 0.5F) * DECK_CELL * 0.5F, jz = (h(i, j, l, 2) - 0.5F) * DECK_CELL * 0.5F;
                    add(FLAT, (float) wx + jx, base + 3F + l * 7F, (float) wz + jz, s, s * (0.8F + 0.3F * h(i, j, l, 5)),
                            a * (l == 0 ? 1F : 0.7F), 0.12F + l * 0.15F, h(i, j, l, 4) * Mth.TWO_PI, 2);
                }
            }
        }
    }

    private static void buildSea(double camX, double camZ, float range, boolean fancy) {
        if (SkyState.seaStrength < 0.02F) return;
        double ox = SkyState.windOffX * 0.4, oz = SkyState.windOffZ * 0.4;
        float top = SkyState.seaY;
        int r = Mth.ceil(range / SEA_CELL);
        int ci = Mth.floor((camX - ox) / SEA_CELL), cj = Mth.floor((camZ - oz) / SEA_CELL);
        int layers = fancy ? 3 : 1;
        for (int i = ci - r; i <= ci + r; i++) {
            for (int j = cj - r; j <= cj + r; j++) {
                float cx = (i + 0.5F) * SEA_CELL, cz = (j + 0.5F) * SEA_CELL;
                double wx = cx + ox, wz = cz + oz;
                if (Mth.square(wx - camX) + Mth.square(wz - camZ) > range * range) continue;
                float d = seaDensity(cx, cz);
                if (d < 0.03F) continue;
                for (int l = 0; l < layers; l++) {
                    float s = SEA_CELL * (0.7F + 0.3F * d) * (1F - l * 0.08F);
                    float jx = (h(i, j, l, 1) - 0.5F) * SEA_CELL * 0.4F, jz = (h(i, j, l, 2) - 0.5F) * SEA_CELL * 0.4F;
                    add(FLAT, (float) wx + jx, top - l * 5.5F, (float) wz + jz, s, s * (0.8F + 0.3F * h(i, j, l, 3)),
                            (0.32F + 0.4F * d) * (l == 0 ? 1F : 0.8F), 0.35F, h(i, j, l, 4) * Mth.TWO_PI, 2);
                }
                // A few low humps on the sea's surface.
                if (fancy && d > 0.5F && h(i, j, 7, 1) < 0.5F) {
                    float s = 8F + 8F * h(i, j, 7, 2);
                    add(BILLBOARD, (float) wx, top - s * 0.35F, (float) wz, s, s, 0.4F * d, 0.7F, h(i, j, 7, 3) * Mth.TWO_PI, 0);
                }
            }
        }
    }

    private static void buildAlto(double camX, double camZ, float range, boolean fancy) {
        double ox = SkyState.windOffX * 1.4, oz = SkyState.windOffZ * 1.4;
        int r = Mth.ceil(range / ALTO_CELL);
        int ci = Mth.floor((camX - ox) / ALTO_CELL), cj = Mth.floor((camZ - oz) / ALTO_CELL);
        for (int i = ci - r; i <= ci + r; i++) {
            for (int j = cj - r; j <= cj + r; j++) {
                float cx = (i + 0.5F) * ALTO_CELL, cz = (j + 0.5F) * ALTO_CELL;
                double wx = cx + ox, wz = cz + oz;
                if (Mth.square(wx - camX) + Mth.square(wz - camZ) > range * range) continue;
                float d = altoDensity(cx, cz);
                if (d < 0.05F) continue;
                int n = fancy ? 1 + Math.round(d * 3F) : 1;
                for (int k = 0; k < n; k++) {
                    float s = (12F + 14F * h(i, j, k, 3)) * (0.6F + 0.5F * d);
                    float dx = (h(i, j, k, 1) - 0.5F) * ALTO_CELL, dz = (h(i, j, k, 2) - 0.5F) * ALTO_CELL;
                    add(FLAT, (float) (wx + dx), ALTO_Y + h(i, j, k, 5) * 12F, (float) (wz + dz), s, s * 0.7F,
                            0.42F * d, 0.55F, h(i, j, k, 4) * Mth.TWO_PI, 2);
                }
            }
        }
    }

    private static void buildCirrus(double camX, double camZ, float range) {
        double ox = SkyState.windOffX * 2.2, oz = SkyState.windOffZ * 2.2;
        float along = (float) Math.atan2(SkyState.windDirZ, SkyState.windDirX);
        int r = Mth.ceil(range / CI_CELL);
        int ci = Mth.floor((camX - ox) / CI_CELL), cj = Mth.floor((camZ - oz) / CI_CELL);
        float fade = 1F - SkyState.rain * 0.7F;
        for (int i = ci - r; i <= ci + r; i++) {
            for (int j = cj - r; j <= cj + r; j++) {
                float cx = (i + 0.5F) * CI_CELL, cz = (j + 0.5F) * CI_CELL;
                double wx = cx + ox, wz = cz + oz;
                if (Mth.square(wx - camX) + Mth.square(wz - camZ) > range * range) continue;
                float d = cirrusDensity(cx, cz);
                if (d < 0.05F) continue;
                for (int k = 0; k < 2; k++) {
                    float len = (60F + 70F * h(i, j, k, 3)) * (0.6F + 0.5F * d);
                    float dx = (h(i, j, k, 1) - 0.5F) * CI_CELL, dz = (h(i, j, k, 2) - 0.5F) * CI_CELL;
                    add(STREAK, (float) (wx + dx), CI_Y + h(i, j, k, 5) * 30F, (float) (wz + dz), len, len * 0.22F,
                            0.4F * d * fade, 0.85F, along + (h(i, j, k, 4) - 0.5F) * 0.5F, 3);
                }
            }
        }
    }

    private static float h(int i, int j, int k, int salt) {
        return SkyTextures.hash(i * 31 + k * 7919 + salt * 104729, j * 17 - salt * 15485863 + k * 613);
    }

    private static void add(int k, float x, float y, float z, float s, float s2, float a, float lf, float r, int t) {
        if (a <= 0.01F) return;
        if (count == px.length) grow();
        px[count] = x; py[count] = y; pz[count] = z;
        size[count] = s; size2[count] = s2; alpha[count] = a; lift[count] = lf; rot[count] = r;
        kind[count] = (byte) k; tex[count] = (byte) t;
        count++;
    }

    private static void grow() {
        int n = px.length * 2;
        px = Arrays.copyOf(px, n); py = Arrays.copyOf(py, n); pz = Arrays.copyOf(pz, n);
        size = Arrays.copyOf(size, n); size2 = Arrays.copyOf(size2, n); alpha = Arrays.copyOf(alpha, n);
        lift = Arrays.copyOf(lift, n); rot = Arrays.copyOf(rot, n);
        kind = Arrays.copyOf(kind, n); tex = Arrays.copyOf(tex, n);
        order = Arrays.copyOf(order, n);
    }
}
