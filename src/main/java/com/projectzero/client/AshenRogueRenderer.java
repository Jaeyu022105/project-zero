package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.client.anim.npc.NpcHumanoidRenderer;
import com.projectzero.guilds.AshenRogueEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Jointed humanoid renderer for hostile Ashen Hand rogue hunters (§24c).
 * TODO(claude-art): dedicated Ashen Hand rogue hunter skin.
 */
public class AshenRogueRenderer extends NpcHumanoidRenderer<AshenRogueEntity> {
    private static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/association/lounge_hunter_2.png");

    public AshenRogueRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, false);
    }

    @Override
    public ResourceLocation getTextureLocation(AshenRogueEntity entity) {
        return TEXTURE;
    }
}
