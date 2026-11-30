package com.projectzero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.fx.Fx;
import com.projectzero.gates.GateBlock;
import com.projectzero.gates.GateBlockEntity;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.RiftShape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Gates are drawn as a free-floating rift: a thin bright ring around a dark swirling core,
 * in the gate's rank color (exit rifts pale cyan, sea gates swirl teal). Motes are pulled into
 * the core from all around. A broken gate (dungeon break) jitters, flickers and bleeds red.
 * The portal blocks are invisible; only the lowest-corner block draws the whole rift.
 */
public class GateRiftRenderer implements BlockEntityRenderer<GateBlockEntity> {
    private static final ResourceLocation CORE = ProjectZero.id("textures/entity/gate/rift_core.png");
    private static final ResourceLocation SWIRL = ProjectZero.id("textures/entity/gate/rift_swirl.png");
    private static final ResourceLocation RING = ProjectZero.id("textures/entity/gate/rift_ring.png");
    private static final ResourceLocation HALO = ProjectZero.id("textures/entity/gate/rift_halo.png");
    private static final int EXIT_COLOR = 0x9FF4FF;
    private static final int SEA_COLOR = 0x2FD8C8;
    private static final int BROKEN_COLOR = 0xFF2020;

    /** Last game tick each rift spawned its inflow motes (one batch per tick, not per frame). */
    private static final Map<GateBlockEntity, Long> LAST_SPAWN = new WeakHashMap<>();

    /** Centres of open rifts drawn recently (pos -> {x, y, z, gameTime}), so falling leaves can find them. */
    private static final Map<net.minecraft.core.BlockPos, double[]> RIFTS = new java.util.HashMap<>();
    /** A rift counts as present for this long after it was last drawn (covers glancing away). */
    private static final long RIFT_MEMORY_TICKS = 200;

    /** The closest open rift centre within {@code range} of the point, or null. */
    public static @org.jetbrains.annotations.Nullable Vec3 nearestRift(double x, double y, double z, double range) {
        net.minecraft.client.multiplayer.ClientLevel level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null || RIFTS.isEmpty()) return null;
        long now = level.getGameTime();
        double best = range * range;
        Vec3 out = null;
        var it = RIFTS.values().iterator();
        while (it.hasNext()) {
            double[] r = it.next();
            if (now - (long) r[3] > RIFT_MEMORY_TICKS || now < (long) r[3]) { it.remove(); continue; }
            double dx = r[0] - x, dy = r[1] - y, dz = r[2] - z, d = dx * dx + dy * dy + dz * dz;
            if (d < best) { best = d; out = new Vec3(r[0], r[1], r[2]); }
        }
        return out;
    }

    public GateRiftRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(GateBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        Level level = be.getLevel();
        if (level == null) return;
        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof GateBlock)) return;
        RiftShape shape = RiftShape.ifCorner(level, be.getBlockPos());
        if (shape == null) return;

        boolean exit = state.getValue(GateBlock.EXIT);
        boolean sea = state.getValue(GateBlock.SEA);
        boolean broken = state.getValue(GateBlock.BROKEN);
        GateRank rank = state.getValue(GateBlock.RANK);
        int rgb = exit ? EXIT_COLOR : rank.argb() & 0xFFFFFF;
        float r = ((rgb >> 16) & 0xFF) / 255F, g = ((rgb >> 8) & 0xFF) / 255F, b = (rgb & 0xFF) / 255F;
        int swirlRgb = sea ? SEA_COLOR : broken ? BROKEN_COLOR : rgb;
        float sr = ((swirlRgb >> 16) & 0xFF) / 255F, sg = ((swirlRgb >> 8) & 0xFF) / 255F, sb = (swirlRgb & 0xFF) / 255F;

        float radius = shape.radius();
        long gameTime = level.getGameTime();
        float t = (gameTime + partialTick) / 20F;
        float breathe = 1F + 0.025F * (float) Math.sin(t * 2.1F);
        float spinMul = broken ? 1.35F : 1F;
        if (broken) {
            // Unstable: random flicker and a shaking ring.
            RandomSource rs = RandomSource.create(gameTime * 31L + be.getBlockPos().asLong());
            breathe *= 0.94F + rs.nextFloat() * 0.12F;
            if (rs.nextInt(6) == 0) { r = g = b = 1F; }
        }

        spawnInflow(level, be, shape, gameTime, sea ? SEA_COLOR : broken ? BROKEN_COLOR : rgb, broken);
        if (!exit) RIFTS.put(be.getBlockPos().immutable(), new double[]{shape.center().x, shape.center().y, shape.center().z, gameTime});

        pose.pushPose();
        Vec3 c = shape.center();
        pose.translate(c.x - be.getBlockPos().getX(), c.y - be.getBlockPos().getY(), c.z - be.getBlockPos().getZ());
        if (!shape.alongX()) pose.mulPose(Axis.YP.rotationDegrees(90F));

        disc(pose, buffers.getBuffer(RenderType.eyes(HALO)), radius * 1.45F * breathe, t * 8F, r * 0.55F, g * 0.55F, b * 0.55F, 0F);
        disc(pose, buffers.getBuffer(RenderType.eyes(HALO)), radius * 1.4F * breathe, t * 4F, r * 0.25F, g * 0.25F, b * 0.25F, 0F);
        // The mouth has a raised lip and a deep, receding throat. Keep the animated
        // texture small at the back so the portal reads as a hole, not a spinning card.
        funnelBand(pose, buffers.getBuffer(RenderType.eyes(RING)), radius * 0.9F, radius * 0.64F, 0.01F, -radius * 0.10F, t, r * 0.42F, g * 0.42F, b * 0.42F);
        funnelBand(pose, buffers.getBuffer(RenderType.eyes(RING)), radius * 0.64F, radius * 0.4F, -radius * 0.10F, -radius * 0.26F, t, sr * 0.52F, sg * 0.52F, sb * 0.52F);
        funnelBand(pose, buffers.getBuffer(RenderType.eyes(RING)), radius * 0.4F, radius * 0.2F, -radius * 0.26F, -radius * 0.43F, t, sr * 0.36F, sg * 0.36F, sb * 0.36F);
        disc(pose, buffers.getBuffer(RenderType.entityTranslucent(CORE)), radius * 0.22F, -t * 3F * spinMul, 0.12F, 0.1F, 0.2F, -radius * 0.46F);
        disc(pose, buffers.getBuffer(RenderType.eyes(SWIRL)), radius * 0.2F, -t * 10F * spinMul, sr * 0.8F, sg * 0.8F, sb * 0.8F, -radius * 0.45F);
        disc(pose, buffers.getBuffer(RenderType.eyes(RING)), radius * breathe, 0F, r * 0.5F + 0.5F, g * 0.5F + 0.5F, b * 0.5F + 0.5F, 0.015F);
        // Three dimensional toroidal lips catch light at different depths.
        tubeRing(pose, buffers.getBuffer(RenderType.eyes(RING)), radius * 0.98F * breathe,
                Math.max(0.055F, radius * 0.085F), radius * 0.11F, t, r, g, b);
        tubeRing(pose, buffers.getBuffer(RenderType.eyes(RING)), radius * 0.75F,
                Math.max(0.03F, radius * 0.04F), -radius * 0.09F, -t * 0.35F,
                sr * 0.68F + 0.3F, sg * 0.68F + 0.3F, sb * 0.68F + 0.3F);
        if (broken) {
            // A second, offset ring: the rift is tearing.
            disc(pose, buffers.getBuffer(RenderType.eyes(RING)), radius * 1.12F, -t * 35F, 1F, 0.15F, 0.1F, 0.025F);
        }
        pose.popPose();
    }

    private static void funnelBand(PoseStack pose, VertexConsumer vc, float outer, float inner,
                                   float outerZ, float innerZ, float time, float r, float g, float b) {
        PoseStack.Pose p = pose.last(); int segments = 48;
        for (int i=0;i<segments;i++) {
            float a0=(float)(Math.PI*2*i/segments), a1=(float)(Math.PI*2*(i+1)/segments);
            float wobble=(float)Math.sin(a0*5F-time*0.7F)*outer*0.012F;
            float[][] q={{(outer+wobble)*(float)Math.cos(a0),(outer+wobble)*(float)Math.sin(a0),outerZ},
                    {(outer+wobble)*(float)Math.cos(a1),(outer+wobble)*(float)Math.sin(a1),outerZ},
                    {inner*(float)Math.cos(a1),inner*(float)Math.sin(a1),innerZ},
                    {inner*(float)Math.cos(a0),inner*(float)Math.sin(a0),innerZ}};
            float[][] uv={{0,0},{1,0},{1,1},{0,1}}; int[] order={0,1,2,0,2,3};
            for(int k:order) emitTubeVertex(vc,p,q[k],new float[]{0,0,1},uv[k],r,g,b);
            for(int n:new int[]{3,2,1,3,1,0}) emitTubeVertex(vc,p,q[n],new float[]{0,0,-1},uv[n],r*0.48F,g*0.48F,b*0.48F);
        }
    }

    /** Motes appear around the rift and get pulled into its core. */
    private static void spawnInflow(Level level, GateBlockEntity be, RiftShape shape, long gameTime, int rgb, boolean broken) {
        Long last = LAST_SPAWN.get(be);
        if (last != null && last == gameTime) return;
        LAST_SPAWN.put(be, gameTime);
        if (Minecraft.getInstance().isPaused()) return;
        Vec3 c = shape.center();
        float radius = shape.radius();
        RandomSource rs = level.random;
        int count = broken ? 1 : 2;
        for (int i = 0; i < count; i++) {
            // A random point on a sphere shell 1.4x-2.4x the ring radius, flattened toward the portal plane.
            double u = rs.nextDouble() * 2 - 1, a = rs.nextDouble() * Math.PI * 2;
            double s = Math.sqrt(1 - u * u);
            double dist = radius * (1.4 + rs.nextDouble());
            Vec3 across = shape.across();
            Vec3 normal = new Vec3(across.z, 0, across.x);
            Vec3 start = c.add(across.scale(Math.cos(a) * s * dist)).add(0, Math.sin(a) * s * dist, 0)
                    .add(normal.scale(u * dist * 0.6));
            Vec3 v = c.subtract(start).scale(1 / Fx.INFLOW_DIVISOR);
            level.addParticle(Fx.inflow(rgb, 1.2F + rs.nextFloat() * 0.6F), start.x, start.y, start.z, v.x, v.y, v.z);
        }
        if (broken && rs.nextInt(3) == 0) {
            // Bleeding outward too.
            level.addParticle(Fx.spark(BROKEN_COLOR, 1.4F), c.x, c.y, c.z,
                    (rs.nextDouble() - 0.5) * 0.3, (rs.nextDouble() - 0.5) * 0.3, (rs.nextDouble() - 0.5) * 0.3);
        }
    }

    /** A square textured quad of half-size {@code half}, spun {@code deg} degrees, drawn both ways round. */
    private static void disc(PoseStack pose, VertexConsumer vc, float half, float deg,
                             float r, float g, float b, float depth) {
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(deg % 360F));
        PoseStack.Pose p = pose.last();
        quad(vc, p, half, depth, r, g, b, 1F);
        quad(vc, p, half, -depth, r, g, b, -1F);
        pose.popPose();
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose p, float s, float z,
                             float r, float g, float b, float facing) {
        float[][] corners = facing > 0
                ? new float[][] {{-s, -s, 0, 1}, {s, -s, 1, 1}, {s, s, 1, 0}, {-s, s, 0, 0}}
                : new float[][] {{-s, s, 0, 0}, {s, s, 1, 0}, {s, -s, 1, 1}, {-s, -s, 0, 1}};
        for (float[] c : corners) {
            vc.addVertex(p, c[0], c[1], z)
                    .setColor(r, g, b, 1F)
                    .setUv(c[2], c[3])
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(0xF000F0)
                    .setNormal(p, 0F, 0F, facing);
        }
    }

    /** Raised and recessed tube rings add visible parallax around the otherwise planar rift. */
    private static void tubeRing(PoseStack pose, VertexConsumer vc, float major, float tube,
                                 float depth, float time, float r, float g, float b) {
        PoseStack.Pose p = pose.last();
        int segments = 36, sides = 6;
        for (int i = 0; i < segments; i++) {
            float u0 = i / (float) segments, u1 = (i + 1) / (float) segments;
            float a0 = (float) (Math.PI * 2.0 * u0), a1 = (float) (Math.PI * 2.0 * u1);
            for (int j = 0; j < sides; j++) {
                float v0 = j / (float) sides, v1 = (j + 1) / (float) sides;
                float b0 = (float) (Math.PI * 2.0 * v0), b1 = (float) (Math.PI * 2.0 * v1);
                float[][] q = {tubePoint(a0,b0,major,tube,depth,time), tubePoint(a1,b0,major,tube,depth,time),
                        tubePoint(a1,b1,major,tube,depth,time), tubePoint(a0,b1,major,tube,depth,time)};
                float[][] ns = {tubeNormal(a0,b0), tubeNormal(a1,b0), tubeNormal(a1,b1), tubeNormal(a0,b1)};
                float light = 0.62F + 0.38F * Math.max(0F, -ns[0][0] * 0.35F + ns[0][1] * 0.8F + ns[0][2] * 0.3F);
                float[][] uv = {{0.5F,0.015F},{0.5F,0.015F},{0.5F,0.015F},{0.5F,0.015F}};
                int[] order = {0,1,2,0,2,3};
                for (int k : order) emitTubeVertex(vc,p,q[k],ns[k],uv[k],r*light,g*light,b*light);
                for (int k : new int[] {3,2,1,3,1,0}) {
                    float[] back = {-ns[k][0],-ns[k][1],-ns[k][2]};
                    emitTubeVertex(vc,p,q[k],back,uv[k],r*light*0.72F,g*light*0.72F,b*light*0.72F);
                }
            }
        }
    }

    private static float[] tubePoint(float angle, float around, float major, float tube,
                                    float depth, float time) {
        float pulse = (float) Math.sin(angle * 3F + time * 1.4F) * tube * 0.12F;
        float ring = major + (float) Math.cos(around) * tube + pulse;
        return new float[] {ring * (float) Math.cos(angle), ring * (float) Math.sin(angle),
                depth + (float) Math.sin(around) * tube + (float) Math.sin(angle * 4F - time) * tube * 0.12F};
    }

    private static float[] tubeNormal(float angle, float around) {
        float radial = (float) Math.cos(around);
        return new float[] {radial * (float) Math.cos(angle), radial * (float) Math.sin(angle), (float) Math.sin(around)};
    }

    private static void emitTubeVertex(VertexConsumer vc, PoseStack.Pose pose, float[] pos,
                                       float[] normal, float[] uv, float r, float g, float b) {
        vc.addVertex(pose,pos[0],pos[1],pos[2]).setColor(r,g,b,1F).setUv(uv[0],uv[1])
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0)
                .setNormal(pose,normal[0],normal[1],normal[2]);
    }

    @Override
    public boolean shouldRenderOffScreen(GateBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public boolean shouldRender(GateBlockEntity be, Vec3 cameraPos) {
        return Vec3.atCenterOf(be.getBlockPos()).closerThan(cameraPos, getViewDistance());
    }
}
