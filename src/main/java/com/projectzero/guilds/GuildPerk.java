package com.projectzero.guilds;

import com.google.gson.JsonObject;

/**
 * One data-driven guild perk unlocked at a guild level ({@code data/projectzero/guild_perks.json}).
 */
public record GuildPerk(
        String id,
        int level,
        String name,
        String description,
        double xpBonus,
        double bountyMarksBonus,
        int extraChestRows,
        boolean hallWaypoint
) {
    public static GuildPerk fromJson(JsonObject o) {
        return new GuildPerk(
                o.get("id").getAsString(),
                o.get("level").getAsInt(),
                o.get("name").getAsString(),
                o.get("description").getAsString(),
                o.has("xp_bonus") ? o.get("xp_bonus").getAsDouble() : 0.0,
                o.has("bounty_marks_bonus") ? o.get("bounty_marks_bonus").getAsDouble() : 0.0,
                o.has("extra_chest_rows") ? o.get("extra_chest_rows").getAsInt() : 0,
                o.has("hall_waypoint") && o.get("hall_waypoint").getAsBoolean()
        );
    }
}
