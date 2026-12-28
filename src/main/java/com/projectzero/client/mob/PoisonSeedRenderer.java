package com.projectzero.client.mob;

import com.projectzero.client.GlowType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.plant.PoisonSeedEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The Spitbloom's poison seed: a spiked seed with a glowing tip, nose first along its flight and spinning. */
public class PoisonSeedRenderer extends EntityRenderer<PoisonSeedEntity> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/poison_seed.png");
    private static final ResourceLocation GLOW = ProjectZero.id("textures/entity/poison_seed_glow.png");
    private final PoisonSeedModel model;

    public PoisonSeedRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.model = new PoisonSeedModel(ctx.bakeLayer(PoisonSeedModel.LAYER));
    }

    @Override
    public void render(PoisonSeedEntity entity, float yaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.14F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTick, entity.yRotO, entity.getYRot()) - 180.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, entity.xRotO, entity.getXRot())));
        poseStack.mulPose(Axis.ZP.rotationDegrees((entity.tickCount + partialTick) * 30.0F));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight,
                OverlayTexture.NO_OVERLAY, -1);
        model.renderToBuffer(poseStack, buffer.getBuffer(GlowType.of(GLOW)), 0xF000F0,
                OverlayTexture.NO_OVERLAY, -1);
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(PoisonSeedEntity entity) {
        return TEXTURE;
    }
}
