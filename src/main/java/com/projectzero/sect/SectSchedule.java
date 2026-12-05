package com.projectzero.sect;

/**
 * Simple daily routine schedule for Hanging Mist Sect members (DESIGN-DOCUMENT.md §22c, §16b).
 */
public final class SectSchedule {
    private SectSchedule() {}

    public enum Activity {
        TRAINING,
        CHORES,
        MEDITATION,
        NIGHT_WATCH
    }

    public static Activity current(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        if (t < SectRules.SCHEDULE_DAWN_END) return Activity.TRAINING;
        if (t < SectRules.SCHEDULE_DAY_END) return Activity.CHORES;
        if (t < SectRules.SCHEDULE_DUSK_END) return Activity.MEDITATION;
        return Activity.NIGHT_WATCH;
    }

    public static boolean isDuskToDawn(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        return t >= SectRules.SCHEDULE_DAY_END;
    }

    public static boolean isDawn(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        return t < SectRules.SCHEDULE_DAWN_END;
    }
}
