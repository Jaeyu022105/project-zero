package com.projectzero.magic;

import com.projectzero.registry.ModDataComponents;
import com.projectzero.skills.Skill;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Anything that casts: wands (one hand, off-hand free) and mage staffs (two hands, full scale)
 * (MAGIC-COMBAT-PLAN §3a). Left-click is Strike (tap Mana Bolt, hold the loaded spell),
 * right-click is the Lattice Ward. Casting is driven by {@link CastService}; the item itself only
 * carries the kind, the catalyst power and the loaded spell.
 */
public class CatalystItem extends Item {
    public enum Kind { WAND, STAFF }

    private final Kind kind;
    private final double power;

    public CatalystItem(Kind kind, double power, Properties properties) {
        super(properties.stacksTo(1));
        this.kind = kind;
        this.power = power;
    }

    public Kind kind() {
        return kind;
    }

    /** Catalyst power multiplier (§12a). */
    public double power(ItemStack stack) {
        return power;
    }

    /** True when the stack casts at wand scale (smaller spells, freer off-hand). */
    public boolean wandScale(ItemStack stack) {
        return kind == Kind.WAND;
    }

    public static boolean isCatalyst(ItemStack stack) {
        return stack.getItem() instanceof CatalystItem;
    }

    public static @Nullable ResourceLocation loadedSpell(ItemStack stack) {
        return stack.get(ModDataComponents.CATALYST_LOADED_SPELL.get());
    }

    /** Casting never breaks blocks, even in creative. */
    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(kind == Kind.WAND ? "tooltip.projectzero.catalyst.wand" : "tooltip.projectzero.catalyst.staff")
                .withStyle(ChatFormatting.DARK_AQUA));
        lines.add(Component.translatable("tooltip.projectzero.catalyst.power", String.format("%.2f", power(stack)))
                .withStyle(ChatFormatting.GRAY));
        ResourceLocation loaded = loadedSpell(stack);
        lines.add(Component.translatable("tooltip.projectzero.catalyst.loaded",
                loaded == null ? Component.translatable("tooltip.projectzero.catalyst.default_strike")
                        : Skill.displayName(loaded)).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("tooltip.projectzero.catalyst.controls").withStyle(ChatFormatting.DARK_GRAY));
    }
}
