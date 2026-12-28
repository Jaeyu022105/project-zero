package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.projectzero.ProjectZero;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.projectzero.gates.proving.ProvingShadeEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

/**
 * The Proving Shade (§5). Faceless shadow skin and pale seam glow from {@code tools/textures/proving_shade.py}; it keeps the player model so it
 * moves and holds its copied weapon exactly like the challenger.
 */
public class ProvingShadeRenderer extends HumanoidMobRenderer<ProvingShadeEntity, PlayerModel<ProvingShadeEntity>> {
    private static final ResourceLocation BASE = ProjectZero.id("textures/entity/proving_shade.png");
    private static final RenderType GLOW = GlowType.of(ProjectZero.id("textures/entity/proving_shade_glow.png"));

    public ProvingShadeRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.55F);
        this.addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, ProvingShadeEntity entity,
                               float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                               float netHeadYaw, float headPitch) {
                int argb = entity.currentBar() >= 2
                        ? FastColor.ARGB32.color(235, 245, 250, 255)
                        : FastColor.ARGB32.color(170, 215, 225, 235);
                VertexConsumer vc = buffer.getBuffer(GLOW);
                this.getParentModel().renderToBuffer(poseStack, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, argb);
            }
        });
    }

    @Override
    protected void scale(ProvingShadeEntity entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(1.06F, 1.06F, 1.06F);
    }

    @Override
    public ResourceLocation getTextureLocation(ProvingShadeEntity entity) {
        return BASE;
    }
}
