package com.projectzero.client.mob;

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
 * {@code tools/mobs/orc.py}, at its real (hitbox) size, with an eye-glow layer. Register one per entity type
 * with {@link #factory}.
 */
public class OrcRenderer<T extends AbstractOrcEntity> extends MobRenderer<T, OrcModel<T>> {
    private final ResourceLocation texture;
    private final RenderType eyes;

    public OrcRenderer(EntityRendererProvider.Context ctx, ModelLayerLocation layer, String name, float shadow) {
        super(ctx, new OrcModel<>(ctx.bakeLayer(layer)), shadow);
        this.texture = ProjectZero.id("textures/entity/" + name + ".png");
        this.eyes = RenderType.eyes(ProjectZero.id("textures/entity/" + name + "_eyes.png"));
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return eyes;
            }
        });
    }

    public static <T extends AbstractOrcEntity> EntityRendererProvider<T> factory(
            ModelLayerLocation layer, String name, float shadow) {
        return ctx -> new OrcRenderer<>(ctx, layer, name, shadow);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }
}
