package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.wyvern.YoungWyvernEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Young Wyvern renderer: our own dark-scaled wyvern (DESIGN-DOCUMENT §23f). Model, texture and the
 * ember eye glow come from {@code tools/mobs/wyvern.py}.
 */
public class YoungWyvernRenderer extends MobRenderer<YoungWyvernEntity, YoungWyvernModel> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/young_wyvern.png");
    private static final RenderType EYES = RenderType.eyes(ProjectZero.id("textures/entity/young_wyvern_eyes.png"));

    public YoungWyvernRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new YoungWyvernModel(ctx.bakeLayer(YoungWyvernModel.LAYER)), 1.6F);
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return EYES;
            }
        });
    }

    @Override
    protected void scale(YoungWyvernEntity entity, PoseStack poseStack, float partialTick) {
        // About 7 blocks of wingspan and 4.5 blocks nose to tail at this scale.
        poseStack.scale(1.38F, 1.38F, 1.38F);
    }

    @Override
    public ResourceLocation getTextureLocation(YoungWyvernEntity entity) {
        return TEXTURE;
    }
}
