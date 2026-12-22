package com.projectzero.client.city;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** The bicycle in hand, on the ground and in the inventory: the same model as the one you ride, made smaller. */
public final class BicycleItemRenderer extends BlockEntityWithoutLevelRenderer {
    public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
        private BicycleItemRenderer renderer;

        @Override
        public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (renderer == null) renderer = new BicycleItemRenderer();
            return renderer;
        }
    };

    private BicycleItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        // Middle of the bicycle on the middle of the item's block; it is about 1.8 blocks long.
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.scale(0.55F, 0.55F, 0.55F);
        pose.translate(0F, -0.55F, 0F);
        BicycleMesh.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(BicycleRenderer.SHEET)), light, 0F, 0.6F, 0F, false);
        pose.popPose();
    }
}
