package com.projectzero.city;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** One item sold by a streetside vending machine. */
public record VendingOffer(ResourceLocation itemId, int count, long price, int stock) {
    public ItemStack stack() {
        var item = ForgeRegistries.ITEMS.getValue(itemId);
        return item == null ? ItemStack.EMPTY : new ItemStack(item, count);
    }
}
