package com.projectzero.client.sky;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.projectzero.ProjectZero;
import com.projectzero.client.farview.FarRenderer;
import com.projectzero.config.ClientConfig;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;

import java.io.IOException;
import java.nio.FloatBuffer;

/**
 * Volumetric overworld clouds (Russell's playtest, 2026-12-19: the sprite clouds and the sun "feel like 2D
 * images following me"). One full-screen pass ({@code shaders/core/sky_volume}) ray-marches the cloud layers
 * through real 3D space, so a cloud keeps its shape and place as you move round it, mountains go into and
 * behind clouds, and each cloud is lit through its depth by the sun or moon. The same pass draws the sun's
 * glow (hidden by cloud) and light shafts through cloud gaps. Drawn at the cloud stage, after the terrain,
 * reading a copy of the depth buffer. The march runs at half resolution and a blit spreads it over the
 * screen and averages the march dither away. The heaps are carved with {@link CloudBillows}.
 *
 * <p>Falls back to {@link SkyClouds} sprites if the shader fails to load or {@code ambience.volumetricClouds}
 * is off. FAST clouds halve the steps.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SkyVolume {
    private SkyVolume() {}

    private static ShaderInstance shader, blit;
    private static RenderTarget half;
    private static boolean failed;
    private static int noise;
    /** CPU copy of the noise texture (r, g, b, a planes, 0..1) so the white-out test matches the shader. */
    private static float[][] planes;
    private static final int N = 512;
    /** How far cloud bases sway up and down; the same as in the shader. */
    private static final float BASE_SWAY = 90F;
    private static final Matrix4f INV_PROJ = new Matrix4f(), INV_VIEW = new Matrix4f();

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) {
        try {
            CloudBillows.prepare();
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ProjectZero.id("sky_volume"),
                    DefaultVertexFormat.POSITION), s -> shader = s);
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ProjectZero.id("sky_volume_blit"),
                    DefaultVertexFormat.POSITION), s -> blit = s);
        } catch (IOException | RuntimeException ex) {
            failed = true;
            ProjectZero.LOGGER.warn("Sky: could not load the volumetric cloud shader; using sprite clouds", ex);
        }
    }

    /** True when the volumetric pass will draw this frame (so the sprite clouds and the sky halo stay off). */
    public static boolean active(ClientLevel level) {
        return !failed && shader != null && blit != null && SkyState.cloudsOn(level) && ClientConfig.VOLUMETRIC_CLOUDS.get();
    }

    public static boolean render(ClientLevel level, float partial, Matrix4f view) {
        if (!active(level)) return false;
        Minecraft mc = Minecraft.getInstance();
        CloudStatus status = mc.options.getCloudsType();
        if (status == CloudStatus.OFF) return true;
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        com.projectzero.client.FrameTimer.mark("game: rest before the clouds");
        SkyState.update(level, partial, cam);
        ensureNoise();
        RenderTarget main = mc.getMainRenderTarget();
        // The march draws into its own half-size target, so it can read the main depth buffer directly: no
        // full-screen depth copy each frame (the blit back into main never reads depth).
        // The march runs at half resolution, then a soft blit spreads it over the screen.
        int hw = Math.max(1, main.width / 2), hh = Math.max(1, main.height / 2);
        if (half == null || half.width != hw || half.height != hh) {
            if (half != null) half.destroyBuffers();
            half = new TextureTarget(hw, hh, false, Minecraft.ON_OSX);
            half.setClearColor(0F, 0F, 0F, 0F);
            half.setFilterMode(9729); // GL_LINEAR
        }
        half.clear(Minecraft.ON_OSX);
        half.bindWrite(true);

        FogRenderer.levelFogColor();
        float[] fog = RenderSystem.getShaderFogColor();
        Vec3 sky = level.getSkyColor(cam, partial);

        Matrix4f invProj = INV_PROJ.set(RenderSystem.getProjectionMatrix()).invert();
        Matrix4f invView = INV_VIEW.set(view).invert();
        float ox = (float) wrap(cam.x - SkyState.windOffX), oz = (float) wrap(cam.z - SkyState.windOffZ);
        float haze = Math.max(mc.options.getEffectiveRenderDistance() * 16F, 96F);
        int land = FarRenderer.depth();
        // with the far view on, the air is clear for as far as its land is
        if (land != 0) haze = Math.max(haze, FarRenderer.haze() * 0.55F);

        shader.setSampler("FarSampler", land != 0 ? land : main.getDepthTextureId());
        shader.safeGetUniform("Far").set(land != 0 ? FarRenderer.depthA() : 0F, FarRenderer.depthB());
        shader.setSampler("DepthSampler", main.getDepthTextureId());
        shader.setSampler("NoiseSampler", noise);
        int marks = CloudTextures.marks(level, cam, partial), ground = CloudTextures.ground(level, cam);
        shader.setSampler("StirSampler", marks);
        shader.setSampler("GroundSampler", ground);
        shader.safeGetUniform("Stir").set((float) CloudMarks.marks, (float) CloudMarks.lights, (float) CloudMarks.bodies, (float) CloudMarks.beams);
        shader.safeGetUniform("Ground").set(CloudTextures.groundX(cam), CloudTextures.groundZ(cam), CloudTextures.groundScale());
        shader.safeGetUniform("InvProj").set(invProj);
        shader.safeGetUniform("InvView").set(invView);
        shader.safeGetUniform("NoiseOrigin").set(ox, (float) cam.y, oz);
        shader.safeGetUniform("SunDir").set(SkyState.SUN.x, SkyState.SUN.y, SkyState.SUN.z);
        shader.safeGetUniform("LightDir").set(SkyState.LIGHT_DIR.x, SkyState.LIGHT_DIR.y, SkyState.LIGHT_DIR.z);
        shader.safeGetUniform("LightCol").set(SkyState.LIGHT.x, SkyState.LIGHT.y, SkyState.LIGHT.z);
        shader.safeGetUniform("ShadeCol").set(SkyState.SHADE.x, SkyState.SHADE.y, SkyState.SHADE.z);
        shader.safeGetUniform("SkyCol").set((float) sky.x, (float) sky.y, (float) sky.z);
        shader.safeGetUniform("FogCol").set(fog[0], fog[1], fog[2]);
        shader.safeGetUniform("MoonGlow").set(SkyState.moonGlow);
        shader.safeGetUniform("Cloud").set(SkyState.coverage, SkyState.cloudBase, SkyState.cloudThickness,
                Math.max(SkyState.rain, SkyState.thunder));
        shader.safeGetUniform("Layers").set(SkyState.seaStrength, SkyState.seaY, SkyState.thunder, SkyState.evolve);
        shader.safeGetUniform("Sea").set(SkyState.seaThick, SkyState.seaHole, SkyState.seaBillow, SkyState.lift);
        shader.safeGetUniform("Look").set(haze, SkyState.dusk, SkyState.day, status == CloudStatus.FANCY ? 1F : 0.5F);

        RenderSystem.setShader(() -> shader);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        CloudBillows.bind(shader.getId());
        fullScreen();

        main.bindWrite(true);
        blit.setSampler("CloudSampler", half.getColorTextureId());
        blit.safeGetUniform("TexelSize").set(1F / hw, 1F / hh);
        RenderSystem.setShader(() -> blit);
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        fullScreen();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        com.projectzero.client.FrameTimer.mark("mod: clouds");
        return true;
    }

    private static void fullScreen() {
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        buf.addVertex(-1F, -1F, 0F);
        buf.addVertex(1F, -1F, 0F);
        buf.addVertex(1F, 1F, 0F);
        buf.addVertex(-1F, 1F, 0F);
        BufferUploader.drawWithShader(buf.buildOrThrow());
    }

    private static double wrap(double v) {
        return v - Math.floor(v / 8192.0) * 8192.0;
    }

    // ---- tileable noise texture ----

    private static void ensureNoise() {
        if (noise != 0) return;
        int n = N;
        // Floats, not bytes: a tall cloud is a small difference in this noise times 200 blocks, and 256 steps showed as terraces.
        FloatBuffer img = BufferUtils.createFloatBuffer(n * n * 4);
        float[][] pl = new float[4][n * n];
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                float u = x / (float) n, v = y / (float) n;
                pl[0][y * n + x] = fbm(u, v, 8, 5, 11);
                pl[1][y * n + x] = fbm(u, v, 16, 4, 23);
                pl[2][y * n + x] = fbm(u, v, 16, 2, 37);
                pl[3][y * n + x] = fbm(u, v, 4, 4, 51);
                for (int c = 0; c < 4; c++) img.put(pl[c][y * n + x]);
            }
        }
        planes = pl;
        noise = CloudTextures.noise(n, img.flip());
        CloudBillows.upload();
    }

    /** Bilinear, repeating lookup in one noise plane, matching the GPU's linear filter (texel centres at +0.5). */
    private static float sample(int ch, float u, float v) {
        float x = u * N - 0.5F, y = v * N - 0.5F;
        int ix = Mth.floor(x), iy = Mth.floor(y);
        float fx = x - ix, fy = y - iy;
        float[] p = planes[ch];
        int x0 = Math.floorMod(ix, N), x1 = Math.floorMod(ix + 1, N), y0 = Math.floorMod(iy, N), y1 = Math.floorMod(iy + 1, N);
        return Mth.lerp(fy, Mth.lerp(fx, p[y0 * N + x0], p[y0 * N + x1]), Mth.lerp(fx, p[y1 * N + x0], p[y1 * N + x1]));
    }

    private static float sstep(float a, float b, float x) {
        float t = Mth.clamp((x - a) / (b - a), 0F, 1F);
        return t * t * (3F - 2F * t);
    }

    /**
     * How deep in cloud a world point is (0..1), from the same fields the shader marches (without the fine
     * detail), for the white-out fog when you fly into one. Holes blown in the cloud count (§44).
     */
    static float densityAt(double wx, double wy, double wz) {
        float whole = wholeDensityAt(wx, wy, wz);
        return whole <= 0F ? 0F : whole * (1F - CloudMarks.openAt(wx, wy, wz));
    }

    /** The same as if nothing had ever touched the clouds. */
    static float wholeDensityAt(double wx, double wy, double wz) {
        ensureNoise();
        float x = (float) wrap(wx - SkyState.windOffX), z = (float) wrap(wz - SkyState.windOffZ), y = (float) wy;
        float e = SkyState.evolve, dx = e * 0.011F, dz = -e * 0.007F;
        float cover = 0.5F + (0.5F - SkyState.coverage) * 0.42F;
        float best = 0F;
        float base = SkyState.cloudBase;
        float n = sample(0, x / 4096F + dx, z / 4096F + dz) * 0.65F + sample(1, x / 1024F - dx * 2, z / 1024F - dz * 2) * 0.35F;
        float d = Mth.clamp((n - cover) / 0.11F, 0F, 1F);
        if (d > 0.01F) {
            float tall = sstep(0.33F, 0.72F, sample(3, x / 8192F + dx * 0.5F, z / 8192F + dz * 0.5F));
            base += (sample(0, x / 8192F + dx * 0.5F, z / 8192F + dz * 0.5F) - 0.5F) * BASE_SWAY;
            float heave = 0.45F + 0.7F * sstep(0.32F, 0.68F, sample(1, x / 1400F + 0.23F, z / 1400F + 0.23F));
            float top = base + SkyState.cloudThickness * d * heave * (0.22F + 1.15F * tall) + 8F;
            float h = (y - base) / (top - base);
            if (h > 0F && h < 1F) {
                float env = sstep(0F, 0.08F, h) * sstep(1F, 0.5F - 0.3F * d, h);
                best = Math.max(best, Mth.clamp(d * env * 1.7F - 0.3F, 0F, 1F) * 1.6F);
            }
        }
        float wet = Math.max(SkyState.rain, SkyState.thunder);
        if (wet > 0.02F && y > base + 1F && y < base + 12F) best = Math.max(best, wet * 0.8F);
        float sea = SkyState.seaStrength;
        float thick = SkyState.seaThick;
        if (sea > 0.02F && y < SkyState.seaY && y > SkyState.seaY - thick + 2F) {
            float sn = sample(0, x / 2048F + 0.37F + dx * 0.4F, z / 2048F + 0.71F + dz * 0.4F);
            float sd = Mth.clamp((sn - SkyState.seaHole) / 0.2F, 0F, 1F) * sea;
            float top = SkyState.seaY;
            if (SkyState.seaBillow > 0F) {
                float b = sample(1, x / 1024F + dx, z / 1024F + dz) * 0.6F + sample(1, x / 384F - dx, z / 384F - dz) * 0.4F;
                top -= SkyState.seaBillow * (1F - sstep(0.30F, 0.68F, b));
            }
            best = Math.max(best, sd * sstep(top + 1F, top - 5F, y) * 1.2F);
        }
        return Mth.clamp(best, 0F, 1F);
    }

    /** Periodic fractal value noise: {@code period} cells across the tile at the first octave. */
    private static float fbm(float u, float v, int period, int octaves, int seed) {
        float sum = 0F, amp = 0.5F, norm = 0F;
        int p = period;
        for (int o = 0; o < octaves; o++) {
            sum += periodic(u * p, v * p, p, seed + o * 101) * amp;
            norm += amp;
            amp *= 0.5F;
            p *= 2;
        }
        return sum / norm;
    }

    private static float periodic(float x, float y, int p, int seed) {
        int ix = Mth.floor(x), iy = Mth.floor(y);
        float fx = x - ix, fy = y - iy;
        fx = fx * fx * (3F - 2F * fx);
        fy = fy * fy * (3F - 2F * fy);
        int x0 = Math.floorMod(ix, p), x1 = Math.floorMod(ix + 1, p), y0 = Math.floorMod(iy, p), y1 = Math.floorMod(iy + 1, p);
        float a = SkyTextures.hash(x0 + seed * 7919, y0 - seed * 31), b = SkyTextures.hash(x1 + seed * 7919, y0 - seed * 31);
        float c = SkyTextures.hash(x0 + seed * 7919, y1 - seed * 31), d = SkyTextures.hash(x1 + seed * 7919, y1 - seed * 31);
        return Mth.lerp(fy, Mth.lerp(fx, a, b), Mth.lerp(fx, c, d));
    }
}
