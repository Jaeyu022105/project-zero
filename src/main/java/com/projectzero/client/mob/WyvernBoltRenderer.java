package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.mobs.wyvern.WyvernBoltEntity;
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
 * Placeholder renderer for {@link WyvernBoltEntity}.
 *
 * <p>TODO(claude-art): swap to custom 3D wyvern fire-bolt model.
 */
public class WyvernBoltRenderer extends EntityRenderer<WyvernBoltEntity> {
    private static final ItemStack FIRE_STACK = new ItemStack(Items.FIRE_CHARGE);
    private final ItemRenderer itemRenderer;

    public WyvernBoltRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.itemRenderer = ctx.getItemRenderer();
    }

    @Override
    public void render(WyvernBoltEntity entity, float yaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.scale(0.85F, 0.85F, 0.85F);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        itemRenderer.renderStatic(FIRE_STACK, ItemDisplayContext.GROUND, packedLight,
                OverlayTexture.NO_OVERLAY, poseStack, buffer, entity.level(), entity.getId());
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(WyvernBoltEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
