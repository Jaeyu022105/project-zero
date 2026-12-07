package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.plant.SporeMotherEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/** The Spore Mother: model, texture and glowing spore pores from {@code tools/mobs/spore_mother.py}. */
public class SporeMotherRenderer extends MobRenderer<SporeMotherEntity, SporeMotherModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/spore_mother.png");
    private static final RenderType GLOW = RenderType.eyes(ProjectZero.id("textures/entity/spore_mother_glow.png"));

    public SporeMotherRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SporeMotherModel(ctx.bakeLayer(SporeMotherModel.LAYER)), 1.3F);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return GLOW;
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(SporeMotherEntity entity) {
        return TEXTURE;
    }
}
