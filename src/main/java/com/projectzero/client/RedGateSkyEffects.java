package com.projectzero.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.gates.red.RedGateRules;
import com.projectzero.gates.red.RedGateService;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Custom {@link DimensionSpecialEffects} for {@code projectzero:red_gate} (§9 Red gate rules v2).
 *
 * <p>Because non-overworld dimensions share the overworld's {@code DerivedLevelData#getDayTime()},
 * {@code red_gate.json} keeps {@code fixed_time} and this renderer drives the sky dome, sun, moon,
 * stars, fog color, and terrain lightmap directly from each red gate's own synced {@code insideTicks}
 * clock in {@link ClientRedGateCache} so inside night is genuinely dark.
 *
 * <p>TODO(claude-art): bespoke red-world sky palette, horizon haze, and celestial textures.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class RedGateSkyEffects extends DimensionSpecialEffects {
    private static final ResourceLocation SUN_LOCATION = ResourceLocation.withDefaultNamespace("textures/environment/sun.png");
    private static final ResourceLocation MOON_LOCATION = ResourceLocation.withDefaultNamespace("textures/environment/moon_phases.png");

    // Precomputed star directions on the unit celestial sphere
    private static final float[][] STAR_POS = new float[260][4];
    static {
        java.util.Random rng = new java.util.Random(0xA02E1122L);
        for (int i = 0; i < STAR_POS.length; i++) {
            float x = rng.nextFloat() * 2.0F - 1.0F;
            float y = rng.nextFloat() * 2.0F - 1.0F;
            float z = rng.nextFloat() * 2.0F - 1.0F;
            float len = Mth.sqrt(x * x + y * y + z * z);
            if (len < 0.01F || len > 1.0F) {
                i--;
                continue;
            }
            STAR_POS[i][0] = x / len;
            STAR_POS[i][1] = y / len;
            STAR_POS[i][2] = z / len;
            STAR_POS[i][3] = 0.25F + rng.nextFloat() * 0.45F;
        }
    }

    private final float[] sunriseCol = new float[4];

    public RedGateSkyEffects() {
        super(192.0F, true, SkyType.NORMAL, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 biomeFog, float unusedFixedBrightness) {
        float b = ClientRedGateCache.skyBrightness(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
        float day = Mth.clamp(b, 0.0F, 1.0F);
        // Darken lagoon fog steeply at inside night into cold deep indigo-teal
        double r = biomeFog.x * (day * 0.88 + 0.05);
        double g = biomeFog.y * (day * 0.88 + 0.07);
        double bl = biomeFog.z * (day * 0.84 + 0.12);
        return new Vec3(r, g, bl);
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }

    @Override
    public @Nullable float[] getSunriseColor(float unusedFixedTimeOfDay, float partialTicks) {
        if (!RedWorldSkies.current().bodies()) return null;
        float angle = ClientRedGateCache.celestialAngle(partialTicks);
        float f1 = Mth.cos(angle * Mth.TWO_PI);
        if (f1 >= -0.4F && f1 <= 0.4F) {
            float f3 = f1 / 0.4F * 0.5F + 0.5F;
            float alpha = 1.0F - (1.0F - Mth.sin(f3 * Mth.PI)) * 0.99F;
            alpha *= alpha;
            sunriseCol[0] = f3 * 0.35F + 0.65F;
            sunriseCol[1] = f3 * f3 * 0.55F + 0.22F;
            sunriseCol[2] = f3 * f3 * 0.15F + 0.24F;
            sunriseCol[3] = alpha;
            return sunriseCol;
        }
        return null;
    }

    /**
     * Scales sky-lit pixels of the Minecraft lightmap by the red gate's own inside day/night brightness,
     * keeping campfires/lanterns/torches (high {@code pixelX}) bright so inside night is genuinely dark.
     */
    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken,
                                     float blockLightRedFlicker, float skyLight,
                                     int pixelX, int pixelY, Vector3f colors) {
        float day = ClientRedGateCache.skyBrightness(partialTicks);
        float nightBlend = 1.0F - day; // 0.0 at day, 1.0 at deep night
        RedWorldSkies sky = RedWorldSkies.current();
        if (sky.floorLight() > 0F) {
            // A world with a roof over it: the open air gives an even, sunless light whatever the sky light says.
            float least = sky.floorLight() * Mth.lerp(day, sky.nightDark(), 1F) * (1F - blockLightShare(pixelX) * 0.35F);
            colors.set(Math.max(colors.x, least * 0.94F), Math.max(colors.y, least * 0.97F), Math.max(colors.z, least));
            return;
        }
        if (nightBlend <= 0.01F) return;

        float skyShare = pixelY / 15.0F;
        float blockShare = pixelX / 15.0F;
        // Only darken the sky-lit portion; preserve block light (campfires, torches, lanterns)
        float skyDom = skyShare * (1.0F - blockShare * 0.92F);
        if (skyDom <= 0.01F) return;

        float factor = Mth.lerp(nightBlend * skyDom, 1.0F, sky.nightDark());
        float coolR = Mth.lerp(nightBlend * skyDom, 1.0F, 0.72F);
        float coolG = Mth.lerp(nightBlend * skyDom, 1.0F, 0.84F);
        float coolB = Mth.lerp(nightBlend * skyDom, 1.0F, 1.12F);
        colors.set(
                Mth.clamp(colors.x * factor * coolR, 0.03F, 1.0F),
                Mth.clamp(colors.y * factor * coolG, 0.04F, 1.0F),
                Mth.clamp(colors.z * factor * coolB, 0.07F, 1.0F)
        );
    }

    private static float blockLightShare(int pixelX) { return pixelX / 15F; }

    /** No clouds over the worlds that have something else up there. */
    @Override
    public boolean renderClouds(ClientLevel level, int ticks, float partialTick, PoseStack poseStack, double camX, double camY, double camZ,
                                Matrix4f modelViewMatrix) {
        return !RedWorldSkies.current().clouds();
    }

    /** Renders the red gate's own day/night sky dome, dusk/dawn glow, stars, sun, and moon from insideTicks. */
    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Camera camera,
                             Matrix4f modelViewMatrix, boolean isFoggy, Runnable setupFog) {
        setupFog.run();
        if (isFoggy) return true;

        float angle = ClientRedGateCache.celestialAngle(partialTick);
        float day = ClientRedGateCache.skyBrightness(partialTick);
        float starAlpha = Mth.clamp(1.0F - day * 1.6F, 0.0F, 0.85F);

        // Sky dome color: pale turquoise-blue at day, deep dark navy-black at night
        RedWorldSkies sky = RedWorldSkies.current();
        int top = RedWorldSkies.mix(day, sky.topNight(), sky.topDay()), edge = RedWorldSkies.mix(day, sky.edgeNight(), sky.edgeDay());
        float skyR = RedWorldSkies.r(top), skyG = RedWorldSkies.g(top), skyB = RedWorldSkies.b(top);
        // Subtle sunset/sunrise warmth near horizon
        float[] dusk = getSunriseColor(angle, partialTick);
        if (dusk != null && sky.bodies()) {
            float dAmt = dusk[3] * 0.35F;
            skyR = Mth.lerp(dAmt, skyR, dusk[0]);
            skyG = Mth.lerp(dAmt, skyG, dusk[1]);
            skyB = Mth.lerp(dAmt, skyB, dusk[2]);
        }

        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        PoseStack pose = new PoseStack();
        pose.mulPose(modelViewMatrix);

        // 1. Sky dome hemisphere + darker lower hemisphere
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f mat = pose.last().pose();
        Tesselator tess = Tesselator.getInstance();
        BufferBuilder buf = tess.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float domeR = 96.0F;
        int segs = 24;
        float topR = skyR, topG = skyG, topB = skyB;
        float horR = RedWorldSkies.r(edge), horG = RedWorldSkies.g(edge), horB = RedWorldSkies.b(edge);
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * Math.PI * 2.0 / segs);
            float a1 = (float) ((i + 1) * Math.PI * 2.0 / segs);
            float c0 = Mth.cos(a0) * domeR, s0 = Mth.sin(a0) * domeR;
            float c1 = Mth.cos(a1) * domeR, s1 = Mth.sin(a1) * domeR;
            // Upper sky wall
            buf.addVertex(mat, c0, -12.0F, s0).setColor(horR, horG, horB, 1.0F);
            buf.addVertex(mat, c1, -12.0F, s1).setColor(horR, horG, horB, 1.0F);
            buf.addVertex(mat, c1 * 0.25F, domeR * 0.85F, s1 * 0.25F).setColor(topR, topG, topB, 1.0F);
            buf.addVertex(mat, c0 * 0.25F, domeR * 0.85F, s0 * 0.25F).setColor(topR, topG, topB, 1.0F);
            // Zenith cap
            buf.addVertex(mat, c0 * 0.25F, domeR * 0.85F, s0 * 0.25F).setColor(topR, topG, topB, 1.0F);
            buf.addVertex(mat, c1 * 0.25F, domeR * 0.85F, s1 * 0.25F).setColor(topR, topG, topB, 1.0F);
            buf.addVertex(mat, 0.0F, domeR, 0.0F).setColor(topR, topG, topB, 1.0F);
            buf.addVertex(mat, 0.0F, domeR, 0.0F).setColor(topR, topG, topB, 1.0F);
        }
        BufferUploader.drawWithShader(buf.buildOrThrow());

        if (!sky.bodies()) {
            RenderSystem.disableBlend();
            RenderSystem.depthMask(true);
            return true;
        }

        // 2. Rotate celestial sphere by inside clock angle
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.XP.rotationDegrees(angle * 360.0F));
        Matrix4f celMat = pose.last().pose();

        // 2a. Stars at night
        if (starAlpha > 0.02F) {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferBuilder starBuf = tess.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            for (float[] st : STAR_POS) {
                float sx = st[0] * 100.0F;
                float sy = st[1] * 100.0F;
                float sz = st[2] * 100.0F;
                float szHalf = st[3];
                // Simple billboarded quad perpendicular to radial vector
                float ux = -st[2], uz = st[0];
                float uLen = Mth.sqrt(ux * ux + uz * uz);
                if (uLen < 0.01F) { ux = 1.0F; uz = 0.0F; uLen = 1.0F; }
                ux = (ux / uLen) * szHalf;
                uz = (uz / uLen) * szHalf;
                float vx = -st[1] * (uz / szHalf) * szHalf;
                float vy = (st[0] * (uz / szHalf) - st[2] * (ux / szHalf)) * szHalf;
                float vz = st[1] * (ux / szHalf) * szHalf;
                starBuf.addVertex(celMat, sx - ux - vx, sy - vy, sz - uz - vz).setColor(0.88F, 0.94F, 1.0F, starAlpha);
                starBuf.addVertex(celMat, sx + ux - vx, sy - vy, sz + uz - vz).setColor(0.88F, 0.94F, 1.0F, starAlpha);
                starBuf.addVertex(celMat, sx + ux + vx, sy + vy, sz + uz + vz).setColor(0.88F, 0.94F, 1.0F, starAlpha);
                starBuf.addVertex(celMat, sx - ux + vx, sy + vy, sz - uz + vz).setColor(0.88F, 0.94F, 1.0F, starAlpha);
            }
            BufferUploader.drawWithShader(starBuf.buildOrThrow());
        }

        // 2b. Sun & Moon (additive blend like vanilla)
        RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 0.98F, 0.92F, 1.0F);
        RenderSystem.setShaderTexture(0, SUN_LOCATION);
        float sunSize = 28.0F;
        BufferBuilder sunBuf = tess.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        sunBuf.addVertex(celMat, -sunSize, 100.0F, -sunSize).setUv(0.0F, 0.0F);
        sunBuf.addVertex(celMat, sunSize, 100.0F, -sunSize).setUv(1.0F, 0.0F);
        sunBuf.addVertex(celMat, sunSize, 100.0F, sunSize).setUv(1.0F, 1.0F);
        sunBuf.addVertex(celMat, -sunSize, 100.0F, sunSize).setUv(0.0F, 1.0F);
        BufferUploader.drawWithShader(sunBuf.buildOrThrow());

        RenderSystem.setShaderTexture(0, MOON_LOCATION);
        RenderSystem.setShaderColor(0.85F, 0.93F, 1.0F, 1.0F);
        int phase = (int) ((ClientRedGateCache.insideTicks() / 24000L) % 8L);
        int col = phase % 4;
        int row = (phase / 4) % 2;
        float u0 = col / 4.0F, u1 = (col + 1) / 4.0F;
        float v0 = row / 2.0F, v1 = (row + 1) / 2.0F;
        float moonSize = 20.0F;
        BufferBuilder moonBuf = tess.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        moonBuf.addVertex(celMat, -moonSize, -100.0F, moonSize).setUv(u1, v1);
        moonBuf.addVertex(celMat, moonSize, -100.0F, moonSize).setUv(u0, v1);
        moonBuf.addVertex(celMat, moonSize, -100.0F, -moonSize).setUv(u0, v0);
        moonBuf.addVertex(celMat, -moonSize, -100.0F, -moonSize).setUv(u1, v0);
        BufferUploader.drawWithShader(moonBuf.buildOrThrow());

        pose.popPose();

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        return true;
    }

    /** Adds cold lagoon night mist thickening + darkens fog color smoothly inside {@code projectzero:red_gate}. */
    @SubscribeEvent
    public static void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !mc.level.dimension().equals(RedGateService.RED_GATE)) return;
        float day = ClientRedGateCache.skyBrightness((float) event.getPartialTick());
        RedWorldSkies sky = RedWorldSkies.current();
        int fog = RedWorldSkies.mix(day, sky.fogNight(), sky.fogDay());
        event.setRed(RedWorldSkies.r(fog));
        event.setGreen(RedWorldSkies.g(fog));
        event.setBlue(RedWorldSkies.b(fog));
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !mc.level.dimension().equals(RedGateService.RED_GATE)) return;
        float far = event.getFarPlaneDistance();
        float near = event.getNearPlaneDistance();
        boolean changed = false;

        RedWorldSkies sky = RedWorldSkies.current();
        if (sky.fogFar() > 0F) {
            far = Math.min(far, sky.fogFar());
            near = Math.min(near, sky.fogNear());
            if ("fade".equals(ClientRedGateCache.hazardType())) {                                              // the Quiet After: less and less of it is left
                float fade = ClientRedGateCache.hazardLevel((float) event.getPartialTick());
                far = Mth.lerp(fade, far, 40F);
                near = Mth.lerp(fade, near, 2F);
            }
            changed = true;
        }

        // Night lagoon mist (chill hazard)
        if ("chill".equals(ClientRedGateCache.hazardType())) {
            float day = ClientRedGateCache.skyBrightness((float) event.getPartialTick());
            float night = 1.0F - day;
            if (night > 0.15F) {
                far = Mth.lerp(night, far, Math.min(far, 68.0F));
                near = Mth.lerp(night, near, Math.min(near, 12.0F));
                changed = true;
            }
        }

        // Forest-edge mist (§9, 2026-12-19): the closer you get to the world's edge, the thicker the
        // haze, so the dense forest fades into mist and never visibly ends.
        Vec3 cam = event.getCamera().getPosition();
        double cx = Math.round(cam.x / RedGateRules.REGION_STRIDE) * (double) RedGateRules.REGION_STRIDE;
        double dist = Math.hypot(cam.x - cx, cam.z);
        double start = ClientRedGateCache.radius() - EDGE_MIST_RANGE;
        if (dist > start) {
            float k = (float) Mth.clamp((dist - start) / EDGE_MIST_RANGE, 0.0, 1.0);
            k = k * k * (3.0F - 2.0F * k);
            far = Math.min(far, Mth.lerp(k, far, EDGE_MIST_FAR));
            near = Math.min(near, Mth.lerp(k, near, EDGE_MIST_NEAR));
            changed = true;
        }

        if (changed) {
            event.setNearPlaneDistance(near);
            event.setFarPlaneDistance(far);
            event.setCanceled(true);
        }
    }

    /** Edge mist starts this many blocks inside the radius and is thickest at the barrier. */
    private static final double EDGE_MIST_RANGE = 110.0;
    private static final float EDGE_MIST_FAR = 52.0F;
    private static final float EDGE_MIST_NEAR = 6.0F;
}
