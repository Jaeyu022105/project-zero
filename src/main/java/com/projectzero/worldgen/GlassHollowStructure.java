package com.projectzero.worldgen;

import com.mojang.serialization.MapCodec;
import com.projectzero.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * The Glass Hollow: Glasswing's lair, a frozen crystal cavern under the Crystal Tundra with its roof fallen in
 * (DESIGN-DOCUMENT §22e). {@link GlassHollowPiece} builds it. {@code /locate structure projectzero:glass_hollow}.
 */
public class GlassHollowStructure extends WildBuild {
    public static final MapCodec<GlassHollowStructure> CODEC = simpleCodec(GlassHollowStructure::new);

    /** The ground beside the crown may rise or fall this much from the middle. */
    private static final int MAX_SLOPE = 12;

    public GlassHollowStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findSite(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        BlockPos middle = new BlockPos(cp.getMiddleBlockX(), 0, cp.getMiddleBlockZ());
        int sea = ctx.chunkGenerator().getSeaLevel(), surface = height(ctx, middle, 0, 0), bottom = surface - GlassHollowPiece.DEPTH;
        if (surface <= sea + 1 || bottom - 8 <= ctx.heightAccessor().getMinBuildHeight()) return Optional.empty();
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            int near = height(ctx, middle, a, 18), far = height(ctx, middle, a, GlassHollowPiece.FLOOR_RADIUS);
            if (near <= sea || Math.abs(near - surface) > MAX_SLOPE || far - bottom < GlassHollowPiece.ROOF_AT_WALL) return Optional.empty();
        }
        int first = ctx.random().nextInt(16);
        for (int n = 0; n < 32; n++) {
            double angle = ((first + n) % 16) * Math.PI / 8;
            int dir = n < 16 ? 1 : -1, mouth = height(ctx, middle, angle, GlassHollowPiece.STAIR_RADIUS);
            if (mouth <= sea || mouth - bottom > 90) continue;
            double length = GlassHollowPiece.stairLength(mouth - bottom);
            boolean covered = true;
            for (double along = 34; along <= length && covered; along += 14) {
                covered = height(ctx, middle, angle + dir * along / GlassHollowPiece.STAIR_RADIUS, GlassHollowPiece.STAIR_RADIUS)
                        > Mth.lerp(along / length, mouth, bottom) + 10;
            }
            if (!covered) continue;
            return Optional.of(new GenerationStub(middle.atY(surface),
                    builder -> builder.addPiece(new GlassHollowPiece(middle.atY(bottom), mouth, angle, dir))));
        }
        return Optional.empty();
    }

    private static int height(GenerationContext ctx, BlockPos middle, double angle, double r) {
        return GroundHeights.top(ctx.chunkGenerator(), Mth.floor(middle.getX() + Math.cos(angle) * r), Mth.floor(middle.getZ() + Math.sin(angle) * r),
                Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
    }

    @Override
    public int halfWidth() { return 70; }

    @Override
    public StructureType<?> type() {
        return ModStructures.GLASS_HOLLOW.get();
    }
}
