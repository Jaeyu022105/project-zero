package com.projectzero.towers;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.projectzero.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * Multi-chunk worldgen structure for floor towers (DESIGN-DOCUMENT.md §21c).
 * Data-driven by its {@code "tower"} JSON field (e.g. {@code "thornkeep"}) so future
 * towers only need a new {@code data/projectzero/towers/<id>.json} and worldgen JSON.
 */
public class FloorTowerStructure extends com.projectzero.worldgen.WildBuild {
    public static final MapCodec<FloorTowerStructure> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            settingsCodec(inst),
            Codec.STRING.optionalFieldOf("tower", "thornkeep").forGetter(s -> s.towerId)
    ).apply(inst, FloorTowerStructure::new));

    private final String towerId;

    public FloorTowerStructure(StructureSettings settings, String towerId) {
        super(settings);
        this.towerId = towerId;
    }

    @Override
    protected Optional<GenerationStub> findSite(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        int x = cp.getMiddleBlockX();
        int z = cp.getMiddleBlockZ();
        int surfaceY = com.projectzero.worldgen.GroundHeights.top(ctx.chunkGenerator(), x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
        if (surfaceY < TowerRules.MIN_SURFACE_Y || surfaceY > TowerRules.MAX_SURFACE_Y) {
            return Optional.empty();
        }
        // Keep away from extreme sheer cliff edges by checking 4 cardinal points via the generator.
        int minY = surfaceY;
        int maxY = surfaceY;
        int[][] offsets = {{16, 0}, {-16, 0}, {0, 16}, {0, -16}};
        for (int[] o : offsets) {
            int sy = com.projectzero.worldgen.GroundHeights.top(ctx.chunkGenerator(), x + o[0], z + o[1], Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
            if (sy < TowerRules.MIN_SURFACE_Y - 6) return Optional.empty();
            minY = Math.min(minY, sy);
            maxY = Math.max(maxY, sy);
        }
        if (maxY - minY > 18) {
            return Optional.empty();
        }

        int baseY = Math.max(TowerRules.MIN_SURFACE_Y, Math.min(surfaceY, 210));
        BlockPos origin = new BlockPos(x, baseY, z);
        long seed = ctx.seed() ^ ((long) cp.x * 341873128712L) ^ ((long) cp.z * 132897987541L);
        return Optional.of(new GenerationStub(origin, builder ->
                builder.addPiece(new FloorTowerPiece(origin, towerId, seed))));
    }

    @Override
    public int halfWidth() { return 32; }

    @Override
    public StructureType<?> type() {
        return ModStructures.FLOOR_TOWER.get();
    }
}
