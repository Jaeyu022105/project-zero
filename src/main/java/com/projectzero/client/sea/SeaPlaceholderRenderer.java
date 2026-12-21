package com.projectzero.client.sea;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.wave.base.WaveSwimmer;
import net.minecraft.client.model.SlimeModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Placeholder scaled-box renderer for the first sea wave and leviathans until Claude's 3D models land.
 * Draws a full-bright eyes glow layer whenever {@link WaveSwimmer#hasGlowLayer()} is true (Blue and below).
 *
 * <p>TODO(claude-art): replace placeholder renderer, models, and textures for Puffbell, Lanternray,
 * Silt Snapper, Kelpwarden, Platehead, Lampsnuffer, Hollowcry, and Moorback.
 */
public class SeaPlaceholderRenderer<T extends WaveSwimmer> extends MobRenderer<T, SlimeModel<T>> {
    // TODO(claude-art): dedicated textures under assets/projectzero/textures/entity/sea/<id>.png
    private static final ResourceLocation PLACEHOLDER_TEX =
            ResourceLocation.withDefaultNamespace("textures/entity/slime/slime.png");

    private final float scaleX;
    private final float scaleY;
    private final float scaleZ;

    public SeaPlaceholderRenderer(EntityRendererProvider.Context ctx, float scaleX, float scaleY, float scaleZ) {
        super(ctx, new SlimeModel<>(ctx.bakeLayer(ModelLayers.SLIME)), Math.min(2.5F, scaleX * 0.45F));
        this.scaleX = scaleX;
        this.scaleY = scaleY;
        this.scaleZ = scaleZ;
        addLayer(new GlowFlagLayer(this));
    }

    @Override
    protected void scale(T entity, PoseStack pose, float partialTick) {
        pose.scale(scaleX, scaleY, scaleZ);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return PLACEHOLDER_TEX;
    }

    private class GlowFlagLayer extends RenderLayer<T, SlimeModel<T>> {
        GlowFlagLayer(RenderLayerParent<T, SlimeModel<T>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity,
                           float limbSwing, float limbSwingAmount, float partialTick,
                           float ageInTicks, float netHeadYaw, float headPitch) {
            if (!entity.hasGlowLayer() || entity.isInvisible()) return;
            var vc = buffers.getBuffer(RenderType.eyes(PLACEHOLDER_TEX));
            getParentModel().renderToBuffer(pose, vc, 0xF000F0, OverlayTexture.NO_OVERLAY);
        }
    }
}
