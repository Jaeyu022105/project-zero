package com.projectzero.magic.tower;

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
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The Tailor's and the Archivist's offers, from {@code data/projectzero/spire_shop/<id>.json} (opens the existing trade screen). */
public final class SpireShop {
    private SpireShop() {}

    public static final String TAILOR = "spire_tailor";
    public static final String STORE = "spire_store";

    private static final Map<String, List<ShopOffer>> CACHE = new ConcurrentHashMap<>();

    public static String shopFor(SpireRole role) {
        return role == SpireRole.TAILOR ? TAILOR : STORE;
    }

    public static List<ShopOffer> offers(String id) {
        return CACHE.computeIfAbsent(id, SpireShop::load);
    }

    private static List<ShopOffer> load(String id) {
        String path = "data/projectzero/spire_shop/" + id + ".json";
        try (var in = SpireShop.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) return List.of();
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray arr = root.getAsJsonArray("offers");
            List<ShopOffer> out = new ArrayList<>();
            for (JsonElement el : arr) {
                JsonObject o = el.getAsJsonObject();
                out.add(new ShopOffer(ResourceLocation.parse(o.get("item").getAsString()), null,
                        Math.max(1, o.get("count").getAsInt()), Math.max(1L, o.get("price").getAsLong()),
                        Math.max(1, o.get("stock_per_day").getAsInt()), HunterRank.valueOf(o.get("minimum_rank").getAsString())));
            }
            return List.copyOf(out);
        } catch (Exception e) {
            throw new IllegalStateException("Invalid spire shop definition: " + id, e);
        }
    }
}
