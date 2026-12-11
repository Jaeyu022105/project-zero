package com.projectzero.towers;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads floor tower JSON definitions from {@code data/<namespace>/towers/*.json} (§21c).
 */
public final class TowerRegistry extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    private static final String DIRECTORY = "towers";

    public static final TowerRegistry INSTANCE = new TowerRegistry();

    private static volatile Map<String, TowerDefinition> towers = Map.of();

    private TowerRegistry() {
        super(GSON, DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects, ResourceManager rm, ProfilerFiller profiler) {
        Map<String, TowerDefinition> loaded = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : objects.entrySet()) {
            try {
                JsonObject obj = GsonHelper.convertToJsonObject(entry.getValue(), "tower");
                TowerDefinition def = parseTower(entry.getKey().getPath(), obj);
                loaded.put(def.id(), def);
            } catch (Exception ex) {
                ProjectZero.LOGGER.error("Failed to parse floor tower definition {}: {}", entry.getKey(), ex.getMessage());
            }
        }
        towers = Map.copyOf(loaded);
        ProjectZero.LOGGER.info("Loaded {} floor tower definition(s)", towers.size());
    }

    public static @Nullable TowerDefinition get(String id) {
        return id == null ? null : towers.get(id);
    }

    public static Collection<TowerDefinition> all() {
        return towers.values();
    }

    private static TowerDefinition parseTower(String fallbackId, JsonObject root) {
        String id = GsonHelper.getAsString(root, "id", fallbackId);
        String nameKey = GsonHelper.getAsString(root, "name", "tower.projectzero." + id);
        GateRank minRank = parseRank(GsonHelper.getAsString(root, "min_rank", "C"));
        GateRank maxRank = parseRank(GsonHelper.getAsString(root, "max_rank", "B"));
        int outerRadius = GsonHelper.getAsInt(root, "outer_radius", TowerRules.OUTER_RADIUS);
        int floorHeight = GsonHelper.getAsInt(root, "floor_height", TowerRules.FLOOR_HEIGHT);

        List<TowerFloorDefinition> floors = new ArrayList<>();
        JsonArray arr = GsonHelper.getAsJsonArray(root, "floors");
        int idx = 1;
        for (JsonElement el : arr) {
            JsonObject f = GsonHelper.convertToJsonObject(el, "floor");
            int floorNum = GsonHelper.getAsInt(f, "floor", idx);
            String fName = GsonHelper.getAsString(f, "name", "tower.projectzero." + id + ".floor_" + floorNum);
            String theme = GsonHelper.getAsString(f, "theme", "rootcellar");
            String mood = GsonHelper.getAsString(f, "mood", "overgrown");
            int light = GsonHelper.getAsInt(f, "light_level", 7);
            ResourceLocation particle = f.has("ambient_particle")
                    ? ResourceLocation.tryParse(GsonHelper.getAsString(f, "ambient_particle"))
                    : null;
            GateRank rank = parseRank(GsonHelper.getAsString(f, "rank", minRank.name()));

            List<ResourceLocation> pool = new ArrayList<>();
            if (f.has("guardian_pool")) {
                for (JsonElement pe : GsonHelper.getAsJsonArray(f, "guardian_pool")) {
                    ResourceLocation eid = ResourceLocation.tryParse(pe.getAsString());
                    if (eid != null) pool.add(eid);
                }
            }
            int waveCount = Math.max(0, GsonHelper.getAsInt(f, "wave_count", 3));
            int waveSize = Math.max(1, GsonHelper.getAsInt(f, "wave_size", 3));
            int waveInterval = Math.max(120, GsonHelper.getAsInt(f, "wave_interval_ticks", TowerRules.DEFAULT_WAVE_INTERVAL_TICKS));

            ResourceLocation bossEntity = ResourceLocation.parse(GsonHelper.getAsString(f, "boss"));
            String bossName = f.has("boss_name") ? GsonHelper.getAsString(f, "boss_name") : null;
            int bossBars = Math.max(1, GsonHelper.getAsInt(f, "boss_bars", 2));
            double bossScale = Math.max(0.5, GsonHelper.getAsDouble(f, "boss_scale", 1.0));

            TowerFloorDefinition.Rewards rewards = parseRewards(f.has("rewards")
                    ? GsonHelper.getAsJsonObject(f, "rewards") : null);

            floors.add(new TowerFloorDefinition(
                    floorNum, fName, theme, mood, light, particle, rank,
                    List.copyOf(pool), waveCount, waveSize, waveInterval,
                    bossEntity, bossName, bossBars, bossScale, rewards));
            idx++;
        }
        floors.sort(Comparator.comparingInt(TowerFloorDefinition::floor));
        return new TowerDefinition(id, nameKey, minRank, maxRank, outerRadius, floorHeight, List.copyOf(floors));
    }

    private static TowerFloorDefinition.Rewards parseRewards(@Nullable JsonObject obj) {
        if (obj == null) return TowerFloorDefinition.Rewards.EMPTY;
        int xp = Math.max(0, GsonHelper.getAsInt(obj, "xp", 0));
        long marks = Math.max(0L, GsonHelper.getAsLong(obj, "marks", 0L));
        List<TowerFloorDefinition.ItemDrop> items = new ArrayList<>();
        if (obj.has("items")) {
            for (JsonElement el : GsonHelper.getAsJsonArray(obj, "items")) {
                JsonObject it = GsonHelper.convertToJsonObject(el, "reward_item");
                ResourceLocation itemId = ResourceLocation.tryParse(GsonHelper.getAsString(it, "item"));
                int count = Math.max(1, GsonHelper.getAsInt(it, "count", 1));
                if (itemId != null) {
                    items.add(new TowerFloorDefinition.ItemDrop(itemId, count));
                }
            }
        }
        return new TowerFloorDefinition.Rewards(xp, marks, List.copyOf(items));
    }

    private static GateRank parseRank(String raw) {
        try {
            return GateRank.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return GateRank.C;
        }
    }
}
