package com.projectzero.den;

import com.projectzero.gates.GateRank;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Numbers and the roll behind the den gates (DESIGN-DOCUMENT §9d to §9h): how often a gate is one people's lair. */
public final class DenRules {
    private DenRules() {}

    /** Out of 100 land gates of a rank that has dens, how many hold one. */
    public static final int DEN_CHANCE_PERCENT = 45;

    /** Den worlds have no lanterns on chains, so their walls carry lights of their own: this many per 1000 wall cells. */
    public static final int WALL_LIGHTS_PER_MILLE = 15;

    /** In the built dens lamps sit on a grid instead, one every this many blocks. */
    public static final int LAMP_SPACING = 6;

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

    // ---- Drafted Halls
    /** From the step on a spike plate to the spikes, and how long they stay up. */
    public static final int SPIKE_DELAY = 12, SPIKE_OUT_TICKS = 28;
    /** Trap damage is a share of the victim's own maximum health, so it matters at every rank. */
    public static final float SPIKE_PLAYER_RATIO = 0.12F, SPIKE_MOB_RATIO = 0.25F, DART_MOB_RATIO = 0.12F;
    /** Anything with more health than this (rulers, golems) only loses a sliver to a trap. */
    public static final float TRAP_BIG_HEALTH = 300, TRAP_BIG_RATIO = 0.03F;
    /** A monster killed by a trap counts for the nearest player within this range. */
    public static final double TRAP_CREDIT_RANGE = 24;
    public static final int TRIP_RANGE = 10, TRIP_RESET_TICKS = 50;
    public static final float DART_DAMAGE = 3, DART_DAMAGE_PER_RANK = 1.5F, DART_SPEED = 1.7F;
    public static final double PLINTH_HEALTH = 60, PLINTH_ATTACK = 8, PLINTH_SPEED = 0.2, PLINTH_ARMOR = 12;
    /** A Plinthguard's stomp sets off every trap this close, under friend and foe. */
    public static final int STOMP_TRAP_RANGE = 6;
    public static final double CALLIPER_HEALTH = 24, CALLIPER_ATTACK = 6, CALLIPER_SPEED = 0.33;
    public static final double ORVANE_HEALTH = 190, ORVANE_ATTACK = 10, ORVANE_SPEED = 0.25, ORVANE_ARMOR = 6;
    public static final int DRAWN_WALL_TICKS = 130;
    /** Floor plates Orvane turns into spike traps when the second half begins. */
    public static final int REDRAWN_TRAPS = 26;

    // ---- Relic Tomb
    public static final double URNLING_HEALTH = 22, URNLING_ATTACK = 6, URNLING_SPEED = 0.32, URNLING_WAKE_RANGE = 2.2;
    public static final double WARDEN_HEALTH = 48, WARDEN_ATTACK = 8, WARDEN_SPEED = 0.26, WARDEN_ARMOR = 10;
    /** A kneeling warden gets up by itself when somebody comes this close without sneaking. */
    public static final double WARDEN_WAKE_RANGE = 3.5;
    public static final double RELIC_WAKE_RANGE = 20;
    public static final int RELIC_GUARDS = 2;
    public static final double MERRAKHEN_HEALTH = 180, MERRAKHEN_ATTACK = 9, MERRAKHEN_SPEED = 0.22, MERRAKHEN_ARMOR = 10;
    /** What gets through to the king while members of his court still stand. */
    public static final float COURT_DAMAGE_TAKEN = 0.6F;

    // ---- Last Playhouse
    public static final double STRINGLING_HEALTH = 18, STRINGLING_ATTACK = 5, STRINGLING_SPEED = 0.3;
    /** A cut-down puppet lies this long before its strings pull it up again, once, with this share of its health. */
    public static final int STRINGLING_DOWN_TICKS = 60;
    public static final float STRINGLING_RISE_RATIO = 0.5F;
    public static final int CAST_BASE = 3, CAST_EXTRA = 2;
    public static final double UNDERSTUDY_HEALTH = 30, UNDERSTUDY_ATTACK = 7, UNDERSTUDY_SPEED = 0.35;
    public static final double CORVELLE_HEALTH = 165, CORVELLE_ATTACK = 9, CORVELLE_SPEED = 0.27, CORVELLE_ARMOR = 4;

    // ---- Swallowed Deep
    public static final int BILE_INTERVAL = 20;
    public static final float BILE_DAMAGE_RATIO = 0.05F;
    public static final double PALECELL_HEALTH = 24, PALECELL_ATTACK = 5, PALECELL_SPEED = 0.27;
    public static final int ENGULF_SLOW_TICKS = 40;
    public static final double LASHWORM_HEALTH = 44, LASHWORM_ATTACK = 8;
    public static final double GHORRUM_HEALTH = 260, GHORRUM_ATTACK = 11, GHORRUM_ARMOR = 8;
    /** Ghorrum's heartbeat runs outwards along the floor at this speed, this far; jump over it. */
    public static final double BEAT_SPEED = 0.65, BEAT_RANGE = 24;

    // ---- Shards from the circles round the roof (§38)
    public static final double SHARD_SPEED = 1.5, SHARD_BURST_RADIUS = 1.7;
    /** A shard grows this long in its circle; one that follows a hunter stops doing so this long before it flies. */
    public static final int SHARD_FORM_TICKS = 24, SHARD_AIM_LOCK = 6;
    public static final int SHARD_FUSE_TICKS = 16, SHARD_TOUCH_INTERVAL = 10, SHARD_MAX_AGE = 700;
    public static final float SHARD_TOUCH_RATIO = 0.25F, SHARD_DAMAGE = 0.7F;
    /** How high over the arena floor the circles hang at most, and how far out they look for a wall. */
    public static final double ROOF_HEIGHT = 11, ROOF_REACH = 26, ROOF_OPEN_AIR = 14;

    // ---- Lost Line
    /** From the step on a rail to the train, and how fast it runs, in blocks per tick. */
    public static final int TRAIN_WARNING_TICKS = 32, TRAIN_MAX_RUN = 48;
    public static final double TRAIN_SPEED = 1.5, TRAIN_HALF_WIDTH = 1.25, TRAIN_HALF_LENGTH = 3.6;
    public static final float TRAIN_PLAYER_RATIO = 0.2F, TRAIN_MOB_RATIO = 0.4F, TRAIN_MIN_DAMAGE = 5, TRAIN_DAMAGE_PER_RANK = 1.5F;
    /** Signals this close to the rail that was stepped on turn red. */
    public static final int SIGNAL_RANGE = 14;
    public static final double STRAPLING_HEALTH = 18, STRAPLING_ATTACK = 5, STRAPLING_SPEED = 0.26;
    public static final double CABLEGNAW_HEALTH = 22, CABLEGNAW_ATTACK = 6, CABLEGNAW_SPEED = 0.35;
    public static final double HALVORN_HEALTH = 160, HALVORN_ATTACK = 9, HALVORN_SPEED = 0.24, HALVORN_ARMOR = 4;

    // ---- Cold Foundry
    public static final int VENT_DELAY = 14, VENT_PAUSE = 50;
    public static final float VENT_PLAYER_RATIO = 0.1F, VENT_MOB_RATIO = 0.2F;
    public static final double VENT_LIFT = 1.05;
    public static final int TEMPER_TICKS = 1200, TEMPER_LEVEL = 0;
    public static final double TEMPER_NOISE_RANGE = 20;
    public static final double SLAGLING_HEALTH = 18, SLAGLING_ATTACK = 5, SLAGLING_SPEED = 0.32, SLAG_BURST_RANGE = 2.0;
    public static final double SPOILHEAP_HEALTH = 64, SPOILHEAP_ATTACK = 8, SPOILHEAP_SPEED = 0.22, SPOILHEAP_ARMOR = 10;
    public static final double BRONDT_HEALTH = 200, BRONDT_ATTACK = 11, BRONDT_SPEED = 0.22, BRONDT_ARMOR = 8;
    /** What gets through to Brondt while he glows, how close to water he may not come, and what the water does to him. */
    public static final float HOT_DAMAGE_TAKEN = 0.6F;
    public static final double QUENCH_RANGE = 3.0;
    public static final int QUENCH_STAGGER_TICKS = 60, QUENCH_COLD_TICKS = 260;

    // ---- Ledger Court
    /** At the last of this many calls the sentence falls; calls are forgotten after a while. */
    public static final int NAME_CALLS = 3, NAME_MEMORY_TICKS = 600;
    public static final float NAME_JUDGED_RATIO = 0.4F, NAME_PET_RATIO = 0.15F;
    public static final int BELL_RANGE = 12, BELL_PAUSE = 240, BELL_STAGGER_TICKS = 50;
    public static final double NAMEBEARER_HEALTH = 32, NAMEBEARER_ATTACK = 7, NAMEBEARER_SPEED = 0.25;
    public static final double CUDGELKIN_HEALTH = 52, CUDGELKIN_ATTACK = 8, CUDGELKIN_SPEED = 0.27, CUDGELKIN_ARMOR = 4;
    public static final double HAESOL_HEALTH = 210, HAESOL_ATTACK = 10, HAESOL_SPEED = 0.23, HAESOL_ARMOR = 6;

    // ---- Watching Stage
    public static final int FAVOR_TICKS = 400, FAVOR_PAUSE = 900;
    public static final double STARHUSK_HEALTH = 50, STARHUSK_ATTACK = 8, STARHUSK_SPEED = 0.27, STARHUSK_ARMOR = 8;
    public static final double VOIDHOUND_HEALTH = 34, VOIDHOUND_ATTACK = 8, VOIDHOUND_SPEED = 0.37;
    public static final double AURELITH_HEALTH = 250, AURELITH_ATTACK = 11, AURELITH_SPEED = 0.27, AURELITH_ARMOR = 8;

    // ---- the Hoarfrost Hold (§9g)
    public static final double BOWHAND_HEALTH = 26, BOWHAND_ATTACK = 6, BOWHAND_SPEED = 0.30;
    public static final double KNIFE_HEALTH = 28, KNIFE_ATTACK = 6.5, KNIFE_SPEED = 0.37;
    public static final double SNOWMAW_HEALTH = 64, SNOWMAW_ATTACK = 8, SNOWMAW_SPEED = 0.29, SNOWMAW_ARMOR = 4;
    public static final double HRAVANE_HEALTH = 220, HRAVANE_ATTACK = 10.5, HRAVANE_SPEED = 0.29, HRAVANE_ARMOR = 6;
    /** A lit brazier keeps the cold off this far around it, burns this long, and needs this long to dry. */
    public static final int THAW_RADIUS = 6, THAW_BURN_TICKS = 800, THAW_REST_TICKS = 600;
    /** Away from a fire one tick of cold is gained every this many ticks; vanilla freezes a hunter solid at 140. */
    public static final int COLD_STEP_TICKS = 5, COLD_WARNING = 70;
    /** How much cold a Hoarkin arrow and a Hoarkin knife leave behind. */
    public static final int FROST_ARROW_COLD = 55, FROST_KNIFE_COLD = 20, FROST_MAX = 200;
    /** A Snowmaw that charges into a wall sits down for this long. */
    public static final int WALL_CRASH_TICKS = 60;

    // ---- the Vacant Throne (§9g)
    public static final double OATH_HEALTH = 44, OATH_ATTACK = 7, OATH_SPEED = 0.29, OATH_ARMOR = 8;
    public static final double PENNANT_HEALTH = 38, PENNANT_ATTACK = 7.5, PENNANT_SPEED = 0.33, PENNANT_ARMOR = 5;
    public static final double CALDRITH_HEALTH = 230, CALDRITH_ATTACK = 11, CALDRITH_SPEED = 0.33, CALDRITH_ARMOR = 10;
    /** Hollow knights within this range share one oath; once it is broken everyone draws for this long. */
    public static final double OATH_RANGE = 24;
    public static final int OATH_BROKEN_TICKS = 400, OATH_SWORD_REST = 1200;
    /** The front half-angle Caldrith's guard covers, in degrees, and what a blow from behind it is worth. */
    public static final double GUARD_HALF_ANGLE = 75;
    public static final float GUARD_BACK_BONUS = 1.35F;

    // ---- the Pyrehold (§9h)
    /** Each storey lies this far above the one before, and its stair gets this much more room. */
    public static final int STOREY_RISE = 8, STOREY_GAP = 8;
    /** A click on the bars looks this far for the Tollkeeper who holds them. */
    public static final double TOLL_RANGE = 72;
    public static final double CINDLING_HEALTH = 18, CINDLING_ATTACK = 5, CINDLING_SPEED = 0.33;
    public static final double BAILIFF_HEALTH = 46, BAILIFF_ATTACK = 8, BAILIFF_SPEED = 0.29, BAILIFF_ARMOR = 7;
    public static final double CANTOR_HEALTH = 34, CANTOR_ATTACK = 7, CANTOR_SPEED = 0.24;
    /** The roll call: demons this near heal a share of their health and fight harder for a while. */
    public static final double ROLL_CALL_RANGE = 16;
    public static final float ROLL_CALL_HEAL = 0.15F;
    public static final int ROLL_CALL_TICKS = 140;
    /** Between a strong monster and a boss: every storey has one. */
    public static final double TOLLKEEPER_HEALTH = 110, TOLLKEEPER_ATTACK = 10, TOLLKEEPER_SPEED = 0.26, TOLLKEEPER_ARMOR = 8;
    public static final double IZKARATH_HEALTH = 270, IZKARATH_ATTACK = 11.5, IZKARATH_SPEED = 0.29, IZKARATH_ARMOR = 10;
    /** The hook catches whoever still stands on its line when it flies: half the line's width, and its length. */
    public static final double HAUL_HALF_WIDTH = 1.3, HAUL_RANGE = 25;
    /** White lightning falls every so many ticks for this long, each bolt warned this long ahead. */
    public static final int JUDGEMENT_TICKS = 72, JUDGEMENT_STEP = 9, JUDGEMENT_WARNING = 17;
    /** All debts due: how far it drags from, the radius to be out of, and the ticks to get out. */
    public static final double DEBTS_PULL = 26, DEBTS_RADIUS = 8;
    public static final int DEBTS_FUSE = 46;

    // ---- Veyrax eats (§9g)
    public static final double DEVOUR_RANGE = 22, DEVOUR_REACH = 6, DEVOUR_BELOW = 0.75;
    public static final float DEVOUR_HEAL = 0.12F;
    public static final int DEVOUR_LOST_STAGGER = 60, SCREECH_WORKERS = 2;

    /** Share of land gates that held one of the first four dens before 2026-12-23, for gates built back then. */
    private static final int OLD_DEN_CHANCE_PERCENT = 35, OLD_DEN_COUNT = 4;

    /** The dens a rank can open into. */
    public static List<Den> densFor(GateRank rank) { return densFor(rank, Den.values().length); }

    private static List<Den> densFor(GateRank rank, int firstDens) {
        List<Den> out = new ArrayList<>();
        for (Den d : Den.values()) if (d.ordinal() < firstDens && d.fits(rank)) out.add(d);
        return out;
    }

    /** The den behind gate {@code slot}, or null for one of the older mixed worlds. Fixed by slot and rank. */
    public static @Nullable Den roll(int slot, GateRank rank) { return roll(slot, densFor(rank), DEN_CHANCE_PERCENT); }

    /** What {@link #roll} gave when there were four dens: a dungeon already standing keeps the monsters it was built for. */
    public static @Nullable Den rollBeforeSecondDens(int slot, GateRank rank) {
        return roll(slot, densFor(rank, OLD_DEN_COUNT), OLD_DEN_CHANCE_PERCENT);
    }

    private static @Nullable Den roll(int slot, List<Den> dens, int percent) {
        if (dens.isEmpty()) return null;
        int h = Mth.murmurHash3Mixer(slot * 48271 + 11);
        if (Math.floorMod(h, 100) >= percent) return null;
        return dens.get(Math.floorMod(h / 100, dens.size()));
    }
}
