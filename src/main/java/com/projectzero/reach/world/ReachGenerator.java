package com.projectzero.reach.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.projectzero.ProjectZero;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * Makes the hidden realms (DESIGN-DOCUMENT §16h): the islands of the Upper Reach, the burning plain of the Under Reach and the
 * floors of their towers. Everything is a function of the place alone, so the realms are the same in every world, chunks
 * come out in any order, and nothing is looked up from a neighbour.
 */
public final class ReachGenerator extends ChunkGenerator {
    public enum Land implements StringRepresentable {
        UPPER, UNDER, FLOORS;
        static final Codec<Land> CODEC = StringRepresentable.fromEnum(Land::values);
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final MapCodec<ReachGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource),
            Land.CODEC.fieldOf("land").forGetter(g -> g.land)).apply(i, ReachGenerator::new));

    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS = DeferredRegister.create(Registries.CHUNK_GENERATOR, ProjectZero.MOD_ID);
    public static final RegistryObject<MapCodec<ReachGenerator>> REACH = GENERATORS.register("reach", () -> CODEC);

    private final Land land;

    public ReachGenerator(BiomeSource biomes, Land land) {
        super(biomes);
        this.land = land;
    }

    @Override protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        return CompletableFuture.supplyAsync(() -> {
            Pen pen = new Pen(chunk);
            int x = chunk.getPos().getMinBlockX(), z = chunk.getPos().getMinBlockZ();
            switch (land) {
                case UPPER -> UpperLand.make(pen, x, z);
                case UNDER -> UnderLand.make(pen, x, z);
                case FLOORS -> TowerFloors.make(pen, x, z);
            }
            Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
            return chunk;
        }, net.minecraft.Util.backgroundExecutor());
    }

    @Override public void applyCarvers(WorldGenRegion r, long seed, RandomState s, BiomeManager b, StructureManager m, ChunkAccess c, GenerationStep.Carving step) {}
    @Override public void buildSurface(WorldGenRegion r, StructureManager m, RandomState s, ChunkAccess c) {}
    @Override public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess c, StructureManager m) {}
    @Override public void spawnOriginalMobs(WorldGenRegion r) {}
    @Override public int getGenDepth() { return 384; }
    @Override public int getSeaLevel() { return land == Land.UNDER ? UnderLand.FIRE : 0; }
    @Override public int getMinY() { return 0; }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor h, RandomState r) {
        return switch (land) {
            case UPPER -> Math.max(0, UpperLand.top(x, z) + 1);
            case UNDER -> UnderLand.top(x, z) + 1;
            case FLOORS -> 0;
        };
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor h, RandomState r) {
        BlockState[] col = new BlockState[Math.max(1, getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, h, r))];
        java.util.Arrays.fill(col, land == Land.UNDER ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
        return new NoiseColumn(0, col);
    }

    @Override public void addDebugScreenInfo(List<String> l, RandomState r, BlockPos p) { l.add("Reach: " + land.getSerializedName()); }
}
