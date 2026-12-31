package com.projectzero.reach.folk;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.projectzero.association.HunterRank;
import com.projectzero.association.shop.ShopOffer;
import com.projectzero.reach.Realm;
import com.projectzero.standing.StandingRequirement;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The wares of both peoples, from {@code data/projectzero/reach_shop/<realm>.json}. */
public final class ReachShop {
    private ReachShop() {}

    private static final Map<Realm, List<ShopOffer>> OFFERS = new EnumMap<>(Realm.class);

    public static String id(Realm r) { return "reach_" + r.id; }

    public static synchronized List<ShopOffer> offers(Realm r) { return OFFERS.computeIfAbsent(r, ReachShop::load); }

    private static List<ShopOffer> load(Realm r) {
        String path = "data/projectzero/reach_shop/" + r.id + ".json";
        try (var in = ReachShop.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) return List.of();
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            List<ShopOffer> out = new ArrayList<>();
            for (JsonElement e : root.getAsJsonArray("offers")) {
                JsonObject o = e.getAsJsonObject();
                out.add(new ShopOffer(ResourceLocation.parse(o.get("item").getAsString()), null, o.get("count").getAsInt(), o.get("price").getAsLong(),
                        o.get("stock_per_day").getAsInt(), HunterRank.E, StandingRequirement.parseOptional(o)));
            }
            return List.copyOf(out);
        } catch (Exception ex) {
            throw new IllegalStateException("Invalid shop " + path, ex);
        }
    }
}
