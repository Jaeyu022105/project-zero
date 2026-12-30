package com.projectzero.association.escort;

import com.projectzero.association.HunterRank;
import com.projectzero.gates.GateRank;
import com.projectzero.registry.ModEntities;
import com.projectzero.worldgen.town.TownJob;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

/** Numbers of the escort contracts (DESIGN-DOCUMENT.md §11). */
public final class EscortRules {
    private EscortRules() {}

    public static final double CLIENT_HEALTH = 40.0;
    public static final double CLIENT_HEALTH_PER_RANK = 20.0;
    public static final double CLIENT_SPEED = 0.30;
    /** How near the client keeps to their hunter. */
    public static final double FOLLOW_START = 4.0, FOLLOW_STOP = 2.5;
    /** Beyond this the client stops and waits to be fetched. */
    public static final double LOST = 48.0;
    /** Left behind by a ledge or a river, they catch up when this far off and no way is found. */
    public static final double CATCH_UP = 16.0;
    public static final double ARRIVE = 10.0;
    /** The destination lies at least this far outside the town the job starts in. */
    public static final int OUT_OF_TOWN = 120;
    /** Ambushes wait at these parts of the way. */
    public static final double[] AMBUSH_AT = {0.35, 0.72};
    public static final int AMBUSH_MIN = 2;
    public static final double AMBUSH_NEAR = 13, AMBUSH_FAR = 19;
    /** Health the client gets back every second while nobody has hit them for a while. */
    public static final float REST_HEAL = 1.0F;
    public static final int REST_AFTER_TICKS = 160;

    public static int ambushSize(HunterRank rank, int stage) {
        return AMBUSH_MIN + stage + rank.ordinal() / 2;
    }

    public static TownJob clientJob(String target) {
        return switch (target) {
            case "pilgrim" -> TownJob.PRIEST;
            case "surveyor" -> TownJob.SCHOLAR;
            case "envoy" -> TownJob.COMMUTER;
            default -> TownJob.TRAVELLER;
        };
    }

    public static GateRank mobRank(HunterRank rank) {
        return GateRank.values()[Math.min(GateRank.values().length - 1, rank.ordinal())];
    }

    public static EntityType<? extends Mob> ambusher(HunterRank rank, RandomSource rnd) {
        return switch (rank) {
            case E, D -> rnd.nextInt(3) == 0 ? ModEntities.GOBLIN_SLINGER.get() : ModEntities.GOBLIN_CUTTER.get();
            case C -> rnd.nextInt(3) == 0 ? ModEntities.HOBGOBLIN_SHIELDBEARER.get() : ModEntities.HOBGOBLIN_SPEARMAN.get();
            case B -> rnd.nextInt(3) == 0 ? ModEntities.WARG.get() : ModEntities.ORC_RAVAGER.get();
            case A, S -> rnd.nextInt(3) == 0 ? ModEntities.DUSK_ARCHER.get() : ModEntities.DUSK_BLADE.get();
        };
    }
}
