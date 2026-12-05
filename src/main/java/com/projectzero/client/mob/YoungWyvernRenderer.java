package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.client.mob.trial.YoungWyvernTrialModel;
import com.projectzero.mobs.wyvern.YoungWyvernEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * TODO(claude-art) [GEMINI-ART-TRIAL — OVERWRITABLE]:
 * High-detail 3D winged drake renderer for Young Wyvern using {@link YoungWyvernTrialModel}
 * scaled to imposing fantasy drake proportions (~8.5-block wingspan).
 * Claude may polish or overwrite this renderer/model/texture freely.
 */
public class YoungWyvernRenderer extends MobRenderer<YoungWyvernEntity, YoungWyvernTrialModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/young_wyvern.png");

    public YoungWyvernRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new YoungWyvernTrialModel(ctx.bakeLayer(YoungWyvernTrialModel.LAYER)), 1.75F);
    }

    @Override
    protected void scale(YoungWyvernEntity entity, PoseStack poseStack, float partialTick) {
        // Large imposing fantasy drake scale (~8.5-block wingspan, ~5.5-block nose-to-tail).
        poseStack.scale(1.38F, 1.38F, 1.38F);
    }

    @Override
    public ResourceLocation getTextureLocation(YoungWyvernEntity entity) {
        return TEXTURE;
    }
}
