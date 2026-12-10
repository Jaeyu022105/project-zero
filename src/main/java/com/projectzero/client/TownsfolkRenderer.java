package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.worldgen.town.TownsfolkEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for ambient Frontier Town residents, reusing existing humanoid NPC skins.
 * TODO(claude-art): dedicated frontier townsfolk skins (coats, aprons, tunics).
 */
public class TownsfolkRenderer extends HumanoidMobRenderer<TownsfolkEntity, PlayerModel<TownsfolkEntity>> {
    private static final ResourceLocation[] SKINS = {
            ProjectZero.id("textures/entity/association/lounge_hunter_0.png"),
            ProjectZero.id("textures/entity/association/lounge_hunter_1.png"),
            ProjectZero.id("textures/entity/association/lounge_hunter_2.png")
    };

    public TownsfolkRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(TownsfolkEntity entity) {
        return SKINS[Math.floorMod(entity.variant(), SKINS.length)];
    }
}
