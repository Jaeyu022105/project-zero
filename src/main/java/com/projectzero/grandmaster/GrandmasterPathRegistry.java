package com.projectzero.grandmaster;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.projectzero.ProjectZero;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Loads all registered {@link GrandmasterPath} JSONs and the Hanging Mist Master's Question pool
 * from {@code data/projectzero/grandmaster/}.
 */
public final class GrandmasterPathRegistry {
    private GrandmasterPathRegistry() {}

    public record MistQuestion(String question, List<String> answers, int correctIndex, List<String> replies) {}

    private static final List<String> BUILTIN_PATHS = List.of(
            GrandmasterRules.PATH_HANGING_MIST,
            GrandmasterRules.PATH_ELVES,
            GrandmasterRules.PATH_DWARVES
    );

    private static final Map<String, GrandmasterPath> PATHS = loadPaths();
    private static final List<MistQuestion> MIST_QUESTIONS = loadMistQuestions();

    public static Collection<GrandmasterPath> all() {
        return PATHS.values();
    }

    public static @Nullable GrandmasterPath get(String id) {
        if (id == null || id.isBlank()) return null;
        return PATHS.get(id.trim().toLowerCase(Locale.ROOT));
    }

    public static List<MistQuestion> mistQuestions() {
        return MIST_QUESTIONS;
    }

    private static Map<String, GrandmasterPath> loadPaths() {
        Map<String, GrandmasterPath> out = new LinkedHashMap<>();
        for (String id : BUILTIN_PATHS) {
            String path = "data/projectzero/grandmaster/paths/" + id + ".json";
            try (var in = GrandmasterPathRegistry.class.getClassLoader().getResourceAsStream(path)) {
                if (in == null) {
                    ProjectZero.LOGGER.warn("Missing grandmaster path definition: {}", path);
                    continue;
                }
                JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                List<GrandmasterPath.StepDef> steps = new ArrayList<>();
                if (o.has("steps")) {
                    for (JsonElement el : o.getAsJsonArray("steps")) {
                        JsonObject s = el.getAsJsonObject();
                        steps.add(new GrandmasterPath.StepDef(
                                s.get("id").getAsString(),
                                s.get("name_key").getAsString(),
                                s.get("desc_key").getAsString()));
                    }
                }
                GrandmasterPath gp = new GrandmasterPath(
                        o.get("id").getAsString(),
                        o.get("faction").getAsString(),
                        o.get("name_key").getAsString(),
                        o.get("stat_id").getAsString(),
                        o.get("stat_name_key").getAsString(),
                        ResourceLocation.parse(o.get("title").getAsString()),
                        o.has("implemented") && o.get("implemented").getAsBoolean(),
                        List.copyOf(steps));
                out.put(gp.id(), gp);
            } catch (Exception e) {
                ProjectZero.LOGGER.error("Failed to load grandmaster path {}", path, e);
            }
        }
        return Map.copyOf(out);
    }

    private static List<MistQuestion> loadMistQuestions() {
        String path = "data/projectzero/grandmaster/mist_questions.json";
        try (var in = GrandmasterPathRegistry.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) return List.of();
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray arr = root.getAsJsonArray("questions");
            List<MistQuestion> out = new ArrayList<>();
            for (JsonElement el : arr) {
                JsonObject q = el.getAsJsonObject();
                List<String> answers = new ArrayList<>();
                for (JsonElement a : q.getAsJsonArray("answers")) answers.add(a.getAsString());
                List<String> replies = new ArrayList<>();
                for (JsonElement r : q.getAsJsonArray("replies")) replies.add(r.getAsString());
                int correct = Math.max(0, Math.min(answers.size() - 1, q.get("correct").getAsInt()));
                out.add(new MistQuestion(q.get("question").getAsString(), List.copyOf(answers), correct, List.copyOf(replies)));
            }
            return List.copyOf(out);
        } catch (Exception e) {
            ProjectZero.LOGGER.error("Failed to load {}", path, e);
            return List.of();
        }
    }
}
