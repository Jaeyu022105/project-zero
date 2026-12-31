package com.projectzero.mobs.drake.habits;

/**
 * Synced animal habit IDs for {@link com.projectzero.mobs.drake.AbstractWyrmEntity}
 * (DESIGN-DOCUMENT.md §26d Task 4, HTTYD-inspired animal personalities).
 *
 * <p>Synced to the client via {@code habit()} (ordinal) and {@code habitTick()} and posed in
 * {@code WyrmModel}. New ones go at the end, so saved ordinals stay valid.
 */
public enum WyrmHabit {
    NONE(false, 0),

    // ---- Shared habits (all kinds) ----
    // Neck craned forward, head tilted inquisitively
    CURIOUS_SNIFF(true, 100),
    // Snout dips to scoop shiny item and carry it to rest spot
    SHINY_GRAB(false, 120),
    // Lying flat on sunlit ground with wings spread wide
    SUN_BASK(true, 560),
    // Neck turned back grooming wing membrane or flank
    PREEN(false, 90),
    // Circling rest spot, scratching ground, then curling down
    NEST_CIRCLE(false, 160),
    // Low flame puff onto ground before curling down; Cinderhorn
    WARM_THE_BED(false, 140),
    // Crouched pounce at owner's moving light spot
    CHASE_LIGHT(false, 160),
    // Leaning in toward sneaking owner, relaxed wings & low rumble
    PURR(false, 80),
    // Front low crouch, tail high, joyful bound around returning owner
    PLAY_BOW(false, 100),
    // Hop back, wings flared wide, then cautious sniff toward noise
    STARTLE(true, 70),
    // Head lowered calmly awaiting empty-hand taming touch
    TRUST_BOW(true, 200),

    // ---- Per-kind quirks ----
    // Gloomhollow ducking wings and shuffling out of bright light
    SHADE_SHUFFLE(true, 100),
    // Reedmire wading low and dipping snout into shallow water
    FISHING(true, 120),
    // Rimecrest rolling playfully on snow/ice and shaking off flakes
    SNOW_ROLL(true, 100),
    // Cragback rubbing armored back on stone wall & sniffing rock
    BACK_SCRATCH(true, 110),
    // Cinderhorn settling contentedly beside lava/fire edge
    EMBER_SIT(true, 260),
    // Stormthread Serpent soaring & weaving high in rain/thunder
    STORM_DANCE(true, 240),

    // ---- Threat display (DESIGN §32j) ----
    // Wild adults rear up on the wing-arms, wings half spread, neck high, jaws open, before attacking or when an
    // armed player comes close. Posed in WyrmModel. Appended last so saved ordinals stay valid.
    THREAT_LOOM(true, 50),

    // ---- 2026-12-30 (DESIGN §26h) ----
    // Curls up nose to tail and dozes; long at night.
    REST(true, 700),
    // Suncowl: rolls on its back in the sand and shakes it off
    DUST_BATH(true, 120),
    // Bellmane: sits upright and does not move at all, like the carved ones at a temple gate
    STATUE(true, 600),
    // Skerryfin: rolls over in the water and slaps it with the fluke
    SPLASH_PLAY(true, 140);

    public final boolean wildOk;
    public final int defaultDurationTicks;

    WyrmHabit(boolean wildOk, int defaultDurationTicks) {
        this.wildOk = wildOk;
        this.defaultDurationTicks = defaultDurationTicks;
    }

    public static WyrmHabit byOrdinal(int ord) {
        WyrmHabit[] all = values();
        return ord >= 0 && ord < all.length ? all[ord] : NONE;
    }
}
