package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.ape.ApeRules;
import com.projectzero.mobs.ape.HouzhanEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for Houzhan, the Cloudstep Ape.
 *
 * <p>TODO(claude-art): swap to custom 3D tall stone-plated ape model and segmented stone staff.
 */
public class HouzhanRenderer
        extends HumanoidMobRenderer<HouzhanEntity, HouzhanRenderer.HouzhanModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/houzhan.png");

    public HouzhanRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HouzhanModel(ctx.bakeLayer(ModelLayers.PLAYER)), 0.85F);
    }

    @Override
    protected void scale(HouzhanEntity entity, PoseStack poseStack, float partialTick) {
        float s = ApeRules.HOUZHAN_RENDER_SCALE;
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(HouzhanEntity entity) {
        return TEXTURE;
    }

    public static class HouzhanModel extends HumanoidModel<HouzhanEntity> {
        public HouzhanModel(ModelPart root) { super(root); }

        @Override
        public void setupAnim(HouzhanEntity entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            HouzhanPoses.apply(this, entity, ageInTicks);
        }
    }
}
