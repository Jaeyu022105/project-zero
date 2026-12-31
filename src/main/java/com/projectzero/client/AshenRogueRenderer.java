package com.projectzero.client;

import com.projectzero.client.anim.npc.NpcHumanoidRenderer;
import com.projectzero.guilds.AshenRogueEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Jointed humanoid renderer for hostile Ashen Hand rogue hunters (§24c).
 * They wear the coats of their guild.
 */
public class AshenRogueRenderer extends NpcHumanoidRenderer<AshenRogueEntity> {
    private static final NpcSkins.Pool SKINS = NpcSkins.GUILD.get("ashen_hand");

    public AshenRogueRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, false);
    }

    @Override
    protected boolean isSlim(AshenRogueEntity entity) {
        return SKINS.slim()[SKINS.pick(entity.getUUID().getLeastSignificantBits())];
    }

    @Override
    public ResourceLocation getTextureLocation(AshenRogueEntity entity) {
        return SKINS.skins()[SKINS.pick(entity.getUUID().getLeastSignificantBits())];
    }
}
