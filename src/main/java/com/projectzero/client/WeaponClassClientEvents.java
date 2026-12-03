package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Appends a single gray {@code Class: <Name>} tooltip line to weapons and tools. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class WeaponClassClientEvents {
    private WeaponClassClientEvents() {}

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;
        // Only real weapons and tools get a class line: tags first, then the vanilla weapon/tool types.
        // Ordinary items (paper, food, materials) fight like a bare hand and show no class.
        WeaponClass wc = WeaponClassRules.classifyByItemType(stack);
        if (wc == null || wc == WeaponClass.FIST) return;
        event.getToolTip().add(Component.literal("Class: " + wc.displayName).withStyle(ChatFormatting.GRAY));
    }
}
