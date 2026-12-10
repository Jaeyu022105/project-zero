package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.story.npc.MentorEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for Mentor Ysolde Varn, reusing the slim humanoid NPC model.
 * TODO(claude-art): dedicated skin for Ysolde Varn (grey braid, old worn Association coat, and cane).
 */
public class MentorRenderer extends HumanoidMobRenderer<MentorEntity, PlayerModel<MentorEntity>> {
    private static final ResourceLocation PLACEHOLDER_SKIN =
            ProjectZero.id("textures/entity/association/receptionist.png");

    public MentorRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(MentorEntity entity) {
        return PLACEHOLDER_SKIN;
    }
}
