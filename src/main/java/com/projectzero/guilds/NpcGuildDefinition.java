package com.projectzero.guilds;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.projectzero.gates.GateRank;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Data-driven NPC guild definition loaded from {@code data/projectzero/npc_guilds/*.json} (§23d).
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
        List<String> loungeLines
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
        return new NpcGuildDefinition(id, name, tag, master, city, rank, temp, List.copyOf(members), List.copyOf(lines));
    }
}
