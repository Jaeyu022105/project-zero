package com.projectzero.standing;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Loads data-driven factions from {@code data/<namespace>/factions/*.json} (DESIGN-DOCUMENT.md §22i).
 */
public final class FactionRegistry extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    private static final String DIRECTORY = "factions";
    public static final FactionRegistry INSTANCE = new FactionRegistry();

    private static volatile Map<String, FactionDefinition> FACTIONS = Map.of();

    private FactionRegistry() {
        super(GSON, DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager rm, ProfilerFiller profiler) {
        Map<String, FactionDefinition> loaded = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : files.entrySet()) {
            try {
                if (!entry.getValue().isJsonObject()) continue;
                FactionDefinition def = parseFaction(entry.getKey().getPath(), entry.getValue().getAsJsonObject());
                loaded.put(def.id(), def);
            } catch (Exception ex) {
                ProjectZero.LOGGER.error("Failed to parse faction JSON {}: {}", entry.getKey(), ex.getMessage());
            }
        }
        FACTIONS = Map.copyOf(loaded);
        ProjectZero.LOGGER.info("Loaded {} faction definition(s)", FACTIONS.size());
    }

    public static @Nullable FactionDefinition get(String id) {
        return id == null ? null : FACTIONS.get(id);
    }

    public static Collection<FactionDefinition> all() {
        return FACTIONS.values();
    }

    /** Resolves which faction {@code entity} belongs to, or null if none. */
    public static @Nullable FactionDefinition factionOf(@Nullable Entity entity) {
        if (entity == null) return null;
        for (FactionDefinition def : FACTIONS.values()) {
            if (def.matchesEntity(entity)) return def;
        }
        return null;
    }

    private static FactionDefinition parseFaction(String fallbackId, JsonObject root) {
        String id = GsonHelper.getAsString(root, "id", fallbackId).trim();
        String nameKey = GsonHelper.getAsString(root, "display_name", "faction.projectzero." + id);
        String descKey = GsonHelper.getAsString(root, "description", "faction.projectzero." + id + ".desc");

        Set<String> speakerFactions = new HashSet<>();
        speakerFactions.add(id);
        if (root.has("speaker_factions") && root.get("speaker_factions").isJsonArray()) {
            for (JsonElement el : root.getAsJsonArray("speaker_factions")) {
                if (el.isJsonPrimitive()) speakerFactions.add(el.getAsString());
            }
        }

        Set<ResourceLocation> entityTypes = new HashSet<>();
        if (root.has("entity_types") && root.get("entity_types").isJsonArray()) {
            for (JsonElement el : root.getAsJsonArray("entity_types")) {
                ResourceLocation rl = ResourceLocation.tryParse(el.getAsString());
                if (rl != null) entityTypes.add(rl);
            }
        }

        List<ResourceLocation> entityTags = new ArrayList<>();
        if (root.has("entity_tags") && root.get("entity_tags").isJsonArray()) {
            for (JsonElement el : root.getAsJsonArray("entity_tags")) {
                String raw = el.getAsString();
                if (raw.startsWith("#")) raw = raw.substring(1);
                ResourceLocation rl = ResourceLocation.tryParse(raw);
                if (rl != null) entityTags.add(rl);
            }
        }

        Map<ResourceLocation, Integer> gifts = new HashMap<>();
        if (root.has("gifts") && root.get("gifts").isJsonArray()) {
            for (JsonElement el : root.getAsJsonArray("gifts")) {
                if (!el.isJsonObject()) continue;
                JsonObject g = el.getAsJsonObject();
                ResourceLocation itemId = ResourceLocation.tryParse(GsonHelper.getAsString(g, "item", ""));
                int val = Math.max(1, GsonHelper.getAsInt(g, "standing", 8));
                if (itemId != null) gifts.put(itemId, val);
            }
        }

        Map<StandingBand, String> unlocks = new EnumMap<>(StandingBand.class);
        if (root.has("band_unlocks") && root.get("band_unlocks").isJsonObject()) {
            JsonObject uObj = root.getAsJsonObject("band_unlocks");
            for (Map.Entry<String, JsonElement> ue : uObj.entrySet()) {
                StandingBand b = StandingBand.byId(ue.getKey());
                if (b != null && ue.getValue().isJsonPrimitive()) {
                    unlocks.put(b, ue.getValue().getAsString());
                }
            }
        }

        Map<String, Double> rivals = new HashMap<>();
        if (root.has("rivals") && root.get("rivals").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("rivals").entrySet()) rivals.put(e.getKey(), Math.clamp(e.getValue().getAsDouble(), 0, 1));
        }

        return new FactionDefinition(id, nameKey, descKey,
                Set.copyOf(speakerFactions), Set.copyOf(entityTypes), List.copyOf(entityTags),
                Map.copyOf(gifts), Map.copyOf(unlocks), Map.copyOf(rivals));
    }
}
