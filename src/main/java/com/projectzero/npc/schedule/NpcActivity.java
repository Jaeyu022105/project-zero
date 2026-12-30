package com.projectzero.npc.schedule;

/**
 * Small physical activity an NPC performs after walking to its scheduled place (DESIGN-DOCUMENT.md §22i).
 */
public enum NpcActivity {
    NONE("Idle"),
    SLEEP_BED("Sleeping"),
    STAND_COUNTER("Tending Counter"),
    SWEEP("Sweeping"),
    TEND_WORKPLACE("Working"),
    SIT_TAVERN("Drinking & Gossiping"),
    CHAT_NEIGHBOR("Chatting"),
    DRILL_YARD("Dawn Drills"),
    PATROL("On Watch");

    private final String label;

    NpcActivity(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
