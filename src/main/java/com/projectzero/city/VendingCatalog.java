package com.projectzero.city;

import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** What each kind of vending machine sells, from {@code data/projectzero/vending/<menu>.json}. */
public final class VendingCatalog {
    private VendingCatalog() {}

    public static final int MAX_OFFERS = 12;
    private static final Map<String, List<VendingOffer>> MENUS = new ConcurrentHashMap<>();

    public static List<VendingOffer> of(BlockState machine) {
        return machine.getBlock() instanceof VendingMachineBlock m ? MENUS.computeIfAbsent(m.menu(), VendingCatalog::load) : List.of();
    }

    private static List<VendingOffer> load(String menu) {
        String path = "data/projectzero/vending/" + menu + ".json";
        try (var in = VendingCatalog.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Missing vending stock " + path);
            var root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            List<VendingOffer> offers = new ArrayList<>();
            for (var e : root.getAsJsonArray("offers")) {
                var o = e.getAsJsonObject();
                offers.add(new VendingOffer(ResourceLocation.parse(o.get("item").getAsString()),
                        o.has("count") ? Math.max(1, o.get("count").getAsInt()) : 1, Math.max(1L, o.get("price").getAsLong()),
                        o.has("hot") && o.get("hot").getAsBoolean()));
            }
            if (offers.isEmpty() || offers.size() > MAX_OFFERS) throw new IllegalStateException("A machine sells 1 to " + MAX_OFFERS + " things: " + path);
            return List.copyOf(offers);
        } catch (Exception e) {
            throw new IllegalStateException("Invalid vending machine stock " + path, e);
        }
    }
}
