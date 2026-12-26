package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.mobs.charybdis.CharybdisRules;
import com.projectzero.mobs.charybdis.MaelstromStoneEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** A boulder with a plank still stuck in it, tumbling. */
public class MaelstromStoneRenderer extends EntityRenderer<MaelstromStoneEntity> {
    private final ModelPart stone;

    public MaelstromStoneRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.stone = ctx.bakeLayer(CharybdisRig.STONE);
    }

    @Override
    public void render(MaelstromStoneEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = e.tickCount + partial, s = CharybdisRules.PX * 16F * 0.8F;
        pose.pushPose();
        pose.translate(0, e.getBbHeight() * 0.5, 0);
        pose.mulPose(Axis.YP.rotationDegrees(e.getId() * 47 % 360));
        pose.mulPose(Axis.XP.rotationDegrees(t * 9F));
        pose.mulPose(Axis.ZP.rotationDegrees(t * 5F));
        pose.scale(s, s, s);
        stone.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(CharybdisRenderer.TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(MaelstromStoneEntity e) { return CharybdisRenderer.TEXTURE; }
}
