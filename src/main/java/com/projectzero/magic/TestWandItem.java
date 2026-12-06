package com.projectzero.magic;

import com.projectzero.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Creative test wand for one element (MAGIC-COMBAT-PLAN §3a2). Casts every spell of its school,
 * learned or not, with a test mode (Normal / Free / Free + no cooldown), a test level (1..200) used
 * for spell power and size, and a wand/staff scale toggle. Only usable in Creative or with op.
 * Not craftable, never loot.
 */
public class TestWandItem extends CatalystItem {
    public static final int MODE_NORMAL = 0, MODE_FREE = 1, MODE_FREE_NO_COOLDOWN = 2;
    public static final int MIN_LEVEL = 1, MAX_LEVEL = 200, DEFAULT_LEVEL = 30;

    private final MagicElement element;

    public TestWandItem(MagicElement element) {
        super(Kind.WAND, 1.0, new Properties().rarity(Rarity.EPIC));
        this.element = element;
    }

    public MagicElement element() {
        return element;
    }

    /** The schools this wand casts. Arcane also covers the base schools (warding, spatial, utility) until they get their own. */
    public boolean coversSchool(String school) {
        if (school.equals(element.id())) return true;
        return element == MagicElement.ARCANE
                && (school.equals("warding") || school.equals("spatial") || school.equals("utility")
                || school.equals("conjuration"));
    }

    public static boolean canUse(Player player) {
        return player.isCreative() || player.hasPermissions(2);
    }

    public static int mode(ItemStack stack) {
        return Math.floorMod(stack.getOrDefault(ModDataComponents.TEST_WAND_MODE.get(), MODE_NORMAL), 3);
    }

    public static int testLevel(ItemStack stack) {
        int lvl = stack.getOrDefault(ModDataComponents.TEST_WAND_LEVEL.get(), DEFAULT_LEVEL);
        return Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, lvl));
    }

    public static boolean staffScale(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.TEST_WAND_STAFF_SCALE.get(), false);
    }

    @Override
    public boolean wandScale(ItemStack stack) {
        return !staffScale(stack);
    }

    public static Component modeName(int mode) {
        return Component.translatable("tooltip.projectzero.test_wand.mode." + mode);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.projectzero.test_wand.testing").withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("tooltip.projectzero.test_wand.state", modeName(mode(stack)), testLevel(stack),
                Component.translatable(staffScale(stack) ? "tooltip.projectzero.test_wand.staff" : "tooltip.projectzero.test_wand.wand"))
                .withStyle(ChatFormatting.YELLOW));
        lines.add(Component.translatable("tooltip.projectzero.test_wand.controls").withStyle(ChatFormatting.DARK_GRAY));
        super.appendHoverText(stack, context, lines, flag);
    }
}
