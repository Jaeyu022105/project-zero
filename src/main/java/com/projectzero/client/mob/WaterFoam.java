package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Foam lying on the water (DESIGN §40): lacy white patches that drift outward, tear open and fade. A dragon flying
 * low leaves two lines of it in a long V with churned water between them ({@code mobs/flight/Downdraft}). The patches
 * come from {@code tools/textures/water_foam.py}.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class WaterFoam {
    private WaterFoam() {}

    private static final RenderType TYPE = RenderType.entityTranslucent(ProjectZero.id("textures/entity/water_foam.png"), false);
    private static final int AGES = 8, SHAPES = 4, MOST = 900;

    private static final class Patch {
        double x, z, wasX, wasZ, vx, vz;
        final double y;
        int age;
        final int life, shape;
        final float size, turn, strength;

        Patch(double x, double y, double z, double vx, double vz, float size, float strength, int life, RandomSource r) {
            this.x = this.wasX = x;
            this.y = y;
            this.z = this.wasZ = z;
            this.vx = vx;
            this.vz = vz;
            this.size = size;
            this.strength = strength;
            this.life = life;
            this.shape = r.nextInt(SHAPES);
            this.turn = r.nextInt(4) * Mth.HALF_PI;
        }
    }

    private static final List<Patch> PATCHES = new ArrayList<>();

    /** Lays one patch, if there is open water at that spot. {@code y} is the water's surface. */
    public static void add(Level level, double x, double y, double z, double vx, double vz, float size, float strength) {
        com.projectzero.sea.swell.SeaService.Sea sea = com.projectzero.client.sea.swell.ClientSwell.sea();
        if (sea != null && sea.cover.open(x, z) > 0.05) {
            com.projectzero.client.sea.swell.FoamMap.stamp(sea, x, z, size * 0.6, strength);
            return;
        }
        if (PATCHES.size() >= MOST) return;
        BlockPos at = BlockPos.containing(x, y - 0.3, z);
        if (!level.getFluidState(at).is(FluidTags.WATER) || !level.getBlockState(at.above()).isAir()) return;
        RandomSource r = level.random;
        // a hair of height each, so patches that overlap don't flicker
        PATCHES.add(new Patch(x, y + 0.03 + r.nextFloat() * 0.03, z, vx, vz, size, Mth.clamp(strength, 0F, 1F),
                (int) ((34 + r.nextInt(22)) * (0.6F + 0.4F * strength)), r));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        PATCHES.clear();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PATCHES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            PATCHES.clear();
            return;
        }
        if (mc.isPaused()) return;
        PATCHES.removeIf(p -> {
            p.wasX = p.x;
            p.wasZ = p.z;
            p.x += p.vx;
            p.z += p.vz;
            p.vx *= 0.95;
            p.vz *= 0.95;
            return ++p.age >= p.life;
        });
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || PATCHES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        Vec3 eye = event.getCamera().getPosition();
        PoseStack view = new PoseStack();
        view.mulPose(event.getPoseStack());
        PoseStack.Pose pose = view.last();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buffers.getBuffer(TYPE);
        for (Patch p : PATCHES) {
            float k = Mth.clamp((p.age + partial) / p.life, 0F, 0.999F);
            float half = p.size * (0.55F + 0.75F * k) * 0.5F;
            float alpha = p.strength * Math.min(1F, (p.age + partial) / 2F) * (k > 0.6F ? (1F - k) / 0.4F : 1F);
            double x = Mth.lerp(partial, p.wasX, p.x), z = Mth.lerp(partial, p.wasZ, p.z);
            int light = LevelRenderer.getLightColor(level, BlockPos.containing(x, p.y + 0.5, z));
            float u = (int) (k * AGES) / (float) AGES, v = p.shape / (float) SHAPES;
            float c = Mth.cos(p.turn) * half, s = Mth.sin(p.turn) * half;
            float cx = (float) (x - eye.x), cy = (float) (p.y - eye.y), cz = (float) (z - eye.z);
            vertex(vc, pose, cx - c + s, cy, cz - s - c, u, v, alpha, light);
            vertex(vc, pose, cx - c - s, cy, cz - s + c, u, v + 1F / SHAPES, alpha, light);
            vertex(vc, pose, cx + c - s, cy, cz + s + c, u + 1F / AGES, v + 1F / SHAPES, alpha, light);
            vertex(vc, pose, cx + c + s, cy, cz + s - c, u + 1F / AGES, v, alpha, light);
        }
        buffers.endBatch(TYPE);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float u, float v, float a, int light) {
        vc.addVertex(pose, x, y, z).setColor(1F, 1F, 1F, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose, 0F, 1F, 0F);
    }
}
