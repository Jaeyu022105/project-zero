package com.projectzero.client.wave;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.ProjectZero;
import com.projectzero.wave.WaveAnimated;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/**
 * Draws a wave mob: its texture ({@code textures/entity/wave/<id>.png}, or {@code <id>_rift.png} for the
 * Rift-touched look), a full-bright glow layer ({@code _glow}), its size, and babies at half size.
 */
public class WaveRenderer<T extends Mob & WaveAnimated> extends MobRenderer<T, WaveModel<T>> {
    private final ResourceLocation tex, texAlt, glow, glowAlt;
    private final float scale;

    public WaveRenderer(EntityRendererProvider.Context ctx, ModelLayerLocation layer, String id, WaveRig rig,
                        float shadow, float scale, boolean hasAlt) {
        super(ctx, new WaveModel<>(ctx.bakeLayer(layer), id, rig), shadow);
        this.scale = scale;
        tex = ProjectZero.id("textures/entity/wave/" + id + ".png");
        glow = ProjectZero.id("textures/entity/wave/" + id + "_glow.png");
        texAlt = hasAlt ? ProjectZero.id("textures/entity/wave/" + id + "_rift.png") : tex;
        glowAlt = hasAlt ? ProjectZero.id("textures/entity/wave/" + id + "_rift_glow.png") : glow;
        addLayer(new GlowLayer(this));
    }

    @Override
    protected void scale(T e, PoseStack pose, float partial) {
        float s = scale * e.waveScale() * (e.isBaby() ? 0.5F : 1F);
        if (s != 1F) pose.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(T e) {
        return e.waveVariant() ? texAlt : tex;
    }

    private class GlowLayer extends RenderLayer<T, WaveModel<T>> {
        GlowLayer(RenderLayerParent<T, WaveModel<T>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T e, float limbSwing, float limbAmount,
                           float partial, float age, float yaw, float pitch) {
            if (e.isInvisible()) return;
            // Sea life lights up only in the Blue and below (§33a); in the shallows its lights read as plain colour.
            if (e instanceof com.projectzero.wave.base.WaveSwimmer sw && !sw.hasGlowLayer()) return;
            VertexConsumer vc = buffers.getBuffer(RenderType.eyes(e.waveVariant() ? glowAlt : glow));
            getParentModel().renderToBuffer(pose, vc, 0xF00000, OverlayTexture.NO_OVERLAY);
        }
    }
}
