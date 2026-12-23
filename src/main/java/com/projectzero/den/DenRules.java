package com.projectzero.den;

import com.projectzero.gates.GateRank;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Numbers and the roll behind the den gates (DESIGN-DOCUMENT §9d): how often a gate is one people's lair. */
public final class DenRules {
    private DenRules() {}

    /** Out of 100 land gates of a rank that has dens, how many hold one. */
    public static final int DEN_CHANCE_PERCENT = 35;

    /** Den worlds have no lanterns on chains, so their walls carry lights of their own: this many per 1000 wall cells. */
    public static final int WALL_LIGHTS_PER_MILLE = 15;

    // ---- shared boss pacing
    public static final float PHASE_TWO_RATIO = 0.5F;
    public static final int TRANSITION_TICKS = 44;
    public static final int PHASE_TWO_WINDUP_CUT = 2;
    public static final int S_RANK_WINDUP_CUT = 1;
    public static final double BOSS_BAR_RADIUS = 64.0;
    public static final double BOSS_STEP = 1.6;
    /** A boss never keeps more than this many helpers of its own alive. */
    public static final int MAX_HELPERS = 6;

    // ---- Amberjaws
    public static final double WORKER_HEALTH = 20, WORKER_ATTACK = 5, WORKER_SPEED = 0.31;
    public static final double SOLDIER_HEALTH = 46, SOLDIER_ATTACK = 7, SOLDIER_SPEED = 0.27, SOLDIER_ARMOR = 8;
    public static final double SPITTER_HEALTH = 26, SPITTER_ATTACK = 6, SPITTER_SPEED = 0.25;
    public static final double DRONE_HEALTH = 18, DRONE_ATTACK = 5, DRONE_FLY_SPEED = 0.55;
    /** Workers come in groups of this many (plus up to {@link #SWARM_EXTRA}). */
    public static final int SWARM_BASE = 3, SWARM_EXTRA = 3;
    /** A struck ant's alarm scent turns every ant this close on the attacker. */
    public static final double ALARM_RANGE = 18;
    public static final double OSSARA_HEALTH = 230, OSSARA_ATTACK = 10, OSSARA_SPEED = 0.19, OSSARA_ARMOR = 10;
    public static final double VEYRAX_HEALTH = 170, VEYRAX_ATTACK = 11, VEYRAX_SPEED = 0.36, VEYRAX_ARMOR = 6;
    /** The queen reaches this far for eggs to hatch when she calls. */
    public static final int BROOD_CALL_RANGE = 24;
    public static final int BROOD_CALL_COUNT = 3;
    /** Chance that a brood egg hatches by itself when broken by a hunter. */
    public static final float EGG_BREAK_HATCH_CHANCE = 0.35F;
    /** Stepping on or brushing past an egg hatches it with this chance per second. */
    public static final float EGG_TOUCH_HATCH_CHANCE = 0.2F;

    /** Share of ground speed a hunter keeps each tick while standing in spilled resin. */
    public static final double RESIN_DRAG = 0.55;

    // ---- Pale Hollow
    public static final double STALKER_HEALTH = 26, STALKER_ATTACK = 6, STALKER_SPEED = 0.33;
    public static final double VELMIRA_HEALTH = 170, VELMIRA_ATTACK = 9, VELMIRA_SPEED = 0.29, VELMIRA_ARMOR = 6;
    public static final int WEB_SLOW_TICKS = 50;

    // ---- Serpent Mire
    public static final double ADDER_HEALTH = 16, ADDER_ATTACK = 5, ADDER_SPEED = 0.33;
    /** A buried adder comes up when a hunter is this close (half as far for one who sneaks). */
    public static final double ADDER_AMBUSH_RANGE = 5.0;
    public static final int VENOM_TICKS = 80;
    public static final double SYTHRA_HEALTH = 190, SYTHRA_ATTACK = 10, SYTHRA_SPEED = 0.3, SYTHRA_ARMOR = 8;
    public static final double COIL_PULL_RANGE = 7.0;

    // ---- Orc Warhold
    public static final double DRUMMER_HEALTH = 52, DRUMMER_ATTACK = 7, DRUMMER_SPEED = 0.23;
    public static final double DRUM_RANGE = 16;
    public static final int DRUM_INTERVAL = 160, DRUM_BUFF_TICKS = 120, DRUM_BEAT_TICKS = 40;
    public static final double URZHAK_HEALTH = 190, URZHAK_ATTACK = 10, URZHAK_SPEED = 0.24, URZHAK_ARMOR = 6;
    /** In his second half the circling spirits throw an ember this often. */
    public static final int SPIRIT_EMBER_INTERVAL = 50;

    /** The dens a rank can open into. */
    public static List<Den> densFor(GateRank rank) {
        List<Den> out = new ArrayList<>();
        for (Den d : Den.values()) if (d.fits(rank)) out.add(d);
        return out;
    }

    /** The den behind gate {@code slot}, or null for one of the older mixed worlds. Fixed by slot and rank. */
    public static @Nullable Den roll(int slot, GateRank rank) {
        List<Den> dens = densFor(rank);
        if (dens.isEmpty()) return null;
        int h = Mth.murmurHash3Mixer(slot * 48271 + 11);
        if (Math.floorMod(h, 100) >= DEN_CHANCE_PERCENT) return null;
        return dens.get(Math.floorMod(h / 100, dens.size()));
    }
}
