package com.projectzero.client;

import com.projectzero.client.anim.npc.NpcHumanoidRenderer;
import com.projectzero.hired.HiredHunterEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Hired hunters: each role has clothes of its own, worn by three different people. */
public class HiredHunterRenderer extends NpcHumanoidRenderer<HiredHunterEntity> {
    public HiredHunterRenderer(EntityRendererProvider.Context ctx) { super(ctx, false); }

    private static NpcSkins.Pool pool(HiredHunterEntity h) { return NpcSkins.HIRED.get(h.role().id); }

    @Override
    protected boolean isSlim(HiredHunterEntity h) { return pool(h).slim()[pool(h).pick(h.skin())]; }
    @Override
    public ResourceLocation getTextureLocation(HiredHunterEntity h) { return pool(h).skins()[pool(h).pick(h.skin())]; }
}
