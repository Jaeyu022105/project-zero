package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.plant.SporeMotherEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for The Spore Mother (C-rank Capwood biome lord).
 *
 * <p>TODO(claude-art): swap to custom 3D towering fungal matriarch model with glowing spore canopy.
 */
public class SporeMotherRenderer
        extends HumanoidMobRenderer<SporeMotherEntity, SporeMotherRenderer.SporeMotherModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/spore_mother.png");

    public SporeMotherRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SporeMotherModel(ctx.bakeLayer(ModelLayers.PLAYER)), 1.15F);
    }

    @Override
    protected void scale(SporeMotherEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(1.65F, 1.55F, 1.65F);
    }

    @Override
    public ResourceLocation getTextureLocation(SporeMotherEntity entity) {
        return TEXTURE;
    }

    public static class SporeMotherModel extends HumanoidModel<SporeMotherEntity> {
        public SporeMotherModel(ModelPart root) { super(root); }

        @Override
        public void setupAnim(SporeMotherEntity entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            SporeMotherPoses.apply(this, entity, ageInTicks);
        }
    }
}
