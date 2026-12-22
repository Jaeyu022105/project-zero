package com.projectzero.city;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** One item sold by a vending machine, and whether it comes out hot (red price strip) or cold (blue). */
public record VendingOffer(ResourceLocation itemId, int count, long price, boolean hot) {
    public ItemStack stack() {
        var item = ForgeRegistries.ITEMS.getValue(itemId);
        return item == null ? ItemStack.EMPTY : new ItemStack(item, count);
    }
}
