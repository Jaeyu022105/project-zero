package com.projectzero.sea.swell;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;

/**
 * The kinds of water there are and how each behaves (DESIGN-DOCUMENT §36l), told by the biome. Only water that
 * {@link SeaCover} finds joined to a wide sea has waves; everything else is moved by the wind alone.
 */
public enum SeaKind {
    /** Far from land: the full swell, clear navy blue. */
    DEEP(1F, 1F, 1F, 1F),
    OCEAN(0.88F, 0.95F, 1F, 0.8F),
    /** Cold water is full of small life: greener and darker. The wind over it is hard and it breaks early. */
    COLD(1F, 1.3F, 1.7F, 1.4F),
    LUKEWARM(0.75F, 0.8F, 0.65F, 0.6F),
    /** A lagoon: a low lazy swell, and so clear that the floor shows far down. */
    WARM(0.55F, 0.6F, 0.4F, 0.3F),
    /** Water about to freeze is thick: it only heaves, and hardly a ripple runs over it. */
    FROZEN(0.4F, 0.3F, 1.4F, 0.1F),
    RIVER(0F, 0.8F, 1.6F, 0F),
    /** Peat water: nearly still, brown and hard to see into. */
    SWAMP(0F, 0.2F, 4F, 0F),
    LAKE(0F, 0.55F, 1.1F, 0F);

    /** Share of the swell, of the wind's ripples, how fast the water swallows light, and how readily it breaks white. */
    public final float waves, chop, murk, caps;

    SeaKind(float waves, float chop, float murk, float caps) {
        this.waves = waves;
        this.chop = chop;
        this.murk = murk;
        this.caps = caps;
    }

    public static SeaKind of(Holder<Biome> biome) {
        String name = biome.unwrapKey().map(ResourceKey::location).map(l -> l.getPath()).orElse("");
        if (biome.is(SeaCover.SEA)) {
            if (name.contains("frozen") || name.contains("snowy")) return FROZEN;
            if (name.contains("cold") || name.contains("fjord") || name.contains("black_strand")) return COLD;
            if (name.contains("lukewarm") || name.contains("karst_bay")) return LUKEWARM;
            if (name.contains("warm")) return WARM;
            return name.contains("deep") ? DEEP : OCEAN;
        }
        if (biome.is(BiomeTags.IS_RIVER)) return RIVER;
        for (String s : new String[]{"swamp", "marsh", "bog", "drowned"}) if (name.contains(s)) return SWAMP;
        return LAKE;
    }
}
