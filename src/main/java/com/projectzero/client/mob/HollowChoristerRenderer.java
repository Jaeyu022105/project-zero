package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.gates.red.mob.HollowChoristerEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for Hollow Chorister (living marble Aurelline priest, §9).
 * TODO(claude-art): dedicated living-marble priest 3D model and texture.
 */
public class HollowChoristerRenderer extends HumanoidMobRenderer<HollowChoristerEntity, HumanoidModel<HollowChoristerEntity>> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/skeleton/stray.png");

    public HollowChoristerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 0.55F);
    }

    @Override
    protected void scale(HollowChoristerEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(1.12F, 1.18F, 1.12F);
    }

    @Override
    public ResourceLocation getTextureLocation(HollowChoristerEntity entity) {
        return TEXTURE;
    }
}
