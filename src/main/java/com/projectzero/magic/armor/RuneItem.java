package com.projectzero.magic.armor;

import com.projectzero.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** School rune or school stitch: one item, its element in {@code rune_element} (tinted by element). */
public class RuneItem extends Item {
    public RuneItem(Properties props) {
        super(props);
    }

    public static String element(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.RUNE_ELEMENT.get(), "arcane");
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(getDescriptionId() + ".named", Component.translatable("magic.projectzero.element." + element(stack)));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
