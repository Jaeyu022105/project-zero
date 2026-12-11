package com.projectzero.npc.dialogue;

import java.util.Locale;

/**
 * Optional emotional tone attached to a dialogue line so the speaking NPC chooses a matching
 * talk gesture set ({@code neutral}, {@code happy}, {@code worried}, {@code angry}).
 */
public enum DialogueMood {
    NEUTRAL("neutral"),
    HAPPY("happy"),
    WORRIED("worried"),
    ANGRY("angry");

    private final String id;

    DialogueMood(String id) {
        this.id = id;
    }

    public String id() { return id; }

    public static DialogueMood byId(String raw) {
        if (raw == null || raw.isBlank()) return NEUTRAL;
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        for (DialogueMood m : values()) {
            if (m.id.equals(norm)) return m;
        }
        return NEUTRAL;
    }

    public static DialogueMood byOrdinal(int ord) {
        DialogueMood[] all = values();
        return ord >= 0 && ord < all.length ? all[ord] : NEUTRAL;
    }
}
