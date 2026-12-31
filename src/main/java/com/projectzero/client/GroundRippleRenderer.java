package com.projectzero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.fx.GroundRipple;
import com.projectzero.network.GroundRipplePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Draws {@link GroundRipple}: copies of the top blocks hop in a ring that runs away from the blow, with a roll of dust
 * and chips at its front and cracks racing out from the middle. The world itself is never touched.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class GroundRippleRenderer {
    private GroundRippleRenderer() {}

    /** The ground may lie this far above or below the blow's own height. */
    private static final int LEVEL_UP = 3, LEVEL_DOWN = 4;
    private static final int CRACK_TICKS = 70;
    private static final int MOST_AT_ONCE = 6;
    /** How far a block may lean while it is in the air, in radians per block of height. */
    private static final float MOST_TILT = 0.7F;

    /** One block of the ring: its place, how far from the blow, and a little of its own height. */
    private record Column(BlockPos pos, BlockState state, float distance, float height, float tiltX, float tiltZ) {}
    private record Crack(int id, BlockPos pos, int stage, int at) {}

    private static final class Wave {
        final Vec3 at;
        final float radius;
        final List<Column> columns;
        final List<Crack> cracks;
        int age;

        Wave(Vec3 at, float radius, List<Column> columns, List<Crack> cracks) {
            this.at = at;
            this.radius = radius;
            this.columns = columns;
            this.cracks = cracks;
        }
    }

    private static final List<Wave> WAVES = new ArrayList<>();
    private static ClientLevel wavesIn;
    private static int nextCrackId = -40_000;

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != wavesIn) {
            WAVES.clear();
            wavesIn = mc.level;
        }
        GroundRipplePacket next;
        while ((next = ClientGroundRipples.poll()) != null) {
            if (mc.level != null && WAVES.size() < MOST_AT_ONCE) start(mc.level, next);
        }
        if (mc.level == null || mc.isPaused()) return;
        for (Iterator<Wave> it = WAVES.iterator(); it.hasNext(); ) {
            Wave wave = it.next();
            tick(mc, mc.level, wave);
            if (++wave.age > CRACK_TICKS) {
                for (Crack c : wave.cracks) mc.level.destroyBlockProgress(c.id, c.pos, -1);
                it.remove();
            }
        }
    }

    private static void start(ClientLevel level, GroundRipplePacket packet) {
        Vec3 at = new Vec3(packet.x(), packet.y(), packet.z());
        float radius = packet.radius();
        com.projectzero.client.foliage.Pressed.step(at.x, at.y, at.z, radius * 0.8, 1F);   // the blow lays the grass flat
        RandomSource random = level.random;
        List<Column> columns = new ArrayList<>();
        int reach = Mth.ceil(radius);
        BlockPos middle = BlockPos.containing(at);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                float distance = (float) Math.hypot(middle.getX() + dx + 0.5 - at.x, middle.getZ() + dz + 0.5 - at.z);
                if (distance > radius) continue;
                BlockPos ground = ground(level, middle.offset(dx, 0, dz));
                if (ground == null) continue;
                columns.add(new Column(ground, level.getBlockState(ground), distance,
                        GroundRipple.height(distance, radius) * (0.55F + random.nextFloat() * 0.75F),
                        (random.nextFloat() - 0.5F) * MOST_TILT, (random.nextFloat() - 0.5F) * MOST_TILT));
            }
        }
        if (columns.isEmpty()) return;
        WAVES.add(new Wave(at, radius, columns, cracks(level, at, radius, random)));
    }

    /** The top solid block near the blow's height, or null over a hole or water. */
    private static BlockPos ground(ClientLevel level, BlockPos from) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = LEVEL_UP; y >= -LEVEL_DOWN; y--) {
            pos.setWithOffset(from, 0, y, 0);
            BlockState state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty()) return null;
            if (state.getRenderShape() != RenderShape.MODEL || !state.isCollisionShapeFullBlock(level, pos)) continue;
            // Under a roof the first solid block from above would be the roof itself.
            if (level.getBlockState(pos.above()).isCollisionShapeFullBlock(level, pos.above())) continue;
            return pos.immutable();
        }
        return null;
    }

    /** Jagged lines of cracked blocks running out from the blow, deep in the middle and hairline at the ends. */
    private static List<Crack> cracks(ClientLevel level, Vec3 at, float radius, RandomSource random) {
        List<Crack> cracks = new ArrayList<>();
        int lines = 5 + random.nextInt(3);
        float length = radius * 0.75F;
        java.util.Set<BlockPos> taken = new java.util.HashSet<>();
        for (int i = 0; i < lines; i++) {
            double angle = Mth.TWO_PI * (i + random.nextDouble() * 0.6) / lines;
            double x = at.x, z = at.z;
            for (float d = 0F; d < length; d += 0.8F) {
                angle += (random.nextDouble() - 0.5) * 0.7;
                x += Math.cos(angle) * 0.8;
                z += Math.sin(angle) * 0.8;
                BlockPos ground = ground(level, BlockPos.containing(x, at.y, z));
                if (ground == null || !taken.add(ground)) continue;
                int stage = Mth.clamp(Math.round(9F * (1F - d / length)), 2, 9);
                cracks.add(new Crack(nextCrackId--, ground, stage, Math.round(d / (GroundRipple.SPEED * 1.6F))));
            }
        }
        if (nextCrackId < -4_000_000) nextCrackId = -40_000;
        return cracks;
    }

    private static void tick(Minecraft mc, ClientLevel level, Wave wave) {
        for (Crack c : wave.cracks) {
            if (c.at == wave.age) level.destroyBlockProgress(c.id, c.pos, c.stage);
        }
        float front = wave.age * GroundRipple.SPEED;
        if (front > wave.radius) return;
        RandomSource random = level.random;
        for (Column c : wave.columns) {
            if (c.distance < front || c.distance >= front + GroundRipple.SPEED) continue;
            double x = c.pos.getX() + random.nextDouble(), y = c.pos.getY() + 1.05, z = c.pos.getZ() + random.nextDouble();
            double ox = x - wave.at.x, oz = z - wave.at.z, len = Math.max(0.3, Math.hypot(ox, oz));
            if (random.nextFloat() < 0.75F) {
                level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, c.state), x, y, z,
                        ox / len * 0.12, 0.16 + c.height * 0.3, oz / len * 0.12);
            }
            if (random.nextFloat() < 0.35F) {
                level.addParticle(new BlockParticleOption(ParticleTypes.DUST_PILLAR, c.state), x, y, z,
                        ox / len * 0.1, 0.12, oz / len * 0.1);
            }
            if (random.nextFloat() < 0.16F) {
                level.addParticle(ParticleTypes.POOF, x, y, z, ox / len * 0.16, 0.03, oz / len * 0.16);
            }
        }
    }

    /** The block lit like the air above it: inside the ground its sides would be black. */
    private static void block(ClientLevel level, BlockRenderDispatcher blocks, Column c, PoseStack.Pose pose,
                              VertexConsumer out, RandomSource random) {
        int light = LevelRenderer.getLightColor(level, c.pos.above());
        int tint = Minecraft.getInstance().getBlockColors().getColor(c.state, level, c.pos, 0);
        var model = blocks.getBlockModel(c.state);
        for (Direction side : Direction.values()) {
            if (side == Direction.DOWN) continue;
            random.setSeed(c.state.getSeed(c.pos));
            float shade = level.getShade(side, true);
            for (BakedQuad quad : model.getQuads(c.state, side, random)) {
                boolean tinted = quad.isTinted() && tint != -1;
                out.putBulkData(pose, quad, shade * (tinted ? (tint >> 16 & 255) / 255F : 1F), shade * (tinted ? (tint >> 8 & 255) / 255F : 1F),
                        shade * (tinted ? (tint & 255) / 255F : 1F), 1F, light, OverlayTexture.NO_OVERLAY);
            }
        }
    }

    /** 0 on the ground, 1 at the top: up fast, a softer fall, and a small bounce after it lands. */
    private static float hop(float t) {
        if (t <= 0F || t >= 1F) return 0F;
        if (t < 0.7F) {
            float k = t / 0.7F;
            return Mth.sin((float) Math.pow(k, 0.7) * Mth.PI);
        }
        return 0.18F * Mth.sin((t - 0.7F) / 0.3F * Mth.PI);
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || WAVES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        Vec3 eye = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        BlockRenderDispatcher blocks = mc.getBlockRenderer();
        PoseStack pose = new PoseStack();
        pose.mulPose(event.getPoseStack());
        RandomSource random = RandomSource.create();
        for (Wave wave : WAVES) {
            float time = wave.age - 1 + partial;
            if (time > wave.radius / GroundRipple.SPEED + GroundRipple.HOP_TICKS) continue;
            for (Column c : wave.columns) {
                float up = hop((time - c.distance / GroundRipple.SPEED) / GroundRipple.HOP_TICKS) * c.height;
                if (up < 0.01F || level.getBlockState(c.pos) != c.state) continue;
                pose.pushPose();
                pose.translate(c.pos.getX() - eye.x, c.pos.getY() - eye.y + up, c.pos.getZ() - eye.z);
                pose.translate(0.5F, 0.5F, 0.5F);
                pose.mulPose(new Quaternionf().rotationXYZ(c.tiltX * up, 0F, c.tiltZ * up));
                pose.translate(-0.5F, -0.5F, -0.5F);
                block(level, blocks, c, pose.last(), buffers.getBuffer(ItemBlockRenderTypes.getMovingBlockRenderType(c.state)), random);
                pose.popPose();
            }
        }
        buffers.endBatch();
    }
}
