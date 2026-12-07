package com.projectzero.mobs.wyvern;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Wyvern Saddle: right-click a tamed wyvern to equip; shears remove it; drops on wyvern death (§23f).
 *
 * <p>TODO(claude-art): replace placeholder 16x16 wyvern_saddle texture and add 3D saddle model layer.
 */
public class WyvernSaddleItem extends Item {
    public WyvernSaddleItem() {
        super(new Properties().stacksTo(1).rarity(Rarity.RARE));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        super.appendHoverText(stack, ctx, out, flag);
        out.add(Component.translatable("tooltip.projectzero.wyvern_saddle").withStyle(ChatFormatting.GRAY));
    }
}
