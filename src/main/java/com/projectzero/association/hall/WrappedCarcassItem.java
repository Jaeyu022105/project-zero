package com.projectzero.association.hall;

import com.projectzero.gates.GateRank;
import com.projectzero.registry.ModDataComponents;
import com.projectzero.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A monster wrapped whole with a Carcass Sling, for an Association butcher to open. */
public class WrappedCarcassItem extends Item {
    public WrappedCarcassItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(EntityType<?> type, @Nullable GateRank rank) {
        ItemStack stack = new ItemStack(ModItems.WRAPPED_CARCASS.get());
        stack.set(ModDataComponents.CARCASS_TYPE.get(), EntityType.getKey(type));
        stack.set(ModDataComponents.CARCASS_RANK.get(), rank == null ? 0 : rank.ordinal());
        return stack;
    }

    public static @Nullable EntityType<?> type(ItemStack stack) {
        ResourceLocation id = stack.get(ModDataComponents.CARCASS_TYPE.get());
        return id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
    }

    public static int rankSteps(ItemStack stack) {
        return Math.max(0, Math.min(GateRank.values().length - 1, stack.getOrDefault(ModDataComponents.CARCASS_RANK.get(), 0)));
    }

    @Override
    public Component getName(ItemStack stack) {
        EntityType<?> type = type(stack);
        return type == null ? super.getName(stack)
                : Component.translatable("item.projectzero.wrapped_carcass.of", type.getDescription());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.projectzero.carcass.rank", GateRank.values()[rankSteps(stack)].name())
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.projectzero.carcass.use").withStyle(ChatFormatting.GRAY));
    }
}
