package com.projectzero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.fx.Fx;
import com.projectzero.gates.AncientGate;
import com.projectzero.gates.GateBlock;
import com.projectzero.gates.GateBlockEntity;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateSize;
import com.projectzero.gates.RiftShape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Gates are drawn as a free-floating rift: a bright, dimensional rim around a dark throat,
 * in the gate's rank color (exit rifts pale cyan, sea gates glow teal). Mana streams are pulled into
 * the core from all around. A broken gate (dungeon break) jitters, flickers and bleeds red.
 * The portal blocks are invisible; only the lowest-corner block draws the whole rift.
 */
public class GateRiftRenderer implements BlockEntityRenderer<GateBlockEntity> {
    private static final ResourceLocation CORE = ProjectZero.id("textures/entity/gate/rift_core.png");
    private static final ResourceLocation VOID_BLOCK = ProjectZero.id("textures/entity/gate/rift_block.png");
    private static final ResourceLocation STREAM = ProjectZero.id("textures/entity/gate/rift_stream.png");
    private static final ResourceLocation RING = ProjectZero.id("textures/entity/gate/rift_ring.png");
    private static final ResourceLocation HALO = ProjectZero.id("textures/entity/gate/rift_halo.png");
    private static final int EXIT_COLOR = 0x9FF4FF;
    private static final int SEA_COLOR = 0x2FD8C8;
    private static final int BROKEN_COLOR = 0xFF2020;
    /** Crimson palette for Red Gate rifts (§9). TODO(claude-art): bespoke red-gate rift textures/FX. */
    private static final int RED_GATE_COLOR = 0xE6222E;
    /** White-edged palette for solo Proving Gate rifts (§5). TODO(claude-art): bespoke white-edged rift VFX. */
    /** A gate opened with a Rift Key: gold streams run into it. */
    private static final int KEYED_COLOR = 0xFFC64A;
    private static final int PROVING_GATE_COLOR = 0xEEF6FF;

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
        boolean red = state.getValue(GateBlock.RED);
        boolean proving = state.getValue(GateBlock.PROVING);
        GateRank rank = state.getValue(GateBlock.RANK);
        int rgb = exit ? EXIT_COLOR : proving ? PROVING_GATE_COLOR : red ? RED_GATE_COLOR : rank.argb() & 0xFFFFFF;
        float r = ((rgb >> 16) & 0xFF) / 255F, g = ((rgb >> 8) & 0xFF) / 255F, b = (rgb & 0xFF) / 255F;
        int flowRgb = be.keyOwner() != null ? KEYED_COLOR : proving ? PROVING_GATE_COLOR : red ? RED_GATE_COLOR : sea ? SEA_COLOR : broken ? BROKEN_COLOR : rgb;
        float sr = ((flowRgb >> 16) & 0xFF) / 255F, sg = ((flowRgb >> 8) & 0xFF) / 255F, sb = (flowRgb & 0xFF) / 255F;

        float radius = shape.radius();
        long gameTime = level.getGameTime();
        float t = (gameTime + partialTick) / 20F;
        float breathe = 1F + 0.025F * (float) Math.sin(t * 2.1F);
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

        // Ancient gates: the stones cling to the rift and nothing of the rift reaches past them, so
        // there is no halo, the dark face runs under the stones' inner edge and the glowing lip is
        // thinner than the stones and stays inside their outer edge (it shows where sections fell).
        boolean ancient = isAncient(level, shape, gameTime);
        if (!ancient) {
            disc(pose, buffers.getBuffer(RenderType.eyes(HALO)), radius * 1.45F * breathe, t * 8F, r * 0.55F, g * 0.55F, b * 0.55F, 0F);
            disc(pose, buffers.getBuffer(RenderType.eyes(HALO)), radius * 1.4F * breathe, t * 4F, r * 0.25F, g * 0.25F, b * 0.25F, 0F);
        }
        // Keep the portal face planar and solid. Individual void blocks rise through
        // the plane, then sink behind it, where the opaque face hides them completely.
        Vec3 portalNormal = new Vec3(shape.across().z, 0, shape.across().x);
        Vec3 cameraFromPlane = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(shape.center());
        int visibleFace = cameraFromPlane.dot(portalNormal) >= 0D ? 1 : -1;
        float faceRadius = radius * (ancient ? 0.97F : 0.88F);
        float faceZ = visibleFace * radius * 0.018F;
        flatCore(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(CORE)), faceRadius, faceZ, visibleFace);
        voidBlocks(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(VOID_BLOCK)), radius, faceZ, t, visibleFace);
        suctionStreams(pose, buffers.getBuffer(RenderType.eyes(STREAM)), radius, t, sr, sg, sb, broken);
        if (!ancient) {
            disc(pose, buffers.getBuffer(RenderType.eyes(RING)), radius * breathe, 0F, r * 0.5F + 0.5F, g * 0.5F + 0.5F, b * 0.5F + 0.5F, 0.015F);
            // a second, golden lip turning the other way: this rift was opened with a key
            if (be.keyOwner() != null) disc(pose, buffers.getBuffer(RenderType.eyes(RING)), radius * (1.16F + 0.02F * (float) Math.sin(t * 3F)), t * -12F, sr, sg, sb, 0.02F);
        }
        // Three dimensional toroidal lips catch light at different depths.
        tubeRing(pose, buffers.getBuffer(RenderType.eyes(RING)), radius * 0.98F * (ancient ? 1F : breathe),
                ancient ? Math.min(0.22F, Math.max(0.055F, radius * 0.05F)) : Math.max(0.055F, radius * 0.085F),
                ancient ? 0.16F : radius * 0.11F, t, r, g, b);
        if (broken) {
            // A second, offset ring: the rift is tearing.
            disc(pose, buffers.getBuffer(RenderType.eyes(RING)), radius * (ancient ? 0.94F : 1.12F), -t * 35F, 1F, 0.15F, 0.1F, 0.025F);
        }
        pose.popPose();
    }

    /** A fully opaque, flat disk mapped to the round core texture. */
    private static void flatCore(PoseStack pose, VertexConsumer vc, float radius, float z, int facing) {
        PoseStack.Pose p = pose.last();
        int segments = 64;
        for (int i = 0; i < segments; i++) {
            float a0 = (float) (Math.PI * 2D * i / segments);
            float a1 = (float) (Math.PI * 2D * (i + 1) / segments);
            coreVertex(vc, p, 0F, 0F, z, 0.5F, 0.5F, facing);
            coreVertex(vc, p, radius * Mth.cos(a0), radius * Mth.sin(a0), z,
                    0.5F + 0.5F * Mth.cos(a0), 0.5F - 0.5F * Mth.sin(a0), facing);
            coreVertex(vc, p, radius * Mth.cos(a1), radius * Mth.sin(a1), z,
                    0.5F + 0.5F * Mth.cos(a1), 0.5F - 0.5F * Mth.sin(a1), facing);
            // This render type consumes quads; duplicate the final rim vertex to close
            // each fan triangle without shifting subsequent primitives.
            coreVertex(vc, p, radius * Mth.cos(a1), radius * Mth.sin(a1), z,
                    0.5F + 0.5F * Mth.cos(a1), 0.5F - 0.5F * Mth.sin(a1), facing);
        }
    }

    private static void coreVertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z,
                                   float u, float v, int facing) {
        vc.addVertex(pose, x, y, z).setColor(1F, 1F, 1F, 1F).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0)
                .setNormal(pose, 0F, 0F, facing);
    }

    /** Dark cuboid fragments independently bob through the solid portal plane. */
    private static void voidBlocks(PoseStack pose, VertexConsumer vc, float radius, float faceZ,
                                   float time, int facing) {
        PoseStack.Pose p = pose.last();
        for (int index = 0; index < 72; index++) {
                float u = fract(index * 0.6180339F + 0.137F);
                float v = fract(index * 0.7548777F + 0.419F);
                float angle = u * Mth.TWO_PI;
                float distance = Mth.sqrt(v) * radius * 0.71F;
                float phase = time * 2.15F + index * 1.731F + u * Mth.TWO_PI;
                float size = radius * (0.035F + 0.035F * fract(index * 0.5698403F + 0.263F));
                float x = Mth.cos(angle) * distance + Mth.sin(phase * 0.63F) * radius * 0.009F;
                float y = Mth.sin(angle) * distance + Mth.cos(phase * 0.71F) * radius * 0.009F;
                float z = faceZ + facing * (Mth.sin(phase) * radius * 0.06F);
                float half = size * 0.5F;
                float thick = size * 0.38F;
                drawDarkCube(vc, p, x - half, y - half, z - thick, x + half, y + half, z + thick, index);
        }
    }

    private static float fract(float value) {
        return value - Mth.floor(value);
    }

    private static void drawDarkCube(VertexConsumer vc, PoseStack.Pose p, float x0, float y0, float z0,
                                     float x1, float y1, float z1, int seed) {
        float shade = 0.66F + (seed % 4) * 0.055F;
        cubeFace(vc, p, new float[][]{{x0,y0,z1},{x1,y0,z1},{x1,y1,z1},{x0,y1,z1}}, 0F,0F,1F, shade*0.88F);
        cubeFace(vc, p, new float[][]{{x1,y0,z0},{x0,y0,z0},{x0,y1,z0},{x1,y1,z0}}, 0F,0F,-1F, shade*0.58F);
        cubeFace(vc, p, new float[][]{{x0,y1,z1},{x1,y1,z1},{x1,y1,z0},{x0,y1,z0}}, 0F,1F,0F, shade*1.12F);
        cubeFace(vc, p, new float[][]{{x0,y0,z0},{x1,y0,z0},{x1,y0,z1},{x0,y0,z1}}, 0F,-1F,0F, shade*0.44F);
        cubeFace(vc, p, new float[][]{{x1,y0,z1},{x1,y0,z0},{x1,y1,z0},{x1,y1,z1}}, 1F,0F,0F, shade*0.76F);
        cubeFace(vc, p, new float[][]{{x0,y0,z0},{x0,y0,z1},{x0,y1,z1},{x0,y1,z0}}, -1F,0F,0F, shade*0.66F);
    }

    private static void cubeFace(VertexConsumer vc, PoseStack.Pose p, float[][] q,
                                 float nx, float ny, float nz, float shade) {
        for (int i = 0; i < 4; i++) {
            float[] v = q[i];
            vc.addVertex(p, v[0], v[1], v[2]).setColor(shade, shade, Math.min(1F, shade * 1.16F), 1F)
                    .setUv((i == 1 || i == 2) ? 1F : 0F, (i >= 2) ? 1F : 0F)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(p, nx, ny, nz);
        }
    }

    /** Short luminous streaks visibly contract from the lip down into the throat. */
    private static void suctionStreams(PoseStack pose, VertexConsumer vc, float radius, float time,
                                       float r, float g, float b, boolean broken) {
        PoseStack.Pose p = pose.last();
        int count = 18;
        float speed = broken ? 0.86F : 0.68F;
        for (int i = 0; i < count; i++) {
            float phase = (time * speed + i * 0.381966F) % 1F;
            float progress = phase * phase;
            float angle = i * 2.399963F;
            float ca = (float) Math.cos(angle), sa = (float) Math.sin(angle);
            float startX = radius * 0.94F * ca, startY = radius * 0.94F * sa;
            float endX = 0F, endY = 0F;
            float tail = Math.min(1F, progress + 0.11F);
            float x0 = Mth.lerp(progress, startX, endX), y0 = Mth.lerp(progress, startY, endY);
            float x1 = Mth.lerp(tail, startX, endX), y1 = Mth.lerp(tail, startY, endY);
            float z0 = Mth.lerp(progress, -radius * 0.035F, 0F);
            float z1 = Mth.lerp(tail, -radius * 0.035F, 0F);
            float backZ0 = Mth.lerp(progress, radius * 0.035F, 0F);
            float backZ1 = Mth.lerp(tail, radius * 0.035F, 0F);
            float width = Math.max(0.012F, radius * (0.018F - progress * 0.008F));
            float dx = x1 - x0, dy = y1 - y0, length = Math.max(0.001F, Mth.sqrt(dx * dx + dy * dy));
            float tx = -dy / length * width, ty = dx / length * width;
            float pulse = 0.72F + 0.28F * (float) Math.sin(time * 5F - i * 1.7F);
            emitSuctionRibbon(vc, p, x0, y0, x1, y1, z0, z1, tx, ty, r, g, b, pulse, 1F);
            emitSuctionRibbon(vc, p, x0, y0, x1, y1, backZ0, backZ1, tx, ty, r, g, b, pulse, -1F);
        }
    }

    /** Draw matching, outward-facing ribbons on both portal faces. */
    private static void emitSuctionRibbon(VertexConsumer vc, PoseStack.Pose pose, float x0, float y0,
                                          float x1, float y1, float z0, float z1, float tx, float ty,
                                          float r, float g, float b, float alpha, float facing) {
        float[][] q = {{x0 + tx, y0 + ty, z0, 0F, 0F}, {x0 - tx, y0 - ty, z0, 1F, 0F},
                {x1 - tx, y1 - ty, z1, 1F, 1F}, {x1 + tx, y1 + ty, z1, 0F, 1F}};
        int[] order = facing > 0F ? new int[] {0, 1, 2, 0, 2, 3} : new int[] {3, 2, 1, 3, 1, 0};
        for (int k : order) {
            float[] v = q[k];
            vc.addVertex(pose, v[0], v[1], v[2])
                    .setColor(Math.min(1F, r * 0.75F + 0.25F), Math.min(1F, g * 0.75F + 0.25F),
                            Math.min(1F, b * 0.75F + 0.25F), alpha)
                    .setUv(v[3], v[4]).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(0xF000F0).setNormal(pose, 0F, 0F, facing);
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
        Vec3 across = shape.across();
        Vec3 normal = new Vec3(across.z, 0, across.x);
        RandomSource rs = level.random;
        int count = broken ? 2 : 4;
        for (int i = 0; i < count / 2; i++) {
            // Spawn mirrored pairs so both faces get a steady, balanced mana stream.
            double axial = 0.2 + rs.nextDouble() * 0.8;
            double angle = rs.nextDouble() * Math.PI * 2;
            double planar = Math.sqrt(1 - axial * axial);
            double dist = radius * (1.25 + rs.nextDouble() * 0.85);
            for (double side : new double[] {-1D, 1D}) {
                Vec3 target = c.add(normal.scale(side * radius * 0.025));
                Vec3 start = c.add(across.scale(Math.cos(angle) * planar * dist))
                        .add(0, Math.sin(angle) * planar * dist, 0)
                        .add(normal.scale(side * axial * dist * 0.6));
                Vec3 velocity = target.subtract(start).scale(1 / Fx.INFLOW_DIVISOR);
                level.addParticle(Fx.inflow(rgb, 1.8F + rs.nextFloat() * 0.9F),
                        start.x, start.y, start.z, velocity.x, velocity.y, velocity.z);
            }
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
    /** Ancient ring stones around this rift? Rechecked once a second per rift (the stones rarely change). */
    private static boolean isAncient(Level level, RiftShape shape, long gameTime) {
        long[] cached = ANCIENT.get(shape.min());
        if (cached != null && gameTime - cached[0] < 20 && gameTime >= cached[0]) return cached[1] == 1;
        boolean found = false;
        for (GateSize size : GateSize.values()) {
            if (size.portalWidth() == shape.width() && size.portalHeight() == shape.height()) {
                found = AncientGate.isAncient(level, shape.min(), size, shape.alongX());
                break;
            }
        }
        if (ANCIENT.size() > 256) ANCIENT.clear();
        ANCIENT.put(shape.min().immutable(), new long[] {gameTime, found ? 1 : 0});
        return found;
    }

    private static final Map<net.minecraft.core.BlockPos, long[]> ANCIENT = new java.util.HashMap<>();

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
                // `eyes` uses quads. Keep each face to four vertices; feeding it
                // triangle lists here turns the torus into long, spiky wedges.
                for (int k : new int[] {0,1,2,3}) emitTubeVertex(vc,p,q[k],ns[k],uv[k],r*light,g*light,b*light);
                for (int k : new int[] {3,2,1,0}) {
                    float[] back = {-ns[k][0],-ns[k][1],-ns[k][2]};
                    emitTubeVertex(vc,p,q[k],back,uv[k],r*light*0.72F,g*light*0.72F,b*light*0.72F);
                }
            }
        }
    }

    private static float[] tubePoint(float angle, float around, float major, float tube,
                                    float depth, float time) {
        float pulse = (float) Math.sin(angle * 3F + time * 1.4F) * tube * 0.24F;
        float ring = major + (float) Math.cos(around) * tube + pulse;
        return new float[] {ring * (float) Math.cos(angle), ring * (float) Math.sin(angle),
                depth + (float) Math.sin(around) * tube + (float) Math.sin(angle * 4F - time) * tube * 0.26F};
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
