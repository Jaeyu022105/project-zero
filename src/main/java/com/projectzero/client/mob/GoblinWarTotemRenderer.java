package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.mobs.goblin.GoblinWarTotemEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;

/**
 * Placeholder renderer for {@link GoblinWarTotemEntity}: draws a narrow stacked acacia-log post
 * topped with a carved skull-like block silhouette.
 *
 * <p>TODO(claude-art): replace with a custom carved Goblin War Totem model and texture.
 */
public class GoblinWarTotemRenderer extends EntityRenderer<GoblinWarTotemEntity> {
    private final BlockRenderDispatcher blockRenderer;

    public GoblinWarTotemRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.blockRenderer = ctx.getBlockRenderDispatcher();
    }

    @Override
    public void render(GoblinWarTotemEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        // Lower post
        poseStack.pushPose();
        poseStack.scale(0.32F, 0.9F, 0.32F);
        poseStack.translate(-0.5, 0.0, -0.5);
        this.blockRenderer.renderSingleBlock(Blocks.ACACIA_LOG.defaultBlockState(),
                poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();

        // Top totem head
        poseStack.pushPose();
        poseStack.translate(0.0, 0.85, 0.0);
        poseStack.scale(0.45F, 0.42F, 0.45F);
        poseStack.translate(-0.5, 0.0, -0.5);
        this.blockRenderer.renderSingleBlock(Blocks.CARVED_PUMPKIN.defaultBlockState(),
                poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(GoblinWarTotemEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
