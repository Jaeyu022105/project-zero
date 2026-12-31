package com.projectzero.continent;

import com.projectzero.city.transit.DrinkItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Keeps one continent's hostile trait off for a while (DESIGN-DOCUMENT §16k). */
public class WardDrinkItem extends DrinkItem {
    public static final int WARD_TICKS = 20 * 60 * 10;

    private final String name;
    private final HostileTrait trait;

    public WardDrinkItem(String name, HostileTrait trait) {
        super(new Item.Properties().stacksTo(16).food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.4F).alwaysEdible().build()));
        this.name = name;
        this.trait = trait;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity drinker) {
        if (!level.isClientSide()) drinker.addEffect(new MobEffectInstance(trait.ward().getHolder().orElseThrow(), WARD_TICKS, 0, false, false, true));
        return super.finishUsingItem(stack, level, drinker);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.projectzero." + name).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.projectzero.ward_minutes", WARD_TICKS / 1200).withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
