package com.projectzero.association.shop;

import com.projectzero.association.HunterRank;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/** One purchasable item entry in a faction shop (DESIGN-DOCUMENT.md §16c, §22i). */
public record ShopOffer(
        ResourceLocation itemId,
        @Nullable ResourceLocation potionId,
        int count,
        long price,
        int stockPerDay,
        HunterRank minimumRank,
        @Nullable com.projectzero.standing.StandingRequirement minStanding
) {
    /** Backward-compatible 6-argument constructor for shops without standing gates. */
    public ShopOffer(ResourceLocation itemId, @Nullable ResourceLocation potionId, int count,
                     long price, int stockPerDay, HunterRank minimumRank) {
        this(itemId, potionId, count, price, stockPerDay, minimumRank, null);
    }
    /** Builds a concrete ItemStack for display or delivery to a buyer. */
    public ItemStack createStack() {
        Item item = ForgeRegistries.ITEMS.getValue(itemId);
        if (item == null || item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        if (potionId != null) {
            var holder = BuiltInRegistries.POTION.getHolder(potionId);
            if (holder.isPresent()) {
                ItemStack stack = PotionContents.createItemStack(item, holder.get());
                stack.setCount(Math.max(1, count));
                return stack;
            }
        }
        return new ItemStack(item, Math.max(1, count));
    }
}
