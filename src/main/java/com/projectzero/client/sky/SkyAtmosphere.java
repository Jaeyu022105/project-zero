package com.projectzero.client.sky;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.projectzero.ProjectZero;
import com.projectzero.client.farview.FarRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Overworld air (owner, 2026-12-19): aerial haze that thickens toward dawn, dusk and rain so far ridges fade
 * into the light, a warm tint to the haze at golden hour, a sun halo that swells near the horizon, soft light
 * shafts fanning out of the sun when it is low behind broken cloud, and a white-out when you fly into a cloud.
 * Other fog (biome mist, conjured weather, water) still wins where it is thicker: this only ever pulls the fog
 * in, never pushes it out.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SkyAtmosphere {
    private SkyAtmosphere() {}

    private static final int RAYS = 18;

    private static boolean ready(ClientLevel level) {
        return level != null && SkyState.atmosphereOn(level);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (!ready(level) || event.getCamera().getFluidInCamera() != FogType.NONE) return;
        float partial = (float) event.getPartialTick();
        SkyState.update(level, partial, event.getCamera().getPosition());
        float r = event.getRed(), g = event.getGreen(), b = event.getBlue();
        // Golden-hour haze: the air itself takes the low sun's colour, more when looking toward it.
        Vector3f look = event.getCamera().getLookVector();
        float sunH = Math.max(1e-3F, Mth.sqrt(SkyState.SUN.x * SkyState.SUN.x + SkyState.SUN.z * SkyState.SUN.z));
        float lookH = Math.max(1e-3F, Mth.sqrt(look.x * look.x + look.z * look.z));
        float toward = Math.max(0F, (look.x * SkyState.SUN.x + look.z * SkyState.SUN.z) / (sunH * lookH));
        float warm = SkyState.dusk * (1F - SkyState.rain * 0.85F) * (0.18F + 0.32F * toward) * SkyState.smooth(-0.2F, 0.02F, SkyState.elevation);
        r = Mth.lerp(warm, r, SkyState.LIGHT.x);
        g = Mth.lerp(warm, g, SkyState.LIGHT.y * 0.92F);
        b = Mth.lerp(warm, b, SkyState.LIGHT.z * 0.85F);
        // Inside a cloud: everything goes to the cloud's own colour.
        float in = SkyState.cameraInCloud;
        if (in > 0.01F) {
            float cr = Mth.lerp(0.6F, SkyState.SHADE.x, SkyState.LIGHT.x);
            float cg = Mth.lerp(0.6F, SkyState.SHADE.y, SkyState.LIGHT.y);
            float cb = Mth.lerp(0.6F, SkyState.SHADE.z, SkyState.LIGHT.z);
            r = Mth.lerp(in, r, cr);
            g = Mth.lerp(in, g, cg);
            b = Mth.lerp(in, b, cb);
            // Lightning or fire in the same cloud lights the white round you (§44).
            if (CloudMarks.lit()) {
                Vec3 eye = event.getCamera().getPosition();
                float[] glow = new float[3];
                CloudMarks.lightAt(eye.x, eye.y, eye.z, mc.level.getGameTime() + event.getPartialTick(), glow);
                r = Math.min(1F, r + glow[0] * in * 0.5F);
                g = Math.min(1F, g + glow[1] * in * 0.5F);
                b = Math.min(1F, b + glow[2] * in * 0.5F);
            }
        }
        event.setRed(r);
        event.setGreen(g);
        event.setBlue(b);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onFog(ViewportEvent.RenderFog event) {
        Minecraft mc = Minecraft.getInstance();
        if (!ready(mc.level) || event.getType() != FogType.NONE) return;
        if (mc.player != null && (mc.player.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS)
                || mc.player.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS))) return;
        float near = event.getNearPlaneDistance(), far = event.getFarPlaneDistance();
        float in = SkyState.cameraInCloud;
        if (event.getMode() == FogRenderer.FogMode.FOG_TERRAIN) {
            // Aerial haze: where the fog starts, as a share of the view distance.
            float start = 0.62F;
            start = Mth.lerp(SkyState.dusk, start, 0.34F);
            start = Mth.lerp(SkyState.rain, start, 0.2F);
            start = Mth.lerp(SkyState.thunder, start, 0.1F);
            start = Mth.lerp(SkyState.night, start, 0.5F);
            near = Math.min(near, far * start);
        }
        if (in > 0.01F) {
            near = FarRenderer.between(Math.min(1F, in * 2F), near, 12F) * (1F - in);
            far = Math.min(far, FarRenderer.between(in, far, 22F));
        }
        if (near == event.getNearPlaneDistance() && far == event.getFarPlaneDistance()) return;
        event.setNearPlaneDistance(near);
        event.setFarPlaneDistance(Math.max(far, near + 1F));
        event.setCanceled(true);
    }

    /** Sun halo and light shafts, drawn into the sky before the terrain so hills and clouds cover them. */
    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (!ready(level) || event.getCamera().getFluidInCamera() != FogType.NONE) return;
        if (SkyVolume.active(level)) return;   // the volumetric pass draws the sun glow and shafts itself
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        SkyState.update(level, partial, event.getCamera().getPosition());
        float clear = (1F - SkyState.rain * 0.9F) * (1F - SkyState.cameraInCloud);
        float above = SkyState.smooth(-0.12F, 0.04F, SkyState.elevation);
        float halo = (0.22F + 0.5F * SkyState.dusk) * clear * above;
        float rays = (0.035F + 0.16F * SkyState.dusk) * clear * above * (0.4F + 0.9F * Math.min(1F, SkyState.coverage * 1.6F));
        float moon = SkyState.moonGlow * (1F - SkyState.cameraInCloud) * SkyState.smooth(-0.12F, 0.04F, -SkyState.elevation);
        if (halo < 0.01F && rays < 0.01F && moon < 0.01F) return;

        Matrix4f view = event.getPoseStack();
        Vector3f sun = SkyState.SUN;
        // Two axes across the sun's disc: the sun moves in the x-y plane, so z is always across it.
        Vector3f ax = new Vector3f(0, 0, 1);
        Vector3f ay = new Vector3f(sun).cross(ax).normalize();
        Vector3f c = new Vector3f(sun).mul(100F);
        float lr = SkyState.LIGHT.x, lg = SkyState.LIGHT.y, lb = SkyState.LIGHT.z;

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();

        if (rays >= 0.01F) {
            float t = (level.getGameTime() + partial) / 20F;
            BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
            for (int i = 0; i < RAYS; i++) {
                float seed = SkyTextures.hash(i, 77);
                float ang = (i + seed * 0.8F) / RAYS * Mth.TWO_PI + t * 0.004F;
                float width = 0.035F + 0.06F * SkyTextures.hash(i, 13);
                float len = 120F + 140F * SkyTextures.hash(i, 29);
                // Shafts breathe as clouds pass in front of the sun.
                float pulse = 0.35F + 0.65F * SkyTextures.noise(t * 0.11F + i * 3.7F, i * 1.3F);
                float a = rays * pulse;
                float c0 = Mth.cos(ang - width), s0 = Mth.sin(ang - width), c1 = Mth.cos(ang + width), s1 = Mth.sin(ang + width);
                buf.addVertex(view, c.x, c.y, c.z).setColor(lr, lg, lb, a);
                buf.addVertex(view, c.x + (ax.x * c0 + ay.x * s0) * len, c.y + (ax.y * c0 + ay.y * s0) * len, c.z + (ax.z * c0 + ay.z * s0) * len)
                        .setColor(lr, lg, lb, 0F);
                buf.addVertex(view, c.x + (ax.x * c1 + ay.x * s1) * len, c.y + (ax.y * c1 + ay.y * s1) * len, c.z + (ax.z * c1 + ay.z * s1) * len)
                        .setColor(lr, lg, lb, 0F);
            }
            MeshData mesh = buf.build();
            if (mesh != null) {
                RenderSystem.setShader(GameRenderer::getPositionColorShader);
                BufferUploader.drawWithShader(mesh);
            }
        }
        if (halo >= 0.01F || moon >= 0.01F) {
            SkyTextures.ensure();
            BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            // A tight bright core and a wide soft bloom, both wider when the sun is low.
            if (halo >= 0.01F) {
                quad(buf, view, c, ax, ay, 22F + 18F * SkyState.dusk, lr, lg, lb, halo);
                quad(buf, view, c, ax, ay, 70F + 70F * SkyState.dusk, lr, lg * 0.92F, lb * 0.8F, halo * 0.45F);
            }
            // The moon's own bloom, wide and cool; faint enough to leave its seas and craters clear.
            if (moon >= 0.01F) quad(buf, view, new Vector3f(c).negate(), ax, ay, 60F, 0.55F, 0.68F, 1F, moon * 0.16F);
            MeshData mesh = buf.build();
            if (mesh != null) {
                RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
                RenderSystem.setShaderTexture(0, SkyTextures.GLOW);
                BufferUploader.drawWithShader(mesh);
            }
        }

        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private static void quad(BufferBuilder buf, Matrix4f view, Vector3f c, Vector3f ax, Vector3f ay, float s,
                             float r, float g, float b, float a) {
        buf.addVertex(view, c.x - ax.x * s - ay.x * s, c.y - ax.y * s - ay.y * s, c.z - ax.z * s - ay.z * s).setUv(0, 0).setColor(r, g, b, a);
        buf.addVertex(view, c.x - ax.x * s + ay.x * s, c.y - ax.y * s + ay.y * s, c.z - ax.z * s + ay.z * s).setUv(0, 1).setColor(r, g, b, a);
        buf.addVertex(view, c.x + ax.x * s + ay.x * s, c.y + ax.y * s + ay.y * s, c.z + ax.z * s + ay.z * s).setUv(1, 1).setColor(r, g, b, a);
        buf.addVertex(view, c.x + ax.x * s - ay.x * s, c.y + ax.y * s - ay.y * s, c.z + ax.z * s - ay.z * s).setUv(1, 0).setColor(r, g, b, a);
    }
}
