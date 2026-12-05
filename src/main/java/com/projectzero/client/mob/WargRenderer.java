package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.client.mob.trial.WargTrialModel;
import com.projectzero.mobs.orc.WargEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * TODO(claude-art) [GEMINI-ART-TRIAL — OVERWRITABLE]:
 * Trial 3D quadruped renderer for Warg using {@link WargTrialModel}.
 * Claude may polish or overwrite this renderer/model/texture freely.
 */
public class WargRenderer extends MobRenderer<WargEntity, WargTrialModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/warg.png");

    public WargRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new WargTrialModel(ctx.bakeLayer(WargTrialModel.LAYER)), 0.72F);
    }

    @Override
    public ResourceLocation getTextureLocation(WargEntity entity) {
        return TEXTURE;
    }
}
