package com.projectzero.npc.moments;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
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

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads data-driven NPC Life Moments from {@code data/<ns>/npc_moments/*.json} and mirrors them to
 * connected clients via {@code SyncNpcMomentsPacket} so both server perch selection and client
 * keyframed posing stay in sync.
 */
public final class NpcMomentRegistry extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    public static final NpcMomentRegistry INSTANCE = new NpcMomentRegistry();

    private static volatile Map<String, NpcMomentDefinition> SERVER_MOMENTS = Map.of();
    private static volatile Map<String, NpcMomentDefinition> CLIENT_MOMENTS = Map.of();

    private NpcMomentRegistry() {
        super(GSON, "npc_moments");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<String, NpcMomentDefinition> loaded = new LinkedHashMap<>();
        for (var entry : files.entrySet()) {
            ResourceLocation fileId = entry.getKey();
            try {
                if (!entry.getValue().isJsonObject()) continue;
                NpcMomentDefinition def = parse(fileId.getPath(), entry.getValue().getAsJsonObject());
                loaded.put(def.id(), def);
            } catch (Exception e) {
                ProjectZero.LOGGER.error("Failed to parse NPC moment JSON {}", fileId, e);
            }
        }
        SERVER_MOMENTS = Map.copyOf(loaded);
        ProjectZero.LOGGER.info("Loaded {} NPC life moment(s)", loaded.size());
    }

    public static Collection<NpcMomentDefinition> all() {
        return SERVER_MOMENTS.values();
    }

    public static @Nullable NpcMomentDefinition get(String id) {
        if (id == null || id.isEmpty()) return null;
        return SERVER_MOMENTS.get(id);
    }

    /** Client-side lookup (falls back to server map in integrated singleplayer before packet arrives). */
    public static @Nullable NpcMomentDefinition getClient(String id) {
        if (id == null || id.isEmpty()) return null;
        NpcMomentDefinition m = CLIENT_MOMENTS.get(id);
        return m != null ? m : SERVER_MOMENTS.get(id);
    }

    public static void setClientMoments(List<NpcMomentDefinition> list) {
        Map<String, NpcMomentDefinition> map = new LinkedHashMap<>();
        for (NpcMomentDefinition def : list) {
            map.put(def.id(), def);
        }
        CLIENT_MOMENTS = Map.copyOf(map);
    }

    public static void clearClientMoments() {
        CLIENT_MOMENTS = Map.of();
    }

    private static NpcMomentDefinition parse(String fallbackId, JsonObject o) {
        String id = GsonHelper.getAsString(o, "id", fallbackId);
        PerchType perch = PerchType.byId(GsonHelper.getAsString(o, "perch", "path_or_any"));
        List<String> roles = new ArrayList<>();
        if (o.has("roles") && o.get("roles").isJsonArray()) {
            for (JsonElement e : o.getAsJsonArray("roles")) roles.add(e.getAsString());
        }
        String time = GsonHelper.getAsString(o, "time", "any");
        String weather = GsonHelper.getAsString(o, "weather", "any");
        String social = GsonHelper.getAsString(o, "social", "any");
        Map<String, Float> weights = new LinkedHashMap<>();
        if (o.has("temperament_weights") && o.get("temperament_weights").isJsonObject()) {
            for (var e : o.getAsJsonObject("temperament_weights").entrySet()) {
                weights.put(e.getKey(), e.getValue().getAsFloat());
            }
        }
        int minTicks = Math.max(40, GsonHelper.getAsInt(o, "min_ticks", 220));
        int maxTicks = Math.max(minTicks, GsonHelper.getAsInt(o, "max_ticks", 460));
        String particle = GsonHelper.getAsString(o, "particle", "");
        int particleInterval = Math.max(4, GsonHelper.getAsInt(o, "particle_interval", 24));
        String sound = GsonHelper.getAsString(o, "sound", "");
        int soundInterval = Math.max(10, GsonHelper.getAsInt(o, "sound_interval", 60));
        String poseStyle = GsonHelper.getAsString(o, "pose_style", "stand");
        float yOffset = GsonHelper.getAsFloat(o, "y_offset", 0.0F);
        int loopTicks = Math.max(16, GsonHelper.getAsInt(o, "loop_ticks", 80));

        List<NpcMomentDefinition.MomentKeyframe> kfs = parseKeyframes(o.getAsJsonArray("keyframes"));
        List<NpcMomentDefinition.MomentKeyframe> fkfs = o.has("flourish_keyframes")
                ? parseKeyframes(o.getAsJsonArray("flourish_keyframes")) : List.of();
        return new NpcMomentDefinition(
                id, perch, List.copyOf(roles), time, weather, social, Map.copyOf(weights),
                minTicks, maxTicks, particle, particleInterval, sound, soundInterval,
                poseStyle, yOffset, loopTicks, List.copyOf(kfs), List.copyOf(fkfs));
    }

    private static List<NpcMomentDefinition.MomentKeyframe> parseKeyframes(@Nullable JsonArray arr) {
        if (arr == null || arr.isEmpty()) return List.of();
        List<NpcMomentDefinition.MomentKeyframe> out = new ArrayList<>(arr.size());
        for (JsonElement el : arr) {
            if (!el.isJsonObject()) continue;
            JsonObject k = el.getAsJsonObject();
            out.add(new NpcMomentDefinition.MomentKeyframe(
                    GsonHelper.getAsFloat(k, "t", 0.0F),
                    GsonHelper.getAsFloat(k, "headX", 0F),
                    GsonHelper.getAsFloat(k, "headY", 0F),
                    GsonHelper.getAsFloat(k, "headZ", 0F),
                    GsonHelper.getAsFloat(k, "bodyX", 0F),
                    GsonHelper.getAsFloat(k, "bodyY", 0F),
                    GsonHelper.getAsFloat(k, "bodyZ", 0F),
                    GsonHelper.getAsFloat(k, "rArmX", 0F),
                    GsonHelper.getAsFloat(k, "rArmY", 0F),
                    GsonHelper.getAsFloat(k, "rArmZ", 0F),
                    GsonHelper.getAsFloat(k, "lArmX", 0F),
                    GsonHelper.getAsFloat(k, "lArmY", 0F),
                    GsonHelper.getAsFloat(k, "lArmZ", 0F),
                    GsonHelper.getAsFloat(k, "rLegX", 0F),
                    GsonHelper.getAsFloat(k, "rLegY", 0F),
                    GsonHelper.getAsFloat(k, "rLegZ", 0F),
                    GsonHelper.getAsFloat(k, "lLegX", 0F),
                    GsonHelper.getAsFloat(k, "lLegY", 0F),
                    GsonHelper.getAsFloat(k, "lLegZ", 0F),
                    GsonHelper.getAsFloat(k, "rElbow", 0F),
                    GsonHelper.getAsFloat(k, "lElbow", 0F),
                    GsonHelper.getAsFloat(k, "rKnee", 0F),
                    GsonHelper.getAsFloat(k, "lKnee", 0F)
            ));
        }
        return out;
    }
}
