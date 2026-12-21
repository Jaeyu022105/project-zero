package com.projectzero.mobs.drake.habits;

/**
 * Synced animal habit IDs for {@link com.projectzero.mobs.drake.AbstractWyrmEntity}
 * (DESIGN-DOCUMENT.md §26d Task 4, HTTYD-inspired animal personalities).
 *
 * <p>Synced to the client via {@code habit()} (ordinal) and {@code habitTick()} so Claude's
 * {@code WyrmModel} can pose each habit cleanly without breaking ordinals.
 */
public enum WyrmHabit {
    NONE(false, 0),

    // ---- Shared habits (all kinds) ----
    // TODO(claude-art): pose for CURIOUS_SNIFF (neck craned forward, head tilted inquisitively)
    CURIOUS_SNIFF(true, 100),
    // TODO(claude-art): pose for SHINY_GRAB (snout dips to scoop shiny item and carry it to rest spot)
    SHINY_GRAB(false, 120),
    // TODO(claude-art): pose for SUN_BASK (lying flat on sunlit ground with wings spread wide)
    SUN_BASK(true, 560),
    // TODO(claude-art): pose for PREEN (neck turned back grooming wing membrane or flank)
    PREEN(false, 90),
    // TODO(claude-art): pose for NEST_CIRCLE (circling rest spot, scratching ground, then curling down)
    NEST_CIRCLE(false, 160),
    // TODO(claude-art): pose for WARM_THE_BED (low flame puff onto ground before curling down; Cinderhorn)
    WARM_THE_BED(false, 140),
    // TODO(claude-art): pose for CHASE_LIGHT (crouched pounce at owner's moving light spot)
    CHASE_LIGHT(false, 160),
    // TODO(claude-art): pose for PURR (leaning in toward sneaking owner, relaxed wings & low rumble)
    PURR(false, 80),
    // TODO(claude-art): pose for PLAY_BOW (front low crouch, tail high, joyful bound around returning owner)
    PLAY_BOW(false, 100),
    // TODO(claude-art): pose for STARTLE (hop back, wings flared wide, then cautious sniff toward noise)
    STARTLE(true, 70),
    // TODO(claude-art): pose for TRUST_BOW (head lowered calmly awaiting empty-hand taming touch)
    TRUST_BOW(true, 200),

    // ---- Per-kind quirks ----
    // TODO(claude-art): pose for SHADE_SHUFFLE (Gloomhollow ducking wings and shuffling out of bright light)
    SHADE_SHUFFLE(true, 100),
    // TODO(claude-art): pose for FISHING (Reedmire wading low and dipping snout into shallow water)
    FISHING(true, 120),
    // TODO(claude-art): pose for SNOW_ROLL (Rimecrest rolling playfully on snow/ice and shaking off flakes)
    SNOW_ROLL(true, 100),
    // TODO(claude-art): pose for BACK_SCRATCH (Cragback rubbing armored back on stone wall & sniffing rock)
    BACK_SCRATCH(true, 110),
    // TODO(claude-art): pose for EMBER_SIT (Cinderhorn settling contentedly beside lava/fire edge)
    EMBER_SIT(true, 260),
    // TODO(claude-art): pose for STORM_DANCE (Stormthread Serpent soaring & weaving high in rain/thunder)
    STORM_DANCE(true, 240),

    // ---- Threat display (DESIGN §32j) ----
    // Wild adults rear up on the wing-arms, wings half spread, neck high, jaws open, before attacking or when an
    // armed player comes close. Posed in WyrmModel. Appended last so saved ordinals stay valid.
    THREAT_LOOM(true, 50);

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
