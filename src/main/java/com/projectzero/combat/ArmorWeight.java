package com.projectzero.combat;

import com.projectzero.ProjectZero;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * Armor weight buckets driving movement speed, melee wind-up penalty, parry window,
 * knockback resistance, and player poise wind-up interrupt thresholds (DESIGN-DOCUMENT.md §12b).
 */
public enum ArmorWeight {
    NONE("none", "NONE", 0),
    LIGHT("light", "LIGHT", 1),
    MEDIUM("medium", "MEDIUM", 2),
    HEAVY("heavy", "HEAVY", 3);

    public final String id;
    public final String displayName;
    public final int pieceScore;
    public final TagKey<Item> itemTag;

    ArmorWeight(String id, String displayName, int pieceScore) {
        this.id = id;
        this.displayName = displayName;
        this.pieceScore = pieceScore;
        this.itemTag = TagKey.create(Registries.ITEM, ProjectZero.id("armor_weight/" + id));
    }
}
