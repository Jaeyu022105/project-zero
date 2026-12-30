package com.projectzero.arena;

import com.projectzero.gates.GateRank;
import com.projectzero.registry.ModEntities;
import net.minecraft.world.entity.EntityType;

import java.util.List;
import java.util.function.Supplier;

/** Every number of the arenas (DESIGN-DOCUMENT §16d). Starting values, to be tuned with the economy. */
public final class ArenaRules {
    private ArenaRules() {}

    private static final long[] FEE = {30, 70, 160, 350, 800, 1800};
    private static final long[] PRIZE = {110, 260, 600, 1300, 2800, 6200};
    public static long fee(GateRank r) { return FEE[r.ordinal()]; }

    /** Won bouts a day at the full prize; after that the crowd has seen you and it halves. */
    public static final int FULL_PRIZES_A_DAY = 3;
    public static long prize(GateRank r, int wonToday) { return wonToday < FULL_PRIZES_A_DAY ? PRIZE[r.ordinal()] : PRIZE[r.ordinal()] / 2; }

    /** Points for the ladder. A lost bout costs a third of what a won one gives. */
    public static int points(GateRank r) { return 10 << r.ordinal(); }

    public static final int WAVES = 3;
    /** Monsters in each wave; the last wave is led by a champion. */
    public static int waveSize(int wave) { return 2 + wave; }
    public static final double CHAMPION_HEALTH = 2.0;
    public static final double XP_SHARE = 0.25;

    public static final int COUNTDOWN = 100, BETWEEN_WAVES = 80;
    /** Off the sand for longer than this gives the bout up. Nothing ever holds a fighter in. */
    public static final int GRACE_OFF_SAND = 60;
    /** A bout nobody ends: the monsters win. */
    public static final int LONGEST = 20 * 60 * 8;
    public static final int CROWD = 18;
    public static final double CHALLENGE_REACH = 48;

    /** Who fights at each rank. They fit on the sand, walk, and don't tunnel, fly or call others. */
    private static final List<List<Supplier<? extends EntityType<?>>>> FIGHTERS = List.of(
            List.of(ModEntities.GOBLIN_CUTTER, ModEntities.GOBLIN_CUTTER, ModEntities.GOBLIN_SLINGER),
            List.of(ModEntities.GOBLIN_CUTTER, ModEntities.HOBGOBLIN_SPEARMAN, ModEntities.HOBGOBLIN_SHIELDBEARER, ModEntities.GOBLIN_HEXER),
            List.of(ModEntities.HOBGOBLIN_SPEARMAN, ModEntities.WARG, ModEntities.ORC_BRUTE, ModEntities.ORC_RAVAGER),
            List.of(ModEntities.ORC_BRUTE, ModEntities.ORC_RAVAGER, ModEntities.WARG, ModEntities.SCALEKIN_WARRIOR, ModEntities.VOWLESS_SWORN),
            List.of(ModEntities.DUSK_BLADE, ModEntities.DUSK_ARCHER, ModEntities.VOWLESS_SWORN, ModEntities.SCALEKIN_WARRIOR),
            List.of(ModEntities.DUSK_BLADE, ModEntities.DUSK_WARDEN, ModEntities.DUSKBORN_SPELLBLADE, ModEntities.VOWLESS_LANCER));
    private static final List<Supplier<? extends EntityType<?>>> CHAMPIONS = List.of(ModEntities.HOBGOBLIN_SPEARMAN, ModEntities.HOBGOBLIN_SHIELDBEARER,
            ModEntities.ORC_BRUTE, ModEntities.VOWLESS_SWORN, ModEntities.DUSK_WARDEN, ModEntities.DUSKBORN_SPELLBLADE);

    public static EntityType<?> fighter(GateRank r, net.minecraft.util.RandomSource random) {
        var l = FIGHTERS.get(r.ordinal());
        return l.get(random.nextInt(l.size())).get();
    }

    public static EntityType<?> champion(GateRank r) { return CHAMPIONS.get(r.ordinal()).get(); }
}
