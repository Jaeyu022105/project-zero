package com.projectzero.client.city;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.city.BicycleEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Draws a {@link BicycleEntity}: rolling wheels, turning pedals, steering and leaning (§34h). */
public final class BicycleRenderer extends EntityRenderer<BicycleEntity> {
    static final ResourceLocation SHEET = ProjectZero.id("textures/entity/bicycle.png");

    public BicycleRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.4F;
    }

    @Override
    public ResourceLocation getTextureLocation(BicycleEntity entity) {
        return SHEET;
    }

    @Override
    public void render(BicycleEntity bike, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.mulPose(Axis.ZP.rotationDegrees(bike.getLean(partialTick)));
        BicycleMesh.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(SHEET)), light, bike.getWheelTurn(partialTick),
                bike.getCrankTurn(partialTick), bike.getSteerAngle(partialTick), bike.isVehicle());
        pose.popPose();
        super.render(bike, yaw, partialTick, pose, buffers, light);
    }
}
