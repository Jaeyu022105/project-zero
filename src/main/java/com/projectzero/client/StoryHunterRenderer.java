package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.client.anim.npc.NpcHumanoidRenderer;
import com.projectzero.story.npc.StoryHunterEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Jointed humanoid renderer for Act II's named raid party (Corwin Hale, Tamsin Reed,
 * Garrick Doyle, Wren Talley), keeping existing Association skins until bespoke art lands.
 *
 * <p>TODO(claude-art): bespoke skins for Corwin Hale, Tamsin Reed, Garrick Doyle, and Wren Talley.
 */
public class StoryHunterRenderer extends NpcHumanoidRenderer<StoryHunterEntity> {
    private static final ResourceLocation[] SKINS = {
            ProjectZero.id("textures/entity/association/lounge_hunter_0.png"),
            ProjectZero.id("textures/entity/association/receptionist.png"),
            ProjectZero.id("textures/entity/association/lounge_hunter_1.png"),
            ProjectZero.id("textures/entity/association/lounge_hunter_2.png")
    };

    public StoryHunterRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, false);
    }

    @Override
    protected boolean isSlim(StoryHunterEntity entity) {
        StoryHunterEntity.Role r = entity.role();
        return r == StoryHunterEntity.Role.TAMSIN || r == StoryHunterEntity.Role.WREN;
    }

    @Override
    public ResourceLocation getTextureLocation(StoryHunterEntity entity) {
        int idx = Math.floorMod(entity.role().skinIndex, SKINS.length);
        return SKINS[idx];
    }
}
