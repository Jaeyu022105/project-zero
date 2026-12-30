package com.projectzero.association;

import com.projectzero.standing.StandingRequirement;
import org.jetbrains.annotations.Nullable;

public record QuestTemplate(String id, Type type, HunterRank minimumRank, int count, String target,
                            long rewardMarks, long rewardXp, @Nullable StandingRequirement minStanding,
                            @Nullable String requiredFlag, int townTier, boolean contract, int distance) {
    /**
     * ESCORT: {@code target} is the client, {@code distance} how far they are going. SURVEY: {@code count} places to
     * look at, {@code distance} apart. DISCOVER: find {@code count} towns the hunter has never seen.
     */
    public enum Type { HUNT, GATE_CLEAR, DELIVER, ESCORT, SURVEY, DISCOVER }

    public static final java.util.List<QuestTemplate> STARTERS = load();

    private static java.util.List<QuestTemplate> load() {
        var out = new java.util.ArrayList<QuestTemplate>();
        for (String id : java.util.List.of(
                "slime_survey", "zombie_cleanup", "sinew_delivery", "gate_report_e",
                "skeleton_watch", "crystal_delivery", "gate_report_d", "spider_sweep",
                "ashen_hand_cutthroats",
                // on every board
                "goblin_cull", "escort_pilgrim", "escort_pedlar", "survey_outskirts", "new_roads",
                // bigger towns' boards (town_tier)
                "hobgoblin_line", "gate_report_c", "escort_surveyor", "survey_wilds",
                "orc_breakers", "gate_report_b", "escort_envoy", "shell_delivery",
                "duskborn_watch", "gate_report_a", "gate_report_s", "far_roads",
                // the Association Master's own (contract)
                "contract_gates_b", "contract_orcs", "contract_wyverns", "contract_gates_a", "contract_duskborn",
                "contract_gate_s")) {
            try (var in = QuestTemplate.class.getClassLoader().getResourceAsStream("data/projectzero/association_quests/" + id + ".json")) {
                if (in == null) continue;
                var j = com.google.gson.JsonParser.parseReader(
                        new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                String reqFlag = j.has("required_flag") ? j.get("required_flag").getAsString() : null;
                out.add(new QuestTemplate(
                        j.get("id").getAsString(),
                        Type.valueOf(j.get("type").getAsString()),
                        HunterRank.valueOf(j.get("minimum_rank").getAsString()),
                        j.get("count").getAsInt(),
                        j.get("target").getAsString(),
                        j.get("reward_marks").getAsLong(),
                        j.get("reward_xp").getAsLong(),
                        StandingRequirement.parseOptional(j),
                        reqFlag,
                        j.has("town_tier") ? j.get("town_tier").getAsInt() : 1,
                        j.has("contract") && j.get("contract").getAsBoolean(),
                        j.has("distance") ? j.get("distance").getAsInt() : 0));
            } catch (Exception e) {
                throw new IllegalStateException("Invalid Association quest template: " + id, e);
            }
        }
        if (out.isEmpty()) throw new IllegalStateException("No starter Association quests found");
        return java.util.List.copyOf(out);
    }
}
