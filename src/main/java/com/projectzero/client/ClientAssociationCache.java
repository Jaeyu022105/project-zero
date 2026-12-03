package com.projectzero.client;

public final class ClientAssociationCache {
    private static boolean registered, hasLicense;
    private static String rank = "E";
    private static String activeQuestId = "";
    private static int activeProgress = 0;
    private static int activeCount = 0;

    private ClientAssociationCache() {}

    public static void set(boolean r, boolean l, String k) {
        registered = r;
        hasLicense = l;
        rank = k;
    }

    public static void setActiveQuest(String questId, int progress, int count) {
        activeQuestId = questId == null ? "" : questId;
        activeProgress = Math.max(0, progress);
        activeCount = Math.max(0, count);
    }

    public static boolean registered() { return registered; }
    public static boolean hasLicense() { return hasLicense; }
    public static String rank() { return rank; }
    public static String activeQuestId() { return activeQuestId; }
    public static int activeProgress() { return activeProgress; }
    public static int activeCount() { return activeCount; }
}
