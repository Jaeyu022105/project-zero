package com.projectzero.worldgen.civ;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Reloadable registry of civilization tier definitions from {@code data/<ns>/civilizations/*.json}
 * (DESIGN-DOCUMENT.md §16a).
 *
 * <p>Falls back to bundled classpath defaults so worldgen structure planning works cleanly even
 * before datapack reload listeners fire during world creation.
 */
public final class CivilizationTierRegistry extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    private static final String DIRECTORY = "civilizations";

    private static final String[] BUILTIN_RESOURCES = {
            "data/projectzero/civilizations/tier1_frontier_town.json",
            "data/projectzero/civilizations/tier2_market_town.json",
            "data/projectzero/civilizations/tier3_city.json",
            "data/projectzero/civilizations/tier4_kingdom_capital.json",
            "data/projectzero/civilizations/continent2_tier1_commuter_town.json",
            "data/projectzero/civilizations/continent2_tier2_borough.json",
            "data/projectzero/civilizations/continent2_tier3_city.json",
            "data/projectzero/civilizations/continent2_tier4_metropolis.json",
            "data/projectzero/civilizations/continent3_tier1_hamlet.json",
            "data/projectzero/civilizations/continent3_tier2_temple_town.json",
            "data/projectzero/civilizations/continent3_tier3_monastery_city.json",
            "data/projectzero/civilizations/continent3_tier4_sky_capital.json",
            "data/projectzero/civilizations/continent4_tier1_fishing_village.json",
            "data/projectzero/civilizations/continent4_tier2_harbour_town.json",
            "data/projectzero/civilizations/continent4_tier3_jarl_city.json",
            "data/projectzero/civilizations/continent4_tier4_high_hall.json"
    };

    public static final CivilizationTierRegistry INSTANCE = new CivilizationTierRegistry();

    /** One entry per continent and tier: {@code continent * 10 + tier}. */
    private static int key(int continent, int tier) {
        return continent * 10 + tier;
    }

    private volatile Map<Integer, CivilizationTier> byTier = new LinkedHashMap<>();
    private volatile Map<String, CivilizationTier> byId = new LinkedHashMap<>();

    private CivilizationTierRegistry() {
        super(GSON, DIRECTORY);
        loadBuiltinDefaults();
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects, ResourceManager manager, ProfilerFiller profiler) {
        Map<Integer, CivilizationTier> tiers = new LinkedHashMap<>();
        Map<String, CivilizationTier> ids = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> e : objects.entrySet()) {
            try {
                if (!e.getValue().isJsonObject()) continue;
                CivilizationTier def = CivilizationTier.fromJson(e.getValue().getAsJsonObject());
                tiers.put(key(def.continent(), def.tier()), def);
                ids.put(def.id().toLowerCase(Locale.ROOT), def);
            } catch (Exception ex) {
                ProjectZero.LOGGER.error("Failed to parse civilization tier JSON {}", e.getKey(), ex);
            }
        }
        if (tiers.isEmpty()) {
            loadBuiltinDefaults();
            return;
        }
        this.byTier = tiers;
        this.byId = ids;
        ProjectZero.LOGGER.info("Loaded {} civilization tiers from datapacks.", tiers.size());
    }

    private void loadBuiltinDefaults() {
        Map<Integer, CivilizationTier> tiers = new LinkedHashMap<>();
        Map<String, CivilizationTier> ids = new LinkedHashMap<>();
        ClassLoader cl = CivilizationTierRegistry.class.getClassLoader();
        for (String path : BUILTIN_RESOURCES) {
            try (InputStream in = cl.getResourceAsStream(path)) {
                if (in == null) continue;
                JsonObject obj = GSON.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class);
                if (obj == null) continue;
                CivilizationTier def = CivilizationTier.fromJson(obj);
                tiers.put(key(def.continent(), def.tier()), def);
                ids.put(def.id().toLowerCase(Locale.ROOT), def);
            } catch (Exception ex) {
                ProjectZero.LOGGER.error("Failed to load builtin civilization tier {}", path, ex);
            }
        }
        if (!tiers.isEmpty()) {
            this.byTier = tiers;
            this.byId = ids;
        }
    }

    /** The first continent's town of this tier. */
    public static CivilizationTier tier(int tierNumber) {
        return tier(Continent.FIRST, tierNumber);
    }

    /** This continent's town of this tier; a tier it does not define looks like the first continent's. */
    public static CivilizationTier tier(Continent continent, int tierNumber) {
        if (INSTANCE.byTier.isEmpty()) INSTANCE.loadBuiltinDefaults();
        CivilizationTier found = INSTANCE.byTier.get(key(continent.number(), tierNumber));
        if (found == null) found = INSTANCE.byTier.get(key(1, tierNumber));
        if (found != null) return found;
        found = INSTANCE.byTier.get(key(1, 1));
        return found != null ? found : fallbackTier1();
    }

    public static @Nullable CivilizationTier byId(String id) {
        if (id == null || id.isBlank()) return null;
        if (INSTANCE.byId.isEmpty()) INSTANCE.loadBuiltinDefaults();
        String norm = id.trim().toLowerCase(Locale.ROOT);
        CivilizationTier direct = INSTANCE.byId.get(norm);
        if (direct != null) return direct;
        try {
            int n = Integer.parseInt(norm.replace("tier", "").replace("_", ""));
            return INSTANCE.byTier.get(key(1, n));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    public static Collection<CivilizationTier> all() {
        if (INSTANCE.byTier.isEmpty()) INSTANCE.loadBuiltinDefaults();
        return INSTANCE.byTier.values().stream()
                .sorted(Comparator.comparingInt(CivilizationTier::continent).thenComparingInt(CivilizationTier::tier))
                .toList();
    }

    /** Hard fallback if classpath resources are somehow unavailable in an isolated test environment. */
    private static CivilizationTier fallbackTier1() {
        Map<String, CivilizationTier.CountRange> mix = new LinkedHashMap<>();
        mix.put("association_office", new CivilizationTier.CountRange(1, 1));
        mix.put("inn_tavern", new CivilizationTier.CountRange(1, 1));
        mix.put("market_stall", new CivilizationTier.CountRange(4, 5));
        mix.put("townhouse", new CivilizationTier.CountRange(3, 4));
        mix.put("shop_house", new CivilizationTier.CountRange(3, 4));
        mix.put("smithy", new CivilizationTier.CountRange(1, 1));
        mix.put("bakery", new CivilizationTier.CountRange(1, 1));
        mix.put("carpenter", new CivilizationTier.CountRange(1, 1));
        mix.put("tannery", new CivilizationTier.CountRange(1, 1));
        mix.put("granary", new CivilizationTier.CountRange(1, 2));
        mix.put("stables", new CivilizationTier.CountRange(1, 1));
        mix.put("shrine", new CivilizationTier.CountRange(1, 1));
        mix.put("watchtower", new CivilizationTier.CountRange(2, 2));
        mix.put("cottage", new CivilizationTier.CountRange(7, 11));
        mix.put("two_storey_house", new CivilizationTier.CountRange(5, 7));
        mix.put("farmhouse_barn", new CivilizationTier.CountRange(2, 3));
        mix.put("watermill", new CivilizationTier.CountRange(0, 1));
        mix.put("ysolde_cottage", new CivilizationTier.CountRange(1, 1));
        mix.put("shabby_shed", new CivilizationTier.CountRange(3, 3));
        return new CivilizationTier(
                1, "frontier_town", "Frontier Town",
                160, 220, 35, 50, 25, 40, 48,
                "packed_dirt_and_cobble", "partial_palisade_and_hedge", "FRONTIER_OFFICE",
                List.of("association_frontier_office", "inn_tavern", "market_square", "smithy", "bakery",
                        "carpenter", "tannery", "stables", "shrine", "watchtower", "granary", "farms"),
                List.of("market_square", "craft_lane", "residential", "cart_yard_and_sheds", "shrine_rise", "farms"),
                mix, true, 1, false);
    }
}
