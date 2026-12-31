package com.projectzero.client;

import com.projectzero.grandmaster.GrandmasterRules;
import com.projectzero.peoples.FolkRules;

/** Client-side mirror of the local player's Grandmaster Path & 6th stat (§22i, §51). */
public final class ClientGrandmasterCache {
    private ClientGrandmasterCache() {}

    private static String activePathId = "";
    private static int currentStep = 0;
    private static String masteredPathId = "";
    private static int specialStatValue = 0;
    private static int morningsDone = 0;

    public static void update(String activePath, int step, String masteredPath, int statValue, int mornings) {
        activePathId = activePath != null ? activePath : "";
        currentStep = step;
        masteredPathId = masteredPath != null ? masteredPath : "";
        specialStatValue = Math.max(0, statValue);
        morningsDone = Math.max(0, mornings);
    }

    public static void clear() {
        activePathId = "";
        currentStep = 0;
        masteredPathId = "";
        specialStatValue = 0;
        morningsDone = 0;
    }

    public static String activePathId() { return activePathId; }
    public static int currentStep() { return currentStep; }
    public static String masteredPathId() { return masteredPathId; }
    public static int specialStatValue() { return specialStatValue; }
    public static int morningsDone() { return morningsDone; }

    public static boolean hasSpecialStat() {
        return !masteredPathId.isEmpty() && specialStatValue > 0;
    }

    /** Which sixth stat the mastered path gives; names its text and its icon. */
    public static String specialStatId() { return GrandmasterRules.statOf(masteredPathId); }

    /** What the sixth stat gives now, in whole percents, in the order its description names them. */
    public static Object[] specialStatPercents() {
        int v = specialStatValue;
        return switch (specialStatId()) {
            case "spirit_affinity" -> new Object[]{percent(v * FolkRules.SPIRIT_MAGIC)};
            case "anvil_heart" -> new Object[]{percent(v * FolkRules.HEART_DAMAGE), percent(Math.min(FolkRules.HEART_GUARD_MAX, v * FolkRules.HEART_GUARD))};
            default -> new Object[]{percent(v * GrandmasterRules.UNARMED_STAFF_DAMAGE_PER_POINT), percent(v * GrandmasterRules.POISE_DAMAGE_PER_POINT),
                    percent(v * GrandmasterRules.SECT_TECHNIQUE_STRENGTH_PER_POINT)};
        };
    }

    private static long percent(double part) { return Math.round(part * 100); }

    public static boolean holdsMartialSum() {
        return GrandmasterRules.PATH_HANGING_MIST.equals(masteredPathId) && specialStatValue > 0;
    }
}
