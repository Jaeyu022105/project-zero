package com.projectzero.client.reach;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.ProjectZero;
import com.projectzero.client.GlowType;
import com.projectzero.client.wave.WaveClient;
import com.projectzero.reach.mob.HourBladeEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** One sword of the clock, point down, as big as it was on the dial. */
final class HourBladeRenderer extends EntityRenderer<HourBladeEntity> {
    private static final ResourceLocation TEX = ProjectZero.id("textures/entity/wave/veilkeeper.png"), GLOW = ProjectZero.id("textures/entity/wave/veilkeeper_glow.png");
    /** The point's distance from the sword's own middle, in model pixels. */
    private static final float POINT = 25.2F;
    private final ModelPart sword;

    HourBladeRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        sword = ctx.bakeLayer(WaveClient.layer("veilkeeper")).getChild("dial").getChild("hour_12");
        sword.setPos(0, 0, 0);
        sword.setRotation(0, 0, 0);
    }

    @Override
    public void render(HourBladeEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float s = VeilkeeperRenderer.SCALE * e.shown(partial);
        pose.pushPose();
        pose.translate(0, e.lift(partial), 0);
        pose.mulPose(Axis.YP.rotationDegrees(e.getId() * 57F % 360F));
        pose.mulPose(Axis.ZP.rotationDegrees((e.getId() * 31 % 9 - 4) * 1.2F));
        pose.scale(-s, -s, s);
        pose.translate(0, -POINT / 16F, 0);
        sword.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEX)), light, OverlayTexture.NO_OVERLAY);
        sword.render(pose, buffers.getBuffer(GlowType.of(GLOW)), 0xF00000, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }

    @Override public ResourceLocation getTextureLocation(HourBladeEntity e) { return TEX; }
}
