package com.projectzero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.transport.LinePath;
import com.projectzero.transport.LineTrainEntity;
import com.projectzero.transport.TrainCars;
import com.projectzero.transport.TrainConsist;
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
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Draws a {@link LineTrainEntity} on its rail line (DESIGN-DOCUMENT §16f): the consist's block models are baked
 * once (faces between solid neighbours dropped), then every block column is put at its own place on the path and
 * turned to the line's direction there, so a long train follows a curve car by car instead of sticking out of it.
 */
public class LineTrainRenderer extends EntityRenderer<LineTrainEntity> {
    private static void draw(RenderType rt, List<Cell> mesh, PoseStack.Pose[] poses, int[] lights, int n, int partly, MultiBufferSource buffers) {
        VertexConsumer vc = WindowPanes.buffer(rt, buffers);
        for (int k = 0; k < n; k++) {
            List<Q> qs = mesh.get(k).quads.get(rt);
            if (qs == null || k < partly && !streamed(mesh.get(k), rt)) continue;
            PoseStack.Pose pp = poses[k];
            int lc = lights[k];
            for (Q q : qs) vc.putBulkData(pp, q.quad(), q.r(), q.g(), q.b(), 1.0F, lc, OverlayTexture.NO_OVERLAY);
        }
    }

    record Q(BakedQuad quad, float r, float g, float b) {}

    static final class Cell {
        final int x, y, z;
        final Map<RenderType, List<Q>> quads = new HashMap<>();
        boolean wheel, glows;
        float wx, wy, wz;   // wheel centre in the consist's frame

        Cell(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private static final Map<String, List<Cell>> MESHES = new HashMap<>();
    /** The body on the graphics card, without the cells that are still drawn each frame ({@link #streamed}). */
    private static final Map<String, TrainBatch.Model> MODELS = new HashMap<>();
    /** Lights are numbered by height and row; the running gear lies {@link #UNDER} the floor, below zero. */
    private static final int ROWS = 5, UNDER = 1;

    private static int lightOf(Cell c) {
        return (c.y + UNDER) * ROWS + c.z;
    }

    /** Windows wait for the water and the clouds, and wheels turn. */
    private static boolean streamed(Cell c, RenderType rt) {
        return c.wheel || rt == WindowPanes.PANE;
    }

    private static TrainBatch.Model model(TrainConsist c, int open) {
        return MODELS.computeIfAbsent(c.id + open, k -> {
            List<Cell> mesh = mesh(c, open);
            int columns = 0, high = 0;
            for (Cell m : mesh) {
                columns = Math.max(columns, m.x + 1);
                high = Math.max(high, m.y + 1);
            }
            TrainBatch.Model out = new TrainBatch.Model(columns, (high + UNDER) * ROWS);
            for (Cell m : mesh) {
                out.at(-0.5F, m.y, m.z - 2.5F);
                m.quads.forEach((rt, qs) -> {
                    if (!streamed(m, rt)) for (Q q : qs) out.quad(rt, q.quad(), q.r(), q.g(), q.b(), m.x, lightOf(m));
                });
            }
            return out.done();
        });
    }

    /** The cells whose block stands by itself in the light: each is lit from where it is. */
    private static int lightAt(LineTrainEntity e, Column col, Cell cm, BlockPos.MutableBlockPos at) {
        double side = cm.z - 2.0;
        at.set(Mth.floor(col.x + Math.sin(col.turn) * side), Mth.floor(col.y + cm.y + 0.5), Mth.floor(col.z + Math.cos(col.turn) * side));
        return TrainWalker.lamplight(LevelRenderer.getLightColor(e.level(), at));
    }

    public LineTrainRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.0F;
    }

    public static void clearCache() {
        MESHES.clear();
        RESTS.clear();
        List<TrainBatch.Model> old = List.copyOf(MODELS.values());
        MODELS.clear();
        com.mojang.blaze3d.systems.RenderSystem.recordRenderCall(() -> old.forEach(TrainBatch.Model::close));
    }

    @Override
    public ResourceLocation getTextureLocation(LineTrainEntity e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public boolean shouldRender(LineTrainEntity e, Frustum frustum, double x, double y, double z) {
        return e.consist() != null && e.path() != null && frustum.isVisible(e.getBoundingBoxForCulling());
    }

    /** The consist baked in its own frame (forward = local west, so cell offsets are the consist's x, y, z). */
    static List<Cell> mesh(TrainConsist c, int open) {
        List<Cell> m = MESHES.get(c.id + open);
        if (m != null) return m;
        Direction f = Direction.WEST;
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        Map<Long, BlockState> states = new HashMap<>();
        for (TrainConsist.Cell cell : c.cells()) {
            states.put(BlockPos.asLong(cell.x(), cell.y(), cell.z()), TrainConsist.worldState(cell, f, open == 1, open == 2));
        }
        m = new ArrayList<>();
        RandomSource rand = RandomSource.create();
        for (TrainConsist.Cell cell : c.cells()) {
            BlockState st = states.get(BlockPos.asLong(cell.x(), cell.y(), cell.z()));
            if (st == null || st.getRenderShape() != RenderShape.MODEL) continue;
            Cell cm = new Cell(cell.x(), cell.y(), cell.z());
            cm.glows = st.getLightEmission() > 0;
            cm.wheel = st.getBlock() instanceof com.projectzero.transport.block.LocoWheelBlock;
            BakedModel model = dispatcher.getBlockModel(st);
            rand.setSeed(42L);
            for (RenderType rt : model.getRenderTypes(st, rand, ModelData.EMPTY)) {
                List<Q> list = new ArrayList<>();
                for (Direction side : Direction.values()) {
                    BlockState n = states.get(BlockPos.asLong(cell.x() + side.getStepX(), cell.y() + side.getStepY(),
                            cell.z() + side.getStepZ()));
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
        groupWheels(m);
        MESHES.put(c.id + open, m);
        return m;
    }

    /** The cells with something left to draw each frame. */
    private static List<Cell> rest(TrainConsist c, int open) {
        return RESTS.computeIfAbsent(c.id + open, k -> mesh(c, open).stream()
                .filter(m -> m.quads.keySet().stream().anyMatch(rt -> streamed(m, rt))).toList());
    }

    private static final Map<String, List<Cell>> RESTS = new HashMap<>();

    /** Driving wheels are 2x2 quarters: pair them into wheels with one centre (as TrainEntityRenderer does). */
    private static void groupWheels(List<Cell> m) {
        Map<Integer, List<Cell>> rows = new HashMap<>();
        for (Cell cm : m) if (cm.wheel) rows.computeIfAbsent(cm.z, k -> new ArrayList<>()).add(cm);
        for (List<Cell> row : rows.values()) {
            int min = Integer.MAX_VALUE;
            for (Cell cm : row) min = Math.min(min, cm.x);
            Map<Integer, List<Cell>> wheels = new HashMap<>();
            for (Cell cm : row) wheels.computeIfAbsent(Math.floorDiv(cm.x - min, 2), k -> new ArrayList<>()).add(cm);
            for (List<Cell> w : wheels.values()) {
                float x = 0, y = 0, z = 0;
                for (Cell cm : w) {
                    x += cm.x + 0.5F;
                    y += cm.y + 0.5F;
                    z += cm.z + 0.5F;
                }
                for (Cell cm : w) {
                    cm.wx = x / w.size();
                    cm.wy = y / w.size();
                    cm.wz = z / w.size();
                }
            }
        }
    }

    private static Q tinted(BlockState st, BakedQuad q) {
        if (!q.isTinted()) return new Q(q, 1.0F, 1.0F, 1.0F);
        int col = Minecraft.getInstance().getBlockColors().getColor(st, null, null, q.getTintIndex());
        return new Q(q, ((col >> 16) & 255) / 255.0F, ((col >> 8) & 255) / 255.0F, (col & 255) / 255.0F);
    }

    /**
     * Where one column of the train lies: the middle of its floor, its turn, and how it leans along the train to meet
     * the next one (on a slope the floor would show the track through every joint).
     */
    private record Column(double x, double y, double z, double turn, org.joml.@org.jetbrains.annotations.Nullable Matrix4f slant) {
        static Column at(TrainCars.OnLine cars, double x) {
            double[] m = cars.at(x, 0, 2.5);
            double up = cars.at(x + 0.5, 0, 2.5)[1] - cars.at(x - 0.5, 0, 2.5)[1];
            return new Column(m[0], m[1], m[2], m[3], Math.abs(up) < 1.0E-4 ? null : new org.joml.Matrix4f().m01((float) up));
        }

        Column lowered(double by) { return new Column(x, y - by, z, turn, slant); }
    }

    @Override
    public void render(LineTrainEntity e, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        TrainConsist c = e.consist();
        LinePath p = e.path();
        if (c == null || p == null || e.level() == null) return;
        List<Cell> mesh = mesh(c, e.openDoors());
        double head = e.distAt(partialTick);
        double ex = Mth.lerp(partialTick, e.xo, e.getX());
        double ey = Mth.lerp(partialTick, e.yo, e.getY());
        double ez = Mth.lerp(partialTick, e.zo, e.getZ());


        // One place and turn per consist column (x): every block of a column shares it. Each cell's pose and light
        // are worked out once here and reused for every render type it draws in (they used to be redone per type,
        // with a new rotation and a boxed light lookup for every block every frame).
        TrainCars.OnLine cars = TrainCars.onLine(c, p, head);
        Map<Integer, Column> cols = new HashMap<>();
        Set<RenderType> types = new LinkedHashSet<>();
        for (Cell cm : mesh) {
            types.addAll(cm.quads.keySet());
            cols.computeIfAbsent(cm.x, x -> Column.at(cars, x + 0.5));
        }
        // a gangway opens like a fan on a curve: two more folds of it close the gaps to the cars
        List<Cell> folds = new ArrayList<>();
        Map<Integer, Column[]> fan = new HashMap<>();
        for (Cell cm : mesh) {
            if (!TrainCars.gangway(c, cm.x)) continue;
            Column[] f = fan.computeIfAbsent(cm.x, x -> {
                Column a = Column.at(cars, x + 0.15), b = Column.at(cars, x + 0.85);
                return Math.abs(Math.IEEEremainder(a.turn - b.turn, 2 * Math.PI)) < 0.02 ? new Column[0]
                        : new Column[]{a.lowered(0.004), b.lowered(0.008)};
            });
            if (f.length > 0) folds.add(cm);
        }
        boolean batch = TrainBatch.usable(pose);
        if (batch) {
            TrainBatch.Live live = TrainBatch.live(e, model(c, e.openDoors()));
            org.joml.Matrix4f from = pose.last().pose();
            cols.forEach((x, col) -> live.place(x, col.x - ex + from.m30(), col.y - ey + from.m31(), col.z - ez + from.m32(), col.turn,
                    col.slant == null ? 0.0F : col.slant.m01()));
            if (live.relight(e.tickCount)) {
                BlockPos.MutableBlockPos spot = new BlockPos.MutableBlockPos();
                for (Cell cm : mesh) live.light(cm.x, lightOf(cm), lightAt(e, cols.get(cm.x), cm, spot));
            }
            TrainBatch.draw(live);
            mesh = rest(c, e.openDoors());
        }
        int whole = mesh.size();
        if (!folds.isEmpty()) {
            mesh = new ArrayList<>(mesh);
            mesh.addAll(folds);
            mesh.addAll(folds);
        }
        int n = mesh.size();
        PoseStack.Pose[] poses = new PoseStack.Pose[n];
        int[] lights = new int[n];
        it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap light = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();
        light.defaultReturnValue(Integer.MIN_VALUE);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        Quaternionf spin = new Quaternionf().rotateAxis((float) head, 0.0F, 0.0F, 1.0F);
        Quaternionf turn = new Quaternionf();
        for (int k = 0; k < n; k++) {
            Cell cm = mesh.get(k);
            Column col = k < whole ? cols.get(cm.x) : fan.get(cm.x)[(k - whole) / folds.size()];
            double a = col.turn;
            // the rotation below also carries this cell sideways to its row; the light is read there
            double side = cm.z - 2.0;
            at.set(Mth.floor(col.x + Math.sin(a) * side), Mth.floor(col.y + cm.y + 0.5), Mth.floor(col.z + Math.cos(a) * side));
            long key = at.asLong();
            int lc = light.get(key);
            if (lc == Integer.MIN_VALUE) {
                lc = TrainWalker.lamplight(LevelRenderer.getLightColor(e.level(), at));
                light.put(key, lc);
            }
            lights[k] = lc;
            pose.pushPose();
            pose.translate(col.x - ex, col.y - ey, col.z - ez);
            // into the consist's frame: forward is -x, left is +z, this column's centre line at the origin
            pose.mulPose(turn.identity().rotateY((float) a));
            if (col.slant != null) pose.last().pose().mul(col.slant);
            float bx = -0.5F, by = cm.y, bz = (float) (side - 0.5);
            if (cm.wheel) {
                float cx = cm.wx - cm.x - 0.5F, cy = cm.wy, cz = cm.wz - 2.5F;
                pose.translate(cx, cy, cz);
                pose.mulPose(spin);
                pose.translate(bx - cx, by - cy, bz - cz);
            } else {
                pose.translate(bx, by, bz);
            }
            poses[k] = pose.last().copy();
            pose.popPose();
        }
        for (RenderType rt : types) draw(rt, mesh, poses, lights, n, batch ? whole : 0, buffers);
        TrainCrewRenderer.render(e, c, e.crew(), e.ticketSeats(), e.round(partialTick), (x, y, z) -> {
            double[] w = cars.at(x + 0.5, y, z + 0.5);
            w[3] = -Math.toDegrees(w[3]);
            return w;
        }, ex, ey, ez, partialTick, pose, buffers);
        super.render(e, yaw, partialTick, pose, buffers, packedLight);
    }
}
