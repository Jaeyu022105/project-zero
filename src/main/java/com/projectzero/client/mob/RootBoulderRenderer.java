package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.mobs.rootwalker.RootBoulderEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The thrown root boulder: a mossy stone with roots trailing, tumbling end over end in flight. */
public class RootBoulderRenderer extends EntityRenderer<RootBoulderEntity> {
    public static final ResourceLocation TEXTURE = ProjectZero.id("textures/entity/root_boulder.png");
    private final RootBoulderModel model;

    public RootBoulderRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.model = new RootBoulderModel(ctx.bakeLayer(RootBoulderModel.LAYER));
        this.shadowRadius = 0.35F;
    }

    @Override
    public void render(RootBoulderEntity entity, float yaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        // lift the stone to the middle of its 0.55 hitbox and tumble it about its own centre
        poseStack.translate(0.0F, 0.3F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.lerp(partialTick, entity.yRotO, entity.getYRot())));
        poseStack.mulPose(Axis.XP.rotationDegrees((entity.tickCount + partialTick) * 24.0F));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -19.0F / 16.0F, 0.0F);
        model.renderToBuffer(poseStack, buffer.getBuffer(model.renderType(TEXTURE)), packedLight,
                OverlayTexture.NO_OVERLAY, -1);
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(RootBoulderEntity entity) {
        return TEXTURE;
    }
}
