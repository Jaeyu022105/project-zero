package com.projectzero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.transport.TrainConsist;
import com.projectzero.transport.TrainEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.RenderTypeHelper;
import net.minecraftforge.client.model.data.ModelData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws a moving {@link TrainEntity} from its consist (DESIGN-DOCUMENT §16f live trains).
 *
 * <p>The consist's block models are baked once per consist and direction into a list of quads with the faces
 * between solid neighbours already dropped, so a frame only streams quads (no model lookups, no per-block work).
 * Each block column is lit from the world where it is right now (dark in the tunnel, bright on the platform) and
 * skipped outside the train's two clip columns, which is how the train comes out of, and goes into, the tunnel's
 * black back wall.
 */
public class TrainEntityRenderer extends EntityRenderer<TrainEntity> {
    private record Q(BakedQuad quad, float r, float g, float b) {}

    private static final class CellMesh {
        final int dx, dy, dz, along;
        final Map<RenderType, List<Q>> quads = new HashMap<>();
        /** Driving wheel quarters turn about their wheel's centre as the train moves (owner playtest 2026-12-19). */
        boolean wheel;
        float cx, cy, cz;

        CellMesh(int dx, int dy, int dz, int along) {
            this.dx = dx;
            this.dy = dy;
            this.dz = dz;
            this.along = along;
        }
    }

    private static final Map<String, List<CellMesh>> MESHES = new HashMap<>();

    /** The body on the graphics card, numbered by {@code along} from {@code first}, and what is still drawn each frame. */
    private record Body(TrainBatch.Model model, int first, List<CellMesh> rest) {}

    private static final Map<String, Body> BODIES = new HashMap<>();

    /** Windows wait for the water and the clouds, and wheels turn. */
    private static boolean streamed(CellMesh c, RenderType rt) {
        return c.wheel || rt == WindowPanes.PANE;
    }

    /** How far to the clockwise side the middle of the train lies in the mesh. */
    private static double middle(Direction f) {
        Direction side = f.getClockWise();
        int[] mid = TrainConsist.offset(f, 0, 0, 2);
        return mid[0] * side.getStepX() + mid[2] * side.getStepZ();
    }

    /** The middle of a column's floor in the mesh: its x or z. */
    private static double columnAt(int forward, int side, int along, double midLat) {
        return forward * along + side * midLat + 0.5;
    }

    private static Body body(TrainConsist c, Direction f) {
        return BODIES.computeIfAbsent(c.id + "/" + f.getName(), k -> {
            List<CellMesh> mesh = mesh(c, f);
            int lo = mesh.stream().mapToInt(m -> m.along).min().orElse(0), hi = mesh.stream().mapToInt(m -> m.along).max().orElse(0);
            TrainBatch.Model model = new TrainBatch.Model(Math.max(1, hi - lo + 1), 1);
            Direction side = f.getClockWise();
            double midLat = middle(f);
            for (CellMesh m : mesh) {
                model.at((float) (m.dx - columnAt(f.getStepX(), side.getStepX(), m.along, midLat)), m.dy,
                        (float) (m.dz - columnAt(f.getStepZ(), side.getStepZ(), m.along, midLat)));
                m.quads.forEach((rt, qs) -> {
                    if (!streamed(m, rt)) for (Q q : qs) model.quad(rt, q.quad(), q.r(), q.g(), q.b(), m.along - lo, 0);
                });
            }
            return new Body(model.done(), lo, mesh.stream().filter(m -> m.quads.keySet().stream().anyMatch(rt -> streamed(m, rt))).toList());
        });
    }

    public TrainEntityRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(TrainEntity e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public boolean shouldRender(TrainEntity e, Frustum frustum, double x, double y, double z) {
        return e.consist() != null && frustum.isVisible(e.getBoundingBoxForCulling());
    }

    /** Resource reloads re-bake the models, so the cached quads go with them. */
    public static void clearCache() {
        MESHES.clear();
        List<Body> old = List.copyOf(BODIES.values());
        BODIES.clear();
        com.mojang.blaze3d.systems.RenderSystem.recordRenderCall(() -> old.forEach(b -> b.model().close()));
    }

    private static List<CellMesh> mesh(TrainConsist c, Direction f) {
        String key = c.id + "/" + f.getName();
        List<CellMesh> m = MESHES.get(key);
        if (m != null) return m;
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        Map<Long, BlockState> states = new HashMap<>();
        Map<Long, int[]> offs = new HashMap<>();
        for (TrainConsist.Cell cell : c.cells()) {
            int[] o = TrainConsist.offset(f, cell.x(), cell.y(), cell.z());
            long k = BlockPos.asLong(o[0], o[1], o[2]);
            states.put(k, TrainConsist.worldState(cell, f, false, false));
            offs.put(k, o);
        }
        m = new ArrayList<>();
        RandomSource rand = RandomSource.create();
        for (Map.Entry<Long, BlockState> en : states.entrySet()) {
            BlockState st = en.getValue();
            if (st.getRenderShape() != RenderShape.MODEL) continue;
            int[] o = offs.get(en.getKey());
            CellMesh cm = new CellMesh(o[0], o[1], o[2], o[0] * f.getStepX() + o[2] * f.getStepZ());
            cm.wheel = st.getBlock() instanceof com.projectzero.transport.block.LocoWheelBlock;
            BakedModel model = dispatcher.getBlockModel(st);
            rand.setSeed(42L);
            for (RenderType rt : model.getRenderTypes(st, rand, ModelData.EMPTY)) {
                List<Q> list = new ArrayList<>();
                for (Direction side : Direction.values()) {
                    BlockState n = states.get(BlockPos.asLong(o[0] + side.getStepX(), o[1] + side.getStepY(), o[2] + side.getStepZ()));
                    if (n != null && n.canOcclude() && n.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) continue;
                    rand.setSeed(42L);
                    for (BakedQuad q : model.getQuads(st, side, rand, ModelData.EMPTY, rt)) list.add(tinted(st, q));
                }
                rand.setSeed(42L);
                for (BakedQuad q : model.getQuads(st, null, rand, ModelData.EMPTY, rt)) list.add(tinted(st, q));
                if (!list.isEmpty()) cm.quads.put(rt == RenderType.translucent() ? WindowPanes.PANE : RenderTypeHelper.getEntityRenderType(rt, false), list);
            }
            if (!cm.quads.isEmpty()) m.add(cm);
        }
        groupWheels(m, f);
        MESHES.put(key, m);
        return m;
    }

    /** Pairs the 2x2 driving wheel quarters (two columns, two rows) on each side into wheels with one centre. */
    private static void groupWheels(List<CellMesh> m, Direction f) {
        Map<Integer, List<CellMesh>> rows = new HashMap<>();
        for (CellMesh cm : m) if (cm.wheel) rows.computeIfAbsent(f.getAxis() == Direction.Axis.X ? cm.dz : cm.dx, k -> new ArrayList<>()).add(cm);
        for (List<CellMesh> row : rows.values()) {
            int min = Integer.MAX_VALUE;
            for (CellMesh cm : row) min = Math.min(min, cm.along);
            Map<Integer, List<CellMesh>> wheels = new HashMap<>();
            for (CellMesh cm : row) wheels.computeIfAbsent(Math.floorDiv(cm.along - min, 2), k -> new ArrayList<>()).add(cm);
            for (List<CellMesh> w : wheels.values()) {
                float x = 0, y = 0, z = 0;
                for (CellMesh cm : w) {
                    x += cm.dx + 0.5F;
                    y += cm.dy + 0.5F;
                    z += cm.dz + 0.5F;
                }
                for (CellMesh cm : w) {
                    cm.cx = x / w.size();
                    cm.cy = y / w.size();
                    cm.cz = z / w.size();
                }
            }
        }
    }

    private static Q tinted(BlockState st, BakedQuad q) {
        if (!q.isTinted()) return new Q(q, 1.0F, 1.0F, 1.0F);
        int c = Minecraft.getInstance().getBlockColors().getColor(st, null, null, q.getTintIndex());
        return new Q(q, ((c >> 16) & 255) / 255.0F, ((c >> 8) & 255) / 255.0F, (c & 255) / 255.0F);
    }

    private static final double[] STRAIGHT = {0.0, 0.0, 0.0};

    @Override
    public void render(TrainEntity e, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        TrainConsist c = e.consist();
        if (c == null || e.level() == null) return;
        Direction f = e.forward();
        List<CellMesh> mesh = mesh(c, f);
        double o = e.offsetAt(partialTick);
        BlockPos a = e.anchor();
        int anchorAlong = TrainEntity.along(f, a.getX(), a.getZ());
        int lo = e.clipLo(), hi = e.clipHi();
        int shift = (int) Math.floor(o + 0.5);
        Map<Integer, Integer> light = new HashMap<>();
        pose.pushPose();
        // all is drawn from the stop, wherever the entity itself is (it runs along with its passengers)
        pose.translate(a.getX() + 0.5 - Mth.lerp(partialTick, e.xOld, e.getX()), a.getY() + 1.0 - Mth.lerp(partialTick, e.yOld, e.getY()),
                a.getZ() + 0.5 - Mth.lerp(partialTick, e.zOld, e.getZ()));
        pose.pushPose();
        // the stop is anchor + 0.5, 1, 0.5; the train is drawn o blocks along from there
        pose.translate(-0.5 + f.getStepX() * o, -1.0, -0.5 + f.getStepZ() * o);
        // a train on a station's side track bends over onto the line's track past the platforms: each column of
        // the train follows the bend, each car in one piece on its two bogies
        boolean merges = e.merges();
        double front = anchorAlong + o + 0.5;
        Map<Integer, double[]> leans = new HashMap<>();
        Direction side = f.getClockWise();
        double midLat = middle(f);
        boolean batch = TrainBatch.usable(pose);
        if (batch) {
            Body body = body(c, f);
            TrainBatch.Live live = TrainBatch.live(e, body.model());
            org.joml.Matrix4f from = pose.last().pose();
            boolean relight = live.relight(e.tickCount);
            for (int i = 0; i < body.model().columns; i++) {
                int k = body.first() + i;
                double along = anchorAlong + k + o;
                if (along < lo || along > hi + 0.999) {
                    live.hide(i);
                    continue;
                }
                double[] lean = merges ? leans.computeIfAbsent(k, n -> e.lean(front, 0.5 - n, 2.5)) : STRAIGHT;
                double x = columnAt(f.getStepX(), side.getStepX(), k, midLat), z = columnAt(f.getStepZ(), side.getStepZ(), k, midLat);
                live.place(i, from.m30() + x + f.getStepX() * lean[0] + side.getStepX() * lean[1], from.m31(),
                        from.m32() + z + f.getStepZ() * lean[0] + side.getStepZ() * lean[1], -lean[2], 0.0F);
                if (relight || !live.lit(i)) {
                    live.light(i, 0, TrainWalker.lamplight(LevelRenderer.getLightColor(e.level(), a.offset(
                            Mth.floor(x) + f.getStepX() * shift, 1, Mth.floor(z) + f.getStepZ() * shift))));
                }
            }
            TrainBatch.draw(live);
            mesh = body.rest();
        }
        // one render type at a time: a buffer source may close the previous type's buffer when asked for another
        List<CellMesh> visible = new ArrayList<>();
        java.util.Set<RenderType> types = new java.util.LinkedHashSet<>();
        for (CellMesh cm : mesh) {
            double along = anchorAlong + cm.along + o;
            if (along < lo || along > hi + 0.999) continue;
            visible.add(cm);
            types.addAll(cm.quads.keySet());
            if (!light.containsKey(cm.along)) {
                BlockPos at = a.offset(cm.dx + f.getStepX() * shift, 1, cm.dz + f.getStepZ() * shift);
                light.put(cm.along, TrainWalker.lamplight(LevelRenderer.getLightColor(e.level(), at)));
            }
        }
        // the wheels roll: one block of travel turns a wheel of radius one block by one radian
        org.joml.Quaternionf spin = new org.joml.Quaternionf().rotateAxis((float) o,
                f.getStepZ(), 0.0F, -f.getStepX());
        for (RenderType rt : types) {
            VertexConsumer vc = WindowPanes.buffer(rt, buffers);
            for (CellMesh cm : visible) {
                List<Q> qs = cm.quads.get(rt);
                if (qs == null || batch && !streamed(cm, rt)) continue;
                int lc = light.get(cm.along);
                pose.pushPose();
                if (merges) {
                    double[] lean = leans.computeIfAbsent(cm.along, k -> e.lean(front, 0.5 - k, 2.5));
                    double th = lean[2];
                    double l = cm.dx * side.getStepX() + cm.dz * side.getStepZ() - midLat;
                    double sh = lean[0] - l * Math.sin(th), lt = lean[1] + l * (Math.cos(th) - 1.0);
                    pose.translate(f.getStepX() * sh + side.getStepX() * lt, 0.0, f.getStepZ() * sh + side.getStepZ() * lt);
                    if (th != 0.0) {
                        pose.translate(cm.dx + 0.5, 0.0, cm.dz + 0.5);
                        pose.mulPose(com.mojang.math.Axis.YP.rotation((float) -th));
                        pose.translate(-(cm.dx + 0.5), 0.0, -(cm.dz + 0.5));
                    }
                }
                if (cm.wheel) {
                    pose.translate(cm.cx, cm.cy, cm.cz);
                    pose.mulPose(spin);
                    pose.translate(cm.dx - cm.cx, cm.dy - cm.cy, cm.dz - cm.cz);
                } else {
                    pose.translate(cm.dx, cm.dy, cm.dz);
                }
                PoseStack.Pose p = pose.last();
                for (Q q : qs) {
                    vc.putBulkData(p, q.quad(), q.r(), q.g(), q.b(), 1.0F, lc, OverlayTexture.NO_OVERLAY);
                }
                pose.popPose();
            }
        }
        pose.popPose();
        // the people aboard: the conductor stays at the post while the train pulls in or out
        double turn = f.toYRot() - Direction.WEST.toYRot();
        TrainCrewRenderer.render(e, c, e.crew(), e.takenSeats(), -1, (x, y, z) -> {
            double A = anchorAlong - x + o;
            if (A < lo || A > hi + 0.999) return null;
            double[] lean = e.lean(front, x + 0.5, z + 0.5);
            double fwd = o - x + lean[0], lat = -z + lean[1];              // rows count away from the clockwise side
            return new double[]{a.getX() + 0.5 + f.getStepX() * fwd + side.getStepX() * lat, a.getY() + y,
                    a.getZ() + 0.5 + f.getStepZ() * fwd + side.getStepZ() * lat, turn + Math.toDegrees(lean[2])};
        }, a.getX() + 0.5, a.getY() + 1.0, a.getZ() + 0.5, partialTick, pose, buffers);
        pose.popPose();
        super.render(e, yaw, partialTick, pose, buffers, packedLight);
    }
}
