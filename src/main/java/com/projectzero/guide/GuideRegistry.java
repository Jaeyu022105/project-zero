package com.projectzero.guide;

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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads JSON chapters for The Hunter's Road from {@code data/<ns>/guide/chapters/*.json}
 * (DESIGN-DOCUMENT.md §27).
 *
 * <p>Validates criteria and reward item IDs against live Forge registries; any broken entry is
 * logged as a warning and degraded cleanly to {@code PLANNED} so nothing crashes.
 */
public final class GuideRegistry extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    private static final String DIRECTORY = "guide/chapters";
    public static final GuideRegistry INSTANCE = new GuideRegistry();

    private static volatile List<GuideChapter> ORDERED_CHAPTERS = List.of();
    private static volatile Map<String, GuideChapter> BY_ID = Map.of();

    private GuideRegistry() {
        super(GSON, DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> rawMap, ResourceManager manager, ProfilerFiller profiler) {
        List<GuideChapter> loaded = new ArrayList<>();
        int totalEntries = 0;

        for (Map.Entry<ResourceLocation, JsonElement> entry : rawMap.entrySet()) {
            ResourceLocation fileId = entry.getKey();
            try {
                if (!entry.getValue().isJsonObject()) continue;
                GuideChapter chapter = parseChapter(fileId, entry.getValue().getAsJsonObject());
                loaded.add(chapter);
                totalEntries += chapter.entries().size();
            } catch (Exception e) {
                ProjectZero.LOGGER.error("Failed to load guide chapter {}: {}", fileId, e.getMessage());
            }
        }

        loaded.sort(Comparator.comparingInt(GuideChapter::order).thenComparing(GuideChapter::id));
        Map<String, GuideChapter> byId = new LinkedHashMap<>();
        for (GuideChapter c : loaded) {
            byId.put(c.id(), c);
        }
        ORDERED_CHAPTERS = List.copyOf(loaded);
        BY_ID = Map.copyOf(byId);
        ProjectZero.LOGGER.info("Loaded {} guide chapters, {} entries", ORDERED_CHAPTERS.size(), totalEntries);
    }

    private static GuideChapter parseChapter(ResourceLocation fileId, JsonObject root) {
        String id = GsonHelper.getAsString(root, "id", fileId.getPath());
        int order = GsonHelper.getAsInt(root, "order", 100);
        String numeral = GsonHelper.getAsString(root, "numeral", "?");
        int icon = GsonHelper.getAsInt(root, "icon", 0);
        boolean planned = GsonHelper.getAsBoolean(root, "planned", false);
        String title = GsonHelper.getAsString(root, "title", "guide.projectzero.chapter." + id + ".title");
        String band = GsonHelper.getAsString(root, "band", "guide.projectzero.chapter." + id + ".band");
        String intro = GsonHelper.getAsString(root, "intro", "guide.projectzero.chapter." + id + ".intro");

        List<GuideCriterion> unlockAny = new ArrayList<>();
        if (root.has("unlock_any") && root.get("unlock_any").isJsonArray()) {
            for (JsonElement el : root.getAsJsonArray("unlock_any")) {
                if (!el.isJsonObject()) continue;
                List<String> errs = new ArrayList<>();
                GuideCriterion c = GuideCriterion.parse(el.getAsJsonObject(), errs);
                if (!errs.isEmpty()) {
                    ProjectZero.LOGGER.warn("Guide chapter {} unlock_any warning: {}", id, String.join("; ", errs));
                } else {
                    unlockAny.add(c);
                }
            }
        }

        List<String> sealErrs = new ArrayList<>();
        GuideReward sealReward = parseReward(root.has("seal_reward") && root.get("seal_reward").isJsonObject()
                ? root.getAsJsonObject("seal_reward") : null, sealErrs, false);
        if (!sealErrs.isEmpty()) {
            ProjectZero.LOGGER.warn("Guide chapter {} seal_reward warning: {}", id, String.join("; ", sealErrs));
        }

        List<GuideEntry> entries = new ArrayList<>();
        if (root.has("entries") && root.get("entries").isJsonArray()) {
            JsonArray arr = root.getAsJsonArray("entries");
            for (JsonElement el : arr) {
                if (!el.isJsonObject()) continue;
                entries.add(parseEntry(id, el.getAsJsonObject()));
            }
        }

        return new GuideChapter(id, order, numeral, icon, planned, title, band, intro, unlockAny, sealReward, entries);
    }

    private static GuideEntry parseEntry(String chapterId, JsonObject obj) {
        String entryId = GsonHelper.getAsString(obj, "id", "unknown");
        boolean secret = GsonHelper.getAsBoolean(obj, "secret", false);

        List<String> errors = new ArrayList<>();
        GuideCriterion criterion = obj.has("criterion") && obj.get("criterion").isJsonObject()
                ? GuideCriterion.parse(obj.getAsJsonObject("criterion"), errors)
                : GuideCriterion.PLANNED;
        GuideReward reward = parseReward(obj.has("reward") && obj.get("reward").isJsonObject()
                ? obj.getAsJsonObject("reward") : null, errors, true);

        if (!errors.isEmpty()) {
            ProjectZero.LOGGER.warn("Guide entry {}/{} treated as PLANNED due to invalid data: {}",
                    chapterId, entryId, String.join("; ", errors));
            return new GuideEntry(entryId, GuideCriterion.PLANNED, GuideReward.EMPTY, secret, true);
        }
        return new GuideEntry(entryId, criterion, reward, secret, criterion.isPlanned());
    }

    private static GuideReward parseReward(@Nullable JsonObject obj, List<String> errors, boolean strictItems) {
        if (obj == null) return GuideReward.EMPTY;
        int marks = GsonHelper.getAsInt(obj, "marks", 0);
        int statPoints = GsonHelper.getAsInt(obj, "stat_points", 0);
        List<GuideReward.ItemGrant> items = new ArrayList<>();
        if (obj.has("items") && obj.get("items").isJsonArray()) {
            for (JsonElement el : obj.getAsJsonArray("items")) {
                if (!el.isJsonObject()) continue;
                JsonObject io = el.getAsJsonObject();
                String rawId = GsonHelper.getAsString(io, "item", "");
                int count = Math.max(1, GsonHelper.getAsInt(io, "count", 1));
                ResourceLocation itemId = ResourceLocation.tryParse(rawId);
                Item resolved = itemId != null && ForgeRegistries.ITEMS.containsKey(itemId)
                        ? ForgeRegistries.ITEMS.getValue(itemId) : null;
                if (itemId == null || resolved == null || resolved == Items.AIR) {
                    errors.add("unknown reward item: " + rawId);
                    if (!strictItems) continue;
                } else {
                    items.add(new GuideReward.ItemGrant(itemId, count));
                }
            }
        }
        return new GuideReward(marks, items, statPoints);
    }

    public static List<GuideChapter> all() {
        return ORDERED_CHAPTERS;
    }

    public static @Nullable GuideChapter byId(String id) {
        return BY_ID.get(id);
    }
}
