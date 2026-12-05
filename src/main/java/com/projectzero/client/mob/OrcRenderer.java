package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.orc.AbstractOrcEntity;
import com.projectzero.mobs.orc.OrcBonecallerEntity;
import com.projectzero.mobs.orc.OrcBruteEntity;
import com.projectzero.mobs.orc.OrcRavagerEntity;
import com.projectzero.mobs.orc.OrcWarbossEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for Orc Brute, Ravager, Bonecaller, Warg Rider, and Orc Warboss.
 *
 * <p>TODO(claude-art): replace with custom 3D orc models, tusks, armor plates, and weapons.
 */
public class OrcRenderer<T extends AbstractOrcEntity>
        extends HumanoidMobRenderer<T, OrcRenderer.OrcModel<T>> {
    public static final ResourceLocation BRUTE_TEX = ProjectZero.id("textures/entity/orc_brute.png");
    public static final ResourceLocation RAVAGER_TEX = ProjectZero.id("textures/entity/orc_ravager.png");
    public static final ResourceLocation BONECALLER_TEX = ProjectZero.id("textures/entity/orc_bonecaller.png");
    public static final ResourceLocation RIDER_TEX = ProjectZero.id("textures/entity/warg_rider.png");
    public static final ResourceLocation WARBOSS_TEX = ProjectZero.id("textures/entity/orc_warboss.png");

    public OrcRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new OrcModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 0.65F);
    }

    @Override
    protected void scale(T entity, PoseStack poseStack, float partialTick) {
        if (entity instanceof OrcWarbossEntity) {
            poseStack.scale(1.50F, 1.50F, 1.50F);
        } else if (entity instanceof OrcBruteEntity) {
            poseStack.scale(1.22F, 1.18F, 1.22F);
        } else if (entity instanceof OrcRavagerEntity) {
            poseStack.scale(1.12F, 1.10F, 1.12F);
        } else {
            poseStack.scale(1.06F, 1.06F, 1.06F);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        if (entity instanceof OrcWarbossEntity) return WARBOSS_TEX;
        if (entity instanceof OrcBruteEntity) return BRUTE_TEX;
        if (entity instanceof OrcRavagerEntity) return RAVAGER_TEX;
        if (entity instanceof OrcBonecallerEntity) return BONECALLER_TEX;
        return RIDER_TEX;
    }

    public static class OrcModel<T extends AbstractOrcEntity> extends HumanoidModel<T> {
        public OrcModel(ModelPart root) { super(root); }

        @Override
        public void setupAnim(T entity, float limbSwing, float limbSwingAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
            OrcPoses.apply(this, entity, ageInTicks);
        }
    }
}
