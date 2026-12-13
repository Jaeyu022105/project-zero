package com.projectzero.combat.stamina;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

/**
 * Persistent player stamina state stored under {@code projectzero:stamina} in player persistent NBT.
 */
public final class PlayerStamina {
    public static final String NBT_KEY = "projectzero:stamina";

    private float current = StaminaRules.BASE_MAX;
    private float max = StaminaRules.BASE_MAX;
    private boolean exhausted;
    private long lastSpendTick = -1000L;

    public float current() { return current; }
    public float max() { return max; }
    public boolean exhausted() { return exhausted; }
    public long lastSpendTick() { return lastSpendTick; }

    public void setMax(float newMax) {
        this.max = Math.max(StaminaRules.BASE_MAX, newMax);
        this.current = Mth.clamp(this.current, 0.0F, this.max);
    }

    public void setCurrent(float value) {
        this.current = Mth.clamp(value, 0.0F, this.max);
    }

    public void setExhausted(boolean exhausted) {
        this.exhausted = exhausted;
    }

    public void setLastSpendTick(long tick) {
        this.lastSpendTick = tick;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("current", current);
        tag.putFloat("max", max);
        tag.putBoolean("exhausted", exhausted);
        return tag;
    }

    public static PlayerStamina load(CompoundTag tag) {
        PlayerStamina s = new PlayerStamina();
        if (tag.contains("max")) {
            s.max = Math.max(StaminaRules.BASE_MAX, tag.getFloat("max"));
        }
        if (tag.contains("current")) {
            s.current = Mth.clamp(tag.getFloat("current"), 0.0F, s.max);
        } else {
            s.current = s.max;
        }
        s.exhausted = tag.getBoolean("exhausted");
        return s;
    }
}
