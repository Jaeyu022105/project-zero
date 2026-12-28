package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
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
 * Round 1 gate beasts: each its own model, texture and glow layer from {@code tools/mobs/beasts.py}
 * ({@code <name>.png} + {@code <name>_glow.png}), drawn at {@code scale}.
 */
public class BeastRenderer<T extends Mob, M extends EntityModel<T>> extends MobRenderer<T, M> {
    private final ResourceLocation texture;
    private final float scale;

    public BeastRenderer(EntityRendererProvider.Context ctx, M model, String name, float shadow, float scale) {
        super(ctx, model, shadow);
        this.texture = ProjectZero.id("textures/entity/" + name + ".png");
        this.scale = scale;
        RenderType glowType = GlowType.of(ProjectZero.id("textures/entity/" + name + "_glow.png"));
        this.addLayer(new EyesLayer<>(this) {
            @Override
            public RenderType renderType() {
                return glowType;
            }
        });
    }

    public static <T extends Mob, M extends EntityModel<T>> EntityRendererProvider<T> factory(
            Function<EntityRendererProvider.Context, M> model, String name, float shadow, float scale) {
        return ctx -> new BeastRenderer<>(ctx, model.apply(ctx), name, shadow, scale);
    }

    @Override
    protected void scale(T entity, PoseStack poseStack, float partialTick) {
        if (scale != 1.0F) poseStack.scale(scale, scale, scale);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }
}
