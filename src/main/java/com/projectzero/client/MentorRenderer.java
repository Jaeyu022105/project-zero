package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.client.anim.npc.NpcHumanoidRenderer;
import com.projectzero.story.npc.MentorEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Jointed slim humanoid renderer for Mentor Ysolde Varn.
 * TODO(claude-art): dedicated skin for Ysolde Varn (grey braid, old worn Association coat, and cane).
 */
public class MentorRenderer extends NpcHumanoidRenderer<MentorEntity> {
    private static final ResourceLocation PLACEHOLDER_SKIN =
            ProjectZero.id("textures/entity/association/receptionist.png");

    public MentorRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, true);
    }

    @Override
    protected boolean isSlim(MentorEntity entity) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(MentorEntity entity) {
        return PLACEHOLDER_SKIN;
    }
}
