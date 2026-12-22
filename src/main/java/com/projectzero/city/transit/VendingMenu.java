package com.projectzero.city.transit;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** What a vending machine sells, from {@code data/projectzero/vending/<id>.json}. */
public final class VendingMenu {
    private VendingMenu() {}

    private static final Map<String, List<Offer>> MENUS = new ConcurrentHashMap<>();

    /** One button: an item, its price in Marks, and whether it comes out hot (red price strip) or cold (blue). */
    public record Offer(ResourceLocation item, int price, boolean hot) {
        public ItemStack stack() {
            Item i = ForgeRegistries.ITEMS.getValue(item);
            return i == null || i == Items.AIR ? ItemStack.EMPTY : new ItemStack(i);
        }
    }

    public static List<Offer> of(String id) {
        return MENUS.computeIfAbsent(id, VendingMenu::load);
    }

    private static List<Offer> load(String id) {
        try (var in = VendingMenu.class.getClassLoader().getResourceAsStream("data/projectzero/vending/" + id + ".json")) {
            if (in == null) return List.of();
            List<Offer> out = new ArrayList<>();
            for (JsonElement el : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonArray("offers")) {
                JsonObject o = el.getAsJsonObject();
                out.add(new Offer(ResourceLocation.parse(o.get("item").getAsString()), Math.max(1, o.get("price").getAsInt()),
                        o.has("hot") && o.get("hot").getAsBoolean()));
            }
            return List.copyOf(out);
        } catch (Exception e) {
            throw new IllegalStateException("Invalid vending menu: " + id, e);
        }
    }
}
