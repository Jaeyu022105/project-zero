package com.projectzero.combat;

import com.projectzero.ProjectZero;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * Melee weapon classes driving wind-up, poise damage, combo length, reach, lunge, draw timing,
 * and animation selection (DESIGN-DOCUMENT.md §12b).
 */
public enum WeaponClass {
    FIST("fist", "Fist"),
    DAGGER("dagger", "Dagger"),
    SHORT_SWORD("short_sword", "Short Sword"),
    LONGSWORD("longsword", "Longsword"),
    GREATSWORD("greatsword", "Greatsword"),
    CURVED_BLADE("curved_blade", "Curved Blade"),
    SPEAR("spear", "Spear"),
    AXE("axe", "Axe"),
    GREAT_AXE("great_axe", "Great Axe"),
    HAMMER("hammer", "Hammer"),
    GAUNTLET("gauntlet", "Gauntlet"),
    SCYTHE("scythe", "Scythe"),
    WHIP("whip", "Whip"),
    WAND("wand", "Wand"),
    STAFF("staff", "Staff"),
    TOOL("tool", "Tool"),
    // Appended 2026-12-14 (owner playtest): their own movesets. Keep new classes at the end, MoveSet writes the ordinal.
    RAPIER("rapier", "Rapier"),
    KATANA("katana", "Katana"),
    // Appended 2026-12-21 (§32b): one-handed mace with shield bash & pivot sweep.
    MACE("mace", "Mace"),
    // Appended 2026-12-23: food, ingots, paper and the like. You hit with the item; only empty hands box.
    IMPROVISED("improvised", "Improvised"),
    // Appended 2026-12-23: a dagger in each hand (WeaponClassRules.forPlayer). No item is this class by itself.
    TWIN_DAGGERS("twin_daggers", "Double Daggers");

    public final String id;
    public final String displayName;
    public final TagKey<Item> itemTag;

    WeaponClass(String id, String displayName) {
        this.id = id;
        this.displayName = displayName;
        this.itemTag = TagKey.create(Registries.ITEM, ProjectZero.id("weapon_class/" + id));
    }

    /** The class whose practice this one shares: double daggers are dagger work, gauntlets are fist work. */
    public WeaponClass family() {
        return this == TWIN_DAGGERS ? DAGGER : this == GAUNTLET ? FIST : this;
    }
}
