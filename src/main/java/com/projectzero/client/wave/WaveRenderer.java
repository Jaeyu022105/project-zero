package com.projectzero.client.wave;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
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
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

/**
 * Draws a wave mob: its texture ({@code textures/entity/wave/<id>.png}, or {@code <id>_rift.png} for the
 * Rift-touched look), a full-bright glow layer ({@code _glow}), its size, and babies at half size.
 */
public class WaveRenderer<T extends Mob & WaveAnimated> extends MobRenderer<T, WaveModel<T>> {
    private final ResourceLocation tex, texAlt, glow, glowAlt, texShade, glowShade;
    private final float scale;

    public WaveRenderer(EntityRendererProvider.Context ctx, ModelLayerLocation layer, String id, WaveRig rig,
                        float shadow, float scale, boolean hasAlt) {
        this(ctx, new WaveModel<>(ctx.bakeLayer(layer), id, rig), id, shadow, scale, hasAlt);
    }

    public WaveRenderer(EntityRendererProvider.Context ctx, WaveModel<T> model, String id, float shadow, float scale, boolean hasAlt) {
        super(ctx, model, shadow);
        this.scale = scale;
        tex = ProjectZero.id("textures/entity/wave/" + id + ".png");
        glow = ProjectZero.id("textures/entity/wave/" + id + "_glow.png");
        texAlt = hasAlt ? ProjectZero.id("textures/entity/wave/" + id + "_rift.png") : tex;
        glowAlt = hasAlt ? ProjectZero.id("textures/entity/wave/" + id + "_rift_glow.png") : glow;
        texShade = ProjectZero.id("textures/entity/wave/" + id + "_shade.png");
        glowShade = ProjectZero.id("textures/entity/wave/" + id + "_shade_glow.png");
        addLayer(new GlowLayer(this));
    }

    /** Draws the creature lying on its side, its light gone out: {@code stir} 0 to 1 is how far it is from getting up. */
    public void renderFallen(T e, PoseStack pose, MultiBufferSource buffers, int light, float yaw, float stir, float age) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180F - yaw));
        float half = e.getBbWidth() * 0.4F;
        pose.translate(0, half * (1F - stir) + Mth.sin(age * 2.2F) * 0.05F * stir, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(90F * (1F - 0.25F * stir)));
        pose.translate(0, -e.getBbHeight() * 0.5F, 0);
        pose.scale(-scale, -scale, scale);
        pose.translate(0F, -1.501F, 0F);
        e.deathTime = 20;
        e.hurtTime = 0;
        getModel().prepareMobModel(e, 0, 0, 0);
        getModel().setupAnim(e, 0, 0, 0, 0, 0);
        int dark = FastColor.ARGB32.colorFromFloat(1F, 0.55F - 0.35F * stir, 0.52F - 0.35F * stir, 0.6F - 0.2F * stir);
        getModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(tex)), light, OverlayTexture.NO_OVERLAY, dark);
        if (stir > 0F) {
            int lit = FastColor.ARGB32.colorFromFloat(1F, stir, stir, stir);
            getModel().renderToBuffer(pose, buffers.getBuffer(GlowType.of(glowShade)), 0xF00000, OverlayTexture.NO_OVERLAY, lit);
        }
        pose.popPose();
    }

    @Override
    protected void scale(T e, PoseStack pose, float partial) {
        float s = scale * e.waveScale() * (e.isBaby() ? 0.5F : 1F);
        if (s != 1F) pose.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(T e) {
        return e.waveShade() ? texShade : e.waveVariant() ? texAlt : tex;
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
            VertexConsumer vc = buffers.getBuffer(GlowType.of(e.waveShade() ? glowShade : e.waveVariant() ? glowAlt : glow));
            getParentModel().renderToBuffer(pose, vc, 0xF00000, OverlayTexture.NO_OVERLAY);
        }
    }
}
