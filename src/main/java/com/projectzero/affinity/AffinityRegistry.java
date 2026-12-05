package com.projectzero.affinity;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Datapack reload listener for {@code data/<ns>/affinities/<entity_id>.json}.
 * Each JSON specifies a {@code kind} and optional {@code weak}, {@code resist}, and {@code immune}
 * lists that override the kind's defaults.
 */
public final class AffinityRegistry extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new Gson();
    public static final AffinityRegistry INSTANCE = new AffinityRegistry();

    private Map<ResourceLocation, AffinityProfile> profiles = Map.of();

    private AffinityRegistry() {
        super(GSON, "affinities");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, AffinityProfile> loaded = new LinkedHashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : files.entrySet()) {
            ResourceLocation fileId = entry.getKey();
            try {
                JsonObject json = GsonHelper.convertToJsonObject(entry.getValue(), "affinity");
                ResourceLocation entityId = json.has("entity")
                        ? ResourceLocation.parse(GsonHelper.getAsString(json, "entity"))
                        : fileId;
                MobKind kind = MobKind.byName(GsonHelper.getAsString(json, "kind", "humanoid"));
                if (kind == null) kind = MobKind.HUMANOID;

                Set<DamageTag> weak = json.has("weak") ? parseTags(json.getAsJsonArray("weak")) : kind.defaultWeak();
                Set<DamageTag> resist = json.has("resist") ? parseTags(json.getAsJsonArray("resist")) : kind.defaultResist();
                Set<DamageTag> immune = json.has("immune") ? parseTags(json.getAsJsonArray("immune")) : Set.of();
                loaded.put(entityId, new AffinityProfile(kind, weak, resist, immune));
            } catch (RuntimeException ex) {
                ProjectZero.LOGGER.error("Skipping affinity {}: {}", fileId, ex.getMessage());
            }
        }
        profiles = Collections.unmodifiableMap(loaded);
        ProjectZero.LOGGER.info("Loaded {} mob affinity profiles", profiles.size());
    }

    private static Set<DamageTag> parseTags(JsonArray arr) {
        EnumSet<DamageTag> out = EnumSet.noneOf(DamageTag.class);
        for (JsonElement el : arr) {
            String raw = el.getAsString();
            if ("physical".equalsIgnoreCase(raw)) {
                out.add(DamageTag.SLASH);
                out.add(DamageTag.PIERCE);
                out.add(DamageTag.BLUNT);
            } else {
                DamageTag t = DamageTag.byName(raw);
                if (t != null) out.add(t);
            }
        }
        return Set.copyOf(out);
    }

    public static @Nullable AffinityProfile get(ResourceLocation entityId) {
        return INSTANCE.profiles.get(entityId);
    }

    public static Map<ResourceLocation, AffinityProfile> all() {
        return INSTANCE.profiles;
    }
}
