package com.projectzero.worldgen.civ;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Data-driven definition of a Project Zero civilization tier loaded from
 * {@code data/projectzero/civilizations/<tier>.json} (DESIGN-DOCUMENT.md §16a).
 *
 * <p>All sizing, population, spacing, district, building mix, road/wall style, and service lists
 * live in the tier JSON rather than hard-coded in Java so higher tiers (2..4) plug directly into
 * the same planner and generator pipeline.
 */
public record CivilizationTier(
        int tier,
        String id,
        String name,
        int minDiameter,
        int maxDiameter,
        int minBuildings,
        int maxBuildings,
        int minPopulation,
        int maxPopulation,
        int spacingChunks,
        String roadStyle,
        String wallStyle,
        String associationTier,
        List<String> services,
        List<String> districts,
        Map<String, CountRange> buildingMix,
        boolean implemented,
        /** The continent whose towns this describes (1 = the overworld; DESIGN-DOCUMENT §36). */
        int continent,
        /** Asphalt streets, a street grid, electric lights and today's buildings instead of the old-world look. */
        boolean modern
) {
    public record CountRange(int min, int max) {
        public int roll(RandomSource rng) {
            if (max <= min) return Math.max(0, min);
            return min + rng.nextInt(max - min + 1);
        }
    }

    public int targetRadius(RandomSource rng) {
        int d = maxDiameter <= minDiameter ? minDiameter : minDiameter + rng.nextInt(maxDiameter - minDiameter + 1);
        return Math.max(40, d / 2);
    }

    public int targetPopulation(RandomSource rng) {
        if (maxPopulation <= minPopulation) return Math.max(1, minPopulation);
        return minPopulation + rng.nextInt(maxPopulation - minPopulation + 1);
    }

    public CountRange mixFor(String buildingTypeId) {
        return buildingMix.getOrDefault(buildingTypeId, new CountRange(0, 0));
    }

    /** This tier with the shabby sheds and the mentor's cottage of a town that players awaken in. */
    public CivilizationTier starter() {
        if (tier != 1 || mixFor("shabby_shed").max() >= 3) return this;
        Map<String, CountRange> mix = new LinkedHashMap<>(buildingMix);
        mix.put("shabby_shed", new CountRange(3, 3));
        mix.put("ysolde_cottage", new CountRange(1, 1));
        return new CivilizationTier(tier, id, name, minDiameter, maxDiameter, minBuildings, maxBuildings, minPopulation, maxPopulation,
                spacingChunks, roadStyle, wallStyle, associationTier, services, districts, Collections.unmodifiableMap(mix), implemented, continent, modern);
    }

    public Continent continentOf() {
        Continent c = Continent.byNumber(continent);
        return c == null ? Continent.FIRST : c;
    }

    /** False for the open towns of the modern continent: no stone wall, gate towers, citadel or old quarter. */
    public boolean walled() {
        return !"none".equals(wallStyle);
    }

    public boolean hasService(String serviceId) {
        return services.contains(serviceId);
    }

    public static CivilizationTier fromJson(JsonObject obj) {
        int tier = obj.has("tier") ? obj.get("tier").getAsInt() : 1;
        String id = obj.has("id") ? obj.get("id").getAsString() : "frontier_town";
        String name = obj.has("name") ? obj.get("name").getAsString() : "Frontier Town";
        int minD = obj.has("min_diameter") ? obj.get("min_diameter").getAsInt() : 160;
        int maxD = obj.has("max_diameter") ? obj.get("max_diameter").getAsInt() : 220;
        int minB = obj.has("min_buildings") ? obj.get("min_buildings").getAsInt() : 35;
        int maxB = obj.has("max_buildings") ? obj.get("max_buildings").getAsInt() : 50;
        int minPop = obj.has("min_population") ? obj.get("min_population").getAsInt() : 25;
        int maxPop = obj.has("max_population") ? obj.get("max_population").getAsInt() : 40;
        int spacing = obj.has("spacing_chunks") ? obj.get("spacing_chunks").getAsInt() : 48;
        String roadStyle = obj.has("road_style") ? obj.get("road_style").getAsString() : "packed_dirt_and_cobble";
        String wallStyle = obj.has("wall_style") ? obj.get("wall_style").getAsString() : "partial_palisade_and_hedge";
        String assocTier = obj.has("association_tier") ? obj.get("association_tier").getAsString() : "FRONTIER_OFFICE";
        boolean implemented = obj.has("implemented") && obj.get("implemented").getAsBoolean();

        int continent = obj.has("continent") ? obj.get("continent").getAsInt() : 1;
        boolean modern = obj.has("modern") ? obj.get("modern").getAsBoolean() : tier >= 3;

        List<String> services = readStringList(obj.getAsJsonArray("services"));
        List<String> districts = readStringList(obj.getAsJsonArray("districts"));

        Map<String, CountRange> mix = new LinkedHashMap<>();
        if (obj.has("building_mix") && obj.get("building_mix").isJsonObject()) {
            JsonObject mixObj = obj.getAsJsonObject("building_mix");
            for (Map.Entry<String, JsonElement> e : mixObj.entrySet()) {
                if (e.getValue().isJsonObject()) {
                    JsonObject r = e.getValue().getAsJsonObject();
                    int mn = r.has("min") ? r.get("min").getAsInt() : 0;
                    int mx = r.has("max") ? r.get("max").getAsInt() : mn;
                    mix.put(e.getKey(), new CountRange(mn, Math.max(mn, mx)));
                } else if (e.getValue().isJsonPrimitive()) {
                    int n = e.getValue().getAsInt();
                    mix.put(e.getKey(), new CountRange(n, n));
                }
            }
        }

        return new CivilizationTier(
                tier, id, name,
                minD, Math.max(minD, maxD),
                minB, Math.max(minB, maxB),
                minPop, Math.max(minPop, maxPop),
                spacing, roadStyle, wallStyle, assocTier,
                Collections.unmodifiableList(services),
                Collections.unmodifiableList(districts),
                Collections.unmodifiableMap(mix),
                implemented, continent, modern
        );
    }

    private static List<String> readStringList(JsonArray arr) {
        if (arr == null) return List.of();
        List<String> list = new ArrayList<>(arr.size());
        for (JsonElement el : arr) {
            if (el.isJsonPrimitive()) list.add(el.getAsString());
        }
        return list;
    }
}
