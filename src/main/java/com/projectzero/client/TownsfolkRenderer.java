package com.projectzero.client;

import com.projectzero.client.anim.npc.NpcHumanoidRenderer;
import com.projectzero.worldgen.town.TownsfolkEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Jointed humanoid renderer for town residents. Each job has its own pool of people in
 * {@link NpcSkins#TOWN} (tools/textures/townsfolk_skins.py); the resident's UUID and variant pick one.
 */
public class TownsfolkRenderer extends NpcHumanoidRenderer<TownsfolkEntity> {
    public TownsfolkRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, false);
    }

    private static NpcSkins.Pool pool(TownsfolkEntity entity) {
        NpcSkins.Pool pool = entity.modernUniform() ? NpcSkins.TOWN.get(entity.job().id() + "_modern") : null;
        if (pool == null) pool = NpcSkins.TOWN.get(entity.job().id());
        return pool != null ? pool : NpcSkins.TOWN.get("farmer");
    }

    private static int pick(TownsfolkEntity entity, NpcSkins.Pool pool) {
        return pool.pick(entity.getUUID().getMostSignificantBits() ^ (entity.getUUID().getLeastSignificantBits() >>> 7)
                ^ entity.variant());
    }

    @Override
    protected boolean isSlim(TownsfolkEntity entity) {
        NpcSkins.Pool pool = pool(entity);
        return pool.slim()[pick(entity, pool)];
    }

    @Override
    public ResourceLocation getTextureLocation(TownsfolkEntity entity) {
        NpcSkins.Pool pool = pool(entity);
        return pool.skins()[pick(entity, pool)];
    }
}
