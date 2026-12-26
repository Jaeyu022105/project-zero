package com.projectzero.worldgen.continent;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.projectzero.worldgen.ModBiomes;
import com.projectzero.worldgen.terrain.IsleLandFunction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

/**
 * The fourth continent's biomes (DESIGN-DOCUMENT §36k), read from the land itself like {@link SkyBiomeSource}: first
 * whether a volcano or the ice made the ground, then sea or land and how high it stands, then warmth and wetness.
 */
public final class IsleBiomeSource extends BiomeSource {
    public static final MapCodec<IsleBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            RegistryOps.<Biome, IsleBiomeSource>retrieveGetter(Registries.BIOME)).apply(i, IsleBiomeSource::new));

    @SuppressWarnings("unchecked")
    private static final ResourceKey<Biome>[] ALL = new ResourceKey[]{
            ModBiomes.GREENHOLM, ModBiomes.LING_MOOR, ModBiomes.BIRKSHADE, ModBiomes.PINEFELL, ModBiomes.GREYFELL,
            ModBiomes.WHITEFELL, ModBiomes.HOARCAP, ModBiomes.BLACK_STRAND, ModBiomes.FJORD, ModBiomes.CINDERLANDS,
            ModBiomes.EMBERFLOW, ModBiomes.MOSSLAVA, ModBiomes.CRATER_LAKE,
            Biomes.COLD_OCEAN, Biomes.DEEP_COLD_OCEAN, Biomes.LUSH_CAVES, Biomes.DRIPSTONE_CAVES, Biomes.DEEP_DARK};

    private final Map<ResourceKey<Biome>, Holder<Biome>> biomes = new HashMap<>();

    private IsleBiomeSource(HolderGetter<Biome> lookup) {
        for (ResourceKey<Biome> key : ALL) biomes.put(key, lookup.getOrThrow(key));
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.of(ALL).map(biomes::get);
    }

    @Override
    public Holder<Biome> getNoiseBiome(int qx, int qy, int qz, Climate.Sampler sampler) {
        Climate.TargetPoint t = sampler.sample(qx, qy, qz);
        int y = QuartPos.toBlock(qy);
        double ground = Climate.unquantizeCoord(t.depth()) * IsleLandFunction.BLOCKS_PER_DEPTH + y;
        return biomes.get(pick(y, ground, Climate.unquantizeCoord(t.continentalness()), Climate.unquantizeCoord(t.erosion()),
                Climate.unquantizeCoord(t.weirdness()), Climate.unquantizeCoord(t.temperature()), Climate.unquantizeCoord(t.humidity())));
    }

    private static ResourceKey<Biome> pick(int y, double ground, double land, double ranges, double form, double warmth, double wet) {
        if (y < ground - 48) {
            if (y < -16 && ranges > 0.75) return Biomes.DEEP_DARK;
            if (wet > 0.35) return Biomes.LUSH_CAVES;
            if (wet < -0.45) return Biomes.DRIPSTONE_CAVES;
        }
        if (form > IsleLandFunction.MOLTEN && ground > 64) return ModBiomes.EMBERFLOW;
        if (form > IsleLandFunction.LAKE && form < IsleLandFunction.MOLTEN) return ModBiomes.CRATER_LAKE;
        if (ground < 62) return land > 0.01 ? ModBiomes.FJORD : ground < 28 ? Biomes.DEEP_COLD_OCEAN : Biomes.COLD_OCEAN;
        if (form > IsleLandFunction.ASH) return ModBiomes.CINDERLANDS;
        if (ground < 67 && land < 0.12) return ModBiomes.BLACK_STRAND;
        if (form < IsleLandFunction.ICE && ground > 120) return ModBiomes.HOARCAP;
        if (ground > 206 + warmth * 18) return ModBiomes.WHITEFELL;
        if (form > IsleLandFunction.OLD_LAVA) return ModBiomes.MOSSLAVA;
        if (ground > 160 || ranges > 0.45 && ground > 122) return ModBiomes.GREYFELL;

        if (wet > 0.24) return ModBiomes.PINEFELL;
        if (wet > 0.04) return ModBiomes.BIRKSHADE;
        return wet < -0.28 || warmth < -0.35 ? ModBiomes.LING_MOOR : ModBiomes.GREENHOLM;
    }
}
