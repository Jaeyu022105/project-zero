package com.projectzero.combat;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Hunter shield extending vanilla {@link ShieldItem} so vanilla blocking and other mods keep working.
 * Models and textures: tools/textures/shields.py (3D front/back with a grip, vanilla shield hand placement).
 */
public class HunterShieldItem extends ShieldItem {
    private final ShieldKind kind;

    public HunterShieldItem(ShieldKind kind, Properties properties) {
        super(properties.durability(ShieldRules.stats(kind).durability()));
        this.kind = kind;
    }

    public ShieldKind kind() {
        return kind;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        ShieldRules.Stats s = ShieldRules.stats(kind);
        tooltip.add(Component.literal("Shield: " + kind.displayName).withStyle(ChatFormatting.GRAY));
        if (!s.canParry()) {
            tooltip.add(Component.literal("Cannot parry · Heavy frontal guard").withStyle(ChatFormatting.DARK_GRAY));
        } else if (s.parryWindowDelta() > 0) {
            tooltip.add(Component.literal("Parry window +" + s.parryWindowDelta() + "t · No arrow block").withStyle(ChatFormatting.DARK_GRAY));
        } else if (s.parryWindowDelta() < 0) {
            tooltip.add(Component.literal("Parry window " + s.parryWindowDelta() + "t · Strong guard").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
