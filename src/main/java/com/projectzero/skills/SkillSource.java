package com.projectzero.skills;

import java.util.Locale;

public enum SkillSource {
    BASIC,
    JOB,
    MILESTONE,
    SKILLBOOK,
    SECT,
    /** Mage school spells: granted by catalysts, skillbooks and lessons (MAGIC-COMBAT-PLAN §6). */
    SCHOOL,
    /** Lent by a god for as long as the oath holds, or taken from one (DESIGN-DOCUMENT §36q). */
    PATRON;

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static SkillSource byName(String name) {
        for (SkillSource s : values()) {
            if (s.name().equalsIgnoreCase(name)) return s;
        }
        return null;
    }
}
