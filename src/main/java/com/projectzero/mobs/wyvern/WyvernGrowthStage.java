package com.projectzero.mobs.wyvern;

import java.util.Locale;

/**
 * Growth stages of a tamed Wyvern (DESIGN-DOCUMENT.md §23f).
 * Young and juvenile wyverns can be ridden on the ground with short glides; only adults fly.
 */
public enum WyvernGrowthStage {
    YOUNG(0, "young", 1.00F, 0.0, 0.0, 0.0, false),
    JUVENILE(1, "juvenile", 1.22F, 45.0, 3.5, 2.0, false),
    ADULT(2, "adult", 1.48F, 105.0, 7.5, 4.0, true);

    private final int index;
    private final String id;
    private final float scale;
    private final double bonusHealth;
    private final double bonusAttack;
    private final double bonusArmor;
    private final boolean canFly;

    WyvernGrowthStage(int index, String id, float scale,
                      double bonusHealth, double bonusAttack, double bonusArmor, boolean canFly) {
        this.index = index;
        this.id = id;
        this.scale = scale;
        this.bonusHealth = bonusHealth;
        this.bonusAttack = bonusAttack;
        this.bonusArmor = bonusArmor;
        this.canFly = canFly;
    }

    public int index() { return index; }
    public String id() { return id; }
    public float scale() { return scale; }
    public double bonusHealth() { return bonusHealth; }
    public double bonusAttack() { return bonusAttack; }
    public double bonusArmor() { return bonusArmor; }
    public boolean canFly() { return canFly; }

    public static WyvernGrowthStage byIndex(int index) {
        for (WyvernGrowthStage stage : values()) {
            if (stage.index == index) return stage;
        }
        return YOUNG;
    }

    public static WyvernGrowthStage fromGrowthTicks(int growthTicks) {
        if (growthTicks >= WyvernRules.GROWTH_ADULT_TICKS) return ADULT;
        if (growthTicks >= WyvernRules.GROWTH_JUVENILE_TICKS) return JUVENILE;
        return YOUNG;
    }

    public static WyvernGrowthStage byName(String raw) {
        String norm = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        for (WyvernGrowthStage stage : values()) {
            if (stage.id.equals(norm)) return stage;
        }
        return null;
    }
}
