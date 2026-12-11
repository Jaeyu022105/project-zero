package com.projectzero.guilds;

import java.util.EnumSet;
import java.util.Locale;

/**
 * Member ranks within a player guild, ordered from highest authority to lowest (§23d).
 */
public enum GuildRank {
    GUILD_MASTER("Guild Master", 4),
    VICE_MASTER("Vice-Master", 3),
    OFFICER("Officer", 2),
    MEMBER("Member", 1),
    RECRUIT("Recruit", 0);

    private final String displayName;
    private final int power;

    GuildRank(String displayName, int power) {
        this.displayName = displayName;
        this.power = power;
    }

    public String displayName() {
        return displayName;
    }

    public int power() {
        return power;
    }

    public boolean outranks(GuildRank other) {
        return this.power > other.power;
    }

    public EnumSet<GuildPermission> defaultPermissions() {
        return switch (this) {
            case GUILD_MASTER, VICE_MASTER -> EnumSet.allOf(GuildPermission.class);
            case OFFICER -> EnumSet.of(
                    GuildPermission.INVITE,
                    GuildPermission.KICK,
                    GuildPermission.USE_BANK,
                    GuildPermission.CLAIM_GATES
            );
            case MEMBER -> EnumSet.of(GuildPermission.USE_BANK);
            case RECRUIT -> EnumSet.noneOf(GuildPermission.class);
        };
    }

    public static GuildRank byName(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String norm = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        if ("MASTER".equals(norm)) return GUILD_MASTER;
        if ("VICE".equals(norm)) return VICE_MASTER;
        for (GuildRank r : values()) {
            if (r.name().equals(norm)) return r;
        }
        return null;
    }
}
