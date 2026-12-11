package com.projectzero.client.mob;

import com.projectzero.gates.red.mob.BrineLancerEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for Brine Lancer (coral-crusted spear warden of The Drowned Colonnade, §9).
 * TODO(claude-art): dedicated coral-crusted Aurelline spear warden 3D model and texture.
 */
public class BrineLancerRenderer extends HumanoidMobRenderer<BrineLancerEntity, HumanoidModel<BrineLancerEntity>> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/zombie/drowned.png");

    public BrineLancerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(BrineLancerEntity entity) {
        return TEXTURE;
    }
}
