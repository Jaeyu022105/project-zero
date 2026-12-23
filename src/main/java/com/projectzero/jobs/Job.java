package com.projectzero.jobs;

import com.projectzero.leveling.Stat;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.Optional;

/**
 * One job or advanced form, loaded from {@code data/<namespace>/jobs/<name>.json}.
 *
 * @param upgradesTo   legacy optional upgrade pointer
 * @param trial        optional trial id
 * @param advancedFrom if present, this JSON defines an advanced form of that base job (§5)
 * @param advancesTo   optional forward pointer from a base job to its advanced form
 * @param statBonuses  flat stat bonuses granted while this job/advanced form is active
 * @param monarch      held by one player per server and only reached by a re-awakening, never by ordinary advancement
 */
public record Job(ResourceLocation id, JobRarity rarity,
                  Optional<ResourceLocation> upgradesTo, Optional<ResourceLocation> trial,
                  boolean noCeiling, boolean companions,
                  Optional<ResourceLocation> advancedFrom, Optional<ResourceLocation> advancesTo,
                  Map<Stat, Integer> statBonuses, boolean monarch) {

    public Job {
        statBonuses = statBonuses == null ? Map.of() : Map.copyOf(statBonuses);
    }

    public Job(ResourceLocation id, JobRarity rarity,
               Optional<ResourceLocation> upgradesTo, Optional<ResourceLocation> trial) {
        this(id, rarity, upgradesTo, trial, false, false, Optional.empty(), Optional.empty(), Map.of(), false);
    }

    public Job(ResourceLocation id, JobRarity rarity,
               Optional<ResourceLocation> upgradesTo, Optional<ResourceLocation> trial, boolean noCeiling) {
        this(id, rarity, upgradesTo, trial, noCeiling, false, Optional.empty(), Optional.empty(), Map.of(), false);
    }

    public boolean isAdvanced() {
        return advancedFrom.isPresent();
    }

    public int statBonus(Stat stat) {
        return statBonuses.getOrDefault(stat, 0);
    }

    /** Lang key {@code job.<namespace>.<path>}, resolved on the client. */
    public static String translationKey(ResourceLocation id) {
        return Util.makeDescriptionId("job", id);
    }

    public static Component displayName(ResourceLocation id) {
        return Component.translatable(translationKey(id));
    }

    public Component displayName() {
        return displayName(id);
    }
}
