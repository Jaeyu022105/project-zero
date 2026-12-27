package com.projectzero.towers;

import com.projectzero.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Multi-chunk worldgen piece for any floor tower (DESIGN-DOCUMENT.md §21c).
 * Clips block writes safely to each generating chunk and registers the tower instance
 * in {@link TowerSavedData} once the center chunk generates.
 */
public final class FloorTowerPiece extends StructurePiece {
    private final BlockPos origin;
    private final String towerId;
    private final long seed;

    public FloorTowerPiece(BlockPos origin, String towerId, long seed) {
        super(ModStructures.FLOOR_TOWER_PIECE.get(), 0, boundsFor(origin));
        this.origin = origin.immutable();
        this.towerId = towerId;
        this.seed = seed;
    }

    public FloorTowerPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.FLOOR_TOWER_PIECE.get(), tag);
        this.origin = BlockPos.of(tag.getLong("Origin"));
        this.towerId = tag.getString("TowerId");
        this.seed = tag.getLong("Seed");
    }

    private static BoundingBox boundsFor(BlockPos origin) {
        int r = TowerRules.OUTER_RADIUS + TowerRules.STAIRWELL_DEPTH + 4;
        return new BoundingBox(
                origin.getX() - r, origin.getY() - 14, origin.getZ() - r,
                origin.getX() + r, origin.getY() + 112, origin.getZ() + r);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putLong("Origin", origin.asLong());
        tag.putString("TowerId", towerId);
        tag.putLong("Seed", seed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        TowerDefinition def = TowerRegistry.get(towerId);
        if (def == null) return;

        int cleared = 0;
        ServerLevel sLevel = level.getLevel();
        if (sLevel != null) {
            TowerSavedData data = TowerSavedData.get(sLevel);
            cleared = data.serverClearedFloor(towerId);
            if (chunkBox.isInside(origin) && !(level instanceof com.projectzero.farview.FarCanvas)) {
                data.registerInstance(towerId, sLevel.dimension().location(), origin, seed);
            }
        }
        TowerBuilder.placeTowerBlocks(level, origin, chunkBox, def, seed, cleared);
    }
}
