package com.projectzero.worldgen;

import com.mojang.serialization.MapCodec;
import com.projectzero.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * Mismane's den in Bloodmoon Steppe (36 blocks across ring of red rocks, DESIGN-DOCUMENT.md §33e).
 */
public class MismaneDenStructure extends WildBuild {
    public static final MapCodec<MismaneDenStructure> CODEC = simpleCodec(MismaneDenStructure::new);

    public MismaneDenStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findSite(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        int x = cp.getMiddleBlockX();
        int z = cp.getMiddleBlockZ();
        int surfaceY = GroundHeights.top(ctx.chunkGenerator(), x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        int floorY = Math.max(ctx.chunkGenerator().getSeaLevel() + 1, surfaceY);
        BlockPos origin = new BlockPos(x, floorY, z);
        return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new MismaneDenPiece(origin))));
    }

    @Override
    public int halfWidth() { return 28; }

    @Override
    public StructureType<?> type() {
        return ModStructures.MISMANE_DEN.get();
    }
}
