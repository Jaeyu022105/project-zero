package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.client.mob.trial.SporeMotherTrialModel;
import com.projectzero.mobs.plant.SporeMotherEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * TODO(claude-art) [GEMINI-ART-TRIAL — OVERWRITABLE]:
 * Trial 3D renderer for The Spore Mother using {@link SporeMotherTrialModel}.
 * Claude may polish or overwrite this renderer/model/texture freely.
 */
public class SporeMotherRenderer extends MobRenderer<SporeMotherEntity, SporeMotherTrialModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/spore_mother.png");

    public SporeMotherRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SporeMotherTrialModel(ctx.bakeLayer(SporeMotherTrialModel.LAYER)), 1.35F);
    }

    @Override
    public ResourceLocation getTextureLocation(SporeMotherEntity entity) {
        return TEXTURE;
    }
}
