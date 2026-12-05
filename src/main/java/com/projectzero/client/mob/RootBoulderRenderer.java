package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.mobs.rootwalker.RootBoulderEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Placeholder renderer for {@link RootBoulderEntity}.
 *
 * <p>TODO(claude-art): swap to custom 3D mossy boulder projectile model.
 */
public class RootBoulderRenderer extends EntityRenderer<RootBoulderEntity> {
    private static final ItemStack BOULDER_STACK = new ItemStack(Items.MOSSY_COBBLESTONE);
    private final ItemRenderer itemRenderer;

    public RootBoulderRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.itemRenderer = ctx.getItemRenderer();
    }

    @Override
    public void render(RootBoulderEntity entity, float yaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.scale(1.15F, 1.15F, 1.15F);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        itemRenderer.renderStatic(BOULDER_STACK, ItemDisplayContext.GROUND, packedLight,
                OverlayTexture.NO_OVERLAY, poseStack, buffer, entity.level(), entity.getId());
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(RootBoulderEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
