package com.projectzero.npc.schedule;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

/**
 * Implemented by any town or Association {@code PathfinderMob} participating in the shared
 * clock-driven schedule system (DESIGN-DOCUMENT.md §22i).
 */
public interface ScheduledNpc {
    NpcPlaces npcPlaces();

    NpcSchedule npcSchedule();

    String scheduleRoleLabel();

    ScheduleBlock currentScheduleBlock();

    NpcActivity currentNpcActivity();

    void updateScheduleState(ScheduleBlock block, NpcActivity activity);

    /** Optional override for block destination (e.g. Ysolde's dawn yard vs porch, or sick-in-bed Act II state). */
    default @Nullable BlockPos resolveDestination(ScheduleBlock block, long dayTime) {
        return npcPlaces().destinationFor(block);
    }

    /** Optional override for activity (e.g. sweeping vs counter work for a specific town job). */
    default NpcActivity resolveActivity(ScheduleBlock block, long dayTime) {
        return npcSchedule().defaultActivityFor(block, dayTime);
    }

    /** Return true to temporarily pause scheduled walking (e.g. while talking to a player). */
    default boolean pauseSchedule() {
        return false;
    }
}
