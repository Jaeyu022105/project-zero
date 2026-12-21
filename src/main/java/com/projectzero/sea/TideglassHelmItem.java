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
 * <p>Icon and worn layer: {@code tools/textures/sea_items.py}.
 */
public class TideglassHelmItem extends ArmorItem {
    public TideglassHelmItem() {
        super(ArmorMaterials.TURTLE, Type.HELMET,
                new Item.Properties().durability(SeaRules.TIDEGLASS_DURABILITY));
    }

    /** Our own worn look (barnacle-shell rim, tideglass faceplate) instead of the turtle shell it borrows stats from. */
    @Override
    public net.minecraft.resources.ResourceLocation getArmorTexture(ItemStack stack, net.minecraft.world.entity.Entity entity,
            net.minecraft.world.entity.EquipmentSlot slot, net.minecraft.world.item.ArmorMaterial.Layer layer, boolean inner) {
        return com.projectzero.ProjectZero.id("textures/models/armor/tideglass_layer_1.png");
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.projectzero.tideglass_helm.1").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.projectzero.tideglass_helm.2").withStyle(ChatFormatting.GRAY));
    }
}
