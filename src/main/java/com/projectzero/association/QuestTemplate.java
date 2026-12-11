package com.projectzero.association;

import com.projectzero.standing.StandingRequirement;
import org.jetbrains.annotations.Nullable;

public record QuestTemplate(String id, Type type, HunterRank minimumRank, int count, String target,
                            long rewardMarks, long rewardXp, @Nullable StandingRequirement minStanding,
                            @Nullable String requiredFlag) {
    public enum Type { HUNT, GATE_CLEAR, DELIVER }

    public static final java.util.List<QuestTemplate> STARTERS = load();

    private static java.util.List<QuestTemplate> load() {
        var out = new java.util.ArrayList<QuestTemplate>();
        for (String id : java.util.List.of(
                "slime_survey", "zombie_cleanup", "sinew_delivery", "gate_report_e",
                "skeleton_watch", "crystal_delivery", "gate_report_d", "spider_sweep",
                "ashen_hand_cutthroats")) {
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
                        reqFlag));
            } catch (Exception e) {
                throw new IllegalStateException("Invalid Association quest template: " + id, e);
            }
        }
        if (out.isEmpty()) throw new IllegalStateException("No starter Association quests found");
        return java.util.List.copyOf(out);
    }
}
