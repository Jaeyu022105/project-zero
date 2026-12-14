package com.projectzero.guilds;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.projectzero.ProjectZero;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads NPC guild definitions from {@code data/projectzero/npc_guilds/*.json} (§23d).
 */
public final class NpcGuildRegistry extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    private static volatile Map<String, NpcGuildDefinition> guilds = Map.of();

    public NpcGuildRegistry() {
        super(GSON, "npc_guilds");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, NpcGuildDefinition> loaded = new LinkedHashMap<>();
        for (var entry : objects.entrySet()) {
            if (!entry.getValue().isJsonObject()) continue;
            try {
                NpcGuildDefinition def = NpcGuildDefinition.fromJson(entry.getKey().getPath(), entry.getValue().getAsJsonObject());
                loaded.put(def.id(), def);
            } catch (Exception e) {
                ProjectZero.LOGGER.error("Failed to load NPC guild {}", entry.getKey(), e);
            }
        }
        guilds = Map.copyOf(loaded);
        ProjectZero.LOGGER.info("Loaded {} NPC guilds.", guilds.size());
    }

    public static Collection<NpcGuildDefinition> all() {
        return guilds.values();
    }

    public static List<NpcGuildDefinition> list() {
        return List.copyOf(guilds.values());
    }

    public static @Nullable NpcGuildDefinition byId(String id) {
        return guilds.get(id);
    }

    public static @Nullable NpcGuildDefinition byTag(String tag) {
        if (tag == null || tag.isBlank()) return null;
        String norm = tag.trim().toUpperCase(java.util.Locale.ROOT);
        for (NpcGuildDefinition def : guilds.values()) {
            if (def.tag().equalsIgnoreCase(norm)) return def;
        }
        return null;
    }
}
