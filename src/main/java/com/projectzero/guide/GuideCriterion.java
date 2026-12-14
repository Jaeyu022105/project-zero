package com.projectzero.guide;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.projectzero.affinity.HuntersNotes;
import com.projectzero.association.AssociationService;
import com.projectzero.guilds.GuildService;
import com.projectzero.jobs.JobService;
import com.projectzero.leveling.LevelingService;
import com.projectzero.sect.SectRank;
import com.projectzero.sect.SectService;
import com.projectzero.story.PlayerStory;
import com.projectzero.titles.MilestoneTracker;
import com.projectzero.titles.TitleService;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Criterion evaluated server-side for a {@link GuideEntry} or {@link GuideChapter#unlockAny()}
 * (DESIGN-DOCUMENT.md §27).
 */
public interface GuideCriterion {
    boolean met(ServerPlayer player);

    int progress(ServerPlayer player);

    int goal();

    boolean storyOnly();

    default boolean isPlanned() {
        return false;
    }

    /** Story-only flag names that are only ever set by the main story acts. */
    Set<String> STORY_ONLY_FLAGS = Set.of(
            "thornkeep_rumor",
            "saved_tamsin",
            "saved_garrick",
            "act3_done",
            "ysolde_cured"
    );

    /** Titles only the main story grants (story titles), so a TITLE entry on one is story-only. */
    Set<String> STORY_ONLY_TITLES = Set.of(
            "projectzero:last_to_wake",
            "projectzero:court_survivor",
            "projectzero:thorn_climber",
            "projectzero:bait_that_bit",
            "projectzero:risen"
    );

    GuideCriterion PLANNED = new GuideCriterion() {
        @Override public boolean met(ServerPlayer player) { return false; }
        @Override public int progress(ServerPlayer player) { return 0; }
        @Override public int goal() { return 1; }
        @Override public boolean storyOnly() { return false; }
        @Override public boolean isPlanned() { return true; }
    };

    @FunctionalInterface
    interface Parser {
        GuideCriterion parse(JsonObject obj, List<String> errors);
    }

    Map<String, Parser> PARSERS = buildParsers();

    private static Map<String, Parser> buildParsers() {
        Map<String, Parser> map = new LinkedHashMap<>();
        map.put("STORY_STEP", (obj, errors) -> {
            String act = GsonHelper.getAsString(obj, "act", "");
            String step = GsonHelper.getAsString(obj, "step", "");
            if (act.isEmpty() || step.isEmpty()) {
                errors.add("STORY_STEP missing act/step");
                return PLANNED;
            }
            return new StoryStepCriterion(act, step);
        });
        map.put("STORY_ACT", (obj, errors) -> {
            String act = GsonHelper.getAsString(obj, "act", "");
            if (act.isEmpty()) {
                errors.add("STORY_ACT missing act");
                return PLANNED;
            }
            return new StoryActCriterion(act);
        });
        map.put("FLAG", (obj, errors) -> {
            String flag = GsonHelper.getAsString(obj, "flag", "");
            if (flag.isEmpty()) {
                errors.add("FLAG missing flag");
                return PLANNED;
            }
            return new FlagCriterion(flag);
        });
        map.put("FLAGS_ALL", (obj, errors) -> {
            List<String> flags = new ArrayList<>();
            if (obj.has("flags") && obj.get("flags").isJsonArray()) {
                for (JsonElement el : obj.getAsJsonArray("flags")) {
                    String s = el.getAsString();
                    if (!s.isBlank()) flags.add(s);
                }
            }
            if (flags.isEmpty()) {
                errors.add("FLAGS_ALL missing flags");
                return PLANNED;
            }
            return new FlagsAllCriterion(List.copyOf(flags));
        });
        map.put("TITLE", (obj, errors) -> {
            String raw = GsonHelper.getAsString(obj, "title", "");
            ResourceLocation id = ResourceLocation.tryParse(raw);
            if (id == null) {
                errors.add("TITLE invalid id: " + raw);
                return PLANNED;
            }
            return new TitleCriterion(id);
        });
        map.put("LEVEL", (obj, errors) -> {
            int count = GsonHelper.getAsInt(obj, "count", 0);
            if (count <= 0) {
                errors.add("LEVEL count must be > 0");
                return PLANNED;
            }
            return new LevelCriterion(count);
        });
        map.put("MILESTONE", (obj, errors) -> {
            String stat = GsonHelper.getAsString(obj, "stat", "").toLowerCase(Locale.ROOT);
            int count = GsonHelper.getAsInt(obj, "count", 0);
            if (!Set.of("total_kills", "boss_kills", "gates_cleared", "rerolls").contains(stat) || count <= 0) {
                errors.add("MILESTONE invalid stat=" + stat + " count=" + count);
                return PLANNED;
            }
            return new MilestoneCriterion(stat, count);
        });
        map.put("KILL_ANY", (obj, errors) -> {
            int count = GsonHelper.getAsInt(obj, "count", 0);
            List<ResourceLocation> entities = new ArrayList<>();
            if (obj.has("entities") && obj.get("entities").isJsonArray()) {
                JsonArray arr = obj.getAsJsonArray("entities");
                for (JsonElement el : arr) {
                    String raw = el.getAsString();
                    ResourceLocation id = ResourceLocation.tryParse(raw);
                    if (id == null || !ForgeRegistries.ENTITY_TYPES.containsKey(id)) {
                        errors.add("KILL_ANY unknown entity: " + raw);
                    } else {
                        entities.add(id);
                    }
                }
            }
            if (entities.isEmpty() || count <= 0) {
                if (errors.isEmpty()) errors.add("KILL_ANY missing entities or count");
                return PLANNED;
            }
            return new KillAnyCriterion(List.copyOf(entities), count);
        });
        map.put("NOTES_PAGES", (obj, errors) -> {
            int count = GsonHelper.getAsInt(obj, "count", 0);
            if (count <= 0) {
                errors.add("NOTES_PAGES count must be > 0");
                return PLANNED;
            }
            return new NotesPagesCriterion(count);
        });
        map.put("GUILD_MEMBER", (obj, errors) -> GuildMemberCriterion.INSTANCE);
        map.put("SECT_RANK", (obj, errors) -> {
            String raw = GsonHelper.getAsString(obj, "rank", "");
            SectRank rank = SectRank.byName(raw);
            if (rank == null) {
                errors.add("SECT_RANK unknown rank: " + raw);
                return PLANNED;
            }
            return new SectRankCriterion(rank);
        });
        map.put("GUIDE_COUNTER", (obj, errors) -> {
            String key = GsonHelper.getAsString(obj, "key", "");
            int count = GsonHelper.getAsInt(obj, "count", 0);
            if (key.isEmpty() || count <= 0) {
                errors.add("GUIDE_COUNTER missing key or count");
                return PLANNED;
            }
            return new GuideCounterCriterion(key, count);
        });
        map.put("PLANNED", (obj, errors) -> PLANNED);
        return Map.copyOf(map);
    }

    static GuideCriterion parse(JsonObject obj, List<String> errors) {
        if (obj == null) {
            errors.add("missing criterion object");
            return PLANNED;
        }
        String type = GsonHelper.getAsString(obj, "type", "").toUpperCase(Locale.ROOT);
        Parser parser = PARSERS.get(type);
        if (parser == null) {
            errors.add("unknown criterion type: " + type);
            return PLANNED;
        }
        return parser.parse(obj, errors);
    }

    // ---- Concrete criterion implementations ----

    record StoryStepCriterion(String act, String step) implements GuideCriterion {
        @Override public boolean met(ServerPlayer p) {
            PlayerStory st = PlayerStory.get(p);
            return st.isStepCompleted(act, step) || st.isActCompleted(act);
        }
        @Override public int progress(ServerPlayer p) { return met(p) ? 1 : 0; }
        @Override public int goal() { return 1; }
        @Override public boolean storyOnly() { return true; }
    }

    record StoryActCriterion(String act) implements GuideCriterion {
        @Override public boolean met(ServerPlayer p) { return PlayerStory.get(p).isActCompleted(act); }
        @Override public int progress(ServerPlayer p) { return met(p) ? 1 : 0; }
        @Override public int goal() { return 1; }
        @Override public boolean storyOnly() { return true; }
    }

    record FlagCriterion(String flag) implements GuideCriterion {
        @Override public boolean met(ServerPlayer p) {
            if (PlayerStory.get(p).hasFlag(flag)) return true;
            // Live fallbacks so existing saves and mainStory=false sessions still satisfy system flags.
            return switch (flag) {
                case "hunter_registered" -> AssociationService.registered(p);
                case "job_assigned" -> JobService.get(p).hasJob();
                case "job_advanced" -> JobService.get(p).hasAdvancedForm();
                default -> false;
            };
        }
        @Override public int progress(ServerPlayer p) { return met(p) ? 1 : 0; }
        @Override public int goal() { return 1; }
        @Override public boolean storyOnly() { return STORY_ONLY_FLAGS.contains(flag); }
    }

    record FlagsAllCriterion(List<String> flags) implements GuideCriterion {
        @Override public boolean met(ServerPlayer p) { return progress(p) >= flags.size(); }
        @Override public int progress(ServerPlayer p) {
            PlayerStory st = PlayerStory.get(p);
            int n = 0;
            for (String f : flags) {
                if (st.hasFlag(f)) n++;
            }
            return n;
        }
        @Override public int goal() { return flags.size(); }
        @Override public boolean storyOnly() { return true; }
    }

    record TitleCriterion(ResourceLocation titleId) implements GuideCriterion {
        @Override public boolean met(ServerPlayer p) { return TitleService.get(p).hasUnlocked(titleId); }
        @Override public int progress(ServerPlayer p) { return met(p) ? 1 : 0; }
        @Override public int goal() { return 1; }
        @Override public boolean storyOnly() { return STORY_ONLY_TITLES.contains(titleId.toString()); }
    }

    record LevelCriterion(int count) implements GuideCriterion {
        @Override public boolean met(ServerPlayer p) { return progress(p) >= count; }
        @Override public int progress(ServerPlayer p) {
            int high = Math.max(MilestoneTracker.get(p).highestLevel(), LevelingService.get(p).level());
            return Math.min(high, count);
        }
        @Override public int goal() { return count; }
        @Override public boolean storyOnly() { return false; }
    }

    record MilestoneCriterion(String stat, int count) implements GuideCriterion {
        @Override public boolean met(ServerPlayer p) { return progress(p) >= count; }
        @Override public int progress(ServerPlayer p) {
            MilestoneTracker t = MilestoneTracker.get(p);
            int value = switch (stat) {
                case "total_kills" -> t.totalKills();
                case "boss_kills" -> t.bossKills();
                case "gates_cleared" -> t.gatesCleared();
                case "rerolls" -> t.rerolls();
                default -> 0;
            };
            return Math.min(value, count);
        }
        @Override public int goal() { return count; }
        @Override public boolean storyOnly() { return false; }
    }

    record KillAnyCriterion(List<ResourceLocation> entities, int count) implements GuideCriterion {
        @Override public boolean met(ServerPlayer p) { return progress(p) >= count; }
        @Override public int progress(ServerPlayer p) {
            MilestoneTracker t = MilestoneTracker.get(p);
            int sum = 0;
            for (ResourceLocation id : entities) {
                sum += t.killsOf(id);
            }
            return Math.min(sum, count);
        }
        @Override public int goal() { return count; }
        @Override public boolean storyOnly() { return false; }
    }

    record NotesPagesCriterion(int count) implements GuideCriterion {
        @Override public boolean met(ServerPlayer p) { return progress(p) >= count; }
        @Override public int progress(ServerPlayer p) {
            return Math.min(HuntersNotes.unlockedCount(p), count);
        }
        @Override public int goal() { return count; }
        @Override public boolean storyOnly() { return false; }
    }

    enum GuildMemberCriterion implements GuideCriterion {
        INSTANCE;
        @Override public boolean met(ServerPlayer p) { return GuildService.guildOf(p) != null; }
        @Override public int progress(ServerPlayer p) { return met(p) ? 1 : 0; }
        @Override public int goal() { return 1; }
        @Override public boolean storyOnly() { return false; }
    }

    record SectRankCriterion(SectRank required) implements GuideCriterion {
        @Override public boolean met(ServerPlayer p) { return SectService.get(p).rank().atLeast(required); }
        @Override public int progress(ServerPlayer p) { return met(p) ? 1 : 0; }
        @Override public int goal() { return 1; }
        @Override public boolean storyOnly() { return false; }
    }

    record GuideCounterCriterion(String key, int count) implements GuideCriterion {
        @Override public boolean met(ServerPlayer p) { return progress(p) >= count; }
        @Override public int progress(ServerPlayer p) {
            return Math.min(PlayerGuide.get(p).counter(key), count);
        }
        @Override public int goal() { return count; }
        @Override public boolean storyOnly() { return false; }
    }
}
