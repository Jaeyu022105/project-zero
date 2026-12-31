package com.projectzero.client.reach;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.projectzero.ProjectZero;
import com.projectzero.reach.Realm;
import com.projectzero.reach.world.ReachMap;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * The skies of the hidden realms (§16h). Above: a high dark blue with day-stars, a ring of light where a sun would be and gold along
 * the edge. Below: a lid of smoke lit from under, with embers going up. On the tower floors, whichever realm the floor belongs to.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ReachSky extends DimensionSpecialEffects {
    public enum Kind {
        UPPER("upper_reach"), UNDER("under_reach"), FLOORS("reach_floors");

        public final String id;

        Kind(String id) { this.id = id; }
    }

    private static final float[] U_RIM = {0.98F, 0.86F, 0.66F}, U_MID = {0.62F, 0.74F, 0.93F}, U_TOP = {0.13F, 0.22F, 0.47F};
    private static final float[] D_RIM = {0.44F, 0.17F, 0.09F}, D_MID = {0.17F, 0.08F, 0.08F}, D_TOP = {0.05F, 0.035F, 0.045F};
    private static final Vec3 RING = new Vec3(0.25, 0.8, -1).normalize();
    private static final int AROUND = 32, UP = 12;

    public ReachSky(Kind kind) { super(Float.NaN, true, SkyType.NORMAL, false, kind == Kind.UNDER); }

    /** The realm whose light it is here, or null anywhere else. */
    private static @Nullable Realm here() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return null;
        if (mc.level.dimension().equals(Realm.FLOORS)) return ReachMap.cell(mc.player.getX(), mc.player.getZ()) >= 4 ? Realm.UNDER : Realm.UPPER;
        return Realm.of(mc.level);
    }

    private static float[] fog(Realm r) { return r == Realm.UPPER ? new float[]{0.80F, 0.85F, 0.93F} : new float[]{0.23F, 0.10F, 0.075F}; }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fog, float brightness) {
        Realm r = here();
        float[] c = fog(r == null ? Realm.UPPER : r);
        return new Vec3(c[0], c[1], c[2]);
    }

    @Override public boolean isFoggyAt(int x, int z) { return false; }
    @Override public boolean renderClouds(ClientLevel l, int t, float p, PoseStack pose, double x, double y, double z, Matrix4f v) { return true; }
    @Override public boolean renderSnowAndRain(ClientLevel l, int t, float p, net.minecraft.client.renderer.LightTexture lt, double x, double y, double z) { return true; }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partial, Camera camera, Matrix4f view, boolean foggy, Runnable setupFog) {
        boolean above = here() != Realm.UNDER;
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        PoseStack pose = new PoseStack();
        pose.mulPose(view);
        Matrix4f m = pose.last().pose();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float time = ticks + partial;
        for (int u = 0; u < UP; u++) for (int a = 0; a < AROUND; a++) {
            corner(b, m, a, u, above, time);
            corner(b, m, a + 1, u, above, time);
            corner(b, m, a + 1, u + 1, above, time);
            corner(b, m, a, u + 1, above, time);
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
        if (above) {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            stars(m, time);
            ring(m, 26F, 1.1F, 0.85F, time * 0.0006F, 48);
            ring(m, 21F, 0.5F, 0.6F, -time * 0.0009F, 36);
            ring(m, 26F, 4.5F, 0.12F, time * 0.0006F, 48);
        }
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        return true;
    }

    private static void corner(BufferBuilder b, Matrix4f m, int a, int u, boolean above, float time) {
        double t = a * Math.PI * 2 / AROUND, h = -0.5 + (Math.PI / 2 + 0.5) * u / UP;
        Vec3 d = new Vec3(Math.cos(t) * Math.cos(h), Math.sin(h), Math.sin(t) * Math.cos(h));
        float up = Mth.clamp((float) d.y, 0F, 1F);
        float[] rim = above ? U_RIM : D_RIM, mid = above ? U_MID : D_MID, top = above ? U_TOP : D_TOP, c = new float[3];
        float k1 = Mth.clamp(up / 0.22F, 0F, 1F), k2 = Mth.clamp((up - 0.18F) / 0.7F, 0F, 1F);
        float under = above ? 0F : (0.5F + 0.5F * Mth.sin((float) t * 3F + time * 0.004F) * Mth.sin((float) t * 7F - time * 0.0023F)) * (1F - k1) * 0.35F;
        for (int i = 0; i < 3; i++) c[i] = Mth.lerp(k2, Mth.lerp(k1, rim[i], mid[i]), top[i]);
        if (d.y < 0 && above) for (int i = 0; i < 3; i++) c[i] = Mth.lerp((float) Math.min(1, -d.y * 3), c[i], 0.93F);
        b.addVertex(m, (float) d.x * 100, (float) d.y * 100, (float) d.z * 100).setColor(Math.min(1F, c[0] + under), Math.min(1F, c[1] + under * 0.35F), Math.min(1F, c[2] + under * 0.08F), 1F);
    }

    /** Square stars, brighter the higher they stand. */
    private static void stars(Matrix4f m, float time) {
        RandomSource r = RandomSource.create(1616L);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < 420; i++) {
            double t = r.nextDouble() * Math.PI * 2, y = 0.15 + 0.85 * r.nextDouble(), size = 0.10 + r.nextDouble() * r.nextDouble() * 0.28;
            Vec3 d = new Vec3(Math.cos(t) * Math.sqrt(1 - y * y), y, Math.sin(t) * Math.sqrt(1 - y * y));
            float shine = (float) ((y - 0.1) * (0.6 + 0.4 * Math.sin(time * 0.05 + i)));
            quad(b, m, d.scale(97), d, size, size, 0, 1F, 0.97F, 0.88F, Mth.clamp(shine, 0F, 0.95F));
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    /** A great hoop of light in short straight pieces, turning. */
    private static void ring(Matrix4f m, float radius, float half, float alpha, float turn, int n) {
        Vec3 side = RING.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(RING).normalize(), c = RING.scale(92);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < n; i++) {
            double a0 = turn + i * Math.PI * 2 / n, a1 = turn + (i + 1) * Math.PI * 2 / n;
            float w = i % 4 == 0 ? half * 1.6F : half;
            double[][] k = {{a0, radius - w}, {a1, radius - w}, {a1, radius + w}, {a0, radius + w}};
            for (double[] q : k) {
                Vec3 p = c.add(side.scale(Math.cos(q[0]) * q[1])).add(up.scale(Math.sin(q[0]) * q[1]));
                b.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(1F, 0.93F, 0.72F, alpha);
            }
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    private static void quad(BufferBuilder b, Matrix4f m, Vec3 at, Vec3 dir, double w, double h, double spin, float cr, float cg, float cb, float alpha) {
        Vec3 side = dir.cross(new Vec3(0.1, 1, 0)).normalize(), up = side.cross(dir).normalize();
        for (int[] k : new int[][]{{-1, -1}, {1, -1}, {1, 1}, {-1, 1}}) {
            Vec3 p = at.add(side.scale(k[0] * w)).add(up.scale(k[1] * h));
            b.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(cr, cg, cb, alpha);
        }
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        Realm r = here();
        if (r == null || event.getCamera().getFluidInCamera() != net.minecraft.world.level.material.FogType.NONE) return;
        float[] c = fog(r);
        event.setRed(c[0]);
        event.setGreen(c[1]);
        event.setBlue(c[2]);
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        Realm r = here();
        if (r == null || event.getMode() != net.minecraft.client.renderer.FogRenderer.FogMode.FOG_TERRAIN || event.getCamera().getFluidInCamera() != net.minecraft.world.level.material.FogType.NONE) return;
        float far = event.getFarPlaneDistance();
        event.setNearPlaneDistance(far * (r == Realm.UPPER ? 0.45F : 0.12F));
        event.setFarPlaneDistance(r == Realm.UPPER ? far : Math.min(far, 170F));
        event.setCanceled(true);
    }

    /** Above, dust of light sinking; below, ash falling and sparks going up. */
    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Realm r = here();
        if (r == null || mc.isPaused()) return;
        RandomSource rand = mc.level.random;
        for (int i = 0; i < 3; i++) {
            double x = mc.player.getX() + (rand.nextDouble() - 0.5) * 40, y = mc.player.getY() + rand.nextDouble() * 16 - 4, z = mc.player.getZ() + (rand.nextDouble() - 0.5) * 40;
            if (!mc.level.getBlockState(net.minecraft.core.BlockPos.containing(x, y, z)).isAir()) continue;
            if (r == Realm.UNDER) mc.level.addParticle(i == 0 ? ParticleTypes.SMALL_FLAME : ParticleTypes.ASH, x, y, z, 0.01, i == 0 ? 0.05 : 0, 0.01);
            else if (i == 0 && rand.nextInt(4) == 0) mc.level.addParticle(ParticleTypes.END_ROD, x, y, z, 0.01, -0.02, 0.005);
        }
    }
}
