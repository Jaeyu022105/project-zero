package com.projectzero.magic.tower;

import com.projectzero.ProjectZero;
import com.projectzero.magic.armor.MageSet;
import net.minecraft.resources.ResourceLocation;

/** Who a mage of the Azure Spire is (MAGIC-COMBAT-PLAN §10c). Ordinal is synced; append only. */
public enum SpireRole {
    /** Runs the Circle Trials, sets the element specialty and keeps the tower's standing ledger. */
    EXAMINER("examiner", MageSet.ARCANE, true),
    /** Sells robes, stitches and the Runeloom. */
    TAILOR("tailor", MageSet.APPRENTICE, false),
    /** Spell lessons, ultimates, the magic store and daily commissions. */
    ARCHIVIST("archivist", MageSet.GEOMANCY, false),
    /** An NPC candidate who fights beside the player in the team stage. */
    CANDIDATE("candidate", MageSet.APPRENTICE, false),
    /** A mana-less copy of the examiner for the reading test. */
    DOUBLE("double", MageSet.ARCANE, true);

    public final String id;
    public final MageSet robes;
    public final boolean staff;

    SpireRole(String id, MageSet robes, boolean staff) {
        this.id = id;
        this.robes = robes;
        this.staff = staff;
    }

    public static SpireRole byOrdinal(int i) {
        SpireRole[] v = values();
        return i >= 0 && i < v.length ? v[i] : TAILOR;
    }

    public static SpireRole byId(String id) {
        for (SpireRole r : values()) if (r.id.equals(id)) return r;
        return null;
    }

    public String titleKey() {
        return "entity.projectzero.spire_mage." + id;
    }

    /** The double wears the examiner's face. */
    public ResourceLocation texture() {
        return ProjectZero.id("textures/entity/spire/" + (this == DOUBLE ? EXAMINER.id : id) + ".png");
    }
}
