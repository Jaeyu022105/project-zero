package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.sentinel.RiftboundSentinelEntity;
import com.projectzero.mobs.sentinel.SentinelRules;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for the Riftbound Sentinel using a scaled vanilla {@link HumanoidModel}
 * and poses from {@link SentinelPoses}.
 *
 * <p>TODO(claude-art): swap model layer, texture, and greatblade once custom Sentinel art is drawn.
 */
public class RiftboundSentinelRenderer
        extends HumanoidMobRenderer<RiftboundSentinelEntity, RiftboundSentinelRenderer.SentinelModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/riftbound_sentinel.png");

    public RiftboundSentinelRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SentinelModel(ctx.bakeLayer(ModelLayers.PLAYER)), 0.75F * SentinelRules.SCALE);
    }

    @Override
    protected void scale(RiftboundSentinelEntity entity, PoseStack poseStack, float partialTick) {
        float s = SentinelRules.RENDER_SCALE;
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(RiftboundSentinelEntity entity) {
        return TEXTURE;
    }

    public static class SentinelModel extends HumanoidModel<RiftboundSentinelEntity> {
        public SentinelModel(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(RiftboundSentinelEntity entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            SentinelPoses.apply(this, entity, ageInTicks);
        }
    }
}
