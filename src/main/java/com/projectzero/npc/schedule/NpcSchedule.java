package com.projectzero.npc.schedule;

/**
 * Clock-driven daily schedule templates mapping Minecraft day time (0..23999) and day number
 * to a {@link ScheduleBlock} and default {@link NpcActivity} (DESIGN-DOCUMENT.md §22i).
 */
public enum NpcSchedule {
    TOWNSFOLK,
    TAVERNKEEP,
    ASSOCIATION_DAY_STAFF,
    ASSOCIATION_NIGHT_CLERK,
    YSOLDE,
    STATION_STAFF,
    /** Watch over an elven or dwarven settlement: up from the afternoon until dawn, asleep in the morning. */
    NIGHT_WATCH,
    /** Stands at their post day and night. */
    ALWAYS_ON_DUTY;

    public ScheduleBlock blockAt(long fullDayTime) {
        long t = Math.floorMod(fullDayTime, 24000L);
        long dayNum = Math.floorDiv(Math.max(0L, fullDayTime), 24000L);
        return switch (this) {
            case TOWNSFOLK -> {
                if (t < ScheduleRules.WORK_START || t >= ScheduleRules.LEISURE_END) yield ScheduleBlock.SLEEP;
                if (t >= ScheduleRules.MEAL_START && t < ScheduleRules.MEAL_END) yield ScheduleBlock.MEAL;
                if (t < ScheduleRules.WORK_END) yield ScheduleBlock.WORK;
                yield ScheduleBlock.LEISURE;
            }
            case TAVERNKEEP -> {
                if (t < ScheduleRules.TAVERN_OPEN || t >= ScheduleRules.TAVERN_CLOSE) yield ScheduleBlock.SLEEP;
                yield ScheduleBlock.WORK;
            }
            case ASSOCIATION_DAY_STAFF -> {
                if (t < ScheduleRules.ASSOC_WORK_START || t >= ScheduleRules.ASSOC_LEISURE_END) yield ScheduleBlock.SLEEP;
                if (t < ScheduleRules.ASSOC_WORK_END) yield ScheduleBlock.WORK;
                yield ScheduleBlock.LEISURE;
            }
            case ASSOCIATION_NIGHT_CLERK -> {
                boolean nightShift = t >= ScheduleRules.NIGHT_CLERK_START || t < ScheduleRules.NIGHT_CLERK_END;
                yield nightShift ? ScheduleBlock.WORK : ScheduleBlock.SLEEP;
            }
            case YSOLDE -> {
                if (t >= ScheduleRules.LEISURE_END) yield ScheduleBlock.SLEEP;
                if (t < ScheduleRules.DAWN_END) yield ScheduleBlock.WORK;
                if (t >= ScheduleRules.WORK_END) {
                    boolean tavernNight = Math.floorMod(dayNum, ScheduleRules.YSOLDE_TAVERN_DAY_MOD) == 0;
                    yield tavernNight ? ScheduleBlock.LEISURE : ScheduleBlock.WANDER;
                }
                yield ScheduleBlock.WANDER;
            }
            case ALWAYS_ON_DUTY -> ScheduleBlock.WORK;
            case STATION_STAFF -> {
                // Open 06:00 (0) to 22:00 (16000); closed at night
                yield (t <= 16000L) ? ScheduleBlock.WORK : ScheduleBlock.SLEEP;
            }
            case NIGHT_WATCH -> {
                if (t < ScheduleRules.WORK_START || t >= ScheduleRules.WORK_END) yield ScheduleBlock.WORK;
                if (t >= ScheduleRules.WORK_END - 1500L) yield ScheduleBlock.LEISURE;
                yield ScheduleBlock.SLEEP;
            }
        };
    }

    public NpcActivity defaultActivityFor(ScheduleBlock block, long fullDayTime) {
        long t = Math.floorMod(fullDayTime, 24000L);
        return switch (block) {
            case SLEEP -> NpcActivity.SLEEP_BED;
            case MEAL -> NpcActivity.SIT_TAVERN;
            case LEISURE -> NpcActivity.SIT_TAVERN;
            case WANDER -> NpcActivity.CHAT_NEIGHBOR;
            case WORK -> switch (this) {
                case TAVERNKEEP, ASSOCIATION_DAY_STAFF, ASSOCIATION_NIGHT_CLERK, STATION_STAFF, ALWAYS_ON_DUTY -> NpcActivity.STAND_COUNTER;
                case YSOLDE -> t < ScheduleRules.DAWN_END ? NpcActivity.DRILL_YARD : NpcActivity.NONE;
                case TOWNSFOLK -> NpcActivity.TEND_WORKPLACE;
                case NIGHT_WATCH -> NpcActivity.DRILL_YARD;
            };
        };
    }
}
