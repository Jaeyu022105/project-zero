package com.projectzero.client;

/**
 * Client-safe stamina mirror synced by {@link com.projectzero.network.SyncStaminaPacket}.
 * Zero client-only imports so packet registration is dedicated-server safe.
 */
public final class ClientStaminaCache {
    private ClientStaminaCache() {}

    private static float current = 100.0F;
    private static float max = 100.0F;
    private static boolean exhausted;
    private static long lastNonFullMs = -10_000L;

    public static void set(float cur, float maxVal, boolean exh) {
        current = Math.max(0.0F, cur);
        max = Math.max(1.0F, maxVal);
        exhausted = exh;
        if (current < max - 0.1F || exhausted) {
            lastNonFullMs = System.currentTimeMillis();
        }
    }

    public static float current() { return current; }
    public static float max() { return max; }
    public static boolean exhausted() { return exhausted; }
    public static float ratio() { return Math.min(1.0F, Math.max(0.0F, current / max)); }
    public static long lastNonFullMs() { return lastNonFullMs; }

    public static boolean canAfford(float scaledCost) {
        return !exhausted && current >= scaledCost;
    }

    /** Hidden when full for 3 seconds (Task 4). */
    public static boolean shouldShowBar() {
        if (exhausted || current < max - 0.1F) return true;
        return (System.currentTimeMillis() - lastNonFullMs) < 3000L;
    }

    public static void reset() {
        current = 100.0F;
        max = 100.0F;
        exhausted = false;
        lastNonFullMs = -10_000L;
    }
}
