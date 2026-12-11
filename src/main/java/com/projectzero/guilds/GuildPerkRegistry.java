package com.projectzero.guilds;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Loads guild perks from {@code data/projectzero/guild_perks.json} (§23d).
 */
public final class GuildPerkRegistry extends SimplePreparableReloadListener<List<GuildPerk>> {
    private static final Gson GSON = new GsonBuilder().create();
    private static final ResourceLocation FILE = ProjectZero.id("guild_perks.json");
    private static volatile List<GuildPerk> perks = List.of();

    @Override
    protected List<GuildPerk> prepare(ResourceManager manager, ProfilerFiller profiler) {
        List<GuildPerk> loaded = new ArrayList<>();
        manager.getResource(FILE).ifPresent(res -> {
            try (var reader = new InputStreamReader(res.open(), StandardCharsets.UTF_8)) {
                JsonObject root = GSON.fromJson(reader, JsonObject.class);
                if (root != null && root.has("perks")) {
                    JsonArray arr = root.getAsJsonArray("perks");
                    for (JsonElement el : arr) {
                        if (el.isJsonObject()) {
                            loaded.add(GuildPerk.fromJson(el.getAsJsonObject()));
                        }
                    }
                }
            } catch (Exception e) {
                ProjectZero.LOGGER.error("Failed to load guild_perks.json", e);
            }
        });
        loaded.sort(Comparator.comparingInt(GuildPerk::level).thenComparing(GuildPerk::id));
        return List.copyOf(loaded);
    }

    @Override
    protected void apply(List<GuildPerk> prepared, ResourceManager manager, ProfilerFiller profiler) {
        perks = prepared;
        ProjectZero.LOGGER.info("Loaded {} guild perks.", perks.size());
    }

    public static List<GuildPerk> all() {
        return perks;
    }

    public static List<GuildPerk> unlockedFor(int guildLevel) {
        return perks.stream().filter(p -> p.level() <= guildLevel).toList();
    }

    public static double totalXpBonus(int guildLevel) {
        double sum = 0.0;
        for (GuildPerk p : perks) {
            if (p.level() <= guildLevel) sum += p.xpBonus();
        }
        return sum;
    }

    public static double totalBountyMarksBonus(int guildLevel) {
        double sum = 0.0;
        for (GuildPerk p : perks) {
            if (p.level() <= guildLevel) sum += p.bountyMarksBonus();
        }
        return sum;
    }

    public static int totalChestRows(int guildLevel) {
        int extra = 0;
        for (GuildPerk p : perks) {
            if (p.level() <= guildLevel) extra += p.extraChestRows();
        }
        return Math.min(GuildRules.MAX_CHEST_ROWS, GuildRules.BASE_CHEST_ROWS + extra);
    }

    public static boolean hasHallWaypoint(int guildLevel) {
        for (GuildPerk p : perks) {
            if (p.level() <= guildLevel && p.hallWaypoint()) return true;
        }
        return false;
    }
}
