package com.projectzero.worldgen.continent;

import com.projectzero.ProjectZero;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.jetbrains.annotations.Nullable;

/**
 * The continents (DESIGN-DOCUMENT §16g, §36). Each one is its own dimension with its own land, biomes and
 * civilization theme. The overworld is the first; code that used to ask "is this the overworld?" for towns, rail,
 * stations or gates asks {@link #isContinent} instead.
 */
public enum Continent {
    /** The overworld. Its towns are one huge kingdom (§36c). */
    FIRST(1, Level.OVERWORLD, 0L),
    /** The advanced continent: every town, from the smallest up, is modern (§36b). */
    SECOND(2, ResourceKey.create(Registries.DIMENSION, ProjectZero.id("continent_two")), 0x5EC07D2C0A7134B9L),
    /** Mountain and sky temples: ranges that rise through a sea of clouds, temple towns in the valleys (§36e). */
    THIRD(3, ResourceKey.create(Registries.DIMENSION, ProjectZero.id("continent_three")), 0x3A91C6E85D20F74BL),
    /** Nordic islands and volcanoes in a rough sea, joined by ships (§36k). */
    FOURTH(4, ResourceKey.create(Registries.DIMENSION, ProjectZero.id("continent_four")), 0x71D3B80E4FA6259CL);

    private final int number;
    private final ResourceKey<Level> dimension;
    private final long salt;

    Continent(int number, ResourceKey<Level> dimension, long salt) {
        this.number = number;
        this.dimension = dimension;
        this.salt = salt;
    }

    public int number() { return number; }
    public ResourceKey<Level> dimension() { return dimension; }

    /**
     * The seed this continent's towns are worked out from. All dimensions share the world seed, so without this two
     * continents would plan (and cache) the same town at the same place. The first continent's is the plain world seed.
     */
    public long townSeed(long worldSeed) {
        return worldSeed ^ salt;
    }

    /** The other way round: the world seed behind {@link #townSeed}. */
    public long worldSeed(long townSeed) {
        return townSeed ^ salt;
    }

    /**
     * The smallest civilization tier with trains. The third continent's hamlets are reached on foot, and the islands of the
     * fourth have no trains at all (owner 2026-12-26).
     */
    public int railFrom() { return this == FOURTH ? 5 : this == THIRD ? 2 : 1; }

    public boolean hasTrains() { return railFrom() <= 4; }

    public String translationKey() { return "continent.projectzero." + number; }

    public static @Nullable Continent byNumber(int number) {
        for (Continent c : values()) if (c.number == number) return c;
        return null;
    }

    public static @Nullable Continent of(ResourceKey<Level> dimension) {
        for (Continent c : values()) if (c.dimension.equals(dimension)) return c;
        return null;
    }

    public static @Nullable Continent of(Level level) {
        return of(level.dimension());
    }

    public static boolean isContinent(@Nullable Level level) {
        return level != null && of(level) != null;
    }

    /** The continent this level is, or the first one for every other dimension. */
    public static Continent orFirst(@Nullable Level level) {
        Continent c = level == null ? null : of(level);
        return c == null ? FIRST : c;
    }

    /** For worldgen, where only the generator is known: our own biome source says which continent it lays out. */
    public static Continent of(ChunkGenerator generator) {
        if (generator.getBiomeSource() instanceof ContinentBiomeSource source) {
            Continent c = byNumber(source.continentNumber());
            if (c != null) return c;
        }
        if (generator.getBiomeSource() instanceof SkyBiomeSource) return THIRD;
        if (generator.getBiomeSource() instanceof IsleBiomeSource) return FOURTH;
        return FIRST;
    }
}
