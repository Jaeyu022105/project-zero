package com.projectzero.npc.dialogue;

/** Shared tuning constants for NPC dialogue sessions and typewriter presentation. */
public final class DialogueRules {
    private DialogueRules() {}

    /** Maximum distance (blocks) between player and speaker before a dialogue closes automatically. */
    public static final double MAX_DISTANCE = 6.0;
    public static final double MAX_DISTANCE_SQR = MAX_DISTANCE * MAX_DISTANCE;

    /** Idle timeout (ticks) after which an unanswered dialogue session closes on the server (2 minutes). */
    public static final int TIMEOUT_TICKS = 20 * 120;

    /** Maximum number of choices shown at once (matches keys 1-6). */
    public static final int MAX_OPTIONS = 6;

    /** Default typewriter reveal speed in characters per second. */
    public static final int DEFAULT_CHARS_PER_SEC = 40;

    /** Characters revealed between quiet typing ticks. */
    public static final int TYPE_SOUND_CHAR_STEP = 3;

    /** Duration (milliseconds) for choice rows to fade in once a line finishes typing. */
    public static final long CHOICE_FADE_MS = 180L;
}
