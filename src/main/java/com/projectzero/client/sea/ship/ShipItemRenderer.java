package com.projectzero.client.sea.ship;

import com.mojang.blaze3d.vertex.PoseStack;
import com.projectzero.sea.ship.ShipItem;
import com.projectzero.sea.ship.ShipKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** A ship in hand and in a slot: the same model as the one at sea, made small, with its sail set. */
public final class ShipItemRenderer extends BlockEntityWithoutLevelRenderer {
    public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
        private ShipItemRenderer renderer;

        @Override
        public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (renderer == null) renderer = new ShipItemRenderer();
            return renderer;
        }
    };

    private ShipItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ShipKind kind = stack.getItem() instanceof ShipItem item ? item.kind : ShipKind.FAERING;
        boolean big = kind == ShipKind.LONGSHIP;
        float scale = big ? 0.062F : 0.18F;
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.scale(scale, scale, scale);
        pose.translate(0F, big ? -5.2F : -2.1F, 0F);
        ShipRenderer.parts(kind, pose, buffers, light, 1F, 0F, 0F, 0.8F, 0F);
        pose.popPose();
    }
}
