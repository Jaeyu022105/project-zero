package com.projectzero.client;

import com.projectzero.client.anim.npc.NpcHumanoidRenderer;
import com.projectzero.guilds.NpcGuildMemberEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Jointed humanoid renderer for NPC guild members in Association lounges and red-gate raids (§23d).
 * Each guild has its own pool of looks in {@link NpcSkins#GUILD} (tools/textures/townsfolk_skins.py).
 */
public class NpcGuildMemberRenderer extends NpcHumanoidRenderer<NpcGuildMemberEntity> {
    public NpcGuildMemberRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, false);
    }

    private static NpcSkins.Pool pool(NpcGuildMemberEntity entity) {
        int slot = Math.floorMod(entity.skinIndex() / NpcGuildMemberEntity.SKIN_VARIANTS,
                NpcGuildMemberEntity.SKIN_GUILDS.length);
        return NpcSkins.GUILD.get(NpcGuildMemberEntity.SKIN_GUILDS[slot]);
    }

    private static int variant(NpcGuildMemberEntity entity, NpcSkins.Pool pool) {
        return pool.pick(entity.skinIndex() % NpcGuildMemberEntity.SKIN_VARIANTS + entity.getUUID().getLeastSignificantBits());
    }

    @Override
    protected boolean isSlim(NpcGuildMemberEntity entity) {
        NpcSkins.Pool pool = pool(entity);
        return pool.slim()[variant(entity, pool)];
    }

    @Override
    public ResourceLocation getTextureLocation(NpcGuildMemberEntity entity) {
        NpcSkins.Pool pool = pool(entity);
        return pool.skins()[variant(entity, pool)];
    }
}
