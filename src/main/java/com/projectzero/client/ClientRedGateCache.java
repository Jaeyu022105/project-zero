package com.projectzero.client;

import com.projectzero.gates.red.RedGateRules;
import com.projectzero.gates.red.RedTimeDilation;

/**
 * Client-side cache of the active Red Gate's inside clock and hazard state (server-safe: zero client imports).
 */
public final class ClientRedGateCache {
    private ClientRedGateCache() {}

    private static volatile boolean inRedGate = false;
    private static volatile long insideTicks = 0L;
    private static volatile int timeRatio = RedGateRules.DEFAULT_TIME_RATIO;
    private static volatile String worldNameKey = "";
    private static volatile String hazardType = "none";

    private static volatile String worldId = "";
    private static volatile int radius = RedGateRules.DEFAULT_WORLD_RADIUS;
    private static volatile float hazardLevel = 0F, shownHazard = 0F, lastHazard = 0F;

    public static void update(boolean active, long ticks, int ratio, String nameKey, String hazard, String world, int worldRadius, float level) {
        worldId = world == null ? "" : world;
        radius = worldRadius > 0 ? worldRadius : RedGateRules.DEFAULT_WORLD_RADIUS;
        hazardLevel = level;
        inRedGate = active;
        insideTicks = Math.max(0L, ticks);
        timeRatio = Math.max(1, ratio);
        worldNameKey = nameKey == null ? "" : nameKey;
        hazardType = hazard == null ? "none" : hazard;
    }

    public static void clear() {
        worldId = "";
        radius = RedGateRules.DEFAULT_WORLD_RADIUS;
        hazardLevel = shownHazard = lastHazard = 0F;
        inRedGate = false;
        insideTicks = 0L;
        timeRatio = RedGateRules.DEFAULT_TIME_RATIO;
        worldNameKey = "";
        hazardType = "none";
    }

    /** Advances local interpolation smoothly by 1 tick per client tick while inside a red gate. */
    public static void clientTick() {
        lastHazard = shownHazard;
        shownHazard += (hazardLevel - shownHazard) * 0.06F;
        if (inRedGate) {
            insideTicks++;
        }
    }

    public static boolean isInRedGate() { return inRedGate; }
    public static long insideTicks() { return insideTicks; }
    public static int timeRatio() { return timeRatio; }
    public static String worldNameKey() { return worldNameKey; }
    public static String hazardType() { return hazardType; }
    public static String worldId() { return inRedGate ? worldId : ""; }
    public static int radius() { return radius; }
    /** How far a hazard that builds up has got, 0 to 1, eased so the once-a-second updates do not show. */
    public static float hazardLevel(float partialTick) { return inRedGate ? lastHazard + (shownHazard - lastHazard) * partialTick : 0F; }

    public static double interpolatedTicks(float partialTick) {
        return insideTicks + Math.max(0.0F, Math.min(1.0F, partialTick));
    }

    /**
     * Vanilla-equivalent celestial angle in [0, 1) where 0.0 = noon, 0.25 = sunset, 0.5 = midnight, 0.75 = sunrise.
     * Matches {@code DimensionType#timeOfDay(long)}.
     */
    public static float celestialAngle(float partialTick) {
        double d0 = frac(interpolatedTicks(partialTick) / 24000.0 - 0.25);
        double d1 = 0.5 - Math.cos(d0 * Math.PI) / 2.0;
        return (float) (d0 * 2.0 + d1) / 3.0F;
    }

    /** Sky brightness in [0.0, 1.0]: 1.0 at midday, 0.0 at deep midnight. */
    public static float skyBrightness(float partialTick) {
        float angle = celestialAngle(partialTick);
        float cos = (float) Math.cos(angle * Math.PI * 2.0);
        float raw = cos * 2.0F + 0.5F;
        return Math.max(0.0F, Math.min(1.0F, raw));
    }

    public static boolean isInsideNight() {
        return RedTimeDilation.isInsideNight(insideTicks);
    }

    public static String hudLine() {
        return RedTimeDilation.formatHudLine(insideTicks, timeRatio);
    }

    private static double frac(double v) {
        return v - Math.floor(v);
    }
}
