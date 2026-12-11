package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.client.anim.npc.NpcHumanoidRenderer;
import com.projectzero.worldgen.town.TownsfolkEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Jointed humanoid renderer for Frontier Town residents, reusing existing humanoid NPC skins.
 * TODO(claude-art): dedicated frontier townsfolk skins (coats, aprons, tunics).
 */
public class TownsfolkRenderer extends NpcHumanoidRenderer<TownsfolkEntity> {
    private static final ResourceLocation[] SKINS = {
            ProjectZero.id("textures/entity/association/lounge_hunter_0.png"),
            ProjectZero.id("textures/entity/association/lounge_hunter_1.png"),
            ProjectZero.id("textures/entity/association/lounge_hunter_2.png")
    };

    public TownsfolkRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, false);
    }

    @Override
    protected boolean isSlim(TownsfolkEntity entity) {
        return Math.floorMod(entity.getUUID().hashCode(), 2) == 1;
    }

    @Override
    public ResourceLocation getTextureLocation(TownsfolkEntity entity) {
        return SKINS[Math.floorMod(entity.variant(), SKINS.length)];
    }
}
