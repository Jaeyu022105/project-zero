package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.scavenger.RiftScavengerEntity;
import com.projectzero.mobs.scavenger.ScavengerRules;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for the Rift Scavenger using a crouched vanilla {@link HumanoidModel}
 * and poses from {@link ScavengerPoses}.
 *
 * <p>TODO(claude-art): swap model layer and texture once custom Scavenger art is drawn.
 */
public class RiftScavengerRenderer
        extends HumanoidMobRenderer<RiftScavengerEntity, RiftScavengerRenderer.ScavengerModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/rift_scavenger.png");

    public RiftScavengerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new ScavengerModel(ctx.bakeLayer(ModelLayers.PLAYER)), 0.45F);
    }

    @Override
    protected void scale(RiftScavengerEntity entity, PoseStack poseStack, float partialTick) {
        float s = ScavengerRules.RENDER_SCALE;
        poseStack.scale(s, s * 0.85F, s);
    }

    @Override
    public ResourceLocation getTextureLocation(RiftScavengerEntity entity) {
        return TEXTURE;
    }

    public static class ScavengerModel extends HumanoidModel<RiftScavengerEntity> {
        public ScavengerModel(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(RiftScavengerEntity entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            ScavengerPoses.apply(this, entity, ageInTicks);
        }
    }
}
