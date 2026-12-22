package com.projectzero.worldgen.continent;

import com.google.common.base.Suppliers;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * A continent's biome layout: vanilla's overworld climate table with some biomes swapped for the continent's own, the
 * swaps being data ({@code dimension/<continent>.json}). TerraBlender only lays out the overworld, so the other
 * continents use this.
 */
public final class ContinentBiomeSource extends BiomeSource {
    public static final MapCodec<ContinentBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            RegistryOps.retrieveGetter(Registries.BIOME),
            Codec.INT.fieldOf("continent").forGetter(s -> s.continent),
            Codec.unboundedMap(ResourceKey.codec(Registries.BIOME), ResourceKey.codec(Registries.BIOME))
                    .fieldOf("replace").forGetter(s -> s.replace)
    ).apply(i, ContinentBiomeSource::new));

    private final int continent;
    private final Map<ResourceKey<Biome>, ResourceKey<Biome>> replace;
    private final Supplier<Climate.ParameterList<Holder<Biome>>> parameters;

    private ContinentBiomeSource(HolderGetter<Biome> biomes, int continent,
                                 Map<ResourceKey<Biome>, ResourceKey<Biome>> replace) {
        this.continent = continent;
        this.replace = replace;
        this.parameters = Suppliers.memoize(() -> {
            List<Pair<Climate.ParameterPoint, Holder<Biome>>> points = new ArrayList<>();
            var overworld = MultiNoiseBiomeSourceParameterList.knownPresets()
                    .get(MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD);
            for (Pair<Climate.ParameterPoint, ResourceKey<Biome>> p : overworld.values()) {
                points.add(Pair.of(p.getFirst(), biomes.getOrThrow(replace.getOrDefault(p.getSecond(), p.getSecond()))));
            }
            return new Climate.ParameterList<>(points);
        });
    }

    public int continentNumber() {
        return continent;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return parameters.get().values().stream().map(Pair::getSecond).distinct();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        return parameters.get().findValue(sampler.sample(x, y, z));
    }
}
