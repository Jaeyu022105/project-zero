package com.projectzero.gates.red;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.projectzero.gates.GateRank;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * Data-driven definition of a Red Gate fallen-civilization world ({@code data/projectzero/red_worlds/*.json}, §9).
 */
public record RedWorldDefinition(
        String id,
        String nameKey,
        String civilizationKey,
        String palette,
        String terrainStyle,
        int radius,
        List<String> ruinSet,
        List<ResourceLocation> mobSet,
        ResourceLocation boss,
        GateRank lootTier
) {
    public static RedWorldDefinition fromJson(String fallbackId, JsonObject o) {
        String id = o.has("id") ? o.get("id").getAsString() : fallbackId;
        String nameKey = o.get("name_key").getAsString();
        String civKey = o.get("civilization_key").getAsString();
        String palette = o.has("palette") ? o.get("palette").getAsString() : "aurelline_marble";
        String terrain = o.has("terrain_style") ? o.get("terrain_style").getAsString() : "lagoon_ruins";
        int radius = o.has("radius") ? o.get("radius").getAsInt() : RedGateRules.DEFAULT_WORLD_RADIUS;

        List<String> ruins = new ArrayList<>();
        if (o.has("ruin_set") && o.get("ruin_set").isJsonArray()) {
            JsonArray arr = o.getAsJsonArray("ruin_set");
            for (JsonElement el : arr) ruins.add(el.getAsString());
        }
        List<ResourceLocation> mobs = new ArrayList<>();
        if (o.has("mob_set") && o.get("mob_set").isJsonArray()) {
            JsonArray arr = o.getAsJsonArray("mob_set");
            for (JsonElement el : arr) mobs.add(ResourceLocation.parse(el.getAsString()));
        }
        ResourceLocation boss = ResourceLocation.parse(o.get("boss").getAsString());
        GateRank loot = o.has("loot_tier") ? GateRank.byName(o.get("loot_tier").getAsString()) : GateRank.A;
        if (loot == null) loot = GateRank.A;

        return new RedWorldDefinition(id, nameKey, civKey, palette, terrain, radius,
                List.copyOf(ruins), List.copyOf(mobs), boss, loot);
    }
}
