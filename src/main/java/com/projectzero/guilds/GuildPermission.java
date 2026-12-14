package com.projectzero.guilds;

import java.util.Locale;

/**
 * Per-rank editable guild permissions (§23d).
 */
public enum GuildPermission {
    INVITE("Invite"),
    KICK("Kick"),
    PROMOTE("Promote"),
    USE_BANK("Use Bank & Chest"),
    WITHDRAW_BANK("Withdraw Marks"),
    CLAIM_GATES("Claim Gates"),
    MANAGE_RECRUITING("Manage Recruiting");

    private final String displayName;

    GuildPermission(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public static GuildPermission byName(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String norm = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        for (GuildPermission p : values()) {
            if (p.name().equals(norm)) return p;
        }
        return null;
    }
}
