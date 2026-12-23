package com.projectzero.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.projectzero.den.DenBlocks;
import com.projectzero.den.mob.GhostTrainEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Draws the ghost train as two Hollow Carriages far larger than the block, coupled together and rocking on the rails. */
public class GhostTrainRenderer extends EntityRenderer<GhostTrainEntity> {
    private static final float SCALE = 2.7F;
    /** Length of the carriage model in blocks at scale 1, bumper to bumper. */
    private static final float CAR = 2.75F;
    private final BlockRenderDispatcher blocks;

    public GhostTrainRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(GhostTrainEntity train, float yaw, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        if (!train.isRunning()) return;
        float age = train.tickCount + partial;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180F - yaw));                    // the model's nose points north
        for (int car = 0; car < 2; car++) {
            pose.pushPose();
            pose.translate(0, 0.06F + Math.abs(Mth.sin(age * 0.9F + car)) * 0.05F, car * CAR * SCALE);
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(age * 0.7F + car * 1.3F) * 1.6F));
            pose.scale(SCALE, SCALE, SCALE);
            pose.translate(-0.5F, 0F, -0.44F);
            blocks.renderSingleBlock(DenBlocks.HOLLOW_CARRIAGE.get().defaultBlockState(), pose, buffer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
        super.render(train, yaw, partial, pose, buffer, light);
    }

    @SuppressWarnings("deprecation")
    @Override public ResourceLocation getTextureLocation(GhostTrainEntity train) { return TextureAtlas.LOCATION_BLOCKS; }
}
