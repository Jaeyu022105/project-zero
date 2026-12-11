package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.client.anim.npc.NpcHumanoidRenderer;
import com.projectzero.guilds.NpcGuildMemberEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Jointed humanoid renderer for NPC guild members in Association lounges and red-gate raids (§23d).
 * TODO(claude-art): bespoke skins per NPC guild (Lantern Wardens, Ironvow Company, Ashen Hand).
 */
public class NpcGuildMemberRenderer extends NpcHumanoidRenderer<NpcGuildMemberEntity> {
    private static final ResourceLocation[] SKINS = {
            ProjectZero.id("textures/entity/association/lounge_hunter_0.png"),
            ProjectZero.id("textures/entity/association/lounge_hunter_1.png"),
            ProjectZero.id("textures/entity/association/lounge_hunter_2.png"),
            ProjectZero.id("textures/entity/association/receptionist.png")
    };

    public NpcGuildMemberRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, false);
    }

    @Override
    protected boolean isSlim(NpcGuildMemberEntity entity) {
        return Math.floorMod(entity.skinIndex(), SKINS.length) == 3;
    }

    @Override
    public ResourceLocation getTextureLocation(NpcGuildMemberEntity entity) {
        return SKINS[Math.floorMod(entity.skinIndex(), SKINS.length)];
    }
}
