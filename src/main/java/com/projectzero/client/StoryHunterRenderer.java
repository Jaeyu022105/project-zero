package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.story.npc.StoryHunterEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder humanoid renderer for Act II's named raid party (Corwin Hale, Tamsin Reed,
 * Garrick Doyle, Wren Talley), reusing existing Association lounge hunter skins.
 *
 * <p>TODO(claude-art): bespoke skins for Corwin Hale, Tamsin Reed, Garrick Doyle, and Wren Talley.
 */
public class StoryHunterRenderer extends HumanoidMobRenderer<StoryHunterEntity, PlayerModel<StoryHunterEntity>> {
    private static final ResourceLocation[] SKINS = {
            ProjectZero.id("textures/entity/association/lounge_hunter_0.png"),
            ProjectZero.id("textures/entity/association/receptionist.png"),
            ProjectZero.id("textures/entity/association/lounge_hunter_1.png"),
            ProjectZero.id("textures/entity/association/lounge_hunter_2.png")
    };

    public StoryHunterRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(StoryHunterEntity entity) {
        int idx = Math.floorMod(entity.role().skinIndex, SKINS.length);
        return SKINS[idx];
    }
}
