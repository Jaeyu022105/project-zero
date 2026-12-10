package com.projectzero.worldgen.town;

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
 * Multi-chunk worldgen piece for a Frontier Town, strictly clipped to each chunk's
 * {@link BoundingBox} (AGENTS.md worldgen rule). When the center chunk processes, it queues a
 * one-shot finalization in {@link TownSavedData} so {@link com.projectzero.association.building.AssociationBuilder},
 * waypoint registration, and townsfolk spawning run safely once the town chunks are loaded.
 */
public class FrontierTownPiece extends StructurePiece {
    private final BlockPos center;
    private final String townName;
    private final long townSeed;

    public FrontierTownPiece(BlockPos center, String townName, long townSeed) {
        super(ModStructures.FRONTIER_TOWN_PIECE.get(), 0, boundsFor(center));
        this.center = center.immutable();
        this.townName = townName;
        this.townSeed = townSeed;
    }

    public FrontierTownPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.FRONTIER_TOWN_PIECE.get(), tag);
        this.center = new BlockPos(tag.getInt("cx"), tag.getInt("cy"), tag.getInt("cz"));
        this.townName = tag.getString("name");
        this.townSeed = tag.getLong("seed");
    }

    private static BoundingBox boundsFor(BlockPos c) {
        int r = TownRules.TOWN_RADIUS + 4;
        return new BoundingBox(
                c.getX() - r, c.getY() - 12, c.getZ() - r,
                c.getX() + r, c.getY() + 20, c.getZ() + r);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("cx", center.getX());
        tag.putInt("cy", center.getY());
        tag.putInt("cz", center.getZ());
        tag.putString("name", townName);
        tag.putLong("seed", townSeed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        // Use a deterministic per-town RNG so chunk boundaries stay seamlessly consistent.
        RandomSource townRand = RandomSource.create(townSeed);
        FrontierTownBuilder.placeStructureBlocks(level, center, box, townRand, false);

        if (box.isInside(center.getX(), center.getY(), center.getZ())) {
            ServerLevel serverLevel = level.getLevel();
            if (serverLevel != null) {
                TownSavedData.get(serverLevel).queueWorldgenFinalization(center, townName, townSeed);
            }
        }
    }
}
