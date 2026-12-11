package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.gates.red.mob.GullWraithEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for Gull-wraith (fast spectral lagoon flyer, §9).
 * TODO(claude-art): dedicated spectral winged gull-wraith 3D model and texture.
 */
public class GullWraithRenderer extends HumanoidMobRenderer<GullWraithEntity, HumanoidModel<GullWraithEntity>> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/skeleton/stray.png");

    public GullWraithRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 0.35F);
    }

    @Override
    protected void scale(GullWraithEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(0.68F, 0.68F, 0.68F);
    }

    @Override
    public ResourceLocation getTextureLocation(GullWraithEntity entity) {
        return TEXTURE;
    }
}
