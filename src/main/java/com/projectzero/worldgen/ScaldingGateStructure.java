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
public class ScaldingGateStructure extends WildBuild {
    public static final MapCodec<ScaldingGateStructure> CODEC = simpleCodec(ScaldingGateStructure::new);

    /** The ground over the cavern may rise or fall this much from the spring's rim. */
    private static final int MAX_SLOPE = 18;

    public ScaldingGateStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findSite(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        BlockPos middle = new BlockPos(cp.getMiddleBlockX(), 0, cp.getMiddleBlockZ());
        // whichever way round fits this ground, starting from a random one
        Direction first = Direction.Plane.HORIZONTAL.getRandomDirection(ctx.random());
        for (int turn = 0; turn < 4; turn++) {
            Direction facing = Direction.from2DDataValue(first.get2DDataValue() + turn);
            BlockPos spring = middle.relative(facing, -ScaldingGatePiece.SPRING_BACK);
            int surface = height(ctx, spring);
            if (!fits(ctx, middle, spring, facing, surface)) continue;
            BlockPos origin = spring.atY(surface);
            return Optional.of(new GenerationStub(middle.atY(surface),
                    builder -> builder.addPiece(new ScaldingGatePiece(origin, facing))));
        }
        return Optional.empty();
    }

    /** Dry, fairly level ground over the whole lair, so its roof holds and no lake sits on it. */
    private static boolean fits(GenerationContext ctx, BlockPos middle, BlockPos spring, Direction facing, int surface) {
        int sea = ctx.chunkGenerator().getSeaLevel();
        if (surface <= sea + 2 || surface - ScaldingGatePiece.DEPTH <= ctx.heightAccessor().getMinBuildHeight() + 8) return false;
        BlockPos cavern = middle.relative(facing, ScaldingGatePiece.CAVERN_AHEAD);
        Direction right = facing.getClockWise(), left = facing.getCounterClockWise();
        BlockPos[] over = {cavern, cavern.relative(facing, 30), cavern.relative(right, 32), cavern.relative(left, 32),
                spring.relative(right, 20), spring.relative(left, 20)};
        for (BlockPos p : over) {
            int h = height(ctx, p);
            if (h <= sea + 1 || Math.abs(h - surface) > MAX_SLOPE) return false;
        }
        return true;
    }

    private static int height(GenerationContext ctx, BlockPos p) {
        return GroundHeights.top(ctx.chunkGenerator(), p.getX(), p.getZ(), Heightmap.Types.WORLD_SURFACE_WG,
                ctx.heightAccessor(), ctx.randomState());
    }

    @Override
    public int halfWidth() { return 70; }

    @Override
    public StructureType<?> type() {
        return ModStructures.SCALDING_GATE.get();
    }
}
