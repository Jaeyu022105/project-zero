package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.ape.ApeRules;
import com.projectzero.mobs.ape.MistDoubleEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Translucent placeholder renderer for Mist Doubles (Houzhan Phase 2 copies and Mist Mirror decoys).
 *
 * <p>TODO(claude-art): swap to matching translucent ape/player mist silhouette.
 */
public class MistDoubleRenderer
        extends HumanoidMobRenderer<MistDoubleEntity, HumanoidModel<MistDoubleEntity>> {
    private static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/mist_wraith.png");

    public MistDoubleRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 0.4F);
    }

    @Override
    protected void scale(MistDoubleEntity entity, PoseStack poseStack, float partialTick) {
        float s = entity.isPlayerOwned() ? 1.0F : ApeRules.HOUZHAN_RENDER_SCALE;
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(MistDoubleEntity entity) {
        return TEXTURE;
    }

    @Override
    protected @Nullable RenderType getRenderType(MistDoubleEntity entity, boolean bodyVisible,
                                                 boolean translucent, boolean glowing) {
        return RenderType.entityTranslucent(getTextureLocation(entity));
    }
}
