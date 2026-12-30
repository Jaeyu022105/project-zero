package com.projectzero.client.shrine;

import com.projectzero.ProjectZero;
import com.projectzero.client.anim.npc.NpcHumanoidRenderer;
import com.projectzero.shrine.npc.CragHermitEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** The three hermits of the Cragperch towers (skins from {@code tools/textures/shrine_art.py}). */
public class CragHermitRenderer extends NpcHumanoidRenderer<CragHermitEntity> {
    private static final ResourceLocation[] SKINS = new ResourceLocation[CragHermitEntity.ROLES.length];
    static { for (int i = 0; i < SKINS.length; i++) SKINS[i] = ProjectZero.id("textures/entity/shrine/hermit_" + CragHermitEntity.ROLES[i] + ".png"); }

    public CragHermitRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, false);
    }

    @Override
    public ResourceLocation getTextureLocation(CragHermitEntity entity) {
        return SKINS[entity.role()];
    }
}
