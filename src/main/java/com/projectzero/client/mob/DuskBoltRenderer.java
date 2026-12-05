package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.mobs.duskborn.DuskBoltEntity;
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
 * Placeholder renderer for {@link DuskBoltEntity}.
 *
 * <p>TODO(claude-art): swap to custom 3D shadow/hex bolt model.
 */
public class DuskBoltRenderer extends EntityRenderer<DuskBoltEntity> {
    private static final ItemStack BOLT_STACK = new ItemStack(Items.AMETHYST_SHARD);
    private final ItemRenderer itemRenderer;

    public DuskBoltRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.itemRenderer = ctx.getItemRenderer();
    }

    @Override
    public void render(DuskBoltEntity entity, float yaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.scale(0.65F, 0.65F, 0.65F);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        itemRenderer.renderStatic(BOLT_STACK, ItemDisplayContext.GROUND, packedLight,
                OverlayTexture.NO_OVERLAY, poseStack, buffer, entity.level(), entity.getId());
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(DuskBoltEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
