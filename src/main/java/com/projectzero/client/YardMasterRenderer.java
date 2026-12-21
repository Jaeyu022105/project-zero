package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.client.anim.npc.NpcHumanoidRenderer;
import com.projectzero.training.YardMasterEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Daghan Rook, the Yard Master (skin from {@code tools/textures/yard_master_skin.py}). */
public class YardMasterRenderer extends NpcHumanoidRenderer<YardMasterEntity> {
    private static final ResourceLocation SKIN = ProjectZero.id("textures/entity/training/yard_master.png");

    public YardMasterRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, false);
    }

    @Override
    public ResourceLocation getTextureLocation(YardMasterEntity entity) {
        return SKIN;
    }
}
