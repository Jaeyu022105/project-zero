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
 * The Drowned Temple: Vashra, the Mire Hydra's lair in the Sunken Ruins Marsh (DESIGN-DOCUMENT.md §33d).
 * Placed into existing marsh terrain as a structure (never touches terrain generators).
 */
public class MireHydraTempleStructure extends WildBuild {
    public static final MapCodec<MireHydraTempleStructure> CODEC = simpleCodec(MireHydraTempleStructure::new);

    public MireHydraTempleStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findSite(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        int x = cp.getMiddleBlockX();
        int z = cp.getMiddleBlockZ();
        int surfaceY = GroundHeights.top(ctx.chunkGenerator(), x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        int sea = ctx.chunkGenerator().getSeaLevel();
        int floorY = Math.max(sea - 1, Math.min(surfaceY, sea + 6));
        BlockPos origin = new BlockPos(x, floorY, z);
        return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new MireHydraTemplePiece(origin))));
    }

    @Override
    public int halfWidth() { return 32; }

    @Override
    public StructureType<?> type() {
        return ModStructures.MIRE_HYDRA_TEMPLE.get();
    }
}
