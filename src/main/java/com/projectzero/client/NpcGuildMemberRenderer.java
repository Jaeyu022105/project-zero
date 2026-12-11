package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.guilds.NpcGuildMemberEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder renderer for NPC guild members in Association lounges and red-gate raids (§23d).
 * TODO(claude-art): bespoke skins per NPC guild (Lantern Wardens, Ironvow Company, Ashen Hand).
 */
public class NpcGuildMemberRenderer extends HumanoidMobRenderer<NpcGuildMemberEntity, PlayerModel<NpcGuildMemberEntity>> {
    private static final ResourceLocation[] SKINS = {
            ProjectZero.id("textures/entity/association/lounge_hunter_0.png"),
            ProjectZero.id("textures/entity/association/lounge_hunter_1.png"),
            ProjectZero.id("textures/entity/association/lounge_hunter_2.png"),
            ProjectZero.id("textures/entity/association/receptionist.png")
    };

    public NpcGuildMemberRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(NpcGuildMemberEntity entity) {
        return SKINS[Math.floorMod(entity.skinIndex(), SKINS.length)];
    }
}
