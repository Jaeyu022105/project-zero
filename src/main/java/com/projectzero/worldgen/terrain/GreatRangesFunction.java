package com.projectzero.worldgen.terrain;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;

/**
 * {@code projectzero:great_ranges}: mountain ranges ({@link RangeShape}) as a density function, to be added to a
 * terrain's depth. It depends on x and z only (wrap it in {@code flat_cache}) and is 0 where no range stands.
 *
 * <ul>
 *   <li>{@code noise}: one plain octave ({@code firstOctave 0, amplitudes [1]}); its name decides where the ranges run.</li>
 *   <li>{@code mass}: where ranges may stand and how high, 0..1. Default 1 everywhere.</li>
 *   <li>{@code blocks_per_depth}: how many blocks one unit of depth is worth in the terrain it is added to.</li>
 *   <li>the rest: {@link RangeShape.Settings}, in blocks.</li>
 * </ul>
 */
public record GreatRangesFunction(NoiseHolder noise, DensityFunction mass, double blocksPerDepth, double wavelength,
                                  double height, double foot, double gullyDepth, double gullyWavelength)
        implements DensityFunction.SimpleFunction {
    public static final KeyDispatchDataCodec<GreatRangesFunction> CODEC = KeyDispatchDataCodec.of(
            RecordCodecBuilder.<GreatRangesFunction>mapCodec(i -> i.group(
                    NoiseHolder.CODEC.fieldOf("noise").forGetter(GreatRangesFunction::noise),
                    DensityFunction.HOLDER_HELPER_CODEC.optionalFieldOf("mass", DensityFunctions.constant(1.0)).forGetter(GreatRangesFunction::mass),
                    Codec.DOUBLE.optionalFieldOf("blocks_per_depth", 173.0).forGetter(GreatRangesFunction::blocksPerDepth),
                    Codec.DOUBLE.optionalFieldOf("wavelength", 2300.0).forGetter(GreatRangesFunction::wavelength),
                    Codec.DOUBLE.optionalFieldOf("height", 600.0).forGetter(GreatRangesFunction::height),
                    Codec.DOUBLE.optionalFieldOf("foot", 0.19).forGetter(GreatRangesFunction::foot),
                    Codec.DOUBLE.optionalFieldOf("gully_depth", 74.0).forGetter(GreatRangesFunction::gullyDepth),
                    Codec.DOUBLE.optionalFieldOf("gully_wavelength", 290.0).forGetter(GreatRangesFunction::gullyWavelength)
            ).apply(i, GreatRangesFunction::new)));

    @Override
    public double compute(FunctionContext at) {
        int y = at.blockY();
        double h = RangeShape.height(noise, new RangeShape.Settings(wavelength, height, foot, gullyDepth, gullyWavelength),
                (x, z) -> mass.compute(new SinglePointContext(x, y, z)), at.blockX(), at.blockZ());
        // the slope meets the land sharply, but not in one step
        return (h >= 14.0 ? h : h <= -14.0 ? 0.0 : RangeShape.sq(h + 14.0) / 56.0) / blocksPerDepth;
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new GreatRangesFunction(visitor.visitNoise(noise), mass.mapAll(visitor), blocksPerDepth,
                wavelength, height, foot, gullyDepth, gullyWavelength));
    }

    @Override
    public double minValue() {
        return 0.0;
    }

    @Override
    public double maxValue() {
        return (height * 1.8 + gullyDepth * 2.0) / blocksPerDepth;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
