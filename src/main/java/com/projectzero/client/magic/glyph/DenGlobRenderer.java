package com.projectzero.client.magic.glyph;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.ProjectZero;
import com.projectzero.den.DenBlocks;
import com.projectzero.den.mob.DenGlobEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** What the den monsters throw: a flat glob for most of them, a solid sliver of ice, point first, for the Hoarkin. */
public class DenGlobRenderer extends ThrownItemRenderer<DenGlobEntity> {
    private static final ResourceLocation ICE = ProjectZero.id("textures/entity/magic/enemy/shard/icicle.png");

    public DenGlobRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(DenGlobEntity glob, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 v = glob.getDeltaMovement();
        if (!glob.getItem().is(DenBlocks.RIME_ARROWHEAD.get()) || v.lengthSqr() < 1.0E-4) {
            super.render(glob, yaw, partial, pose, buffers, light);
            return;
        }
        pose.pushPose();
        pose.translate(0, 0.2, 0);
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 0, 1), v.toVector3f().normalize()));
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees((glob.tickCount + partial) * 24F));
        pose.scale(0.42F, 0.42F, 0.62F);
        pose.translate(0, 0, 0.8);
        GlyphShardRenderer.icicle(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(ICE)), 1F);
        GlyphShardRenderer.icicle(pose.last(), buffers.getBuffer(RenderType.eyes(ICE)), 0.4F);
        pose.popPose();
    }
}
