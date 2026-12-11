package com.projectzero.npc.anim;

import java.util.Locale;
import java.util.UUID;

/**
 * Seeded personality temperament per NPC, shaping which Life Moments they prefer, how long they linger,
 * and their animation tempo &amp; swing amplitude so two NPCs doing the same moment never look identical.
 */
public enum NpcTemperament {
    LIVELY("lively", 1.24F, 0.85F, 1.25F, 1.35F),
    CALM("calm", 0.90F, 1.15F, 0.85F, 0.95F),
    SHY("shy", 0.96F, 0.95F, 0.72F, 0.75F),
    GRUMPY("grumpy", 0.84F, 1.00F, 0.25F, 0.55F),
    DREAMY("dreamy", 0.76F, 1.35F, 0.50F, 1.10F),
    RESTLESS("restless", 1.18F, 0.72F, 1.15F, 1.20F);

    private final String id;
    /** Multiplier on keyframe playback speed. */
    private final float tempo;
    /** Multiplier on how long the NPC stays in a moment. */
    private final float durationScale;
    /** Multiplier on leg-swing / playful motion amplitude (grumpy barely swings at all). */
    private final float playfulness;
    /** Multiplier on head look-around &amp; flourish frequency. */
    private final float expressiveness;

    NpcTemperament(String id, float tempo, float durationScale, float playfulness, float expressiveness) {
        this.id = id;
        this.tempo = tempo;
        this.durationScale = durationScale;
        this.playfulness = playfulness;
        this.expressiveness = expressiveness;
    }

    public String id() { return id; }
    public float tempo() { return tempo; }
    public float durationScale() { return durationScale; }
    public float playfulness() { return playfulness; }
    public float expressiveness() { return expressiveness; }

    /** Deterministic temperament seeded from the NPC's UUID. */
    public static NpcTemperament fromUuid(UUID uuid) {
        NpcTemperament[] all = values();
        long mix = uuid.getMostSignificantBits() ^ (uuid.getLeastSignificantBits() * 31L);
        return all[Math.floorMod((int) (mix ^ (mix >>> 32)), all.length)];
    }

    public static NpcTemperament byId(String raw) {
        if (raw == null || raw.isBlank()) return CALM;
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        for (NpcTemperament t : values()) {
            if (t.id.equals(norm)) return t;
        }
        return CALM;
    }
}
