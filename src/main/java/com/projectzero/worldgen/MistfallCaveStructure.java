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
 * Mistfall Cave: Houzhan's ~40-wide, 24-high lair structure carved into a broad Sky Pillar,
 * paired with a static Pillar Way bridge to a neighbouring pillar top (DESIGN-DOCUMENT.md §22c).
 * Built as a structure (not a feature) so it spans multiple chunks safely per AGENTS.md worldgen rules.
 */
public class MistfallCaveStructure extends WildBuild {
    public static final MapCodec<MistfallCaveStructure> CODEC = simpleCodec(MistfallCaveStructure::new);

    public MistfallCaveStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findSite(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        int x = cp.getMiddleBlockX();
        int z = cp.getMiddleBlockZ();
        int surfaceY = GroundHeights.top(ctx.chunkGenerator(), x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        // Carve halfway up a tall Sky Pillar; clamp into safe vertical bounds.
        int caveFloorY = Math.max(ctx.chunkGenerator().getSeaLevel() + 26, Math.min(surfaceY - 8, 170));
        BlockPos origin = new BlockPos(x, caveFloorY, z);
        return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new MistfallCavePiece(origin))));
    }

    @Override
    public int halfWidth() { return 32; }

    @Override
    public StructureType<?> type() {
        return ModStructures.MISTFALL_CAVE.get();
    }
}
