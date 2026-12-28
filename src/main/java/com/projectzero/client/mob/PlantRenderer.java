package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.projectzero.ProjectZero;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

import java.util.function.Function;

/**
 * Snapjaw, Spitbloom, Thornwalker and Rift-vine: each its own model and texture from {@code tools/mobs/plants.py},
 * at its real size, with an optional glow layer ({@code <name>_glow.png}). Register with {@link #factory}.
 */
public class PlantRenderer<T extends Mob, M extends EntityModel<T>> extends MobRenderer<T, M> {
    private final ResourceLocation texture;

    public PlantRenderer(EntityRendererProvider.Context ctx, M model, String name, boolean glow, float shadow) {
        super(ctx, model, shadow);
        this.texture = ProjectZero.id("textures/entity/" + name + ".png");
        if (glow) {
            RenderType glowType = GlowType.of(ProjectZero.id("textures/entity/" + name + "_glow.png"));
            this.addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return glowType;
                }
            });
        }
    }

    public static <T extends Mob, M extends EntityModel<T>> EntityRendererProvider<T> factory(
            Function<EntityRendererProvider.Context, M> model, String name, boolean glow, float shadow) {
        return ctx -> new PlantRenderer<>(ctx, model.apply(ctx), name, glow, shadow);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }
}
