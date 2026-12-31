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
    /** Clerks and scholars of a city: office hours, closed on the rest day. */
    CITY_OFFICE,
    /** Trades of a city: open later and longer, closed on the rest day. */
    CITY_SHOP,
    /** Town guards of the night shift; they sleep by day. */
    TOWN_WATCH,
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
            case CITY_OFFICE -> city(fullDayTime, t, ScheduleRules.OFFICE_START, ScheduleRules.OFFICE_END);
            case CITY_SHOP -> city(fullDayTime, t, ScheduleRules.SHOP_START, ScheduleRules.SHOP_END);
            case TOWN_WATCH -> t >= ScheduleRules.NIGHT_WATCH_START || t < ScheduleRules.NIGHT_WATCH_END
                    ? ScheduleBlock.WORK : ScheduleBlock.SLEEP;
            case NIGHT_WATCH -> {
                if (t < ScheduleRules.WORK_START || t >= ScheduleRules.WORK_END) yield ScheduleBlock.WORK;
                if (t >= ScheduleRules.WORK_END - 1500L) yield ScheduleBlock.LEISURE;
                yield ScheduleBlock.SLEEP;
            }
        };
    }

    private static ScheduleBlock city(long fullDayTime, long t, long opens, long closes) {
        if (t < ScheduleRules.CITY_WAKE || t >= ScheduleRules.CITY_LEISURE_END) return ScheduleBlock.SLEEP;
        if (t >= ScheduleRules.CITY_MEAL_START && t < ScheduleRules.CITY_MEAL_END) return ScheduleBlock.MEAL;
        if (com.projectzero.worldgen.town.TownWeek.restDay(fullDayTime)) return ScheduleBlock.LEISURE;
        if (t < opens) return ScheduleBlock.WANDER;
        return t < closes ? ScheduleBlock.WORK : ScheduleBlock.LEISURE;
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
                case TOWNSFOLK, CITY_OFFICE, CITY_SHOP -> NpcActivity.TEND_WORKPLACE;
                case TOWN_WATCH -> NpcActivity.PATROL;
                case NIGHT_WATCH -> NpcActivity.DRILL_YARD;
            };
        };
    }
}
