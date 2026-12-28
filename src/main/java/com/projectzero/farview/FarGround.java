package com.projectzero.farview;

import com.projectzero.ProjectZero;
import com.projectzero.worldgen.GroundHeights;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.function.Function;
import java.util.function.IntBinaryOperator;

/**
 * Reads the land from the world seed, column by column, without making a chunk (DESIGN-DOCUMENT §43): how high the
 * ground is, its biome, and which block the game's own surface rules would lay on it. One per thread and level.
 * Extends {@link SurfaceRules} only to reach its protected classes.
 */
public final class FarGround extends SurfaceRules {
    private static volatile boolean rulesBroken;
    private static final MethodHandle UPDATE_XZ = handle("updateXZ", 2), UPDATE_Y = handle("updateY", 6);

    private static @Nullable MethodHandle handle(String name, int ints) {
        try {
            Class<?>[] p = new Class<?>[ints];
            Arrays.fill(p, int.class);
            Method m = Context.class.getDeclaredMethod(name, p);
            m.setAccessible(true);
            return MethodHandles.lookup().unreflect(m);
        } catch (ReflectiveOperationException | RuntimeException e) {
            rulesBroken = true;
            return null;
        }
    }

    private final ChunkGenerator gen;
    private final RandomState rs;
    private final ServerLevel level;
    private final BiomeSource source;
    public final Registry<Biome> biomes;
    public final int sea;
    private final BlockState stone;
    private @Nullable Context context;
    private @Nullable SurfaceRule rule;
    /** The slope round the column being asked about, for the rules that lay bare rock on steep ground. */
    private double slopeX, slopeZ;
    /** Or the land itself, where every column of it is known. */
    private @Nullable IntBinaryOperator columns;
    private int hereX, hereZ, hereY;
    private Holder<Biome> hereBiome;

    @SuppressWarnings("unchecked")
    public FarGround(ServerLevel level) {
        this.level = level;
        this.gen = level.getChunkSource().getGenerator();
        this.rs = level.getChunkSource().randomState();
        this.source = gen.getBiomeSource();
        this.biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        this.sea = level.getSeaLevel();
        this.stone = gen instanceof NoiseBasedChunkGenerator n ? n.generatorSettings().value().defaultBlock() : Blocks.STONE.defaultBlockState();
        if (!rulesBroken && gen instanceof NoiseBasedChunkGenerator n) {
            try {
                NoiseGeneratorSettings s = n.generatorSettings().value();
                Constructor<Context> make = (Constructor<Context>) Context.class.getDeclaredConstructors()[0];
                make.setAccessible(true);
                Function<BlockPos, Holder<Biome>> biomeAt = p -> hereBiome;
                context = make.newInstance(rs.surfaceSystem(), rs, new Slope(level, biomes), new Everywhere(s, level, rs), biomeAt, biomes,
                        new WorldGenerationContext(gen, level));
                rule = s.surfaceRule().apply(context);
            } catch (ReflectiveOperationException | RuntimeException e) {
                rulesBroken = true;
                ProjectZero.LOGGER.warn("Far view: the surface rules can't be read, far land is plain grass", e);
            }
        }
    }

    /** One above the ground at x, z (multiples of 4). */
    public int height(int x, int z) {
        long k = ChunkPos.asLong(x, z);
        int i = slot(x >> 2, z >> 2, 0);
        if (heightKeys[i] == k) return heights[i];
        int near = Math.abs(x - lastX) + Math.abs(z - lastZ) <= 64 ? lastHeight : Integer.MIN_VALUE;
        int h = GroundHeights.corner(gen, x, z, level, rs, near);
        if (h == Integer.MIN_VALUE) h = GroundHeights.base(gen, x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, rs);
        lastX = x;
        lastZ = z;
        heightKeys[i] = k;
        return heights[i] = lastHeight = h;
    }

    /** One above the ground at any x, z whose noise cell has its highest corner at {@code high} and its lowest at {@code low}. */
    int between(int x, int z, int high, int low, @Nullable DensityFunction more) { return GroundHeights.between(gen, x, z, level, rs, high, low, more); }

    // what neighbouring pieces of land ask for again
    private static final int REMEMBER = 1 << 16;
    private final long[] heightKeys = never(), biomeKeys = never();
    private final int[] heights = new int[REMEMBER];
    @SuppressWarnings("unchecked") private final Holder<Biome>[] biomesAt = new Holder[REMEMBER];
    private int lastX = Integer.MAX_VALUE / 2, lastZ, lastHeight;

    private static long[] never() {
        long[] k = new long[REMEMBER];
        Arrays.fill(k, Long.MIN_VALUE + 1);
        return k;
    }

    private static int slot(int x, int z, int y) { return (x * 0x9E3779B1 ^ z * 0x85EBCA6B ^ y * 0xC2B2AE35) * 0x27D4EB2F >>> 16; }

    public Holder<Biome> biome(int x, int y, int z) {
        long k = BlockPos.asLong(x >> 2, y >> 2, z >> 2);
        int i = slot(x >> 2, z >> 2, y >> 2);
        if (biomeKeys[i] == k) return biomesAt[i];
        biomeKeys[i] = k;
        return biomesAt[i] = source.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), rs.sampler());
    }

    /** The block on the ground, {@code y} being the ground's top block, in land whose top blocks {@code columns} tells. */
    BlockState surface(int x, int y, int z, Holder<Biome> biome, IntBinaryOperator columns) {
        this.columns = columns;
        try {
            return surface(x, y, z, biome, 0, 0);
        } finally {
            this.columns = null;
        }
    }

    /** The block on the ground, {@code y} being the ground's top block, {@code sx} and {@code sz} its rise per block. */
    public BlockState surface(int x, int y, int z, Holder<Biome> biome, double sx, double sz) {
        if (rule != null) {
            hereX = x;
            hereY = y;
            hereZ = z;
            slopeX = sx;
            slopeZ = sz;
            hereBiome = biome;
            try {
                UPDATE_XZ.invokeExact(context, x, z);
                UPDATE_Y.invokeExact(context, 1, 64, y < sea - 1 ? sea : Integer.MIN_VALUE, x, y, z);
            } catch (Throwable e) {
                throw new IllegalStateException(e);
            }
            BlockState s = rule.tryApply(x, y, z);
            return s == null ? stone : s;
        }
        return (y < sea - 1 ? Blocks.SAND : Blocks.GRASS_BLOCK).defaultBlockState();
    }

    /** A chunk that is nothing but a slope through the column being asked about. */
    private final class Slope extends ProtoChunk {
        Slope(LevelHeightAccessor h, Registry<Biome> biomes) {
            super(ChunkPos.ZERO, UpgradeData.EMPTY, h, biomes, null);
        }

        @Override
        public int getHeight(Heightmap.Types type, int x, int z) {
            if (columns != null) return Math.max(columns.applyAsInt((hereX & ~15) + (x & 15), (hereZ & ~15) + (z & 15)), sea - 1);
            return (int) Math.round(hereY + ((x & 15) - (hereX & 15)) * slopeX + ((z & 15) - (hereZ & 15)) * slopeZ);
        }
    }

    /** Says that every place is near the surface; it never makes any noise. */
    private static final class Everywhere extends NoiseChunk {
        Everywhere(NoiseGeneratorSettings s, LevelHeightAccessor h, RandomState rs) {
            super(1, rs, 0, 0, s.noiseSettings().clampToHeightAccessor(h), Nothing.INSTANCE,
                    new NoiseGeneratorSettings(s.noiseSettings(), s.defaultBlock(), s.defaultFluid(), s.noiseRouter(), s.surfaceRule(),
                            s.spawnTarget(), s.seaLevel(), s.disableMobGeneration(), false, false, s.useLegacyRandomSource()),
                    (x, y, z) -> new Aquifer.FluidStatus(s.seaLevel(), s.defaultFluid()), Blender.empty());
        }

        @Override
        public int preliminarySurfaceLevel(int x, int z) {
            return -10000;
        }
    }

    private enum Nothing implements DensityFunctions.BeardifierOrMarker {
        INSTANCE;

        @Override public double compute(DensityFunction.FunctionContext c) { return 0.0; }
        @Override public double minValue() { return 0.0; }
        @Override public double maxValue() { return 0.0; }
    }

}
