package com.projectzero.client.mob;

import com.projectzero.client.anim.npc.NpcHumanoidRenderer;
import com.projectzero.sect.SectMemberEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Jointed humanoid renderer for Hanging Mist Sect NPCs (migrated off plain vanilla {@code PlayerModel}
 * and {@link SectMemberPoses} onto the shared {@link NpcHumanoidRenderer} + {@code NpcPoses} system).
 *
 * <p>Skins under {@code textures/entity/sect/} are drawn by tools/textures/sect_npcs.py.
 */
public class SectMemberRenderer extends NpcHumanoidRenderer<SectMemberEntity> {
    public SectMemberRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, false);
    }

    @Override
    public ResourceLocation getTextureLocation(SectMemberEntity entity) {
        return entity.role().texture();
    }
}
