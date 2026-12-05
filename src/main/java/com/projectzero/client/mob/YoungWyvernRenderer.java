package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.wyvern.YoungWyvernEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for Young Wyvern (Shattered Sky Plateau).
 *
 * <p>TODO(claude-art): swap to custom 3D winged drake model & scales texture.
 */
public class YoungWyvernRenderer
        extends HumanoidMobRenderer<YoungWyvernEntity, YoungWyvernRenderer.WyvernModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/young_wyvern.png");

    public YoungWyvernRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new WyvernModel(ctx.bakeLayer(ModelLayers.PLAYER)), 1.0F);
    }

    @Override
    protected void scale(YoungWyvernEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(1.55F, 0.95F, 1.75F);
    }

    @Override
    public ResourceLocation getTextureLocation(YoungWyvernEntity entity) {
        return TEXTURE;
    }

    public static class WyvernModel extends HumanoidModel<YoungWyvernEntity> {
        public WyvernModel(ModelPart root) { super(root); }

        @Override
        public void setupAnim(YoungWyvernEntity entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            WyvernPoses.apply(this, entity, ageInTicks);
        }
    }
}
