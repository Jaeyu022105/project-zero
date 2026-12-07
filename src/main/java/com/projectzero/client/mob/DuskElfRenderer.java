package com.projectzero.client.mob;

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
 * {@code tools/mobs/duskborn.py}, at its real size, with the amber eyes and amethyst glowing
 * ({@code <name>_glow.png}). Register one per entity type with {@link #factory}.
 */
public class DuskElfRenderer<T extends AbstractDuskbornEntity> extends MobRenderer<T, DuskElfModel<T>> {
    private final ResourceLocation texture;

    public DuskElfRenderer(EntityRendererProvider.Context ctx, ModelLayerLocation layer, String name, float shadow) {
        super(ctx, new DuskElfModel<>(ctx.bakeLayer(layer)), shadow);
        this.texture = ProjectZero.id("textures/entity/" + name + ".png");
        RenderType glow = RenderType.eyes(ProjectZero.id("textures/entity/" + name + "_glow.png"));
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return glow;
            }
        });
    }

    public static <T extends AbstractDuskbornEntity> EntityRendererProvider<T> factory(
            ModelLayerLocation layer, String name, float shadow) {
        return ctx -> new DuskElfRenderer<>(ctx, layer, name, shadow);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }
}
