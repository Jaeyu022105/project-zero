package com.projectzero.sect;

import com.projectzero.ProjectZero;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Hanging Mist Sect ranks (DESIGN-DOCUMENT.md §22c).
 * {@link #ELDERS_CHOSEN} is locked out of normal promotion until the Ape King task.
 */
public enum SectRank {
    OUTSIDER("outsider", 0, null),
    VISITOR("visitor", 0, null),
    OUTER_DISCIPLE("outer", SectRules.STANDING_OUTER, ProjectZero.id("sect_outer")),
    INNER_DISCIPLE("inner", SectRules.STANDING_INNER, ProjectZero.id("sect_inner")),
    CORE_DISCIPLE("core", SectRules.STANDING_CORE, ProjectZero.id("sect_core")),
    ELDERS_CHOSEN("chosen", SectRules.STANDING_CHOSEN, ProjectZero.id("sect_chosen"));

    private final String id;
    private final int standingRequired;
    private final @Nullable ResourceLocation titleId;

    SectRank(String id, int standingRequired, @Nullable ResourceLocation titleId) {
        this.id = id;
        this.standingRequired = standingRequired;
        this.titleId = titleId;
    }

    public String id() {
        return id;
    }

    public int standingRequired() {
        return standingRequired;
    }

    public @Nullable ResourceLocation titleId() {
        return titleId;
    }

    public String displayKey() {
        return "sect.projectzero.rank." + id;
    }

    public boolean atLeast(SectRank required) {
        return this.ordinal() >= required.ordinal();
    }

    public static SectRank byOrdinal(int ord) {
        SectRank[] all = values();
        return ord >= 0 && ord < all.length ? all[ord] : OUTSIDER;
    }

    public static @Nullable SectRank byName(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String lower = raw.toLowerCase(Locale.ROOT);
        for (SectRank r : values()) {
            if (r.id.equals(lower) || r.name().equalsIgnoreCase(lower)) return r;
        }
        return null;
    }
}
