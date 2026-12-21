package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.mobs.hydra.MireHydraEntity;
import net.minecraft.client.model.SlimeModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for Vashra, the Mire Hydra until Claude's articulated body + 9-head rig lands.
 *
 * <p>TODO(claude-art): dedicated model &amp; textures for Mire Hydra body, peat shell, Elder Head, heads 1..8, necks, and stumps.
 */
public class HydraPlaceholderRenderer extends MobRenderer<MireHydraEntity, SlimeModel<MireHydraEntity>> {
    // TODO(claude-art): dedicated texture at assets/projectzero/textures/entity/mire_hydra.png
    private static final ResourceLocation PLACEHOLDER_TEX =
            ResourceLocation.withDefaultNamespace("textures/entity/slime/slime.png");

    public HydraPlaceholderRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SlimeModel<>(ctx.bakeLayer(ModelLayers.SLIME)), 4.5F);
    }

    @Override
    protected void scale(MireHydraEntity entity, PoseStack pose, float partialTick) {
        float yScale = entity.isSubmerged() ? 2.5F : (entity.isRearing() ? 10.5F : 7.5F);
        pose.scale(16.0F, yScale, 16.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(MireHydraEntity entity) {
        return PLACEHOLDER_TEX;
    }
}
