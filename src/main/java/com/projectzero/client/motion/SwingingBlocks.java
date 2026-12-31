package com.projectzero.client.motion;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import com.projectzero.transport.block.TrainSlidingDoorBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Doors, trapdoors, fence gates and levers swing from one place to the other (DESIGN-DOCUMENT.md §48). The blocks change at
 * once as ever; only the picture takes its time. The land's mesh asks every block's model for its shape, and that is where
 * a change shows: the model then stays out of the mesh while the block is drawn turning here, and goes back in after.
 */
public final class SwingingBlocks {
    private SwingingBlocks() {}

    private static final ModelProperty<Boolean> AWAY = new ModelProperty<>();
    private static final double DOOR = 0.34, LEVER = 0.18, LONGEST = 4.0;
    /** What each such block looked like when it last went into the mesh. */
    private static final Map<Long, BlockState> SEEN = new ConcurrentHashMap<>();
    private static final Map<Long, Swing> SWINGS = new ConcurrentHashMap<>();

    private static final class Swing {
        final BlockPos pos;
        final BlockState to;
        final double from;
        volatile double start, back = -1;
        /** The land's mesh as it was when the change showed, and when the block went back in: until it is another, that one is on the screen. */
        volatile @Nullable Object before, last;
        /** The mesh on the screen has no such block any more, so it is drawn here. */
        volatile boolean away;
        boolean asked;

        /** @param from how far it had come already, 0 for a block that stood still. */
        Swing(BlockPos pos, BlockState to, double from) {
            this.pos = pos;
            this.to = to;
            this.from = from;
            start = now();
        }

        double length() { return to.getBlock() instanceof LeverBlock ? LEVER : DOOR; }

        boolean over() { return now() - start >= length(); }

        /** 0 where it was, 1 where it is going. */
        double way() {
            double t = Mth.clamp((now() - start) / length(), 0, 1);
            boolean opens = to.getValue(property(to));
            // it flies open a little too far and falls back; shut it lands on its frame
            double u = t - 1, e = opens ? 1 + 2.3 * u * u * u + 1.3 * u * u : t * t * (2.4 - 1.4 * t);
            return from + (1 - from) * e;
        }
    }

    private static double now() { return System.nanoTime() / 1.0E9; }

    private static BooleanProperty property(BlockState s) {
        return s.getBlock() instanceof LeverBlock ? BlockStateProperties.POWERED : BlockStateProperties.OPEN;
    }

    private static boolean swings(Block b) {
        return b instanceof DoorBlock && !(b instanceof TrainSlidingDoorBlock) || b instanceof TrapDoorBlock || b instanceof FenceGateBlock || b instanceof LeverBlock;
    }

    @Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Models {
        private Models() {}

        @SubscribeEvent(priority = EventPriority.LOW)
        public static void onBaked(ModelEvent.ModifyBakingResult event) {
            Map<BakedModel, Hinged> made = new IdentityHashMap<>();
            for (Block b : BuiltInRegistries.BLOCK) {
                if (!swings(b)) continue;
                for (BlockState s : b.getStateDefinition().getPossibleStates()) {
                    ModelResourceLocation at = BlockModelShaper.stateToModelLocation(s);
                    BakedModel was = event.getModels().get(at);
                    if (was != null && !(was instanceof Hinged)) event.getModels().put(at, made.computeIfAbsent(was, Hinged::new));
                }
            }
        }
    }

    private static final class Hinged extends BakedModelWrapper<BakedModel> {
        Hinged(BakedModel plain) { super(plain); }

        @Override
        public @NotNull ModelData getModelData(@NotNull BlockAndTintGetter level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull ModelData data) {
            ModelData d = super.getModelData(level, pos, state, data);
            if (!(level instanceof RenderChunkRegion) || !ClientConfig.BLOCK_MOTION.get()) return d;
            long key = pos.asLong();
            if (SEEN.size() > 20000) SEEN.clear();
            BlockState was = SEEN.put(key, state);
            Swing s = SWINGS.get(key);
            BooleanProperty p = property(state);
            if (was != null && was != state && was.is(state.getBlock()) && was.setValue(p, state.getValue(p)).getValue(p) == state.getValue(p) && was.getValue(p) != state.getValue(p)) {
                // turned round half way, it goes back from where it is
                boolean midway = s != null && s.away && s.back < 0;
                double from = midway && !s.over() ? Mth.clamp(1 - s.way(), 0, 1) : 0;
                s = new Swing(pos.immutable(), state, from);
                s.away = midway;
                s.before = mesh(pos);
                SWINGS.put(key, s);
            }
            if (s == null || s.back >= 0) return d;
            if (s.to != state && !s.to.is(state.getBlock())) {
                SWINGS.remove(key);
                return d;
            }
            if (s.away && s.over()) {
                s.last = mesh(pos);
                s.back = now();
                return d;
            }
            return d.derive().with(AWAY, true).build();
        }

        @Override
        public @NotNull List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, @NotNull RandomSource rand,
                                                 @NotNull ModelData data, @Nullable RenderType type) {
            return data.get(AWAY) != null ? List.of() : super.getQuads(state, side, rand, data, type);
        }
    }

    private static @Nullable java.lang.reflect.Field area;
    private static @Nullable java.lang.reflect.Method sectionAt;

    /** The mesh now on the screen for this place; null if there is none or the game keeps it elsewhere. */
    private static @Nullable Object mesh(BlockPos pos) {
        try {
            if (area == null || sectionAt == null) {
                java.lang.reflect.Method m = net.minecraft.client.renderer.ViewArea.class.getDeclaredMethod("getRenderSectionAt", BlockPos.class);
                m.setAccessible(true);
                java.lang.reflect.Field f = LevelRenderer.class.getDeclaredField("viewArea");
                f.setAccessible(true);
                sectionAt = m;
                area = f;
            }
            Object in = area.get(Minecraft.getInstance().levelRenderer);
            Object section = in == null ? null : sectionAt.invoke(in, pos);
            return section instanceof net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection r ? r.getCompiled() : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ drawing

    @Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Drawing {
        private Drawing() {}

        @SubscribeEvent
        public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            SEEN.clear();
            SWINGS.clear();
        }

        @SubscribeEvent
        public static void onRender(RenderLevelStageEvent event) {
            Minecraft mc = Minecraft.getInstance();
            if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || SWINGS.isEmpty()) return;
            ClientLevel level = mc.level;
            if (level == null) {
                SWINGS.clear();
                return;
            }
            Vec3 cam = event.getCamera().getPosition();
            MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
            PoseStack pose = new PoseStack();
            for (Swing s : SWINGS.values()) {
                // the old mesh stays on the screen for a few frames: the swing waits for the new one, and so does its end
                if (!s.away) {
                    if (mesh(s.pos) != s.before || now() - s.start > 0.5) s.away = true;
                    else continue;
                    s.start = now();
                }
                if (s.back >= 0 && (mesh(s.pos) != s.last || now() - s.back > 1.0) || now() - s.start > LONGEST || !level.getBlockState(s.pos).is(s.to.getBlock())) {
                    SWINGS.remove(s.pos.asLong(), s);
                    if (s.back < 0) mc.levelRenderer.setSectionDirty(SectionPos.blockToSectionCoord(s.pos.getX()), SectionPos.blockToSectionCoord(s.pos.getY()), SectionPos.blockToSectionCoord(s.pos.getZ()));
                    continue;
                }
                if (s.over() && !s.asked) {
                    s.asked = true;
                    mc.levelRenderer.setSectionDirty(SectionPos.blockToSectionCoord(s.pos.getX()), SectionPos.blockToSectionCoord(s.pos.getY()), SectionPos.blockToSectionCoord(s.pos.getZ()));
                }
                if (cam.distanceToSqr(s.pos.getCenter()) > 96 * 96) continue;
                pose.pushPose();
                pose.translate(s.pos.getX() - cam.x, s.pos.getY() - cam.y, s.pos.getZ() - cam.z);
                draw(mc, level, s, pose, buffers.getBuffer(RenderType.cutout()));
                pose.popPose();
            }
            buffers.endBatch(RenderType.cutout());
        }
    }

    private static List<BakedQuad> quads(Minecraft mc, BlockState s) {
        BakedModel m = mc.getBlockRenderer().getBlockModel(s);
        List<BakedQuad> all = new ArrayList<>();
        RandomSource r = RandomSource.create(42);
        for (Direction d : Direction.values()) all.addAll(m.getQuads(s, d, r, ModelData.EMPTY, null));
        all.addAll(m.getQuads(s, null, r, ModelData.EMPTY, null));
        return all;
    }

    private static Vector3f middle(BakedQuad q) {
        int[] v = q.getVertices();
        int n = v.length / 4;
        Vector3f m = new Vector3f();
        for (int i = 0; i < 4; i++) m.add(Float.intBitsToFloat(v[i * n]), Float.intBitsToFloat(v[i * n + 1]), Float.intBitsToFloat(v[i * n + 2]));
        return m.div(4);
    }

    private static void draw(Minecraft mc, ClientLevel level, Swing s, PoseStack pose, VertexConsumer out) {
        BlockState to = s.to, from = to.cycle(property(to));
        List<BakedQuad> quads = quads(mc, to);
        int light = LevelRenderer.getLightColor(level, s.pos);
        float left = (float) (1 - s.way());
        Block b = to.getBlock();
        if (b instanceof LeverBlock) {
            AttachFace face = to.getValue(LeverBlock.FACE);
            Direction up = face == AttachFace.FLOOR ? Direction.UP : face == AttachFace.CEILING ? Direction.DOWN : to.getValue(LeverBlock.FACING);
            Vector3f foot = new Vector3f(0.5F).sub(up.step().mul(7 / 16F));
            Vector3f here = handle(quads, foot), there = handle(quads(mc, from), foot);
            for (BakedQuad q : quads) put(level, pose, out, q, light, isHandle(q) ? turn(there, here, -left) : null, foot);
        } else if (b instanceof FenceGateBlock) {
            Direction facing = to.getValue(FenceGateBlock.FACING), along = facing.getClockWise();
            boolean opens = to.getValue(FenceGateBlock.OPEN);
            for (BakedQuad q : quads) {
                Vector3f m = middle(q).sub(0.5F, 0.5F, 0.5F);
                float half = m.dot(along.step()) > 0 ? 1F : -1F;
                Vector3f post = along.step().mul(half * 7 / 16F).add(0.5F, 0.5F, 0.5F), shut = along.step().mul(-half), open = facing.step();
                put(level, pose, out, q, light, opens ? turn(shut, open, -left) : turn(open, shut, -left), post);
            }
        } else {
            AABB a = from.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds(), c = to.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds();
            Vec3 pin = a.intersect(c).getCenter();
            Vector3f hinge = pin.toVector3f(), was = a.getCenter().subtract(pin).toVector3f(), is = c.getCenter().subtract(pin).toVector3f();
            Quaternionf turn = was.length() < 0.2F || is.length() < 0.2F || Math.abs(was.dot(is)) > 0.02F ? null : turn(was, is, -left);
            for (BakedQuad q : quads) put(level, pose, out, q, light, turn, hinge);
        }
    }

    private static boolean isHandle(BakedQuad q) { return q.getSprite().contents().name().getPath().endsWith("lever"); }

    private static Vector3f handle(List<BakedQuad> quads, Vector3f foot) {
        Vector3f m = new Vector3f();
        int n = 0;
        for (BakedQuad q : quads) {
            if (!isHandle(q)) continue;
            m.add(middle(q));
            n++;
        }
        return m.div(Math.max(1, n)).sub(foot);
    }

    /** The turn that brings {@code from} to {@code to}, {@code share} of it. */
    private static @Nullable Quaternionf turn(Vector3f from, Vector3f to, float share) {
        Vector3f axis = new Vector3f(from).cross(to);
        if (axis.length() < 1.0E-4F) return null;
        float angle = from.angle(to);
        axis.normalize();
        return new Quaternionf().rotationAxis(angle * share, axis);
    }

    private static void put(ClientLevel level, PoseStack pose, VertexConsumer out, BakedQuad q, int light, @Nullable Quaternionf turn, Vector3f pin) {
        pose.pushPose();
        Vector3f n = q.getDirection().step();
        if (turn != null) {
            pose.rotateAround(turn, pin.x, pin.y, pin.z);
            turn.transform(n);
        }
        // the land's mesh darkens each face by the way it looks; in between it is a blend of the two
        float shade = 1F;
        if (q.isShade()) {
            shade = n.x * n.x * level.getShade(Direction.EAST, true) + n.y * n.y * level.getShade(n.y > 0 ? Direction.UP : Direction.DOWN, true)
                    + n.z * n.z * level.getShade(Direction.SOUTH, true);
        }
        out.putBulkData(pose.last(), q, shade, shade, shade, 1F, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
