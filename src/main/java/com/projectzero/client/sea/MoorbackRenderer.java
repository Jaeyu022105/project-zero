package com.projectzero.client.sea;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.client.life.CreatureLife;
import com.projectzero.ProjectZero;
import com.projectzero.sea.mobs.MoorbackEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The Moorback (§33b): a 40-block slate whale with a coral-and-sand isle, three small trees and a wrecked rowboat
 * on its back. Modelled at 1/5 size ({@code tools/mobs/sea_giants.py}) and drawn x5. The fluke beats up and down,
 * the flippers row slowly, the jaw works when it calls. The isle sits centred over its square collider, so where
 * you see sand is where you can stand. Flank lights show only in the dark zones.
 */
public class MoorbackRenderer extends MobRenderer<MoorbackEntity, MoorbackRenderer.Model> {
    private static final float SCALE = 5.0F;
    private static final ResourceLocation TEX = ProjectZero.id("textures/entity/sea/moorback.png");
    private static final ResourceLocation GLOW = ProjectZero.id("textures/entity/sea/moorback_glow.png");

    public MoorbackRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new Model(ctx.bakeLayer(SeaPiece.layer("moorback"))), 6.0F);
        addLayer(new Glow(this));
    }

    @Override
    protected void scale(MoorbackEntity e, PoseStack pose, float partial) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    @Override
    public boolean shouldRender(MoorbackEntity e, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(e.getBoundingBox().inflate(24.0));
    }

    @Override
    public ResourceLocation getTextureLocation(MoorbackEntity e) {
        return TEX;
    }

    public static class Model extends HierarchicalModel<MoorbackEntity> {
        private final ModelPart root, body, head, jaw, finL, finR, tail1, tail2, tail3;

        Model(ModelPart root) {
            this.root = root;
            body = root.getChild("body");
            head = body.getChild("head");
            jaw = head.getChild("jaw");
            finL = body.getChild("wing_l");
            finR = body.getChild("wing_r");
            tail1 = body.getChild("tail1");
            tail2 = tail1.getChild("tail2");
            tail3 = tail2.getChild("tail3");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(MoorbackEntity e, float limbSwing, float limbAmount, float age, float yaw, float pitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            float beat = age * (e.isDiving() ? 0.12F : 0.06F);
            tail1.xRot += Mth.sin(beat) * 0.12F;
            tail2.xRot += Mth.sin(beat - 0.8F) * 0.18F;
            tail3.xRot += Mth.sin(beat - 1.6F) * 0.25F;
            finL.zRot -= Mth.sin(beat * 0.8F) * 0.15F;
            finR.zRot += Mth.sin(beat * 0.8F) * 0.15F;
            body.xRot += Mth.sin(beat) * 0.01F + (e.isDiving() ? 0.12F : 0F);
            head.xRot += Mth.sin(age * 0.03F) * 0.02F;
            jaw.xRot += Math.max(0F, Mth.sin(age * 0.05F)) * 0.06F;
            CreatureLife.animate(root, e, age, yaw, pitch);
        }
    }

    private static class Glow extends RenderLayer<MoorbackEntity, Model> {
        Glow(RenderLayerParent<MoorbackEntity, Model> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, MoorbackEntity e, float limbSwing,
                           float limbAmount, float partial, float age, float yaw, float pitch) {
            if (e.isInvisible() || !e.hasGlowLayer()) return;
            VertexConsumer vc = buffers.getBuffer(GlowType.of(GLOW));
            getParentModel().renderToBuffer(pose, vc, 0xF00000, OverlayTexture.NO_OVERLAY);
        }
    }
}
