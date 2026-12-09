package com.projectzero.story.objective;

import com.projectzero.story.PlayerStory;
import com.projectzero.story.StoryAct;
import com.projectzero.story.StoryStep;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * {@code ITEM} objective handler: checks the player's inventory for an item id ({@code minecraft:iron_ingot})
 * or item tag ({@code #minecraft:logs}). When {@link StoryStep#consumeItem()} is true, removes the
 * required count upon completion (hand-in); otherwise completes as soon as the player holds them.
 */
public final class ItemObjectiveHandler implements StoryObjectiveHandler {
    public static final String ID = "ITEM";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Result checkPassive(ServerPlayer player, StoryAct act, StoryStep step, PlayerStory state) {
        String target = step.target();
        if (target == null || target.isEmpty()) return Result.UNCHANGED;

        int found = countMatching(player, target);
        int clamped = Math.min(found, step.count());
        boolean changed = state.progress() != clamped;
        if (changed) state.setProgress(clamped);

        if (found >= step.count()) {
            if (step.consumeItem()) {
                consumeMatching(player, target, step.count());
            }
            state.setProgress(step.count());
            return Result.COMPLETED;
        }
        return changed ? Result.PROGRESSED : Result.UNCHANGED;
    }

    private static int countMatching(ServerPlayer player, String target) {
        int total = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && matches(stack, target)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void consumeMatching(ServerPlayer player, String target, int needed) {
        int remaining = needed;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize() && remaining > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && matches(stack, target)) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
            }
        }
    }

    private static boolean matches(ItemStack stack, String target) {
        if (target.startsWith("#")) {
            ResourceLocation tagId = ResourceLocation.tryParse(target.substring(1));
            if (tagId == null) return false;
            TagKey<Item> tag = TagKey.create(Registries.ITEM, tagId);
            return stack.is(tag);
        }
        ResourceLocation itemId = ResourceLocation.tryParse(target);
        if (itemId == null) return false;
        Item item = ForgeRegistries.ITEMS.getValue(itemId);
        return item != null && stack.is(item);
    }
}
