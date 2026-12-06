package com.projectzero.magic.armor;

import com.projectzero.equipment.AccessorySlotType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.DyedItemColor;

import java.util.List;

/**
 * A mantle (shoulders) or cape (cloak) for the two extra accessory slots (MAGIC-COMBAT-PLAN §10h):
 * a small element bonus, half a robe's mana, and most of the look. The mantle carries one stitched
 * ring per Mage Circle; the cape sways behind the player.
 */
public class MageGarbItem extends Item {
    private final AccessorySlotType slot;

    public MageGarbItem(AccessorySlotType slot) {
        super(new Properties().stacksTo(1).component(DataComponents.DYED_COLOR, new DyedItemColor(MageSet.APPRENTICE.cloth, false)));
        this.slot = slot;
    }

    public AccessorySlotType slotType() {
        return slot;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.projectzero.garb.slot", slot.displayName()).withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        MageArmor.tooltip(stack, lines);
    }
}
