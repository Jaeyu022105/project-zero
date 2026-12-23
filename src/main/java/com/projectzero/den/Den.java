package com.projectzero.den;

import com.projectzero.gates.GateRank;
import com.projectzero.registry.ModEntities;
import com.projectzero.wave.WaveEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The den gates (DESIGN-DOCUMENT §9d to §9h): dungeons where one people lives, with its own rock, its own monsters
 * and its own ruler, next to the older worlds that mix several families.
 */
public enum Den {
    /** An ant nest chewed out of the dark; the queen lies in the last chamber, and at A and S so does her heir. */
    AMBER_NEST(8, "amber_nest", GateRank.B, GateRank.A, GateRank.S),
    /** A cave wrapped in silk from floor to roof. */
    PALE_HOLLOW(9, "pale_hollow", GateRank.D, GateRank.C),
    /** A drowned snake temple. */
    SERPENT_MIRE(10, "serpent_mire", GateRank.C, GateRank.B),
    /** A high orc hold behind palisades. */
    WARHOLD(11, "orc_warhold", GateRank.B, GateRank.A),
    /** A labyrinth somebody is still designing, full of traps that do not care whom they hit. */
    DRAFTED_HALLS(12, "drafted_halls", GateRank.C, GateRank.B, GateRank.A),
    /** A king's tomb: treasure on every stand, and a guard for every treasure. */
    RELIC_TOMB(13, "relic_tomb", GateRank.D, GateRank.C, GateRank.B),
    /** A theatre whose puppets carried on after the audience left. */
    LAST_PLAYHOUSE(14, "last_playhouse", GateRank.D, GateRank.C),
    /** Not a cave at all: the inside of something that swallowed the gate. */
    SWALLOWED_DEEP(15, "swallowed_deep", GateRank.B, GateRank.A, GateRank.S),
    /** An underground station that is on no map, where the last train is still running. */
    LOST_LINE(16, "lost_line", GateRank.E, GateRank.D, GateRank.C),
    /** A smithy that lost its master's fire but not his orders. */
    COLD_FOUNDRY(17, "cold_foundry", GateRank.C, GateRank.B),
    /** The office where the names of the dead are read out. */
    LEDGER_COURT(18, "ledger_court", GateRank.B, GateRank.A),
    /** A stage under a sky full of eyes, for an audience that hands out favours. */
    WATCHING_STAGE(19, "watching_stage", GateRank.A, GateRank.S),
    /** The winter hold of a birch-skinned people; without a fire the cold itself is an enemy. */
    HOARFROST_HOLD(20, "hoarfrost_hold", GateRank.B, GateRank.A),
    /** Hollow knights guarding a seat nobody has sat on for an age. They fight one at a time, if you let them. */
    VACANT_THRONE(21, "vacant_throne", GateRank.C, GateRank.B, GateRank.A),
    /** A demon castle climbed storey by storey; every stair is barred until its Tollkeeper has fallen. */
    PYREHOLD(22, "pyrehold", GateRank.A, GateRank.S);

    // New dens go at the end: DenRules.rollBeforeSecondDens relies on the first four.

    /** Index into {@code GateDungeonArena.world}. */
    public final int world;
    public final String id;
    private final Set<GateRank> ranks;

    Den(int world, String id, GateRank first, GateRank... more) {
        this.world = world;
        this.id = id;
        this.ranks = EnumSet.of(first, more);
    }

    /** Whether each room lies a storey above the one before it, with barred stairs between them (§9h). */
    public boolean climbs() { return this == PYREHOLD; }

    /** Rooms somebody built: straight walls, flat floors and level roofs instead of caves. */
    public boolean builtRooms() {
        return ordinal() >= DRAFTED_HALLS.ordinal() && this != SWALLOWED_DEEP;
    }

    public boolean fits(GateRank rank) {
        return ranks.contains(rank);
    }

    public static @Nullable Den byWorld(int world) {
        for (Den d : values()) if (d.world == world) return d;
        return null;
    }

    public static @Nullable Den byId(String id) {
        for (Den d : values()) if (d.id.equals(id)) return d;
        return null;
    }

    /** Monsters of this den; a type listed twice is twice as common. */
    public List<EntityType<?>> monsters() {
        return switch (this) {
            case AMBER_NEST -> List.of(DenEntities.AMBERJAW_WORKER.get(), DenEntities.AMBERJAW_WORKER.get(),
                    DenEntities.AMBERJAW_SOLDIER.get(), DenEntities.AMBERJAW_SOLDIER.get(),
                    DenEntities.AMBERJAW_SPITTER.get(), DenEntities.AMBERJAW_DRONE.get());
            case PALE_HOLLOW -> List.of(DenEntities.WEBSTALKER.get(), DenEntities.WEBSTALKER.get(),
                    DenEntities.WEBSTALKER.get(), ModEntities.SILKFANG_BROOD.get(), ModEntities.SILKFANG_BROOD.get(),
                    ModEntities.LOOM_MATRON.get(), ModEntities.GRAVEMOTH.get());
            case SERPENT_MIRE -> List.of(DenEntities.MIRE_ADDER.get(), DenEntities.MIRE_ADDER.get(),
                    DenEntities.MIRE_ADDER.get(), ModEntities.SCALEKIN_WARRIOR.get(), ModEntities.SCALEKIN_SPITTER.get(),
                    ModEntities.SCALEKIN_BROOD_PRIEST.get(), ModEntities.BOG_SLIME.get());
            case WARHOLD -> List.of(ModEntities.ORC_BRUTE.get(), ModEntities.ORC_BRUTE.get(),
                    ModEntities.ORC_RAVAGER.get(), ModEntities.ORC_RAVAGER.get(), ModEntities.ORC_BONECALLER.get(),
                    ModEntities.WARG_RIDER.get(), ModEntities.WARG.get(), DenEntities.ORC_DRUMMER.get());
            case DRAFTED_HALLS -> List.of(DenEntities.CALLIPER.get(), DenEntities.CALLIPER.get(), DenEntities.CALLIPER.get(),
                    DenEntities.PLINTHGUARD.get(), DenEntities.PLINTHGUARD.get(), WaveEntities.GLYPH_WARDEN.get());
            case RELIC_TOMB -> List.of(DenEntities.GILT_WARDEN.get(), DenEntities.GILT_WARDEN.get(), DenEntities.GILT_WARDEN.get(),
                    DenEntities.URNLING.get(), DenEntities.URNLING.get(), DenEntities.URNLING.get(), WaveEntities.COFFER_MAW.get());
            case LAST_PLAYHOUSE -> List.of(DenEntities.STRINGLING.get(), DenEntities.STRINGLING.get(), DenEntities.STRINGLING.get(),
                    DenEntities.UNDERSTUDY.get(), DenEntities.UNDERSTUDY.get());
            case SWALLOWED_DEEP -> List.of(DenEntities.PALECELL.get(), DenEntities.PALECELL.get(), DenEntities.PALECELL.get(),
                    DenEntities.LASHWORM.get(), DenEntities.LASHWORM.get(), WaveEntities.RIFTLEECH.get());
            case LOST_LINE -> List.of(DenEntities.STRAPLING.get(), DenEntities.STRAPLING.get(), DenEntities.STRAPLING.get(),
                    DenEntities.CABLEGNAW.get(), DenEntities.CABLEGNAW.get());
            case COLD_FOUNDRY -> List.of(DenEntities.SLAGLING.get(), DenEntities.SLAGLING.get(), DenEntities.SLAGLING.get(),
                    DenEntities.SPOILHEAP.get(), DenEntities.SPOILHEAP.get());
            case LEDGER_COURT -> List.of(DenEntities.NAMEBEARER.get(), DenEntities.NAMEBEARER.get(), DenEntities.CUDGELKIN.get(),
                    DenEntities.CUDGELKIN.get(), DenEntities.CUDGELKIN.get());
            case WATCHING_STAGE -> List.of(DenEntities.STARHUSK.get(), DenEntities.STARHUSK.get(), DenEntities.STARHUSK.get(),
                    DenEntities.VOIDHOUND.get(), DenEntities.VOIDHOUND.get());
            case HOARFROST_HOLD -> List.of(DenEntities.HOARKIN_ARCHER.get(), DenEntities.HOARKIN_ARCHER.get(), DenEntities.HOARKIN_BLADE.get(),
                    DenEntities.HOARKIN_BLADE.get(), DenEntities.SNOWMAW.get());
            case VACANT_THRONE -> List.of(DenEntities.OATH_HOLLOW.get(), DenEntities.OATH_HOLLOW.get(), DenEntities.OATH_HOLLOW.get(),
                    DenEntities.PENNANT_HOLLOW.get(), DenEntities.PENNANT_HOLLOW.get());
            // The Tollkeepers are not in this list: each barred storey gets exactly one (GateDungeonArena.populate).
            case PYREHOLD -> List.of(DenEntities.CINDLING.get(), DenEntities.CINDLING.get(), DenEntities.PYRE_BAILIFF.get(),
                    DenEntities.PYRE_BAILIFF.get(), DenEntities.PYRE_BAILIFF.get(), DenEntities.PYRE_CANTOR.get());
        };
    }

    public EntityType<? extends Mob> boss() {
        return switch (this) {
            case AMBER_NEST -> DenEntities.OSSARA.get();
            case PALE_HOLLOW -> DenEntities.VELMIRA.get();
            case SERPENT_MIRE -> DenEntities.SYTHRA.get();
            case WARHOLD -> DenEntities.URZHAK.get();
            case DRAFTED_HALLS -> DenEntities.ORVANE.get();
            case RELIC_TOMB -> DenEntities.MERRAKHEN.get();
            case LAST_PLAYHOUSE -> DenEntities.CORVELLE.get();
            case SWALLOWED_DEEP -> DenEntities.GHORRUM.get();
            case LOST_LINE -> DenEntities.HALVORN.get();
            case COLD_FOUNDRY -> DenEntities.BRONDT.get();
            case LEDGER_COURT -> DenEntities.HAESOL.get();
            case WATCHING_STAGE -> DenEntities.AURELITH.get();
            case HOARFROST_HOLD -> DenEntities.HRAVANE.get();
            case VACANT_THRONE -> DenEntities.CALDRITH.get();
            case PYREHOLD -> DenEntities.IZKARATH.get();
        };
    }
}
