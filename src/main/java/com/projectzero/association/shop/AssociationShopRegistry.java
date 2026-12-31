package com.projectzero.association.shop;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.projectzero.association.HunterRank;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Loads data-driven Association shop lists from {@code data/projectzero/association_shop/*.json}. */
public final class AssociationShopRegistry {
    private AssociationShopRegistry() {}

    public static final String FRONTIER_SUPPLIES = "frontier_supplies";
    public static final String TAVERN_MENU = "tavern_menu";

    private static final Map<String, List<ShopOffer>> SHOPS = java.util.stream.Stream.of(
            FRONTIER_SUPPLIES, TAVERN_MENU,
            // Town trades (TownServices.shopFor)
            "town_bakery", "town_smithy", "town_carpenter", "town_tannery", "town_stables", "town_farm",
            "town_general", "town_alchemist", "town_scholar", "town_fish", "town_artisan",
            // Bigger Association halls, by hall tier (HallServices)
            "hunter_store_2", "hunter_store_3", "hunter_store_4",
            "material_exchange_2", "material_exchange_3", "material_exchange_4",
            // Elves and dwarves (peoples/FolkRole)
            "elf_lore", "elf_bowyer", "elf_herbs", "elf_weaver", "elf_tea",
            "dwarf_smithy", "dwarf_brewhall", "dwarf_mason", "dwarf_gems", "dwarf_hearth", "dwarf_lore"
    ).collect(java.util.stream.Collectors.toUnmodifiableMap(id -> id, AssociationShopRegistry::load));

    public static List<ShopOffer> offers(String shopId) {
        return SHOPS.getOrDefault(shopId, List.of());
    }

    private static List<ShopOffer> load(String id) {
        String path = "data/projectzero/association_shop/" + id + ".json";
        try (var in = AssociationShopRegistry.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Missing Association shop definition: " + path);
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray arr = root.getAsJsonArray("offers");
            List<ShopOffer> out = new ArrayList<>();
            for (JsonElement el : arr) {
                JsonObject o = el.getAsJsonObject();
                ResourceLocation itemId = ResourceLocation.parse(o.get("item").getAsString());
                ResourceLocation potionId = o.has("potion") ? ResourceLocation.parse(o.get("potion").getAsString()) : null;
                int count = Math.max(1, o.get("count").getAsInt());
                long price = Math.max(1L, o.get("price").getAsLong());
                int stock = Math.max(1, o.get("stock_per_day").getAsInt());
                HunterRank rank = HunterRank.valueOf(o.get("minimum_rank").getAsString());
                var standingReq = com.projectzero.standing.StandingRequirement.parseOptional(o);
                out.add(new ShopOffer(itemId, potionId, count, price, stock, rank, standingReq));
            }
            return List.copyOf(out);
        } catch (Exception e) {
            throw new IllegalStateException("Invalid Association shop definition: " + id, e);
        }
    }
}
