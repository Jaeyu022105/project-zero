package com.projectzero.shrine.item;

import com.projectzero.shrine.ShrineRules;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

/** The sword five chains could hardly hold. It remembers every monster it has killed and strikes harder for them (DESIGN-DOCUMENT §28d). */
public class GravebornEdgeItem extends SwordItem {
    private static final String KILLS = "GravebornKills";

    public GravebornEdgeItem() {
        super(Tiers.NETHERITE, new Properties().fireResistant().rarity(Rarity.EPIC).attributes(SwordItem.createAttributes(Tiers.NETHERITE, 7, -2.9F)));
    }

    public static int kills(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt(KILLS);
    }

    public static void addKill(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> t.putInt(KILLS, t.getInt(KILLS) + 1));
    }

    public static int steps(ItemStack stack) {
        return Math.min(ShrineRules.GRAVEBORN_MAX_STEPS, kills(stack) / ShrineRules.GRAVEBORN_KILLS_PER_STEP);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        super.appendHoverText(stack, ctx, out, flag);
        int n = steps(stack);
        out.add(Component.translatable("tooltip.projectzero.graveborn_edge").withStyle(ChatFormatting.AQUA));
        out.add(Component.translatable("tooltip.projectzero.graveborn_edge.kills", kills(stack), Math.round(n * ShrineRules.GRAVEBORN_STEP * 100)).withStyle(ChatFormatting.GOLD));
        if (n < ShrineRules.GRAVEBORN_MAX_STEPS) out.add(Component.translatable("tooltip.projectzero.graveborn_edge.next", (n + 1) * ShrineRules.GRAVEBORN_KILLS_PER_STEP - kills(stack)).withStyle(ChatFormatting.GRAY));
        out.add(Component.translatable("tooltip.projectzero.graveborn_edge.host").withStyle(ChatFormatting.DARK_AQUA));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack was, ItemStack now, boolean slotChanged) {
        return slotChanged || was.getItem() != now.getItem();                 // counting a kill is not drawing it anew
    }
}
