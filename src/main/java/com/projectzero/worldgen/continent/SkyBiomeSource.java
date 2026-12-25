package com.projectzero.worldgen.continent;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.projectzero.worldgen.ModBiomes;
import com.projectzero.worldgen.terrain.SkyLandFunction;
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
 * The third continent's biomes (DESIGN-DOCUMENT §36e). Vanilla's climate table knows nothing of how high the ground
 * is, but here height decides almost everything: farms on the valley floor, pines on the flanks, snow above the cloud
 * sea. So this source reads the land itself ({@link SkyLandFunction}, through the climate sampler) and picks by height
 * first, then by what form the land has, then by warmth and wetness.
 */
public final class SkyBiomeSource extends BiomeSource {
    public static final MapCodec<SkyBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            RegistryOps.<Biome, SkyBiomeSource>retrieveGetter(Registries.BIOME)).apply(i, SkyBiomeSource::new));

    @SuppressWarnings("unchecked")
    private static final ResourceKey<Biome>[] ALL = new ResourceKey[]{
            ModBiomes.JADE_VALE, ModBiomes.LADDER_FIELDS, ModBiomes.LOTUS_MERE, ModBiomes.PEACHBLOOM_HOLLOW,
            ModBiomes.REDMAPLE_WOODS, ModBiomes.WHISPER_BAMBOO, ModBiomes.OLD_CEDAR_SHADE, ModBiomes.MISTPINE_SLOPES,
            ModBiomes.PRAYER_STEPPE, ModBiomes.STILLSNOW_PLATEAU, ModBiomes.CLOUD_COLUMNS, ModBiomes.CLOUD_SEA_PEAKS,
            Biomes.RIVER, Biomes.FROZEN_RIVER, Biomes.BEACH, Biomes.STONY_SHORE, Biomes.OCEAN, Biomes.DEEP_OCEAN,
            Biomes.LUKEWARM_OCEAN, Biomes.COLD_OCEAN, Biomes.LUSH_CAVES, Biomes.DRIPSTONE_CAVES, Biomes.DEEP_DARK};

    private final Map<ResourceKey<Biome>, Holder<Biome>> biomes = new HashMap<>();

    private SkyBiomeSource(HolderGetter<Biome> lookup) {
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
        double ground = Climate.unquantizeCoord(t.depth()) * SkyLandFunction.BLOCKS_PER_DEPTH + y;
        return biomes.get(pick(y, ground, Climate.unquantizeCoord(t.continentalness()), Climate.unquantizeCoord(t.erosion()),
                Climate.unquantizeCoord(t.weirdness()), Climate.unquantizeCoord(t.temperature()), Climate.unquantizeCoord(t.humidity())));
    }

    private static ResourceKey<Biome> pick(int y, double ground, double land, double ranges, double form, double warmth, double wet) {
        if (y < ground - 48) {
            if (y < -16 && ranges > 0.75) return Biomes.DEEP_DARK;
            if (wet > 0.35) return Biomes.LUSH_CAVES;
            if (wet < -0.45) return Biomes.DRIPSTONE_CAVES;
        }
        if (land < -0.55) {
            if (ground < 45 && land < -0.8) return Biomes.DEEP_OCEAN;
            if (ground < 62) return warmth > 0.25 ? Biomes.LUKEWARM_OCEAN : warmth < -0.3 ? Biomes.COLD_OCEAN : Biomes.OCEAN;
        }
        if (land < -0.45 && ground < 67) return ranges > 0.5 ? Biomes.STONY_SHORE : Biomes.BEACH;
        if (ground < 61.5) return ground < 52 && land < -0.5 ? Biomes.OCEAN : Biomes.RIVER;

        double snowline = 288 + warmth * 22;
        if (form < -0.35) return ModBiomes.CLOUD_COLUMNS;
        if (ground > snowline) return ModBiomes.CLOUD_SEA_PEAKS;
        if (form > 0.55 && ground > 165) {
            if (ground > 236) return ModBiomes.MISTPINE_SLOPES;
            return warmth < -0.28 ? ModBiomes.STILLSNOW_PLATEAU : ModBiomes.PRAYER_STEPPE;
        }
        if (ground > 142) return ModBiomes.MISTPINE_SLOPES;

        // the valley floor and the feet of the ranges
        if (SkyLandFunction.farmHills(warmth, wet) > 0.5) return ModBiomes.LADDER_FIELDS;
        if (wet > 0.36) return ground < 96 ? ModBiomes.LOTUS_MERE : ModBiomes.OLD_CEDAR_SHADE;
        if (wet > 0.13) return warmth > 0.02 ? ModBiomes.WHISPER_BAMBOO : ModBiomes.OLD_CEDAR_SHADE;
        if (warmth > 0.24) return ModBiomes.PEACHBLOOM_HOLLOW;
        if (warmth < -0.18) return ModBiomes.REDMAPLE_WOODS;
        return ModBiomes.JADE_VALE;
    }
}
