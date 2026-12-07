package com.projectzero.sect;

/**
 * Daily life of the Hanging Mist Sect (DESIGN-DOCUMENT.md §22c, §22i). Monks live by the clock, not by a
 * leash: dawn training in the yard, chores at their workplace, a midday meal in the hall, evening
 * meditation, then sleep in their quarters. Where each of those happens comes from marker posts that
 * the monastery structure places ({@link SectPlaces}); the member's own post is only its workplace.
 */
public final class SectSchedule {
    private SectSchedule() {}

    public enum Activity {
        /** 06:00-09:00 in the training yard. */
        TRAINING,
        /** 09:00-12:00 and 13:00-17:00 at their workplace (their own post). */
        CHORES,
        /** 12:00-13:00 in the dining hall. */
        MEAL,
        /** 17:00-19:30 at the meditation ledge. */
        MEDITATION,
        /** 19:30-06:00 in their quarters. The Gatekeeper keeps the night watch at the gate instead. */
        SLEEP
    }

    public static Activity current(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        if (t < SectRules.SCHEDULE_DAWN_END) return Activity.TRAINING;
        if (t >= SectRules.SCHEDULE_MEAL_START && t < SectRules.SCHEDULE_MEAL_END) return Activity.MEAL;
        if (t < SectRules.SCHEDULE_DAY_END) return Activity.CHORES;
        if (t < SectRules.SCHEDULE_DUSK_END) return Activity.MEDITATION;
        return Activity.SLEEP;
    }

    /** The marker kind a member of {@code role} heads to for {@code activity}, or null for its own post. */
    public static SectRole placeFor(SectRole role, Activity activity) {
        return switch (activity) {
            case TRAINING -> switch (role) {
                // Shopkeepers open early; the Gatekeeper never leaves the gate by day.
                case HERBALIST, SCRIPTURE_KEEPER, GATEKEEPER -> null;
                default -> SectRole.TRAINING_YARD;
            };
            case CHORES -> null;
            case MEAL -> role == SectRole.GATEKEEPER ? null : SectRole.DINING_HALL;
            case MEDITATION -> role == SectRole.GATEKEEPER ? null : SectRole.MEDITATION_SPOT;
            case SLEEP -> role == SectRole.GATEKEEPER ? null : SectRole.QUARTERS;
        };
    }

    /** How far a member may stroll around the place it reached; 0 means it stays put. */
    public static double wanderRadius(Activity activity) {
        return switch (activity) {
            case TRAINING -> SectRules.WANDER_TRAINING;
            case CHORES -> SectRules.WANDER_CHORES;
            case MEAL -> SectRules.WANDER_MEAL;
            case MEDITATION, SLEEP -> 0.0;
        };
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
