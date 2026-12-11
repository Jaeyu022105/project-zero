package com.projectzero.story;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/** Rewards granted when a story step or story act finishes. */
public record StoryReward(
        int xp,
        long marks,
        List<ItemReward> items,
        @Nullable ResourceLocation titleId,
        List<String> setFlags,
        Map<String, Integer> standing
) {
    public static final StoryReward EMPTY = new StoryReward(0, 0L, List.of(), null, List.of(), Map.of());

    public StoryReward {
        items = items == null ? List.of() : List.copyOf(items);
        setFlags = setFlags == null ? List.of() : List.copyOf(setFlags);
        standing = standing == null ? Map.of() : Map.copyOf(standing);
    }

    public boolean isEmpty() {
        return xp <= 0 && marks <= 0L && items.isEmpty() && titleId == null && setFlags.isEmpty() && standing.isEmpty();
    }

    public record ItemReward(ResourceLocation itemId, int count) {}
}
