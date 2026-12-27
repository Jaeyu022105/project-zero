package com.projectzero.koi;

import net.minecraft.util.RandomSource;

/** The koi's colour kinds. Each has {@link #SHEETS} drawn patterns (tools/mobs/koi.py), so two of a kind rarely match. */
public enum KoiVariety {
    KOHAKU("kohaku", 24), SANKE("sanke", 16), SHOWA("showa", 12), TANCHO("tancho", 3), BEKKO("bekko", 8), UTSURI("utsuri", 8),
    ASAGI("asagi", 8), OGON("ogon", 6), PLATINUM("platinum", 5), CHAGOI("chagoi", 9), KARASU("karasu", 5),
    /** Lines of light on indigo: a koi that has lived near raw mana. */
    MANAKOI("manakoi", 1);

    public static final int SHEETS = 3;
    private static final KoiVariety[] ALL = values();

    private final String id;
    private final int weight;

    KoiVariety(String id, int weight) {
        this.id = id;
        this.weight = weight;
    }

    public String id() { return id; }

    public static KoiVariety byIndex(int i) {
        return ALL[Math.floorMod(i, ALL.length)];
    }

    public static KoiVariety roll(RandomSource r) {
        int total = 0;
        for (KoiVariety v : ALL) total += v.weight;
        int k = r.nextInt(total);
        for (KoiVariety v : ALL) if ((k -= v.weight) < 0) return v;
        return KOHAKU;
    }

    /** A fry takes after one parent; now and then something neither of them was. */
    public static KoiVariety child(KoiVariety a, KoiVariety b, RandomSource r) {
        return r.nextFloat() < KoiRules.MUTATION ? roll(r) : r.nextBoolean() ? a : b;
    }
}
