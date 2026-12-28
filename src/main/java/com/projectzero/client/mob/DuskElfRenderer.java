package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.duskborn.AbstractDuskbornEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Dusk Blade, Dusk Archer, Hexweaver and Dusk Warden: each its own {@link DuskElfModel} build and texture from
 * {@code tools/mobs/duskborn.py}, with the amber eyes and amethyst glowing ({@code <name>_glow.png}).
 */
public class DuskElfRenderer<T extends AbstractDuskbornEntity> extends MobRenderer<T, DuskElfModel<T>> {
    private final ResourceLocation texture;
    private final float renderScale;

    public DuskElfRenderer(EntityRendererProvider.Context ctx, ModelLayerLocation layer, String name, float shadow) {
        this(ctx, layer, name, shadow, 1.0F);
    }

    public DuskElfRenderer(EntityRendererProvider.Context ctx, ModelLayerLocation layer, String name, float shadow, float scale) {
        super(ctx, new DuskElfModel<>(ctx.bakeLayer(layer)), shadow * scale);
        this.texture = ProjectZero.id("textures/entity/" + name + ".png");
        this.renderScale = scale;
        RenderType glow = GlowType.of(ProjectZero.id("textures/entity/" + name + "_glow.png"));
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return glow;
            }
        });
    }

    public static <T extends AbstractDuskbornEntity> EntityRendererProvider<T> factory(
            ModelLayerLocation layer, String name, float shadow) {
        return ctx -> new DuskElfRenderer<>(ctx, layer, name, shadow, 1.0F);
    }

    public static <T extends AbstractDuskbornEntity> EntityRendererProvider<T> factory(
            ModelLayerLocation layer, String name, float shadow, float scale) {
        return ctx -> new DuskElfRenderer<>(ctx, layer, name, shadow, scale);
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
