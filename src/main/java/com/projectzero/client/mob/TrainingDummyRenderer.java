package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.training.TrainingDummyEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Straw dummy and sparring post. No red death flip: a removed dummy tips over in the model instead. */
public class TrainingDummyRenderer extends MobRenderer<TrainingDummyEntity, TrainingDummyModel> {
    private static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/training_dummy.png");

    public TrainingDummyRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new TrainingDummyModel(ctx.bakeLayer(TrainingDummyModel.LAYER)), 0.45F);
    }

    @Override
    public ResourceLocation getTextureLocation(TrainingDummyEntity entity) {
        return TEXTURE;
    }

    @Override
    protected float getFlipDegrees(TrainingDummyEntity entity) {
        return 0F;
    }
}
