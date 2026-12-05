package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.client.mob.trial.HouzhanTrialModel;
import com.projectzero.mobs.ape.HouzhanEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * TODO(claude-art) [GEMINI-ART-TRIAL — OVERWRITABLE]:
 * Trial 3D renderer for Houzhan, the Cloudstep Ape using {@link HouzhanTrialModel}.
 * Claude may polish or overwrite this renderer/model/texture freely.
 */
public class HouzhanRenderer extends MobRenderer<HouzhanEntity, HouzhanTrialModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/houzhan.png");

    public HouzhanRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HouzhanTrialModel(ctx.bakeLayer(HouzhanTrialModel.LAYER)), 0.95F);
    }

    @Override
    public ResourceLocation getTextureLocation(HouzhanEntity entity) {
        return TEXTURE;
    }
}
