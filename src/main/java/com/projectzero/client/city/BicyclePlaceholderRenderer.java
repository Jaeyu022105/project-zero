package com.projectzero.client.city;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.projectzero.city.BicycleEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder geometry renderer for {@link BicycleEntity} using vanilla {@code iron_block} texture
 * so every synced channel ({@code wheelTurn}, {@code steerAngle}, {@code lean}, {@code pedalling})
 * can be inspected in game before Claude replaces the model.
 *
 * <p>TODO(claude-art): replace with dedicated bicycle model &amp; texture matching the part list on
 * {@link BicycleEntity}: {@code frame}, {@code fork}, {@code handlebars}, {@code front_wheel},
 * {@code rear_wheel}, {@code crank}, {@code left_pedal}, {@code right_pedal}, {@code seat}.
 */
public final class BicyclePlaceholderRenderer extends EntityRenderer<BicycleEntity> {
    private static final ResourceLocation IRON_TEX = ResourceLocation.withDefaultNamespace("textures/block/iron_block.png");

    public BicyclePlaceholderRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.45F;
    }

    @Override
    public ResourceLocation getTextureLocation(BicycleEntity entity) {
        return IRON_TEX;
    }

    @Override
    public void render(BicycleEntity entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entitySolid(IRON_TEX));
        float wheelTurn = entity.getWheelTurn(partialTick);
        float steer = entity.getSteerAngle(partialTick);
        float lean = entity.getLean(partialTick);
        float crank = entity.isPedalling() ? wheelTurn * 0.7F : 0.0F;

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-entityYaw));
        pose.mulPose(Axis.ZP.rotationDegrees(lean));

        // frame
        box(pose, vc, -0.05F, 0.38F, -0.52F, 0.05F, 0.46F, 0.46F, packedLight);
        box(pose, vc, -0.04F, 0.46F, -0.22F, 0.04F, 0.78F, -0.14F, packedLight);
        // seat
        box(pose, vc, -0.10F, 0.78F, -0.32F, 0.10F, 0.84F, -0.08F, packedLight);
        // rear_wheel
        pose.pushPose();
        pose.translate(0.0F, 0.35F, -0.52F);
        pose.mulPose(Axis.XP.rotation(wheelTurn));
        box(pose, vc, -0.06F, -0.32F, -0.32F, 0.06F, 0.32F, 0.32F, packedLight);
        pose.popPose();
        // crank + left_pedal / right_pedal
        pose.pushPose();
        pose.translate(0.0F, 0.35F, -0.05F);
        pose.mulPose(Axis.XP.rotation(crank));
        box(pose, vc, -0.16F, -0.04F, -0.18F, -0.08F, 0.04F, 0.04F, packedLight);
        box(pose, vc, 0.08F, -0.04F, -0.04F, 0.16F, 0.04F, 0.18F, packedLight);
        pose.popPose();
        // fork + handlebars + front_wheel
        pose.pushPose();
        pose.translate(0.0F, 0.0F, 0.48F);
        pose.mulPose(Axis.YP.rotationDegrees(steer));
        box(pose, vc, -0.05F, 0.35F, -0.05F, 0.05F, 0.92F, 0.05F, packedLight);
        // handlebars
        box(pose, vc, -0.36F, 0.90F, -0.04F, 0.36F, 0.96F, 0.04F, packedLight);
        // front_wheel
        pose.pushPose();
        pose.translate(0.0F, 0.35F, 0.0F);
        pose.mulPose(Axis.XP.rotation(wheelTurn));
        box(pose, vc, -0.06F, -0.32F, -0.32F, 0.06F, 0.32F, 0.32F, packedLight);
        pose.popPose();
        pose.popPose();

        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffers, packedLight);
    }

    private static void box(PoseStack pose, VertexConsumer vc, float x0, float y0, float z0,
                            float x1, float y1, float z1, int light) {
        PoseStack.Pose p = pose.last();
        // 6 faces with flat normals and simple unit UVs
        quad(vc, p, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, light);
        quad(vc, p, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, light);
        quad(vc, p, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, light);
        quad(vc, p, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, light);
        quad(vc, p, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, light);
        quad(vc, p, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, light);
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose p,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3,
                             float nx, float ny, float nz, int light) {
        vc.addVertex(p, x0, y0, z0).setColor(255, 255, 255, 255).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
        vc.addVertex(p, x1, y1, z1).setColor(255, 255, 255, 255).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
        vc.addVertex(p, x2, y2, z2).setColor(255, 255, 255, 255).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
        vc.addVertex(p, x3, y3, z3).setColor(255, 255, 255, 255).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
    }
}
