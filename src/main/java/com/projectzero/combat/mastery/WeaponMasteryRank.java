package com.projectzero.combat.mastery;

/**
 * How well a player knows a kind of weapon (DESIGN-DOCUMENT.md §26a "mastery"). Each rank above Novice adds a
 * finisher to the weapon's light combo; Adepts also feint and slip, Masters fill an art gauge; ranks give no damage or stats. Practice is counted in ticks of landed
 * swings, so a slow greatsword and a quick dagger take the same time to learn.
 */
public enum WeaponMasteryRank {
    NOVICE("Novice", 0),
    ADEPT("Adept", 2_500),
    MASTER("Master", 15_000);

    public final String displayName;
    public final int practice;

    WeaponMasteryRank(String displayName, int practice) {
        this.displayName = displayName;
        this.practice = practice;
    }

    public static WeaponMasteryRank of(int practice) {
        return practice >= MASTER.practice ? MASTER : practice >= ADEPT.practice ? ADEPT : NOVICE;
    }

    /** Progress to the next rank, 0 to 100; 100 for a Master. */
    public static int percent(int practice) {
        WeaponMasteryRank rank = of(practice);
        if (rank == MASTER) return 100;
        int next = values()[rank.ordinal() + 1].practice;
        return (practice - rank.practice) * 100 / (next - rank.practice);
    }
}
