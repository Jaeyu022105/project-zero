package com.projectzero.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.projectzero.ProjectZero;
import com.projectzero.rite.ReckoningWorld;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/** The sky over the Reckoning Ground (§24c): dust from edge to edge, a white sun low behind it, sand running over the dunes. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ReckoningSkyEffects extends DimensionSpecialEffects {
    private static final float[] HAZE = {0.86F, 0.69F, 0.46F}, TOP = {0.52F, 0.47F, 0.42F}, GLARE = {1.0F, 0.95F, 0.82F};
    private static final float FAR = 104F, NEAR = 10F;
    /** Where the sun stands: north and low, in front of whoever arrives. */
    private static final Vec3 SUN = new Vec3(0.35, 0.42, -1).normalize();
    private static final int AROUND = 32, UP = 10;

    public ReckoningSkyEffects() { super(Float.NaN, true, SkyType.NORMAL, false, false); }

    @Override public Vec3 getBrightnessDependentFogColor(Vec3 fog, float brightness) { return new Vec3(HAZE[0], HAZE[1], HAZE[2]); }
    @Override public boolean isFoggyAt(int x, int z) { return false; }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partial, Camera camera, Matrix4f view, boolean foggy, Runnable setupFog) {
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        PoseStack pose = new PoseStack();
        pose.mulPose(view);
        Matrix4f m = pose.last().pose();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder dome = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int u = 0; u < UP; u++) for (int a = 0; a < AROUND; a++) {
            corner(dome, m, a, u);
            corner(dome, m, a + 1, u);
            corner(dome, m, a + 1, u + 1);
            corner(dome, m, a, u + 1);
        }
        BufferUploader.drawWithShader(dome.buildOrThrow());
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        disc(m, 9F, 0.95F, 0.8F);
        disc(m, 5.5F, 1F, 1F);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        return true;
    }

    /** The dome's colour: haze at the rim, grey brown above, bleached round the sun. */
    private static void corner(BufferBuilder b, Matrix4f m, int a, int u) {
        double t = a * Math.PI * 2 / AROUND, h = -0.25 + (Math.PI / 2 + 0.25) * u / UP;
        Vec3 d = new Vec3(Math.cos(t) * Math.cos(h), Math.sin(h), Math.sin(t) * Math.cos(h));
        float up = Mth.clamp((float) d.y * 1.25F, 0F, 1F), near = (float) Math.pow(Math.max(0, d.dot(SUN)), 9) * 0.75F;
        up = (float) Math.sqrt(up) * up;
        float[] c = new float[3];
        for (int i = 0; i < 3; i++) c[i] = Mth.lerp(near, Mth.lerp(up, HAZE[i], TOP[i]), GLARE[i]);
        b.addVertex(m, (float) d.x * 100, (float) d.y * 100, (float) d.z * 100).setColor(c[0], c[1], c[2], 1F);
    }

    /** A square sun like the game's own, facing the eye. */
    private static void disc(Matrix4f m, float half, float white, float alpha) {
        Vec3 side = SUN.cross(new Vec3(0, 1, 0)).normalize().scale(half), up = side.cross(SUN).normalize().scale(half), c = SUN.scale(96);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int[] k : new int[][]{{-1, -1}, {1, -1}, {1, 1}, {-1, 1}}) {
            Vec3 p = c.add(side.scale(k[0])).add(up.scale(k[1]));
            b.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(1F, 0.97F * white, 0.88F * white, alpha * (half > 6 ? 0.45F : 1F));
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    @Override public boolean renderClouds(ClientLevel level, int ticks, float partial, PoseStack pose, double x, double y, double z, Matrix4f view) { return true; }

    private static boolean here(Minecraft mc) { return mc.level != null && mc.player != null && mc.level.dimension().equals(ReckoningWorld.KEY); }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!here(Minecraft.getInstance())) return;
        event.setRed(HAZE[0]);
        event.setGreen(HAZE[1]);
        event.setBlue(HAZE[2]);
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        if (!here(Minecraft.getInstance()) || event.getMode() != net.minecraft.client.renderer.FogRenderer.FogMode.FOG_TERRAIN) return;
        event.setNearPlaneDistance(Math.min(NEAR, event.getFarPlaneDistance() * 0.1F));
        event.setFarPlaneDistance(Math.min(FAR, event.getFarPlaneDistance()));
        event.setCanceled(true);
    }

    /** Sand streaming low over the dunes with the wind, and gusts that carry more of it. */
    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!here(mc) || mc.isPaused()) return;
        RandomSource r = mc.level.random;
        double gust = 0.5 + 0.5 * Math.sin(mc.level.getGameTime() * 0.021) * Math.sin(mc.level.getGameTime() * 0.0073);
        BlockParticleOption sand = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState());
        for (int i = 0; i < 3 + gust * 9; i++) {
            double x = mc.player.getX() + (r.nextDouble() - 0.6) * 36, z = mc.player.getZ() + (r.nextDouble() - 0.5) * 36;
            int y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
            mc.level.addParticle(sand, x, y + 0.15 + r.nextDouble() * r.nextDouble() * 1.6, z, 0.35 + gust * 0.5, 0.03, 0.12);
        }
    }
}
