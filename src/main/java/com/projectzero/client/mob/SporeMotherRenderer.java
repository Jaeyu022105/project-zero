package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.plant.PlantRules;
import com.projectzero.mobs.plant.SporeMotherEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/** The Spore Mother: model, texture and glowing spore pores from {@code tools/mobs/spore_mother.py}, scaled to 5.5 blocks tall. */
public class SporeMotherRenderer extends MobRenderer<SporeMotherEntity, SporeMotherModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/spore_mother.png");
    private static final RenderType GLOW = GlowType.of(ProjectZero.id("textures/entity/spore_mother_glow.png"));

    public SporeMotherRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SporeMotherModel(ctx.bakeLayer(SporeMotherModel.LAYER)), 1.3F * PlantRules.SPORE_MOTHER_SCALE);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return GLOW;
            }
        });
    }

    @Override
    protected void scale(SporeMotherEntity entity, PoseStack poseStack, float partialTick) {
        float s = PlantRules.SPORE_MOTHER_SCALE;
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(SporeMotherEntity entity) {
        return TEXTURE;
    }
}
