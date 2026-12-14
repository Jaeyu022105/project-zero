package com.projectzero.client;

import com.projectzero.client.anim.npc.NpcHumanoidRenderer;
import com.projectzero.story.npc.StoryHunterEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Jointed humanoid renderer for Act II's named raid party (Corwin Hale, Tamsin Reed, Garrick Doyle,
 * Wren Talley), each with their own skin from tools/textures/townsfolk_skins.py.
 */
public class StoryHunterRenderer extends NpcHumanoidRenderer<StoryHunterEntity> {
    public StoryHunterRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, false);
    }

    @Override
    protected boolean isSlim(StoryHunterEntity entity) {
        return NpcSkins.PARTY_SLIM[Math.floorMod(entity.role().skinIndex, NpcSkins.PARTY_SLIM.length)];
    }

    @Override
    public ResourceLocation getTextureLocation(StoryHunterEntity entity) {
        return NpcSkins.PARTY.get(Math.floorMod(entity.role().skinIndex, NpcSkins.PARTY.size()));
    }
}
