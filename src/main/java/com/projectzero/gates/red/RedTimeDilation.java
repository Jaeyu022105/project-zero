package com.projectzero.gates.red;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Manages Red Gate time dilation (DESIGN-DOCUMENT.md §9, Red gate rules v2):
 * <ul>
 *   <li>Each red gate tracks its own inside day/night clock ({@code insideTicks}, 24000 ticks = 1 inside day).</li>
 *   <li>When <b>every</b> online player is inside a red gate, the overworld's day time and Project Zero's
 *       overworld game-time timers (gate aging, dungeon breaks, story ticks) slow to {@code 1 / ratio}
 *       (default 1/24 so 1 inside day = 1 outside hour). Real-day timers are never touched.</li>
 *   <li>While anyone is outside, the overworld runs normally and only the elapsed-time readout applies.</li>
 * </ul>
 */
public final class RedTimeDilation {
    private RedTimeDilation() {}

    private static double fractionalOverworldTicks = 0.0;
    private static long lastOverworldDayTime = -1L;
    private static double fractionalModTimerTicks = 0.0;
    private static boolean advanceOverworldModTimersThisTick = true;

    public static void clearRuntimeState() {
        fractionalOverworldTicks = 0.0;
        lastOverworldDayTime = -1L;
        fractionalModTimerTicks = 0.0;
        advanceOverworldModTimersThisTick = true;
    }

    public static int ratio(MinecraftServer server) {
        if (server == null) return RedGateRules.DEFAULT_TIME_RATIO;
        ServerLevel overworld = server.overworld();
        if (overworld == null) return RedGateRules.DEFAULT_TIME_RATIO;
        int val = overworld.getGameRules().getInt(RedGateRules.RULE_RED_GATE_TIME_RATIO);
        return Math.max(1, Math.min(240, val));
    }

    /** True when at least one player is online and every online player is inside {@code projectzero:red_gate}. */
    public static boolean areAllOnlinePlayersInRedGate(MinecraftServer server) {
        if (server == null) return false;
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) return false;
        for (ServerPlayer sp : players) {
            if (!sp.serverLevel().dimension().equals(RedGateService.RED_GATE)) {
                return false;
            }
        }
        return true;
    }

    /** Called every overworld post-tick to apply 1/ratio dilation when everyone online is in a red gate. */
    public static void onOverworldTick(ServerLevel overworld) {
        MinecraftServer server = overworld.getServer();
        if (!areAllOnlinePlayersInRedGate(server)) {
            fractionalOverworldTicks = 0.0;
            lastOverworldDayTime = overworld.getDayTime();
            fractionalModTimerTicks = 0.0;
            advanceOverworldModTimersThisTick = true;
            return;
        }

        int r = ratio(server);
        if (r <= 1) {
            lastOverworldDayTime = overworld.getDayTime();
            advanceOverworldModTimersThisTick = true;
            return;
        }

        // Slow overworld dayTime to 1/ratio while doDaylightCycle is enabled without fighting /time set.
        if (overworld.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)) {
            long current = overworld.getDayTime();
            if (lastOverworldDayTime < 0L || Math.abs(current - lastOverworldDayTime) > 10L) {
                lastOverworldDayTime = current;
            } else {
                fractionalOverworldTicks += 1.0 / r;
                long advance = (long) Math.floor(fractionalOverworldTicks);
                fractionalOverworldTicks -= advance;
                long target = lastOverworldDayTime + advance;
                if (current != target) {
                    overworld.setDayTime(target);
                }
                lastOverworldDayTime = target;
            }
        } else {
            lastOverworldDayTime = overworld.getDayTime();
        }

        // Gate aging, break waves, and overworld game-time timers advance once every `ratio` ticks.
        fractionalModTimerTicks += 1.0 / r;
        if (fractionalModTimerTicks >= 1.0) {
            fractionalModTimerTicks -= 1.0;
            advanceOverworldModTimersThisTick = true;
        } else {
            advanceOverworldModTimersThisTick = false;
        }
    }

    /**
     * Returns false on dilated ticks in the overworld so gate aging, break waves, and game-time story timers
     * slow down alongside the overworld clock while everyone is inside a red gate.
     */
    public static boolean shouldAdvanceOverworldModTimer(ServerLevel level) {
        if (level == null || !level.dimension().equals(Level.OVERWORLD)) return true;
        return advanceOverworldModTimersThisTick;
    }

    /** True when the given inside clock tick falls in night (13000..23000). Never use level.isNight() inside red_gate. */
    public static boolean isInsideNight(long insideTicks) {
        long tod = Math.floorMod(insideTicks, RedGateRules.DAY_TICKS);
        return tod >= RedGateRules.NIGHT_START_TICK && tod < RedGateRules.NIGHT_END_TICK;
    }

    /** 1-based inside day count (Day 1 starts at insideTicks = 0). */
    public static int insideDay(long insideTicks) {
        return (int) (Math.max(0L, insideTicks) / RedGateRules.DAY_TICKS) + 1;
    }

    /** Completed full inside days (0 on Day 1, 1 after 24000 ticks, etc.). */
    public static int completedInsideDays(long insideTicks) {
        return (int) (Math.max(0L, insideTicks) / RedGateRules.DAY_TICKS);
    }

    /** Inside time-of-day in [0, 24000). Tick 0 is 06:00 sunrise, 6000 is 12:00, 12000 is 18:00, 18000 is 00:00. */
    public static long insideTimeOfDay(long insideTicks) {
        return Math.floorMod(insideTicks, RedGateRules.DAY_TICKS);
    }

    /** Formats inside day and 24-hour clock, e.g. {@code Day 2, 06:40}. */
    public static String formatInsideClock(long insideTicks) {
        long clamped = Math.max(0L, insideTicks);
        int day = insideDay(clamped);
        long clockTicks = (insideTimeOfDay(clamped) + 6000L) % RedGateRules.DAY_TICKS;
        int hours = (int) (clockTicks / 1000L);
        int minutes = (int) (((clockTicks % 1000L) * 60L) / 1000L);
        return String.format("Day %d, %02d:%02d", day, hours, minutes);
    }

    /** Formats elapsed inside duration, e.g. {@code 1d 02h 15m}. */
    public static String formatInsideElapsed(long insideTicks) {
        long clamped = Math.max(0L, insideTicks);
        long totalMinutes = (clamped * 60L) / 1000L;
        long days = totalMinutes / (24L * 60L);
        long hours = (totalMinutes / 60L) % 24L;
        long mins = totalMinutes % 60L;
        if (days > 0) {
            return String.format("%dd %02dh %02dm", days, hours, mins);
        }
        return String.format("%dh %02dm", hours, mins);
    }

    /**
     * Formats equivalent outside elapsed time at {@code ratio} (1000 MC ticks = 1 MC hour).
     * At ratio 24, 1 inside day (24000 ticks) = 1000 outside ticks = {@code +1h 00m}.
     */
    public static String formatOutsideElapsed(long insideTicks, int ratio) {
        long clamped = Math.max(0L, insideTicks);
        int r = Math.max(1, ratio);
        long outsideTotalMinutes = (clamped * 60L) / (1000L * r);
        long hours = outsideTotalMinutes / 60L;
        long mins = outsideTotalMinutes % 60L;
        return String.format("+%dh %02dm", hours, mins);
    }

    /** Compact HUD readout line, e.g. {@code Inside: Day 2, 06:40 · Outside: +1h 02m}. */
    public static String formatHudLine(long insideTicks, int ratio) {
        return "Inside: " + formatInsideClock(insideTicks) + " · Outside: " + formatOutsideElapsed(insideTicks, ratio);
    }
}
