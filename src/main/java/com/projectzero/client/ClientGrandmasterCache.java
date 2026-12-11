package com.projectzero.client;

import com.projectzero.grandmaster.GrandmasterRules;

/** Client-side mirror of the local player's Grandmaster Path & 6th stat (Martial Sum, §22i). */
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

    public static boolean holdsMartialSum() {
        return GrandmasterRules.PATH_HANGING_MIST.equals(masteredPathId) && specialStatValue > 0;
    }
}
