package com.projectzero.grandmaster;

import net.minecraft.nbt.CompoundTag;

/**
 * Per-player persistent Grandmaster Path progress and sixth-stat record saved under
 * {@code projectzero:grandmaster}. Survives death, relog, and job rerolls (DESIGN-DOCUMENT.md §22i).
 */
public final class PlayerGrandmaster {
    private String activePathId = "";
    private int currentStep = 0; // 0 = not started, 1..4 = active step, 5 = mastered
    private long stepCooldownUntil = 0L;
    private long switchCooldownUntil = 0L;
    private int morningsDone = 0;
    private long lastMorningDay = -1L;

    private String masteredPathId = "";
    private int specialStatValue = 0;
    private int statXp = 0;
    private int dailyXpEarned = 0;
    private long lastXpDay = -1L;

    public String activePathId() { return activePathId; }
    public int currentStep() { return currentStep; }
    public long stepCooldownUntil() { return stepCooldownUntil; }
    public long switchCooldownUntil() { return switchCooldownUntil; }
    public int morningsDone() { return morningsDone; }
    public long lastMorningDay() { return lastMorningDay; }
    public String masteredPathId() { return masteredPathId; }
    public int specialStatValue() { return specialStatValue; }
    public int statXp() { return statXp; }
    public int dailyXpEarned() { return dailyXpEarned; }
    public long lastXpDay() { return lastXpDay; }

    public boolean hasActivePath() { return !activePathId.isEmpty(); }
    public boolean hasMasteredPath() { return !masteredPathId.isEmpty() && specialStatValue > 0; }
    public boolean holdsMartialSum() {
        return GrandmasterRules.PATH_HANGING_MIST.equals(masteredPathId) && specialStatValue > 0;
    }

    public void setActivePathId(String id) { this.activePathId = id != null ? id : ""; }
    public void setCurrentStep(int step) { this.currentStep = Math.max(0, step); }
    public void setStepCooldownUntil(long tick) { this.stepCooldownUntil = Math.max(0L, tick); }
    public void setSwitchCooldownUntil(long tick) { this.switchCooldownUntil = Math.max(0L, tick); }
    public void setMorningsDone(int n) { this.morningsDone = Math.max(0, n); }
    public void setLastMorningDay(long day) { this.lastMorningDay = day; }
    public void setMasteredPathId(String id) { this.masteredPathId = id != null ? id : ""; }
    public void setSpecialStatValue(int val) { this.specialStatValue = Math.max(0, Math.min(GrandmasterRules.STAT_MAX, val)); }
    public void setStatXp(int xp) { this.statXp = Math.max(0, xp); }
    public void setDailyXpEarned(int xp) { this.dailyXpEarned = Math.max(0, xp); }
    public void setLastXpDay(long day) { this.lastXpDay = day; }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("ActivePath", activePathId);
        t.putInt("Step", currentStep);
        t.putLong("StepCd", stepCooldownUntil);
        t.putLong("SwitchCd", switchCooldownUntil);
        t.putInt("Mornings", morningsDone);
        t.putLong("LastMorningDay", lastMorningDay);
        t.putString("MasteredPath", masteredPathId);
        t.putInt("StatVal", specialStatValue);
        t.putInt("StatXp", statXp);
        t.putInt("DailyXp", dailyXpEarned);
        t.putLong("LastXpDay", lastXpDay);
        return t;
    }

    public static PlayerGrandmaster load(CompoundTag t) {
        PlayerGrandmaster d = new PlayerGrandmaster();
        if (t.contains("ActivePath")) d.activePathId = t.getString("ActivePath");
        if (t.contains("Step")) d.currentStep = t.getInt("Step");
        if (t.contains("StepCd")) d.stepCooldownUntil = t.getLong("StepCd");
        if (t.contains("SwitchCd")) d.switchCooldownUntil = t.getLong("SwitchCd");
        if (t.contains("Mornings")) d.morningsDone = t.getInt("Mornings");
        if (t.contains("LastMorningDay")) d.lastMorningDay = t.getLong("LastMorningDay");
        if (t.contains("MasteredPath")) d.masteredPathId = t.getString("MasteredPath");
        if (t.contains("StatVal")) d.specialStatValue = t.getInt("StatVal");
        if (t.contains("StatXp")) d.statXp = t.getInt("StatXp");
        if (t.contains("DailyXp")) d.dailyXpEarned = t.getInt("DailyXp");
        if (t.contains("LastXpDay")) d.lastXpDay = t.getLong("LastXpDay");
        return d;
    }
}
