package com.projectzero.sect;

import net.minecraft.nbt.CompoundTag;

/**
 * Per-player persistent Hanging Mist Sect progression saved under {@code projectzero:sect}.
 * Survives death, relog, and job rerolls.
 */
public final class SectData {
    private SectRank rank = SectRank.OUTSIDER;
    private long lastChoreDay = -1L;
    private long trialCooldownUntil = 0L;

    public SectRank rank() {
        return rank;
    }

    public void setRank(SectRank rank) {
        this.rank = rank != null ? rank : SectRank.OUTSIDER;
    }

    public long lastChoreDay() {
        return lastChoreDay;
    }

    public void setLastChoreDay(long day) {
        this.lastChoreDay = day;
    }

    public long trialCooldownUntil() {
        return trialCooldownUntil;
    }

    public void setTrialCooldownUntil(long tick) {
        this.trialCooldownUntil = tick;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Rank", rank.id());
        tag.putLong("LastChoreDay", lastChoreDay);
        tag.putLong("TrialCooldownUntil", trialCooldownUntil);
        return tag;
    }

    public static SectData load(CompoundTag tag) {
        SectData data = new SectData();
        if (tag.contains("Rank")) {
            SectRank r = SectRank.byName(tag.getString("Rank"));
            if (r != null) data.rank = r;
        }
        if (tag.contains("LastChoreDay")) data.lastChoreDay = tag.getLong("LastChoreDay");
        if (tag.contains("TrialCooldownUntil")) data.trialCooldownUntil = tag.getLong("TrialCooldownUntil");
        return data;
    }
}
