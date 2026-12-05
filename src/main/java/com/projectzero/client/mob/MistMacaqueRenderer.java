package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.ape.ApeRules;
import com.projectzero.mobs.ape.MistMacaqueEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for Mist Macaques.
 *
 * <p>TODO(claude-art): swap to custom 3D Mist Macaque model and texture.
 */
public class MistMacaqueRenderer
        extends HumanoidMobRenderer<MistMacaqueEntity, MistMacaqueRenderer.MacaqueModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/mist_macaque.png");

    public MistMacaqueRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new MacaqueModel(ctx.bakeLayer(ModelLayers.PLAYER)), 0.32F);
    }

    @Override
    protected void scale(MistMacaqueEntity entity, PoseStack poseStack, float partialTick) {
        float s = ApeRules.MACAQUE_RENDER_SCALE;
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(MistMacaqueEntity entity) {
        return TEXTURE;
    }

    public static class MacaqueModel extends HumanoidModel<MistMacaqueEntity> {
        public MacaqueModel(ModelPart root) { super(root); }

        @Override
        public void setupAnim(MistMacaqueEntity entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            MistMacaquePoses.apply(this, entity, ageInTicks);
        }
    }
}
