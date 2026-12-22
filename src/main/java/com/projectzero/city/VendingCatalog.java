package com.projectzero.city;

import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Loads the fixed vending assortment and derives a stable per-machine ordering from its position. */
public final class VendingCatalog {
    private VendingCatalog() {}
    private static final List<VendingOffer> STOCK = load();

    public static List<VendingOffer> at(BlockPos pos) {
        if (STOCK.isEmpty()) return List.of();
        int rotate = Math.floorMod(Long.hashCode(pos.asLong()), STOCK.size());
        List<VendingOffer> out = new ArrayList<>(STOCK.size());
        for (int i = 0; i < STOCK.size(); i++) out.add(STOCK.get((i + rotate) % STOCK.size()));
        return List.copyOf(out);
    }

    private static List<VendingOffer> load() {
        String path = "data/projectzero/vending/city_machine.json";
        try (var in = VendingCatalog.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Missing vending stock " + path);
            var root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            var entries = root.getAsJsonArray("stock");
            List<VendingOffer> offers = new ArrayList<>();
            for (var e : entries) {
                var o = e.getAsJsonObject();
                offers.add(new VendingOffer(ResourceLocation.parse(o.get("item").getAsString()),
                        Math.max(1, o.get("count").getAsInt()), Math.max(1L, o.get("price").getAsLong()),
                        Math.max(0, o.get("stock").getAsInt())));
            }
            if (offers.size() != 6) throw new IllegalStateException("Vending machine needs three drinks and three snacks");
            return List.copyOf(offers);
        } catch (Exception e) {
            throw new IllegalStateException("Invalid vending machine stock", e);
        }
    }
}
