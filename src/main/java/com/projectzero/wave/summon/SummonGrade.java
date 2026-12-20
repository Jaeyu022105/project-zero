package com.projectzero.wave.summon;

import net.minecraft.ChatFormatting;

/**
 * Summon grades, F (weakest) to S, and OFF_SCALE: the grade the System cannot measure. An Off-Scale summon
 * shows a false grade ("F?" or "S?") and an error until its second form, when the System reads it properly.
 * (Our own idea, inspired by the feel of graded summons in hunter manhwa; nothing copied.)
 */
public enum SummonGrade {
    F("F", ChatFormatting.GRAY, 10, 0.8),
    E("E", ChatFormatting.WHITE, 14, 0.9),
    D("D", ChatFormatting.GREEN, 18, 1.0),
    C("C", ChatFormatting.AQUA, 24, 1.15),
    B("B", ChatFormatting.BLUE, 32, 1.35),
    A("A", ChatFormatting.LIGHT_PURPLE, 42, 1.6),
    S("S", ChatFormatting.GOLD, 55, 1.9),
    OFF_SCALE("Off-Scale", ChatFormatting.DARK_PURPLE, 0, 2.4);

    public final String label;
    public final ChatFormatting color;
    /** Mana to call a summon of this grade (Off-Scale uses its shown grade's cost). */
    public final int manaCost;
    /** Stat multiplier at full form. */
    public final double power;

    SummonGrade(String label, ChatFormatting color, int manaCost, double power) {
        this.label = label;
        this.color = color;
        this.manaCost = manaCost;
        this.power = power;
    }
}
