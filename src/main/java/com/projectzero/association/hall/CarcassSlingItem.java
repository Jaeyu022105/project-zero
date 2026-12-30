package com.projectzero.association.hall;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Canvas and rope: carried in the off hand, it wraps kills whole for the Association butcher ({@link Butchery}). */
public class CarcassSlingItem extends Item {
    public CarcassSlingItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.projectzero.carcass_sling").withStyle(ChatFormatting.GRAY));
    }
}
