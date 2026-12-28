package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.orc.AbstractOrcEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Orc Brute, Ravager, Bonecaller, Warg Rider and Warboss: each its own {@link OrcModel} build and texture from
 * {@code tools/mobs/orc.py}, scaled by {@link com.projectzero.mobs.orc.OrcRules}, with an eye-glow layer.
 */
public class OrcRenderer<T extends AbstractOrcEntity> extends MobRenderer<T, OrcModel<T>> {
    private final ResourceLocation texture;
    private final RenderType eyes;
    private final float renderScale;

    public OrcRenderer(EntityRendererProvider.Context ctx, ModelLayerLocation layer, String name, float shadow) {
        this(ctx, layer, name, shadow, 1.0F);
    }

    public OrcRenderer(EntityRendererProvider.Context ctx, ModelLayerLocation layer, String name, float shadow, float scale) {
        super(ctx, new OrcModel<>(ctx.bakeLayer(layer)), shadow * scale);
        this.texture = ProjectZero.id("textures/entity/" + name + ".png");
        this.eyes = GlowType.of(ProjectZero.id("textures/entity/" + name + "_eyes.png"));
        this.renderScale = scale;
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return eyes;
            }
        });
    }

    public static <T extends AbstractOrcEntity> EntityRendererProvider<T> factory(
            ModelLayerLocation layer, String name, float shadow) {
        return ctx -> new OrcRenderer<>(ctx, layer, name, shadow, 1.0F);
    }

    public static <T extends AbstractOrcEntity> EntityRendererProvider<T> factory(
            ModelLayerLocation layer, String name, float shadow, float scale) {
        return ctx -> new OrcRenderer<>(ctx, layer, name, shadow, scale);
    }

    @Override
    protected void scale(T entity, PoseStack poseStack, float partialTick) {
        if (renderScale != 1.0F) {
            poseStack.scale(renderScale, renderScale, renderScale);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }
}
