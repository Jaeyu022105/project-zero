package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.mobs.hobgoblin.AbstractHobgoblinEntity;
import com.projectzero.mobs.hobgoblin.HobgoblinRules;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Shared placeholder renderer for all three Hobgoblin roles using a normal-sized vanilla
 * {@link HumanoidModel} and role-specific skins + poses from {@link HobgoblinPoses}.
 *
 * <p>TODO(claude-art): replace with custom hobgoblin models, shields, spears, and skins.
 */
public class HobgoblinRenderer
        extends HumanoidMobRenderer<AbstractHobgoblinEntity, HobgoblinRenderer.HobgoblinModel> {

    public HobgoblinRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HobgoblinModel(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5F);
    }

    @Override
    protected void scale(AbstractHobgoblinEntity entity, PoseStack poseStack, float partialTick) {
        float s = HobgoblinRules.RENDER_SCALE;
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractHobgoblinEntity entity) {
        return entity.role().texture();
    }

    public static class HobgoblinModel extends HumanoidModel<AbstractHobgoblinEntity> {
        public HobgoblinModel(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(AbstractHobgoblinEntity entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            HobgoblinPoses.apply(this, entity, ageInTicks);
        }
    }
}
