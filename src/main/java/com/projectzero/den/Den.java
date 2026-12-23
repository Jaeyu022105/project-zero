package com.projectzero.den;

import com.projectzero.gates.GateRank;
import com.projectzero.registry.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The four den gates (DESIGN-DOCUMENT §9d): dungeons where one people lives, with its own rock, its own monsters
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
    WARHOLD(11, "orc_warhold", GateRank.B, GateRank.A);

    /** Index into {@code GateDungeonArena.world}. */
    public final int world;
    public final String id;
    private final Set<GateRank> ranks;

    Den(int world, String id, GateRank first, GateRank... more) {
        this.world = world;
        this.id = id;
        this.ranks = EnumSet.of(first, more);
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
        };
    }

    public EntityType<? extends Mob> boss() {
        return switch (this) {
            case AMBER_NEST -> DenEntities.OSSARA.get();
            case PALE_HOLLOW -> DenEntities.VELMIRA.get();
            case SERPENT_MIRE -> DenEntities.SYTHRA.get();
            case WARHOLD -> DenEntities.URZHAK.get();
        };
    }
}
