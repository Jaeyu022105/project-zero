package com.projectzero.sect;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.projectzero.association.HunterRank;
import com.projectzero.association.shop.ShopOffer;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads the Hanging Mist Sect Herbalist's pill offers from {@code data/projectzero/sect_shop/sect_herbs.json}
 * so the Herbalist can open the existing {@code TradeScreen} without modifying {@code association/*}.
 */
public final class SectShop {
    private SectShop() {}

    public static final String SECT_HERBS = "sect_herbs";
    private static volatile List<ShopOffer> cachedOffers;

    public static List<ShopOffer> offers() {
        List<ShopOffer> current = cachedOffers;
        if (current != null) return current;
        cachedOffers = load(SECT_HERBS);
        return cachedOffers;
    }

    private static List<ShopOffer> load(String id) {
        String path = "data/projectzero/sect_shop/" + id + ".json";
        try (var in = SectShop.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) return List.of();
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray arr = root.getAsJsonArray("offers");
            List<ShopOffer> out = new ArrayList<>();
            for (JsonElement el : arr) {
                JsonObject o = el.getAsJsonObject();
                ResourceLocation itemId = ResourceLocation.parse(o.get("item").getAsString());
                int count = Math.max(1, o.get("count").getAsInt());
                long price = Math.max(1L, o.get("price").getAsLong());
                int stock = Math.max(1, o.get("stock_per_day").getAsInt());
                HunterRank rank = HunterRank.valueOf(o.get("minimum_rank").getAsString());
                var standingReq = com.projectzero.standing.StandingRequirement.parseOptional(o);
                out.add(new ShopOffer(itemId, null, count, price, stock, rank, standingReq));
            }
            return List.copyOf(out);
        } catch (Exception e) {
            throw new IllegalStateException("Invalid sect shop definition: " + id, e);
        }
    }
}
