package com.projectzero.gates.red;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.projectzero.ProjectZero;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads Red Gate fallen-civilization worlds from {@code data/projectzero/red_worlds/*.json} (§9).
 */
public final class RedWorldRegistry extends SimpleJsonResourceReloadListener {
    public static final String DROWNED_COLONNADE = "drowned_colonnade";

    private static final Gson GSON = new GsonBuilder().create();
    private static volatile Map<String, RedWorldDefinition> worlds = Map.of();

    public RedWorldRegistry() {
        super(GSON, "red_worlds");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, RedWorldDefinition> loaded = new LinkedHashMap<>();
        for (var entry : objects.entrySet()) {
            if (!entry.getValue().isJsonObject()) continue;
            try {
                RedWorldDefinition def = RedWorldDefinition.fromJson(entry.getKey().getPath(), entry.getValue().getAsJsonObject());
                loaded.put(def.id(), def);
            } catch (Exception e) {
                ProjectZero.LOGGER.error("Failed to load red world {}", entry.getKey(), e);
            }
        }
        worlds = Map.copyOf(loaded);
        ProjectZero.LOGGER.info("Loaded {} red gate worlds.", worlds.size());
    }

    public static @Nullable RedWorldDefinition byId(String id) {
        return worlds.get(id);
    }

    public static List<RedWorldDefinition> all() {
        return List.copyOf(worlds.values());
    }

    public static RedWorldDefinition pickRandom(RandomSource random) {
        List<RedWorldDefinition> list = new ArrayList<>(worlds.values());
        if (list.isEmpty()) {
            return new RedWorldDefinition(DROWNED_COLONNADE, "red_world.projectzero.drowned_colonnade.name",
                    "red_world.projectzero.drowned_colonnade.civilization", "aurelline_marble", "lagoon_ruins",
                    RedGateRules.DEFAULT_WORLD_RADIUS, List.of(), List.of(),
                    ProjectZero.id("last_magistrate"), com.projectzero.gates.GateRank.A,
                    new RedWorldDefinition.HazardSpec("chill", "night", 1.0F));
        }
        return list.get(random.nextInt(list.size()));
    }
}
