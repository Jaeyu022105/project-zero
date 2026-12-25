package com.projectzero.mobs.drake;

import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

import java.util.UUID;

/**
 * What sets one wyrm apart from the next of its kind (DESIGN-DOCUMENT §40): the size of its horns, spines, frills and
 * tail fan, its markings and a slight cast of its hide. Read from the animal's own id, which the game keeps and sends to
 * every client, so it looks the same for everyone and for its whole life, and nothing has to be saved.
 *
 * @param marks 0 none, 1 stripes, 2 dapples, 3 mantle
 */
public record WyrmGenes(float horns, float spines, float frill, float fan, int marks, int tint) {
    public static WyrmGenes of(UUID id) {
        long h = mix(id.getMostSignificantBits() ^ Long.rotateLeft(id.getLeastSignificantBits(), 29));
        float horns = 0.75F + 0.80F * unit(h, 0), spines = 0.60F + 1.05F * unit(h, 8);
        float frill = 0.75F + 0.65F * unit(h, 16), fan = 0.85F + 0.45F * unit(h, 24);
        float m = unit(h, 32);
        int marks = m < 0.31F ? 0 : m < 0.56F ? 1 : m < 0.80F ? 2 : 3;
        // darker or paler, warmer or cooler, never another colour
        float light = 0.80F + 0.20F * unit(h, 40), warm = (unit(h, 48) - 0.5F) * 0.12F;
        int tint = FastColor.ARGB32.color(255, channel(light + warm), channel(light), channel(light - warm));
        return new WyrmGenes(horns, spines, frill, fan, marks, tint);
    }

    private static int channel(float v) {
        return Mth.clamp(Math.round(v * 255F), 0, 255);
    }

    private static float unit(long h, int shift) {
        return ((h >>> shift) & 0xFF) / 255F;
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
