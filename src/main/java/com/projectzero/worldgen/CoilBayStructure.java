package com.projectzero.worldgen;

import com.mojang.serialization.MapCodec;
import com.projectzero.mobs.coil.CoilRules;
import com.projectzero.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * The ring of karst towers over the Coil Beneath the Bay, in Karst Tower Bay (DESIGN-DOCUMENT §22e). {@link CoilBayPiece}
 * builds it. {@code /locate structure projectzero:coil_bay}.
 */
public class CoilBayStructure extends WildBuild {
    public static final MapCodec<CoilBayStructure> CODEC = simpleCodec(CoilBayStructure::new);

    public CoilBayStructure(StructureSettings settings) {
        super(settings);
    }

    /** Open water of a middling depth under the whole ring. */
    @Override
    protected Optional<GenerationStub> findSite(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        BlockPos heart = new BlockPos(cp.getMiddleBlockX(), 0, cp.getMiddleBlockZ());
        int sea = ctx.chunkGenerator().getSeaLevel(), wet = 0, points = CoilRules.TOWERS * 2;
        int middle = floor(ctx, heart.getX(), heart.getZ());
        if (middle > sea - 5 || middle < sea - CoilBayPiece.DEEPEST) return Optional.empty();
        for (int i = 0; i < points; i++) {
            double a = CoilRules.bearing(heart, 0) + i * Math.PI * 2 / points;
            int y = floor(ctx, (int) (heart.getX() + Math.cos(a) * CoilRules.RING), (int) (heart.getZ() + Math.sin(a) * CoilRules.RING));
            if (y < sea - CoilBayPiece.DEEPEST || y > sea + 3) return Optional.empty();
            if (y <= sea - 4) wet++;
        }
        if (wet < points - 3) return Optional.empty();
        BlockPos at = heart.atY(sea);
        return Optional.of(new GenerationStub(at, builder -> builder.addPiece(new CoilBayPiece(at))));
    }

    private static int floor(GenerationContext ctx, int x, int z) {
        return GroundHeights.top(ctx.chunkGenerator(), x, z, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
    }

    @Override
    public int halfWidth() { return 56; }

    @Override
    public StructureType<?> type() {
        return ModStructures.COIL_BAY.get();
    }

    /** Whether something wild of the bay (a tower, an islet) would stand in the serpent's ring. */
    public static boolean claims(net.minecraft.world.level.WorldGenLevel level, BlockPos pos) {
        if (!(level instanceof net.minecraft.server.level.WorldGenRegion region)) return false;
        var structures = level.getLevel().structureManager().forWorldGenRegion(region);
        return structures.getStructureWithPieceAt(pos.atY(level.getSeaLevel()), holder -> holder.value() instanceof CoilBayStructure).isValid();
    }
}
