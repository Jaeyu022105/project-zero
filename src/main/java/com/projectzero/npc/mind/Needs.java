package com.projectzero.npc.mind;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

import java.util.Locale;
import java.util.Random;
import java.util.UUID;

/**
 * Dynamic NPC needs ({@code hunger}, {@code rest}, {@code company}, each {@code 0..100})
 * that decay by game time and refill while eating, sleeping, or socialising (DESIGN-DOCUMENT.md §26c).
 */
public final class Needs {
    private float hunger;
    private float rest;
    private float company;
    private long lastGameTime;

    public Needs(float hunger, float rest, float company, long lastGameTime) {
        this.hunger = clamp(hunger);
        this.rest = clamp(rest);
        this.company = clamp(company);
        this.lastGameTime = lastGameTime;
    }

    public static Needs initial(UUID uuid, long gameTime) {
        Random rng = new Random(uuid.getMostSignificantBits() ^ (uuid.getLeastSignificantBits() * 17L));
        return new Needs(
                72.0F + rng.nextFloat() * 23.0F,
                74.0F + rng.nextFloat() * 22.0F,
                65.0F + rng.nextFloat() * 25.0F,
                gameTime
        );
    }

    public float hunger() { return hunger; }
    public float rest() { return rest; }
    public float company() { return company; }
    public long lastGameTime() { return lastGameTime; }

    public void setHunger(float v) { this.hunger = clamp(v); }
    public void setRest(float v) { this.rest = clamp(v); }
    public void setCompany(float v) { this.company = clamp(v); }

    public void addHunger(float delta) { this.hunger = clamp(this.hunger + delta); }
    public void addRest(float delta) { this.rest = clamp(this.rest + delta); }
    public void addCompany(float delta) { this.company = clamp(this.company + delta); }

    /**
     * Advances needs smoothly by elapsed game ticks since the previous update.
     * Caps huge offline/unloaded jumps to 1 in-game day so reloaded NPCs don't all hit zero at once.
     */
    public void advance(long nowGameTime, Personality personality, boolean eating, boolean sleeping, boolean chatting) {
        if (lastGameTime <= 0L || nowGameTime <= lastGameTime) {
            lastGameTime = nowGameTime;
            return;
        }
        long dt = Math.min(24000L, nowGameTime - lastGameTime);
        lastGameTime = nowGameTime;

        if (eating) {
            hunger = clamp(hunger + dt * MindRules.EAT_REFILL_PER_TICK);
        } else {
            // Slower hunger drain while asleep.
            float mult = sleeping ? 0.35F : 1.0F;
            hunger = clamp(hunger - dt * MindRules.HUNGER_DECAY_PER_TICK * mult);
        }

        if (sleeping) {
            rest = clamp(rest + dt * MindRules.SLEEP_REFILL_PER_TICK);
        } else {
            rest = clamp(rest - dt * MindRules.REST_DECAY_PER_TICK);
        }

        if (chatting) {
            company = clamp(company + dt * MindRules.CHAT_REFILL_PER_TICK);
        } else if (!sleeping) {
            float warmthScale = 1.0F + personality.warmth() * MindRules.COMPANY_WARMTH_SCALE;
            company = clamp(company - dt * MindRules.COMPANY_DECAY_BASE_PER_TICK * warmthScale);
        }
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("Hunger", hunger);
        tag.putFloat("Rest", rest);
        tag.putFloat("Company", company);
        tag.putLong("LastTick", lastGameTime);
        return tag;
    }

    public static Needs load(CompoundTag tag, UUID fallbackUuid, long nowGameTime) {
        if (tag == null || !tag.contains("Hunger")) {
            return initial(fallbackUuid, nowGameTime);
        }
        return new Needs(
                tag.getFloat("Hunger"),
                tag.getFloat("Rest"),
                tag.getFloat("Company"),
                tag.contains("LastTick") ? tag.getLong("LastTick") : nowGameTime
        );
    }

    public String summary() {
        return String.format(Locale.ROOT, "hunger=%.1f rest=%.1f company=%.1f", hunger, rest, company);
    }

    private static float clamp(float v) {
        return Mth.clamp(v, MindRules.NEED_MIN, MindRules.NEED_MAX);
    }
}
