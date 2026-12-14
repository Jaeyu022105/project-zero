package com.projectzero.guide;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Reward granted when claiming a completed {@link GuideEntry} or a {@link GuideChapter} seal
 * (DESIGN-DOCUMENT.md §27c). Never grants XP.
 */
public record GuideReward(int marks, List<ItemGrant> items, int statPoints) {
    public static final GuideReward EMPTY = new GuideReward(0, List.of(), 0);

    public record ItemGrant(ResourceLocation itemId, int count) {
        public ItemStack createStack() {
            Item item = ForgeRegistries.ITEMS.getValue(itemId);
            if (item == null || item == Items.AIR) return ItemStack.EMPTY;
            return new ItemStack(item, Math.max(1, count));
        }
    }

    public GuideReward {
        marks = Math.max(0, marks);
        items = items == null ? List.of() : List.copyOf(items);
        statPoints = Math.max(0, statPoints);
    }

    public boolean isEmpty() {
        return marks <= 0 && items.isEmpty() && statPoints <= 0;
    }

    public List<ItemStack> createItemStacks() {
        List<ItemStack> out = new ArrayList<>(items.size());
        for (ItemGrant grant : items) {
            ItemStack st = grant.createStack();
            if (!st.isEmpty()) out.add(st);
        }
        return out;
    }
}
