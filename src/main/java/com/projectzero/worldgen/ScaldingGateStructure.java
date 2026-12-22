package com.projectzero.worldgen;

import com.mojang.serialization.MapCodec;
import com.projectzero.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * The Scalding Gate: Trimaw's lair in the Geyser Basin (DESIGN-DOCUMENT.md §22e). The basin's biggest hot spring has
 * drained; a ramp winds down its throat to a gate, and behind the gate lies the vent cavern the heat comes from.
 * {@link ScaldingGatePiece} builds it. A structure, not a feature, because it spans about ten chunks.
 */
public class ScaldingGateStructure extends Structure {
    public static final MapCodec<ScaldingGateStructure> CODEC = simpleCodec(ScaldingGateStructure::new);

    /** The ground over the cavern may rise or fall this much from the spring's rim. */
    private static final int MAX_SLOPE = 14;

    public ScaldingGateStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        BlockPos middle = new BlockPos(cp.getMiddleBlockX(), 0, cp.getMiddleBlockZ());
        Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(ctx.random());
        BlockPos spring = middle.relative(facing, -ScaldingGatePiece.SPRING_BACK);
        BlockPos cavern = middle.relative(facing, ScaldingGatePiece.CAVERN_AHEAD);
        int surface = height(ctx, spring);
        int sea = ctx.chunkGenerator().getSeaLevel();
        if (surface <= sea + 2 || surface - ScaldingGatePiece.DEPTH <= ctx.heightAccessor().getMinBuildHeight() + 8) return Optional.empty();
        // dry, fairly level ground over the whole lair, so its roof holds and no lake sits on it
        BlockPos[] over = {cavern, cavern.relative(facing, 30), cavern.relative(facing.getClockWise(), 32),
                cavern.relative(facing.getCounterClockWise(), 32), spring.relative(facing.getClockWise(), 20),
                spring.relative(facing.getCounterClockWise(), 20)};
        for (BlockPos p : over) {
            int h = height(ctx, p);
            if (h <= sea + 1 || Math.abs(h - surface) > MAX_SLOPE) return Optional.empty();
        }
        BlockPos origin = new BlockPos(spring.getX(), surface, spring.getZ());
        BlockPos check = new BlockPos(middle.getX(), surface, middle.getZ());
        return Optional.of(new GenerationStub(check, builder -> builder.addPiece(new ScaldingGatePiece(origin, facing))));
    }

    private static int height(GenerationContext ctx, BlockPos p) {
        return ctx.chunkGenerator().getFirstOccupiedHeight(p.getX(), p.getZ(), Heightmap.Types.WORLD_SURFACE_WG,
                ctx.heightAccessor(), ctx.randomState());
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.SCALDING_GATE.get();
    }
}
