package com.projectzero.client.koi;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.koi.KoiEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Minecraft's water hides most of what swims in it, and a koi pond is for looking at the koi. So once the water is drawn, each koi
 * under a near surface (unless {@code client/water} already draws water one can look into) is drawn over it a second time, half clear: every point is slid along the line of sight up to the surface, so it
 * falls on the same spot of the screen, and banks, pads and bridges still cover it.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, value = Dist.CLIENT)
public final class KoiThroughWater {
    private KoiThroughWater() {}

    private static final double FAR = 28, DEEP = 3.2;
    private static final float CLEAR = 0.62F;

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || Minecraft.useShaderTransparency() || com.projectzero.client.water.WaterLook.clear()) return;
        Vec3 eye = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = null;
        Matrix4f view = null;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof KoiEntity koi) || koi.isInvisible() || koi.distanceToSqr(eye) > FAR * FAR || !event.getFrustum().isVisible(koi.getBoundingBox().inflate(1))) continue;
            double top = surface(koi);
            if (Double.isNaN(top) || eye.y < top + 0.15) continue;
            float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
            Vec3 at = koi.getPosition(partial);
            double depth = top - at.y;
            float alpha = CLEAR * (float) (Mth.clamp(1.15 - depth / DEEP, 0, 1) * Mth.clamp((FAR - Math.sqrt(koi.distanceToSqr(eye))) / 8, 0, 1));
            if (alpha < 0.03F) continue;
            if (buffers == null) {
                buffers = mc.renderBuffers().bufferSource();
                PoseStack p = new PoseStack();
                p.mulPose(event.getPoseStack());
                view = p.last().pose();
            }
            var to = buffers;
            var matrix = view;
            float plane = (float) (top + 0.03 - eye.y);
            PoseStack pose = new PoseStack();
            pose.translate(at.x - eye.x, at.y - eye.y, at.z - eye.z);
            KoiRenderer renderer = (KoiRenderer) mc.getEntityRenderDispatcher().getRenderer(koi);
            renderer.throughWater = true;
            renderer.render(koi, koi.getViewYRot(partial), partial, pose, type -> new Slide(to.getBuffer(type), matrix, plane, alpha),
                    LevelRenderer.getLightColor(mc.level, BlockPos.containing(at.x, top + 0.3, at.z)));
            renderer.throughWater = false;
        }
        if (buffers != null) buffers.endBatch();
    }

    /** Height of the open water surface over a koi, or NaN. */
    private static double surface(KoiEntity koi) {
        BlockPos.MutableBlockPos p = koi.blockPosition().mutable();
        for (int i = 0; i < 5; i++) {
            var fluid = koi.level().getFluidState(p);
            if (!fluid.is(FluidTags.WATER)) return Double.NaN;
            if (!koi.level().getFluidState(p.move(0, 1, 0)).is(FluidTags.WATER)) return p.getY() - 1 + fluid.getOwnHeight();
        }
        return Double.NaN;
    }

    /** Slides points up the line of sight to a level just over the water. The fish keeps a sliver of its depth, so its near side stays in front. */
    private record Slide(VertexConsumer out, Matrix4f view, float plane, float alpha) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            if (y < plane) {
                float k = plane / y;
                k += (1 - k) * 0.01F;
                x *= k;
                y *= k;
                z *= k;
            }
            Vector3f v = view.transformPosition(new Vector3f(x, y, z));
            out.addVertex(v.x, v.y, v.z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            out.setColor(r, g, b, (int) (a * alpha));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) { out.setUv(u, v); return this; }
        @Override
        public VertexConsumer setUv1(int u, int v) { out.setUv1(u, v); return this; }
        @Override
        public VertexConsumer setUv2(int u, int v) { out.setUv2(u, v); return this; }
        @Override
        public VertexConsumer setNormal(float x, float y, float z) { out.setNormal(x, y, z); return this; }
    }
}
