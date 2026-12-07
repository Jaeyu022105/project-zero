package com.projectzero.mobs.wyvern;

import com.projectzero.registry.ModArmorMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Wyvernhide Armor (light-to-medium set crafted from wyvern hide and scales; DESIGN-DOCUMENT.md §23f).
 * Full-set bonus: reduced fall damage and a short glide when falling with sneak held.
 *
 * <p>TODO(claude-art): replace placeholder 16x16 icons and custom 3D Wyvernhide armor model/textures.
 */
public class WyvernhideArmorItem extends ArmorItem {
    public WyvernhideArmorItem(Type type) {
        super(ModArmorMaterials.WYVERNHIDE.getHolder().orElseThrow(), type,
                new Properties().rarity(Rarity.RARE).durability(type.getDurability(WyvernRules.WYVERNHIDE_DURABILITY_MULT)));
    }

    /** True when {@code entity} is wearing all four Wyvernhide armor pieces. */
    public static boolean hasFullSet(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof WyvernhideArmorItem
                && entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof WyvernhideArmorItem
                && entity.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof WyvernhideArmorItem
                && entity.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof WyvernhideArmorItem;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        super.appendHoverText(stack, ctx, out, flag);
        out.add(Component.translatable("tooltip.projectzero.wyvernhide.set_bonus").withStyle(ChatFormatting.AQUA));
    }
}
