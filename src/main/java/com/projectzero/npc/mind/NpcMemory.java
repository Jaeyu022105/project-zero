package com.projectzero.npc.mind;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * Short-term per-NPC memory list (max 8 entries, faded after 7 in-game days, oldest/weakest dropped first)
 * driving greeting moods, shop prices (±10% cap), and tavern gossip (DESIGN-DOCUMENT.md §26c).
 */
public final class NpcMemory {
    public enum MemoryType {
        PLAYER_HELPED("player_helped"),
        PLAYER_HURT("player_hurt"),
        PLAYER_STARED("player_stared"),
        GATE_NEAR("gate_near"),
        GATE_BREAK("gate_break"),
        NEIGHBOUR_LOST("neighbour_lost");

        private final String id;

        MemoryType(String id) {
            this.id = id;
        }

        public String id() { return id; }

        public static @Nullable MemoryType byId(String raw) {
            if (raw == null || raw.isBlank()) return null;
            String norm = raw.trim().toLowerCase(Locale.ROOT);
            for (MemoryType t : values()) {
                if (t.id.equals(norm) || t.name().equalsIgnoreCase(norm)) return t;
            }
            return null;
        }
    }

    public record Entry(
            MemoryType type,
            @Nullable UUID subject,
            long gameTime,
            float weight
    ) {
        public float effectiveStrength(long now) {
            long age = Math.max(0L, now - gameTime);
            if (age >= MindRules.MEMORY_FADE_TICKS) return 0.0F;
            float freshness = 1.0F - ((float) age / (float) MindRules.MEMORY_FADE_TICKS);
            return Math.max(0.01F, weight) * (0.25F + 0.75F * freshness);
        }
    }

    private final List<Entry> entries = new ArrayList<>();

    public List<Entry> entries() {
        return Collections.unmodifiableList(entries);
    }

    public void prune(long now) {
        entries.removeIf(e -> now - e.gameTime() > MindRules.MEMORY_FADE_TICKS);
    }

    public void remember(MemoryType type, @Nullable UUID subject, long now, float weight) {
        if (type == null) return;
        prune(now);

        float clampedWeight = Math.max(0.1F, Math.min(2.5F, weight));
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            if (e.type() == type && Objects.equals(e.subject(), subject)) {
                float merged = Math.min(2.5F, Math.max(e.weight(), clampedWeight) + 0.25F);
                entries.set(i, new Entry(type, subject, now, merged));
                return;
            }
        }

        if (entries.size() >= MindRules.MAX_MEMORIES) {
            int dropIdx = 0;
            float weakest = Float.MAX_VALUE;
            for (int i = 0; i < entries.size(); i++) {
                float str = entries.get(i).effectiveStrength(now);
                if (str < weakest) {
                    weakest = str;
                    dropIdx = i;
                }
            }
            entries.remove(dropIdx);
        }
        entries.add(new Entry(type, subject, now, clampedWeight));
    }

    public boolean hasRecent(MemoryType type, @Nullable UUID subject, long now) {
        prune(now);
        for (Entry e : entries) {
            if (e.type() == type && (subject == null || Objects.equals(e.subject(), subject))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Net sentiment toward a specific player in roughly {@code [-1.5, +1.5]}:
     * positive for {@code PLAYER_HELPED}, negative for {@code PLAYER_HURT} and slightly negative for {@code PLAYER_STARED}.
     */
    public float playerSentiment(UUID playerId, long now) {
        prune(now);
        float score = 0.0F;
        for (Entry e : entries) {
            if (!Objects.equals(e.subject(), playerId)) continue;
            float str = e.effectiveStrength(now);
            switch (e.type()) {
                case PLAYER_HELPED -> score += str;
                case PLAYER_HURT -> score -= str * 1.4F;
                case PLAYER_STARED -> score -= str * 0.25F;
                default -> {}
            }
        }
        return Math.max(-1.5F, Math.min(1.5F, score));
    }

    /** Returns the strongest active memory (preferring town events or memories involving {@code playerId}). */
    public @Nullable Entry strongestForGossip(UUID playerId, long now) {
        prune(now);
        Entry best = null;
        float bestVal = 0.0F;
        for (Entry e : entries) {
            if (e.subject() != null && !e.subject().equals(playerId)) continue;
            float v = e.effectiveStrength(now);
            if (v > bestVal) {
                bestVal = v;
                best = e;
            }
        }
        return best;
    }

    public CompoundTag save() {
        CompoundTag out = new CompoundTag();
        ListTag list = new ListTag();
        for (Entry e : entries) {
            CompoundTag ct = new CompoundTag();
            ct.putString("Type", e.type().id());
            if (e.subject() != null) {
                ct.putUUID("Subject", e.subject());
            }
            ct.putLong("Time", e.gameTime());
            ct.putFloat("Weight", e.weight());
            list.add(ct);
        }
        out.put("List", list);
        return out;
    }

    public static NpcMemory load(CompoundTag tag) {
        NpcMemory mem = new NpcMemory();
        if (tag == null || !tag.contains("List", Tag.TAG_LIST)) return mem;
        ListTag list = tag.getList("List", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size() && mem.entries.size() < MindRules.MAX_MEMORIES; i++) {
            CompoundTag ct = list.getCompound(i);
            MemoryType type = MemoryType.byId(ct.getString("Type"));
            if (type == null) continue;
            UUID subj = ct.hasUUID("Subject") ? ct.getUUID("Subject") : null;
            mem.entries.add(new Entry(type, subj, ct.getLong("Time"), Math.max(0.1F, ct.getFloat("Weight"))));
        }
        return mem;
    }
}
