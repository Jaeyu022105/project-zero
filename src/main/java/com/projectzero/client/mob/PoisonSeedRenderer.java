package com.projectzero.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.mobs.plant.PoisonSeedEntity;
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
 * Placeholder renderer for Spitbloom's {@link PoisonSeedEntity}.
 *
 * <p>TODO(claude-art): swap to custom 3D blight spore-pod projectile model.
 */
public class PoisonSeedRenderer extends EntityRenderer<PoisonSeedEntity> {
    private static final ItemStack SEED_STACK = new ItemStack(Items.SLIME_BALL);
    private final ItemRenderer itemRenderer;

    public PoisonSeedRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.itemRenderer = ctx.getItemRenderer();
    }

    @Override
    public void render(PoisonSeedEntity entity, float yaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.scale(0.55F, 0.55F, 0.55F);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        itemRenderer.renderStatic(SEED_STACK, ItemDisplayContext.GROUND, packedLight,
                OverlayTexture.NO_OVERLAY, poseStack, buffer, entity.level(), entity.getId());
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(PoisonSeedEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
