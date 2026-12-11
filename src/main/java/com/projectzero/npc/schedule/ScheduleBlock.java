package com.projectzero.npc.schedule;

/**
 * Coarse time-of-day blocks for clock-driven NPCs (DESIGN-DOCUMENT.md §22i).
 */
public enum ScheduleBlock {
    SLEEP("Sleep"),
    WORK("Work"),
    MEAL("Meal"),
    LEISURE("Leisure"),
    WANDER("Wander");

    private final String label;

    ScheduleBlock(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
