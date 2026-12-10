package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.gates.hidden.StoneStatueEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder stone statue renderer for Hall of Turned Faces & Trial Room.
 * TODO(claude-art): dedicated weathered grey-stone statue model & texture (eyes closed/veiled, no smile).
 */
public class StoneStatueRenderer extends HumanoidMobRenderer<StoneStatueEntity, HumanoidModel<StoneStatueEntity>> {
    private static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/riftbound_sentinel.png");

    public StoneStatueRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 0.7F);
    }

    @Override
    protected void scale(StoneStatueEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(1.4F, 1.45F, 1.4F);
    }

    @Override
    public ResourceLocation getTextureLocation(StoneStatueEntity entity) {
        return TEXTURE;
    }
}
