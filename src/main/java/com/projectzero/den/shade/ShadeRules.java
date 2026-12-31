package com.projectzero.den.shade;

import com.projectzero.gates.GateRank;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Every number of the Umbral Monarch's host (DESIGN-DOCUMENT §9g). */
public final class ShadeRules {
    private ShadeRules() {}

    // ---- the body
    /** How often the same body can be called before it is ash. */
    public static final int TRIES = 3;
    public static final int CORPSE_TICKS = 3 * 60 * 20;
    /** A body stays only when a Monarch was this close to the kill. */
    public static final double CORPSE_MONARCH_RANGE = 48;
    public static final double ROUSE_RANGE = 9;
    /** From the word to the answer. */
    public static final int ROUSE_TICKS = 50;
    private static final double[] BASE_CHANCE = {0.60, 0.55, 0.50, 0.40, 0.30, 0.20};
    private static final double PER_LEVEL = 0.01, LEVEL_SWING = 0.15, PER_INTELLIGENCE = 0.0005, INTELLIGENCE_CAP = 0.05;
    public static final double MIN_CHANCE = 0.05, MAX_CHANCE = 0.90;

    // ---- the host
    public static final int HOST_CAP = 20;
    /** Ordinary monsters in the host, beside the bosses. */
    public static final int SOLDIER_CAP = 30;
    /** A soldier is only a little smaller than it was. */
    public static final double SOLDIER_SIZE = 0.92;
    public static final int SOLDIER_REST_TICKS = 60 * 20;
    /** An ordinary body answers more readily, and is gone sooner. */
    public static final double SOLDIER_CHANCE_BONUS = 0.15;
    public static final int SOLDIER_CORPSE_TICKS = 60 * 20;
    /** Bodies of ordinary monsters lying about at once near the Monarch; the oldest crumbles first. */
    public static final int SOLDIER_CORPSES = 16;
    /** A shade that fell rests this long. */
    public static final int REST_TICKS = 3 * 60 * 20;
    /** From nearly nothing to whole again while dismissed. */
    public static final int MEND_TICKS = 2 * 60 * 20;
    public static final double FOLLOW_START = 6, FOLLOW_TELEPORT = 26, SEEK_RANGE = 16;
    /** Kills of the same boss raised twice are worth this many ordinary kills to the shade that already serves. */
    public static final int KILLS_FROM_TWIN = 25;

    /** One in this many trials of a Gravewarden, by rank, in percent. Doubled for one who already advanced. */
    private static final double[] AWAKENING_PERCENT = {1, 2, 3, 5, 8, 12};
    /** Real days without the holder before the authority is free again. */
    public static final int OFFLINE_DAYS = 30;

    // ---- the authorities (§24c)
    /** A Monarch's own class and one more. */
    public static final int MOST_AUTHORITIES = 2;
    /** An heir stands before the Monarch, and has this level. */
    public static final double HEIR_RANGE = 16;
    public static final int HEIR_LEVEL = 40;
    /** How long an heir or a challenged Monarch can think about it. */
    public static final int ASK_TICKS = 30 * 20;

    public enum Grade {
        THRALL("thrall", 0, 0.55, ChatFormatting.GRAY),
        VANGUARD("vanguard", 20, 0.60, ChatFormatting.BLUE),
        CHAMPION("champion", 60, 0.65, ChatFormatting.DARK_PURPLE),
        WARLORD("warlord", 150, 0.72, ChatFormatting.LIGHT_PURPLE);

        private final String key;
        /** Kills in all to reach this grade. */
        public final int kills;
        /** Size next to the living boss; the host has to fit through the passages with its Monarch. */
        public final double size;
        public final ChatFormatting color;

        Grade(String key, int kills, double size, ChatFormatting color) {
            this.key = key;
            this.kills = kills;
            this.size = size;
            this.color = color;
        }

        public double healthShare() { return 0.40 + 0.10 * ordinal(); }
        public double attackShare() { return 0.45 + 0.10 * ordinal(); }
        /** From champion on, a shade also knows what its living self only did when it was losing. */
        public int phase() { return ordinal() >= CHAMPION.ordinal() ? 2 : 1; }
        public Component title() { return Component.translatable("shade.projectzero.grade." + key).withStyle(color); }
        public Grade next() { return values()[Math.min(values().length - 1, ordinal() + 1)]; }
        public static Grade of(int i) { return values()[Mth.clamp(i, 0, values().length - 1)]; }
    }

    public static Grade startGrade(GateRank rank) {
        return rank.ordinal() >= GateRank.A.ordinal() ? Grade.CHAMPION : rank.ordinal() >= GateRank.C.ordinal() ? Grade.VANGUARD : Grade.THRALL;
    }

    /** How likely one call is to be answered. */
    public static double chance(GateRank rank, int bossLevel, int playerLevel, int intelligence) {
        double c = BASE_CHANCE[rank.ordinal()] + Mth.clamp((playerLevel - bossLevel) * PER_LEVEL, -LEVEL_SWING, LEVEL_SWING)
                + Math.min(INTELLIGENCE_CAP, intelligence * PER_INTELLIGENCE);
        return Mth.clamp(c, MIN_CHANCE, MAX_CHANCE);
    }

    public static double awakeningChance(GateRank rank, boolean advanced) {
        return AWAKENING_PERCENT[rank.ordinal()] / 100.0 * (advanced ? 2 : 1);
    }

    /** Ordinary shades at once: 3 at first, one more every 15 levels. */
    public static int soldiersAtOnce(int playerLevel) { return Math.min(10, 3 + playerLevel / 15); }

    /** How many raised bosses can stand beside their Monarch at once. */
    public static int outAtOnce(int playerLevel) {
        return playerLevel >= 90 ? 3 : playerLevel >= 60 ? 2 : 1;
    }
}
