package com.projectzero.story;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import com.projectzero.association.HunterRank;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Loads JSON-driven main story acts from {@code data/<ns>/story/acts/*.json} (DESIGN-DOCUMENT.md §24f).
 */
public final class StoryRegistry extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    private static final String DIRECTORY = "story/acts";
    public static final StoryRegistry INSTANCE = new StoryRegistry();

    private static volatile List<StoryAct> ORDERED_ACTS = List.of();
    private static volatile Map<String, StoryAct> BY_ID = Map.of();

    private StoryRegistry() {
        super(GSON, DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<StoryAct> loaded = new ArrayList<>();
        for (Map.Entry<ResourceLocation, JsonElement> entry : files.entrySet()) {
            ResourceLocation fileId = entry.getKey();
            try {
                if (!entry.getValue().isJsonObject()) continue;
                StoryAct act = parseAct(fileId, entry.getValue().getAsJsonObject());
                if (act != null) loaded.add(act);
            } catch (Exception e) {
                ProjectZero.LOGGER.error("Failed to parse story act JSON {}", fileId, e);
            }
        }
        loaded.sort(Comparator.comparingInt(StoryAct::order).thenComparing(StoryAct::id));
        Map<String, StoryAct> byId = new LinkedHashMap<>();
        for (StoryAct act : loaded) {
            byId.put(act.id(), act);
        }
        ORDERED_ACTS = List.copyOf(loaded);
        BY_ID = Map.copyOf(byId);
        ProjectZero.LOGGER.info("Loaded {} story act(s)", loaded.size());
    }

    public static List<StoryAct> allActs() {
        return ORDERED_ACTS;
    }

    public static @Nullable StoryAct act(String id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static @Nullable StoryStep step(String actId, String stepId) {
        StoryAct act = act(actId);
        return act == null ? null : act.stepById(stepId);
    }

    /** Finds the first act containing a step with {@code stepId}. */
    public static @Nullable ActStep findStepAnywhere(String stepId) {
        if (stepId == null || stepId.isEmpty()) return null;
        for (StoryAct act : ORDERED_ACTS) {
            StoryStep step = act.stepById(stepId);
            if (step != null) return new ActStep(act, step);
        }
        return null;
    }

    public record ActStep(StoryAct act, StoryStep step) {}

    public static @Nullable StoryAct nextEligibleAct(HunterRank rank, int level, Set<String> completedActs) {
        return nextEligibleAct(rank, level, completedActs, Set.of());
    }

    public static @Nullable StoryAct nextEligibleAct(HunterRank rank, int level, Set<String> completedActs,
                                                     Set<String> playerFlags) {
        for (StoryAct act : ORDERED_ACTS) {
            if (act.testAct()) continue;
            if (completedActs.contains(act.id())) continue;
            if (act.openEnded() && playerFlags.contains(act.id() + "_paused")) continue;
            if (act.steps().isEmpty()) continue;
            if (act.isEligible(rank, level, playerFlags)) return act;
        }
        return null;
    }

    // ---- JSON parsing ----

    private static @Nullable StoryAct parseAct(ResourceLocation fileId, JsonObject obj) {
        String id = GsonHelper.getAsString(obj, "id", fileId.getPath());
        int order = GsonHelper.getAsInt(obj, "order", 0);
        String titleKey = GsonHelper.getAsString(obj, "title", "story.projectzero.act." + id + ".title");
        String descKey = GsonHelper.getAsString(obj, "description", "");
        HunterRank requiredRank = parseRank(GsonHelper.getAsString(obj, "required_rank", "E"));
        int requiredLevel = GsonHelper.getAsInt(obj, "required_level", 1);
        boolean testAct = GsonHelper.getAsBoolean(obj, "test_act", false);
        boolean openEnded = GsonHelper.getAsBoolean(obj, "open_ended", false);
        List<String> requiredFlags = readStringList(obj, "required_flags");

        List<StoryStep> steps = new ArrayList<>();
        if (obj.has("steps") && obj.get("steps").isJsonArray()) {
            JsonArray arr = obj.getAsJsonArray("steps");
            for (JsonElement el : arr) {
                if (!el.isJsonObject()) continue;
                steps.add(parseStep(id, el.getAsJsonObject()));
            }
        }
        if (steps.isEmpty()) {
            ProjectZero.LOGGER.warn("Story act '{}' ({}) has no steps; skipping", id, fileId);
            return null;
        }

        StoryReward rewards = obj.has("rewards") && obj.get("rewards").isJsonObject()
                ? parseReward(obj.getAsJsonObject("rewards"))
                : StoryReward.EMPTY;
        List<String> completionLines = readStringList(obj, "completion_lines");

        return new StoryAct(id, order, titleKey, descKey, requiredRank, requiredLevel, testAct, openEnded,
                requiredFlags, steps, rewards, completionLines);
    }

    private static StoryStep parseStep(String actId, JsonObject obj) {
        String id = GsonHelper.getAsString(obj, "id");
        String titleKey = GsonHelper.getAsString(obj, "title", "story.projectzero.step." + id + ".title");
        String objectiveKey = GsonHelper.getAsString(obj, "objective", "");
        List<String> systemLines = readStringList(obj, "system_lines");
        List<String> completionLines = readStringList(obj, "completion_lines");
        List<String> dialogueLines = readStringList(obj, "dialogue_lines");
        List<com.projectzero.npc.dialogue.DialogueMood> dialogueMoods = new ArrayList<>();
        if (obj.has("dialogue_moods") && obj.get("dialogue_moods").isJsonArray()) {
            for (JsonElement el : obj.getAsJsonArray("dialogue_moods")) {
                dialogueMoods.add(com.projectzero.npc.dialogue.DialogueMood.byId(el.getAsString()));
            }
        } else if (obj.has("mood")) {
            dialogueMoods.add(com.projectzero.npc.dialogue.DialogueMood.byId(GsonHelper.getAsString(obj, "mood", "neutral")));
        }
        String dialogueOptionKey = GsonHelper.getAsString(obj, "dialogue_option", "story.projectzero.dialogue.default_option");
        boolean weaverVoice = GsonHelper.getAsBoolean(obj, "weaver_voice", false);
        String objectiveType = GsonHelper.getAsString(obj, "objective_type", "HAVE_FLAG").trim().toUpperCase(Locale.ROOT);
        String target = GsonHelper.getAsString(obj, "target", "");
        int count = GsonHelper.getAsInt(obj, "count", 1);
        double radius = obj.has("radius") ? GsonHelper.getAsDouble(obj, "radius") : StoryRules.DEFAULT_REACH_RADIUS;
        boolean consumeItem = GsonHelper.getAsBoolean(obj, "consume_item", false);
        ResourceLocation requiredItem = obj.has("required_item")
                ? ResourceLocation.tryParse(GsonHelper.getAsString(obj, "required_item", ""))
                : null;
        StoryReward rewards = obj.has("rewards") && obj.get("rewards").isJsonObject()
                ? parseReward(obj.getAsJsonObject("rewards"))
                : StoryReward.EMPTY;

        return new StoryStep(id, titleKey, objectiveKey, systemLines, completionLines, dialogueLines, dialogueMoods, dialogueOptionKey,
                weaverVoice, objectiveType, target, count, radius, consumeItem, requiredItem, rewards);
    }

    private static StoryReward parseReward(JsonObject obj) {
        int xp = GsonHelper.getAsInt(obj, "xp", 0);
        long marks = GsonHelper.getAsLong(obj, "marks", 0L);

        List<StoryReward.ItemReward> items = new ArrayList<>();
        if (obj.has("items") && obj.get("items").isJsonArray()) {
            for (JsonElement el : obj.getAsJsonArray("items")) {
                if (!el.isJsonObject()) continue;
                JsonObject itemObj = el.getAsJsonObject();
                ResourceLocation itemId = ResourceLocation.tryParse(GsonHelper.getAsString(itemObj, "item", ""));
                int count = Math.max(1, GsonHelper.getAsInt(itemObj, "count", 1));
                if (itemId != null) {
                    items.add(new StoryReward.ItemReward(itemId, count));
                }
            }
        }

        ResourceLocation titleId = null;
        if (obj.has("title")) {
            String raw = GsonHelper.getAsString(obj, "title", "");
            if (!raw.isEmpty()) {
                titleId = raw.contains(":") ? ResourceLocation.tryParse(raw) : ProjectZero.id(raw);
            }
        }

        List<String> flags = readStringList(obj, "flags");
        Map<String, Integer> standing = new LinkedHashMap<>();
        if (obj.has("standing") && obj.get("standing").isJsonObject()) {
            JsonObject stObj = obj.getAsJsonObject("standing");
            for (Map.Entry<String, JsonElement> se : stObj.entrySet()) {
                if (se.getValue().isJsonPrimitive()) {
                    standing.put(se.getKey(), se.getValue().getAsInt());
                }
            }
        }
        return new StoryReward(xp, marks, items, titleId, flags, standing);
    }

    private static List<String> readStringList(JsonObject obj, String key) {
        if (!obj.has(key) || !obj.get(key).isJsonArray()) return List.of();
        List<String> out = new ArrayList<>();
        for (JsonElement el : obj.getAsJsonArray(key)) {
            if (el.isJsonPrimitive()) {
                String s = el.getAsString();
                if (!s.isEmpty()) out.add(s);
            }
        }
        return out;
    }

    private static HunterRank parseRank(String raw) {
        if (raw == null || raw.isEmpty()) return HunterRank.E;
        try {
            return HunterRank.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return HunterRank.E;
        }
    }
}
