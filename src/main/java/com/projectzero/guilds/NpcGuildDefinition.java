package com.projectzero.guilds;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.projectzero.association.HunterRank;
import com.projectzero.gates.GateRank;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Data-driven NPC guild definition loaded from {@code data/projectzero/npc_guilds/*.json} (§23d, §26b).
 */
public record NpcGuildDefinition(
        String id,
        String name,
        String tag,
        String masterNpc,
        String homeCity,
        GateRank rank,
        Temperament temperament,
        List<String> memberNames,
        List<String> loungeLines,
        String motto,
        int defaultLevel
) {
    public enum Temperament {
        HONEST,
        RUTHLESS,
        ROGUE;

        public static Temperament parse(String raw) {
            if (raw == null) return HONEST;
            return switch (raw.trim().toLowerCase(Locale.ROOT)) {
                case "ruthless" -> RUTHLESS;
                case "rogue" -> ROGUE;
                default -> HONEST;
            };
        }
    }

    /** Minimum player HunterRank to apply: guild rank minus two, never below E (§26b). */
    public HunterRank minApplyRank() {
        HunterRank[] all = HunterRank.values();
        int idx = Math.max(0, Math.min(all.length - 1, rank.ordinal() - 2));
        return all[idx];
    }

    /** True if joining this NPC guild requires Neutral or better standing with its faction. */
    public boolean requiresNeutralStanding() {
        return "ashen_hand".equalsIgnoreCase(id);
    }

    public static NpcGuildDefinition fromJson(String fallbackId, JsonObject o) {
        String id = o.has("id") ? o.get("id").getAsString() : fallbackId;
        String name = o.get("name").getAsString();
        String tag = o.get("tag").getAsString().toUpperCase(Locale.ROOT);
        String master = o.get("master_npc").getAsString();
        String city = o.has("home_city") ? o.get("home_city").getAsString() : "Uncharted";
        GateRank rank = GateRank.byName(o.get("rank").getAsString());
        if (rank == null) rank = GateRank.C;
        Temperament temp = Temperament.parse(o.has("temperament") ? o.get("temperament").getAsString() : "honest");

        List<String> members = new ArrayList<>();
        if (o.has("member_names") && o.get("member_names").isJsonArray()) {
            JsonArray arr = o.getAsJsonArray("member_names");
            for (JsonElement el : arr) members.add(el.getAsString());
        }
        List<String> lines = new ArrayList<>();
        if (o.has("lounge_lines") && o.get("lounge_lines").isJsonArray()) {
            JsonArray arr = o.getAsJsonArray("lounge_lines");
            for (JsonElement el : arr) lines.add(el.getAsString());
        }
        // Fallback mottos; each npc_guilds/*.json carries its own.
        String defaultMotto = switch (temp) {
            case HONEST -> "Holding the frontier line against every rift.";
            case RUTHLESS -> "Contracts first. Steel second.";
            case ROGUE -> "Take what the gates leave behind.";
        };
        String motto = o.has("motto") ? o.get("motto").getAsString() : defaultMotto;
        if (motto.length() > GuildRules.MOTTO_MAX_LEN) {
            motto = motto.substring(0, GuildRules.MOTTO_MAX_LEN);
        }
        int level = o.has("level") ? Math.max(1, Math.min(GuildRules.MAX_LEVEL, o.get("level").getAsInt())) : switch (rank) {
            case E -> 1;
            case D -> 2;
            case C -> 3;
            case B -> 4;
            case A -> 6;
            case S -> 8;
        };
        return new NpcGuildDefinition(id, name, tag, master, city, rank, temp,
                List.copyOf(members), List.copyOf(lines), motto, level);
    }
}
