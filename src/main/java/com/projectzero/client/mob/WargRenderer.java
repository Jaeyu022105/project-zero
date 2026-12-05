package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.orc.WargEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for Warg (B-rank wolf beast).
 *
 * <p>TODO(claude-art): replace with custom 3D quadruped warg model & fur texture.
 */
public class WargRenderer extends HumanoidMobRenderer<WargEntity, WargRenderer.WargModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/warg.png");

    public WargRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new WargModel(ctx.bakeLayer(ModelLayers.PLAYER)), 0.65F);
    }

    @Override
    protected void scale(WargEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(1.05F, 0.60F, 1.25F);
    }

    @Override
    public ResourceLocation getTextureLocation(WargEntity entity) {
        return TEXTURE;
    }

    public static class WargModel extends HumanoidModel<WargEntity> {
        public WargModel(ModelPart root) { super(root); }

        @Override
        public void setupAnim(WargEntity entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            WargPoses.apply(this, entity, ageInTicks);
        }
    }
}
