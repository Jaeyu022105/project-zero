package com.projectzero.sea;

import com.projectzero.registry.ModArmorMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Tideglass Helm (DESIGN-DOCUMENT.md §33a): adds +30 s underwater air (via {@link SeaEvents})
 * and lightens sea-zone water fog one step (via {@code client.sea.SeaFog}).
 *
 * <p>TODO(claude-art): dedicated Tideglass Helm icon and 3D helmet model/texture.
 */
public class TideglassHelmItem extends ArmorItem {
    public TideglassHelmItem() {
        super(ArmorMaterials.TURTLE, Type.HELMET,
                new Item.Properties().durability(SeaRules.TIDEGLASS_DURABILITY));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.projectzero.tideglass_helm.1").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.projectzero.tideglass_helm.2").withStyle(ChatFormatting.GRAY));
    }
}
