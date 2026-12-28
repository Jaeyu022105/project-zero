package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.ruinhorn.RuinhornEntity;
import com.projectzero.mobs.ruinhorn.RuinhornRules;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/** Ruinhorn, the Gatebreaker, drawn at {@link RuinhornRules#SCALE} with its rift seams, spines and eyes lit. */
public class RuinhornRenderer extends MobRenderer<RuinhornEntity, RuinhornModel> {
    private static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/ruinhorn.png");
    private static final RenderType GLOW = GlowType.of(ProjectZero.id("textures/entity/ruinhorn_glow.png"));

    public RuinhornRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new RuinhornModel(ctx.bakeLayer(RuinhornModel.LAYER)), 0.8F * RuinhornRules.SCALE);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return GLOW;
            }
        });
    }

    @Override
    protected void scale(RuinhornEntity entity, PoseStack poseStack, float partialTick) {
        float s = RuinhornRules.SCALE;
        poseStack.scale(s, s, s);
    }

    @Override
    protected float getFlipDegrees(RuinhornEntity entity) {
        return 0.0F;   // the model collapses on its own; no vanilla tip-over for a beast this size
    }

    @Override
    public ResourceLocation getTextureLocation(RuinhornEntity entity) {
        return TEXTURE;
    }
}
