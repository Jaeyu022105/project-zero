package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.guilds.AshenRogueEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for hostile Ashen Hand rogue hunters (§24c).
 * TODO(claude-art): dedicated Ashen Hand rogue hunter skin.
 */
public class AshenRogueRenderer extends HumanoidMobRenderer<AshenRogueEntity, PlayerModel<AshenRogueEntity>> {
    private static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/association/lounge_hunter_2.png");

    public AshenRogueRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(AshenRogueEntity entity) {
        return TEXTURE;
    }
}
