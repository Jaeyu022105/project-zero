package com.projectzero.continent;

import com.projectzero.ProjectZero;
import com.projectzero.affinity.DamageTag;
import com.projectzero.gates.GateRank;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameRules;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * What makes each continent hard in its own way (DESIGN-DOCUMENT §16g, §16i, §16k): its level band, the ranks its gates
 * and wild monsters roll, its hostile trait, and what its monsters resist and fear. All starting numbers; the balance
 * pass comes later. Static on purpose: the world creation screen shows them before any world (and its data) is loaded.
 */
public enum ContinentRules {
    /** Bands from §16i. Gate weights are percent for E, D, C, B, A, S. */
    ONE(Continent.FIRST, 1, 50, HostileTrait.NONE, null, null,
            new int[]{42, 29, 18, 9, 2, 0}, null),
    TWO(Continent.SECOND, 45, 80, HostileTrait.MANA_PRESSURE, DamageTag.HEX, DamageTag.FROST,
            new int[]{0, 5, 20, 46, 25, 4}, new int[]{0, 0, 55, 45, 0, 0}),
    THREE(Continent.THIRD, 75, 100, HostileTrait.THIN_AIR, DamageTag.STORM, DamageTag.BLIGHT,
            new int[]{0, 0, 5, 27, 46, 22}, new int[]{0, 0, 0, 65, 35, 0}),
    FOUR(Continent.FOURTH, 100, 120, HostileTrait.BITTER_COLD, DamageTag.FROST, DamageTag.SUN,
            new int[]{0, 0, 0, 12, 40, 48}, new int[]{0, 0, 0, 20, 65, 15});

    /** Hostile traits, and wild monsters scaled into a continent's band. */
    public static final GameRules.Key<GameRules.BooleanValue> RULE_HOSTILE_LANDS =
            GameRules.register("projectzero:hostileLands", GameRules.Category.MOBS, GameRules.BooleanValue.create(true));
    /** Seals needed to fly on, and the lock on mythical bosses. Off: the C-rank licence is enough, as before. */
    public static final GameRules.Key<GameRules.BooleanValue> RULE_SEALS =
            GameRules.register("projectzero:continentSeals", GameRules.Category.PLAYER, GameRules.BooleanValue.create(true));
    /** Where new players awaken: 1 to 4, or 0 to ask each of them. */
    public static final GameRules.Key<GameRules.IntegerValue> RULE_START =
            GameRules.register("projectzero:startContinent", GameRules.Category.SPAWNING, GameRules.IntegerValue.create(0));

    /** A boss whose earlier seals the attacker lacks cannot be brought below this share of its health. */
    public static final float LOCKED_HEALTH = 0.5F;
    /** Gates to clear for the seal of a continent that has no mythical boss yet, and the lowest rank that counts. */
    public static final int TRIAL_GATES = 5;
    public static final GateRank TRIAL_RANK = GateRank.B;
    /** Everyone who fought and still stands this near shares in a boss's defeat. */
    public static final double SHARE_RADIUS = 256.0;

    /**
     * The land round a frontier town (Tier 1) stays gentler on the harder continents, so that somebody who awakens
     * there has a place to grow: distance from the town's edge up to which each rank is the highest.
     */
    private static final int[] RING = {140, 320, 620};

    private final Continent continent;
    private final int minLevel, maxLevel;
    private final HostileTrait trait;
    private final @Nullable DamageTag resists, fears;
    private final int[] gates;
    private final int @Nullable [] wild;
    private final TagKey<EntityType<?>> bosses;

    ContinentRules(Continent continent, int minLevel, int maxLevel, HostileTrait trait, @Nullable DamageTag resists,
                   @Nullable DamageTag fears, int[] gates, int @Nullable [] wild) {
        this.continent = continent;
        this.minLevel = minLevel;
        this.maxLevel = maxLevel;
        this.trait = trait;
        this.resists = resists;
        this.fears = fears;
        this.gates = gates;
        this.wild = wild;
        this.bosses = TagKey.create(Registries.ENTITY_TYPE, ProjectZero.id("world_bosses/continent_" + continent.number()));
    }

    /** Loads the class so the gamerules exist before any world does. */
    public static void init() {}

    public static ContinentRules of(Continent c) { return values()[c.ordinal()]; }

    public static ContinentRules byNumber(int n) { return values()[Math.max(1, Math.min(values().length, n)) - 1]; }

    public Continent continent() { return continent; }
    public int number() { return continent.number(); }
    public int minLevel() { return minLevel; }
    public int maxLevel() { return maxLevel; }
    public HostileTrait trait() { return trait; }
    public @Nullable DamageTag resists() { return resists; }
    public @Nullable DamageTag fears() { return fears; }

    /**
     * The mythical bosses whose defeat earns this continent's seal: {@code #projectzero:world_bosses/continent_<n>}.
     * A new world boss joins by being added to that tag; seals already earned stay earned.
     */
    public TagKey<EntityType<?>> bosses() { return bosses; }

    public List<EntityType<?>> bossTypes() {
        List<EntityType<?>> l = new ArrayList<>();
        for (var h : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getTagOrEmpty(bosses)) l.add(h.value());
        return l;
    }

    public static @Nullable ContinentRules ofBoss(EntityType<?> type) {
        for (ContinentRules r : values()) if (type.is(r.bosses)) return r;
        return null;
    }

    public Component title() { return Component.translatable(continent.translationKey()); }
    public Component theme() { return Component.translatable("continent.projectzero." + number() + ".theme"); }
    /** "45-80", or "100+" for the last one. */
    public String band() { return this == FOUR ? minLevel + "+" : minLevel + "-" + maxLevel; }

    // ------------------------------------------------------------------ ranks

    public GateRank gateRank(RandomSource random) { return roll(gates, random); }

    public int[] gateWeights() { return gates.clone(); }

    /** The rank a wild monster gets here, or null on a continent that leaves them as they are. */
    public @Nullable GateRank wildRank(RandomSource random) { return wild == null ? null : roll(wild, random); }

    /** A level of that rank inside the band, or as near below it as the rank goes. */
    public int level(GateRank rank, RandomSource random) {
        int lo = Math.max(minLevel, rank.minLevel()), hi = Math.min(maxLevel, this == FOUR ? 110 : rank.maxLevel());
        if (hi < lo) return hi - random.nextInt(6); // a rank that ends below the band: its strongest
        return lo + random.nextInt(hi - lo + 1);
    }

    private static GateRank roll(int[] weights, RandomSource random) {
        int r = random.nextInt(100), acc = 0;
        for (int i = 0; i < weights.length; i++) {
            acc += weights[i];
            if (r < acc) return GateRank.values()[i];
        }
        return GateRank.values()[weights.length - 1];
    }

    /** The highest rank allowed this far (blocks) from the edge of the nearest frontier town: E, D, C, then no limit. */
    public static GateRank ringCap(double fromTown) {
        for (int i = 0; i < RING.length; i++) if (fromTown <= RING[i]) return GateRank.values()[i];
        return GateRank.S;
    }

    public static double ringReach() { return RING[RING.length - 1]; }
}
