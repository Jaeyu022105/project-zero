package com.projectzero.client.magic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.magic.MagicElement;
import com.projectzero.magic.SpellProjectileEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** A spell bolt: an element-rim glow around a white-hot core, always facing the camera (§9d). */
public class SpellProjectileRenderer extends EntityRenderer<SpellProjectileEntity> {
    private static final ResourceLocation GLOW = ProjectZero.id("textures/entity/magic/glow.png");

    public SpellProjectileRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(SpellProjectileEntity entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        MagicElement el = entity.element();
        float size = 0.3F + entity.size();
        float pulse = 0.92F + 0.08F * (float) Math.sin((entity.tickCount + partialTick) * 0.9F);
        VertexConsumer vc = buffer.getBuffer(RenderType.eyes(GLOW));
        pose.pushPose();
        pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.ZP.rotationDegrees((entity.tickCount + partialTick) * 18F));
        quad(pose, vc, size * pulse, el.edge, 1F);
        quad(pose, vc, size * 0.45F, el.core, 1F);
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffer, packedLight);
    }

    private static void quad(PoseStack pose, VertexConsumer vc, float s, int rgb, float k) {
        PoseStack.Pose p = pose.last();
        float r = ((rgb >> 16) & 0xFF) / 255F * k, g = ((rgb >> 8) & 0xFF) / 255F * k, b = (rgb & 0xFF) / 255F * k;
        float[][] front = {{-s, -s, 0, 1}, {s, -s, 1, 1}, {s, s, 1, 0}, {-s, s, 0, 0}};
        for (float[] c : front) MagicRenderer.vertex(vc, p, c[0], c[1], 0, c[2], c[3], r, g, b, 0, 0, 1);
    }

    @Override
    public ResourceLocation getTextureLocation(SpellProjectileEntity entity) {
        return GLOW;
    }
}
