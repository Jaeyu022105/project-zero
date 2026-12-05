package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.mobs.goblin.AbstractGoblinEntity;
import com.projectzero.mobs.goblin.GoblinRules;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Shared placeholder renderer for all four Goblin roles using a 0.65-scaled vanilla
 * {@link HumanoidModel} and role-specific skins + poses from {@link GoblinPoses}.
 *
 * <p>TODO(claude-art): replace with custom goblin models and textures per role.
 */
public class GoblinRenderer
        extends HumanoidMobRenderer<AbstractGoblinEntity, GoblinRenderer.GoblinModel> {

    public GoblinRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new GoblinModel(ctx.bakeLayer(ModelLayers.PLAYER)), 0.35F);
    }

    @Override
    protected void scale(AbstractGoblinEntity entity, PoseStack poseStack, float partialTick) {
        float s = GoblinRules.RENDER_SCALE;
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(AbstractGoblinEntity entity) {
        return entity.role().texture();
    }

    public static class GoblinModel extends HumanoidModel<AbstractGoblinEntity> {
        public GoblinModel(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(AbstractGoblinEntity entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            GoblinPoses.apply(this, entity, ageInTicks);
        }
    }
}
