package com.projectzero.worldgen.civ;

import com.projectzero.registry.ModStructures;
import com.projectzero.worldgen.civ.building.BuildingRecipes;
import com.projectzero.worldgen.civ.building.BuildingType;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * Chunk-by-chunk worldgen {@link StructurePiece}s for v2 settlements (DESIGN-DOCUMENT.md §16a):
 * <ul>
 *   <li>{@link TerrainPiece}: places organic roads, bridges, market square, farms, and edges strictly clipped to each chunk.</li>
 *   <li>{@link BuildingPiece}: ONE lightweight structure piece per planned building lot, so chunk generation
 *       only builds the 0–2 buildings touching a chunk instead of processing the whole town!</li>
 * </ul>
 */
public final class SettlementStructurePieces {
    private SettlementStructurePieces() {}

    /**
     * Places the vegetation guard, terrain overlay (roads, bridges, walls, footpaths, planted trees),
     * and square finalization queue for one chunk slice. Shared by {@link TerrainPiece} and
     * {@link CivilizationSliceFeature}.
     */
    public static void placeTerrainSlice(WorldGenLevel level, SettlementPlan plan,
                                         BlockPos anchor, String townName, long townSeed, int tier,
                                         BoundingBox box, ChunkPos chunkPos) {
        // A tree from a neighbouring chunk that decorated first may already stand here. Take it out whole before
        // roads and houses are laid over it, or the cut-off top is left hanging in the air. Only reach as far as
        // this generation step may write (one chunk around).
        int rx0 = chunkPos.getMinBlockX() - 16, rx1 = chunkPos.getMaxBlockX() + 16;
        int rz0 = chunkPos.getMinBlockZ() - 16, rz1 = chunkPos.getMaxBlockZ() + 16;
        int ry0 = level.getMinBuildHeight(), ry1 = level.getMaxBuildHeight() - 1;
        java.util.function.Predicate<BlockPos> reach = p -> p.getX() >= rx0 && p.getX() <= rx1
                && p.getZ() >= rz0 && p.getZ() <= rz1 && p.getY() >= ry0 && p.getY() <= ry1;
        int flags = net.minecraft.world.level.block.Block.UPDATE_CLIENTS;
        SettlementVegetationGuard.clear(level, plan, box, reach, flags, false);
        SettlementVegetationGuard.clearRoots(level, plan, box, reach, flags);
        SettlementTerrainBuilder.placeTerrainOverlay(level, plan, box);

        ServerLevel serverLevel = level.getLevel();
        if (serverLevel != null && !(level instanceof com.projectzero.farview.FarCanvas)
                && box.isInside(plan.squareCenter.getX(), plan.squareCenter.getY(), plan.squareCenter.getZ())) {
            TownSavedData.get(serverLevel).queueWorldgenFinalizationV2(
                    anchor, plan.squareCenter, townName, townSeed, tier, plan.plannedRadius);
        }
    }

    /**
     * Places one building lot clipped to {@code box}. Shared by {@link BuildingPiece} and
     * {@link CivilizationSliceFeature}.
     */
    public static void placeBuildingSlice(WorldGenLevel level, SettlementPlan.BuildingLot lot,
                                          String paletteId, BoundingBox box) {
        BuildingRecipes.build(level, lot, BiomeCivPalette.byId(paletteId), box);
    }

    public static final class TerrainPiece extends StructurePiece {
        private final BlockPos anchor;
        private final String townName;
        private final long townSeed;
        private final int tier;

        public TerrainPiece(SettlementPlan plan, BlockPos anchor, String townName) {
            super(ModStructures.SETTLEMENT_TERRAIN_PIECE.get(), 0, plan.fullBounds());
            this.anchor = anchor.immutable();
            this.townName = townName;
            this.townSeed = plan.seed;
            this.tier = plan.tier;
        }

        public TerrainPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
            super(ModStructures.SETTLEMENT_TERRAIN_PIECE.get(), tag);
            this.anchor = new BlockPos(tag.getInt("ax"), tag.getInt("ay"), tag.getInt("az"));
            this.townName = tag.getString("name");
            this.townSeed = tag.getLong("seed");
            this.tier = Math.max(1, tag.getInt("tier"));
        }

        public BlockPos anchor() { return anchor; }
        public long townSeed() { return townSeed; }
        public int tierNumber() { return tier; }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
            tag.putInt("ax", anchor.getX());
            tag.putInt("ay", anchor.getY());
            tag.putInt("az", anchor.getZ());
            tag.putString("name", townName);
            tag.putLong("seed", townSeed);
            tag.putInt("tier", tier);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                                RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
            ServerLevel serverLevel = level.getLevel();
            if (serverLevel == null) return;
            SettlementPlanner.TerrainSampler sampler = SettlementPlanner.fromGenerator(
                    generator, level, serverLevel.getChunkSource().randomState());
            SettlementPlan plan = SettlementPlanner.plan(
                    sampler, anchor.getX(), anchor.getZ(), townSeed, CivilizationTierRegistry.tier(com.projectzero.worldgen.continent.Continent.of(generator), tier));
            placeTerrainSlice(level, plan, anchor, townName, townSeed, tier, box, chunkPos);
        }
    }

    public static final class BuildingPiece extends StructurePiece {
        private final SettlementPlan.BuildingLot lot;
        private final String paletteId;

        public BuildingPiece(SettlementPlan.BuildingLot lot, String paletteId) {
            super(ModStructures.SETTLEMENT_BUILDING_PIECE.get(), 1, lot.worldBounds());
            this.lot = lot;
            this.paletteId = paletteId;
        }

        public BuildingPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
            super(ModStructures.SETTLEMENT_BUILDING_PIECE.get(), tag);
            this.lot = new SettlementPlan.BuildingLot(
                    tag.getInt("idx"),
                    BuildingType.byId(tag.getString("type")),
                    tag.getString("dist"),
                    tag.getInt("cx"),
                    tag.getInt("fy"),
                    tag.getInt("cz"),
                    tag.getInt("w"),
                    tag.getInt("d"),
                    Direction.from2DDataValue(tag.getInt("face")),
                    tag.getLong("vseed")
            );
            this.paletteId = tag.getString("pal");
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
            tag.putInt("idx", lot.index());
            tag.putString("type", lot.type().id());
            tag.putString("dist", lot.district());
            tag.putInt("cx", lot.centerX());
            tag.putInt("fy", lot.floorY());
            tag.putInt("cz", lot.centerZ());
            tag.putInt("w", lot.width());
            tag.putInt("d", lot.depth());
            tag.putInt("face", lot.facing().get2DDataValue());
            tag.putLong("vseed", lot.variantSeed());
            tag.putString("pal", paletteId);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                                RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
            placeBuildingSlice(level, lot, paletteId, box);
        }
    }
}
