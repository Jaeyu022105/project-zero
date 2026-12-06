package com.projectzero.magic;

import com.projectzero.registry.ModDataComponents;
import com.projectzero.skills.Skill;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Off-hand foci for wand mages (MAGIC-COMBAT-PLAN §3a): the tome holds two extra spells cast with
 * the tome key (G page 1, Shift+G page 2); the orb adds ward panels and ward strength. A staff
 * takes both hands, so foci only work beside a wand.
 */
public class FocusItem extends Item {
    public enum Kind { TOME, ORB }

    private final Kind kind;

    public FocusItem(Kind kind, Properties properties) {
        super(properties.stacksTo(1));
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    /** The focus in the off-hand, if it works there (a wand in the main hand). */
    public static @Nullable Kind active(Player player) {
        ItemStack off = player.getOffhandItem();
        ItemStack main = player.getMainHandItem();
        if (!(off.getItem() instanceof FocusItem f)) return null;
        if (!(main.getItem() instanceof CatalystItem cat) || !cat.wandScale(main)) return null;
        return f.kind;
    }

    public static @Nullable ResourceLocation page(ItemStack tome, int page) {
        return tome.get(page == 2 ? ModDataComponents.TOME_PAGE_2.get() : ModDataComponents.TOME_PAGE_1.get());
    }

    public static void setPage(ItemStack tome, int page, @Nullable ResourceLocation spell) {
        var type = page == 2 ? ModDataComponents.TOME_PAGE_2.get() : ModDataComponents.TOME_PAGE_1.get();
        if (spell == null) tome.remove(type);
        else tome.set(type, spell);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (kind == Kind.TOME) {
            for (int page = 1; page <= 2; page++) {
                ResourceLocation id = page(stack, page);
                lines.add(Component.translatable("tooltip.projectzero.tome.page", page,
                        id == null ? Component.translatable("tooltip.projectzero.tome.blank") : Skill.displayName(id))
                        .withStyle(ChatFormatting.AQUA));
            }
            lines.add(Component.translatable("tooltip.projectzero.tome.controls").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            lines.add(Component.translatable("tooltip.projectzero.orb.panels", MagicRules.ORB_BONUS_PANELS)
                    .withStyle(ChatFormatting.AQUA));
        }
        lines.add(Component.translatable("tooltip.projectzero.focus.offhand").withStyle(ChatFormatting.DARK_GRAY));
    }
}
