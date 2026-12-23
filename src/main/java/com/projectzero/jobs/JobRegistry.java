package com.projectzero.jobs;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.projectzero.ProjectZero;
import com.projectzero.leveling.Stat;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * All base jobs and advanced forms, loaded from {@code data/<ns>/jobs/*.json}.
 * Only base jobs (those without {@code "advanced_from"}) participate in random rolls.
 */
public final class JobRegistry extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new Gson();
    public static final JobRegistry INSTANCE = new JobRegistry();

    private Map<ResourceLocation, Job> jobs = Map.of();
    private Map<JobRarity, List<Job>> byRarity = Map.of();
    private Map<ResourceLocation, Job> advancedByBase = Map.of();

    private JobRegistry() {
        super(GSON, "jobs");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, Job> loaded = new TreeMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> e : files.entrySet()) {
            ResourceLocation id = e.getKey();
            try {
                loaded.put(id, parse(id, GsonHelper.convertToJsonObject(e.getValue(), "job")));
            } catch (RuntimeException ex) {
                ProjectZero.LOGGER.error("Skipping job {}: {}", id, ex.getMessage());
            }
        }

        Map<ResourceLocation, Job> advMap = new HashMap<>();
        for (Job job : loaded.values()) {
            job.advancedFrom().ifPresent(baseId -> {
                if (!loaded.containsKey(baseId)) {
                    ProjectZero.LOGGER.warn("Advanced job {} references unknown base job {}", job.id(), baseId);
                } else if (!job.monarch()) {
                    advMap.put(baseId, job);
                }
            });
            job.advancesTo().ifPresent(targetId -> {
                Job target = loaded.get(targetId);
                if (target != null) {
                    advMap.putIfAbsent(job.id(), target);
                } else {
                    ProjectZero.LOGGER.warn("Job {} advances_to unknown job {}", job.id(), targetId);
                }
            });
        }

        Map<JobRarity, List<Job>> grouped = new EnumMap<>(JobRarity.class);
        for (Job job : loaded.values()) {
            if (job.isAdvanced()) continue; // Advanced forms are never rolled as base jobs
            grouped.computeIfAbsent(job.rarity(), r -> new ArrayList<>()).add(job);
        }

        jobs = loaded;
        byRarity = grouped;
        advancedByBase = advMap;
        ProjectZero.LOGGER.info("Loaded {} jobs ({} advanced forms)", loaded.size(), advMap.size());
    }

    private static Job parse(ResourceLocation id, JsonObject json) {
        if (json.has("id")) {
            ResourceLocation declared = ResourceLocation.tryParse(GsonHelper.getAsString(json, "id"));
            if (!id.equals(declared)) {
                ProjectZero.LOGGER.warn("Job file {} declares id {}; using the file name", id, declared);
            }
        }
        String rarityName = GsonHelper.getAsString(json, "rarity");
        JobRarity rarity = JobRarity.byName(rarityName);
        if (rarity == null) throw new JsonParseException("unknown rarity '" + rarityName + "'");
        boolean noCeiling = GsonHelper.getAsBoolean(json, "no_ceiling", false);
        boolean companions = GsonHelper.getAsBoolean(json, "companions", false);

        Map<Stat, Integer> bonuses = new EnumMap<>(Stat.class);
        if (json.has("stat_bonuses") && json.get("stat_bonuses").isJsonObject()) {
            JsonObject sb = json.getAsJsonObject("stat_bonuses");
            for (Stat s : Stat.values()) {
                if (sb.has(s.key())) {
                    bonuses.put(s, GsonHelper.getAsInt(sb, s.key()));
                }
            }
        }
        return new Job(id, rarity, optionalId(json, "upgradesTo"), optionalId(json, "trial"),
                noCeiling, companions, optionalId(json, "advanced_from"), optionalId(json, "advances_to"), bonuses,
                GsonHelper.getAsBoolean(json, "monarch", false));
    }

    private static Optional<ResourceLocation> optionalId(JsonObject json, String field) {
        if (!json.has(field)) return Optional.empty();
        String raw = GsonHelper.getAsString(json, field);
        ResourceLocation id = ResourceLocation.tryParse(raw);
        if (id == null) throw new JsonParseException("bad id in '" + field + "': " + raw);
        return Optional.of(id);
    }

    public static @Nullable Job get(ResourceLocation id) {
        return id == null ? null : INSTANCE.jobs.get(id);
    }

    public static Collection<Job> all() {
        return INSTANCE.jobs.values();
    }

    public static Collection<Job> baseJobs() {
        List<Job> out = new ArrayList<>();
        for (Job j : INSTANCE.jobs.values()) {
            if (!j.isAdvanced()) out.add(j);
        }
        return out;
    }

    /** Returns the advanced form for {@code baseJobId}, or null if none is defined. */
    public static @Nullable Job advancedFormOf(@Nullable ResourceLocation baseJobId) {
        return baseJobId == null ? null : INSTANCE.advancedByBase.get(baseJobId);
    }

    public static @Nullable Job random(RandomSource random, @Nullable ResourceLocation exclude) {
        return random(random, exclude, JobRules.weightsForShardTier(0));
    }

    public static @Nullable Job random(RandomSource random, @Nullable ResourceLocation exclude,
                                       Map<JobRarity, Integer> weights) {
        Map<JobRarity, List<Job>> pool = new EnumMap<>(JobRarity.class);
        for (Map.Entry<JobRarity, List<Job>> e : INSTANCE.byRarity.entrySet()) {
            int w = weights.getOrDefault(e.getKey(), e.getKey().weight());
            if (w <= 0) continue;
            List<Job> candidates = e.getValue().stream().filter(j -> !j.id().equals(exclude)).toList();
            if (!candidates.isEmpty()) pool.put(e.getKey(), candidates);
        }
        if (pool.isEmpty()) {
            return exclude == null ? null : get(exclude);
        }

        int total = pool.keySet().stream().mapToInt(r -> weights.getOrDefault(r, r.weight())).sum();
        int roll = random.nextInt(total);
        for (Map.Entry<JobRarity, List<Job>> e : pool.entrySet()) {
            roll -= weights.getOrDefault(e.getKey(), e.getKey().weight());
            if (roll < 0) {
                List<Job> list = e.getValue();
                return list.get(random.nextInt(list.size()));
            }
        }
        throw new IllegalStateException("unreachable: weights summed to " + total);
    }
}
