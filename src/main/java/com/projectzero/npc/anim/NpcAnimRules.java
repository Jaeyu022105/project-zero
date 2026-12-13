package com.projectzero.npc.anim;

/**
 * Tunable constants for NPC animations, reactions, greetings, and life moments (DESIGN-DOCUMENT.md §16b, §22i).
 */
public final class NpcAnimRules {
    private NpcAnimRules() {}

    /** Client pose crossfade duration in ticks (~0.3s) so nothing ever snaps between animations. */
    public static final float BLEND_TICKS = 6.0F;

    /** Minimum / maximum ticks standing idle before picking a random idle variant (10–20s). */
    public static final int IDLE_VARIANT_MIN_TICKS = 200;
    public static final int IDLE_VARIANT_MAX_TICKS = 400;

    /** Duration (ticks) of an idle posture variant before returning to relaxed idle. */
    public static final int IDLE_VARIANT_DURATION_TICKS = 140;

    /** Distance (blocks) within which an NPC greets a known/friendly player. */
    public static final double GREET_RADIUS = 6.0;

    /** Cooldown (ticks) before the same NPC greets the same player again (~3 minutes). */
    public static final long GREET_COOLDOWN_TICKS = 20L * 180L;

    /** Duration (ticks) of a greeting wave/nod. */
    public static final int GREET_DURATION_TICKS = 36;

    /** Radius (blocks) within which a hostile mob triggers civilian cower/flee reactions. */
    public static final double DANGER_RADIUS = 12.0;
    /** Speed modifier of a civilian's short flee burst (was 1.25). */
    public static final double FLEE_SPEED = 1.1;

    /** Radius (blocks) within which a breaking gate rift triggers eye-shielding / sky-watching. */
    public static final double GATE_LIGHT_RADIUS = 48.0;

    /** Duration (ticks) of talk gesture animation per dialogue line. */
    public static final int TALK_GESTURE_TICKS = 55;

    /** Duration (ticks) of one-shot action animations (stamp, pour, wake stretch, toast, laugh, flinch). */
    public static final int STAMP_TICKS = 30;
    public static final int POUR_TICKS = 42;
    public static final int WAKE_STRETCH_TICKS = 48;
    public static final int FLINCH_TICKS = 16;
    public static final int TOAST_TICKS = 46;
    public static final int LAUGH_TICKS = 44;

    /** Radius (blocks) within which an NPC searches for a fitting perch for a Life Moment. */
    public static final int MOMENT_SEARCH_RADIUS = 12;

    /** Ticks for settling into a perch (turn, hop up, sit down) and getting back up. */
    public static final int MOMENT_SETTLE_TICKS = 14;
    public static final int MOMENT_GET_UP_TICKS = 12;

    /** Cooldown (ticks) between natural Life Moments for an NPC (20–45s). */
    public static final int MOMENT_COOLDOWN_MIN_TICKS = 400;
    public static final int MOMENT_COOLDOWN_MAX_TICKS = 900;

    /** Server check interval (ticks) for ambient reactions & greets to keep server load minimal. */
    public static final int REACTION_CHECK_INTERVAL = 10;

    /** Default duration (ticks) when forcing an animation via {@code /pz npc anim}. */
    public static final int DEBUG_FORCE_TICKS = 20 * 30;
}
