package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.gates.red.mob.LastMagistrateEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for **The Last Magistrate** — towering marble judge in a cracked robe of
 * verdigris bronze holding a broken stone scale (§9).
 * TODO(claude-art): dedicated towering marble & verdigris-bronze Last Magistrate 3D model, broken scale, and textures.
 */
public class LastMagistrateRenderer extends HumanoidMobRenderer<LastMagistrateEntity, HumanoidModel<LastMagistrateEntity>> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/skeleton/stray.png");

    public LastMagistrateRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 1.1F);
    }

    @Override
    protected void scale(LastMagistrateEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(1.85F, 1.95F, 1.85F);
    }

    @Override
    public ResourceLocation getTextureLocation(LastMagistrateEntity entity) {
        return TEXTURE;
    }
}
