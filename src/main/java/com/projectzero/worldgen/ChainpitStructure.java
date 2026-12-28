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
 * The Chainpit: Varghast's crater in the Bloodmoon Steppe (DESIGN-DOCUMENT.md §22c). A bowl sunk
 * {@link ChainpitPiece#DEPTH} blocks into the plain, its floor ringed by the three chain anchors and the ribs of
 * something huge. Built as a structure (not a feature) so it spans many chunks safely (AGENTS.md worldgen rules).
 */
public class ChainpitStructure extends WildBuild {
    public static final MapCodec<ChainpitStructure> CODEC = simpleCodec(ChainpitStructure::new);

    public ChainpitStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findSite(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        int x = cp.getMiddleBlockX();
        int z = cp.getMiddleBlockZ();
        int surfaceY = GroundHeights.top(ctx.chunkGenerator(), x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        int sea = ctx.chunkGenerator().getSeaLevel();
        if (surfaceY <= sea + 2) return Optional.empty();   // no pits in lakes or on the shore
        BlockPos origin = new BlockPos(x, surfaceY - ChainpitPiece.DEPTH, z);
        return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new ChainpitPiece(origin))));
    }

    @Override
    public int halfWidth() { return ChainpitPiece.RIM_RADIUS; }

    @Override
    public StructureType<?> type() {
        return ModStructures.CHAINPIT.get();
    }
}
