package com.projectzero.wave;

/**
 * What the shared mob-wave animator ({@code client/wave/WaveModel}) reads from a mob: the action it is doing
 * (synced from the server), how long it has been doing it, how its attack moves, its summon form, and whether it
 * shows its alternate look (Rift-touched, saddled, and so on). Every mob of the wave implements this, so every
 * movement (idle, walk, run, fly, swim, eat, sleep, alert, the three attack phases, specials, summon-in, dismiss,
 * hurt and death) is animated in first and third person (AGENTS.md §4b).
 */
public interface WaveAnimated {
    int ACT_NONE = 0;
    /** Grazing, pecking, chewing: head down, jaw working. */
    int ACT_EAT = 1;
    /** Lying down, head tucked. */
    int ACT_SLEEP = 2;
    /** Startled: head up, ears up, puffing or rearing. */
    int ACT_ALERT = 3;
    /** Attack wind-up (the readable tell). */
    int ACT_COIL = 4;
    /** The attack itself. */
    int ACT_STRIKE = 5;
    /** Easing back after an attack. */
    int ACT_RECOVER = 6;
    /** The mob's own signature move (per mob: lay egg, spit, howl, taunt, write a seal...). */
    int ACT_SPECIAL = 7;
    /** Rising out of a summon sigil or the ground. */
    int ACT_SPAWN = 8;
    /** Sinking back into a sigil (dismissed). */
    int ACT_VANISH = 9;
    /** Hidden: burrowed, in its shell, disguised. */
    int ACT_HIDE = 10;
    /** Standing to attention, weapon upright before the face (hollow knights waiting their turn). */
    int ACT_SALUTE = 11;
    /** Nose to the ground, following a scent. */
    int ACT_SNIFF = 12;
    /** Forelegs out, chest down, a long yawn: just got up. */
    int ACT_STRETCH = 13;
    /** Turned round to nibble at its own flank. */
    int ACT_GROOM = 14;
    /** Lying down awake, chewing the day away. */
    int ACT_LIE = 15;
    /** Drinking at the water's edge. */
    int ACT_DRINK = 16;

    int waveAction();

    /** Ticks since the current action began, with the partial tick for smooth poses. */
    float waveActionTime(float partialTick);

    /** How the current attack moves: "bite", "charge", "claw", "slam", "spit", "pounce", "snap", "lid", "peck". */
    default String waveAttackStyle() {
        return "bite";
    }

    /** Summon form 1..3 (parts named f2_* and f3_* show from that form up). */
    default int waveForm() {
        return 1;
    }

    /** Drawn size (summon forms grow). */
    default float waveScale() {
        return 1.0F;
    }

    /** How far feathered wings are folded down round the body, 0 to 1 (only for wings modelled lying out sideways). */
    default float waveWingFold(float partialTick) {
        return 0F;
    }

    /** How far into its song a singer is, 0 to 1: head up, arms held out, wings half open and swaying. */
    default float waveSong(float partialTick) {
        return 0F;
    }

    /** Raised by the Umbral Monarch: black and violet instead of its living colours. */
    default boolean waveShade() {
        return false;
    }

    /** Turned to stone: it does not move at all, not even to breathe. */
    default boolean waveStone() {
        return false;
    }

    /** Alternate look (Rift-touched texture). */
    default boolean waveVariant() {
        return false;
    }
}
