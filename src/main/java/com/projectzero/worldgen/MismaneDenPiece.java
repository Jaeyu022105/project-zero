package com.projectzero.worldgen;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.lairs.LairHeartBlockEntity;
import com.projectzero.myth.mismane.MismaneRules;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds Mismane's den (36 blocks across ring of red rocks around a dry kill-ground),
 * clipped strictly to each chunk's {@code box}.
 */
public class MismaneDenPiece extends StructurePiece {
    private final BlockPos origin;

    public MismaneDenPiece(BlockPos origin) {
        super(ModStructures.MISMANE_DEN_PIECE.get(), 0, boundsFor(origin));
        this.origin = origin.immutable();
    }

    public MismaneDenPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.MISMANE_DEN_PIECE.get(), tag);
        this.origin = new BlockPos(tag.getInt("ox"), tag.getInt("oy"), tag.getInt("oz"));
    }

    private static BoundingBox boundsFor(BlockPos o) {
        int r = MismaneRules.ARENA_RADIUS + 2;
        return new BoundingBox(o.getX() - r, o.getY() - 3, o.getZ() - r,
                o.getX() + r, o.getY() + 12, o.getZ() + r);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("ox", origin.getX());
        tag.putInt("oy", origin.getY());
        tag.putInt("oz", origin.getZ());
    }

    private static void set(ServerLevelAccessor level, BoundingBox box, int x, int y, int z, BlockState state) {
        BlockPos p = new BlockPos(x, y, z);
        if (box.isInside(p)) {
            level.setBlock(p, state, 2);
        }
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager sm, ChunkGenerator gen, RandomSource rng,
                            BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        buildDen(level, box, origin, false);
    }

    public static BlockPos buildDen(ServerLevelAccessor level, BlockPos center) {
        buildDen(level, boundsFor(center), center, true);
        return center;
    }

    private static void buildDen(ServerLevelAccessor level, BoundingBox box, BlockPos center, boolean live) {
        int cx = center.getX();
        int cy = center.getY();
        int cz = center.getZ();
        int r = MismaneRules.ARENA_RADIUS;

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int x = cx + dx;
                int z = cz + dz;
                if (x < box.minX() || x > box.maxX() || z < box.minZ() || z > box.maxZ()) continue;
                double dist = Math.hypot(dx, dz);
                if (dist > r + 0.5) continue;

                for (int dy = 1; dy <= 10; dy++) {
                    set(level, box, x, cy + dy, z, Blocks.AIR.defaultBlockState());
                }
                int hash = Math.abs(x * 7 + z * 11) % 6;
                BlockState floor = hash == 0
                        ? Blocks.COARSE_DIRT.defaultBlockState()
                        : hash == 1 ? Blocks.RED_SAND.defaultBlockState() : Blocks.RED_TERRACOTTA.defaultBlockState();
                set(level, box, x, cy - 1, z, Blocks.TERRACOTTA.defaultBlockState());
                set(level, box, x, cy, z, floor);

                boolean rim = dist >= r - 1.5;
                boolean gate = (Math.abs(dx) <= 2 && Math.abs(dz) >= r - 2)
                        || (Math.abs(dz) <= 2 && Math.abs(dx) >= r - 2);
                if (rim && !gate) {
                    int h = 4 + (Math.abs(x * 3 + z * 5) % 4);
                    for (int dy = 1; dy <= h; dy++) {
                        set(level, box, x, cy + dy, z,
                                dy == h ? Blocks.RED_SANDSTONE.defaultBlockState() : Blocks.RED_TERRACOTTA.defaultBlockState());
                    }
                }
            }
        }

        List<BlockPos> seals = new ArrayList<>();
        for (int s = -2; s <= 2; s++) {
            for (int dy = 1; dy <= 6; dy++) {
                BlockPos[] gates = {
                        new BlockPos(cx + s, cy + dy, cz - r + 1),
                        new BlockPos(cx + s, cy + dy, cz + r - 1),
                        new BlockPos(cx - r + 1, cy + dy, cz + s),
                        new BlockPos(cx + r - 1, cy + dy, cz + s)
                };
                for (BlockPos gp : gates) {
                    seals.add(gp);
                    set(level, box, gp.getX(), gp.getY(), gp.getZ(), ModBlocks.LAIR_SEAL_MARKER.get().defaultBlockState());
                }
            }
        }

        BlockPos heartPos = new BlockPos(cx, cy + 1, cz);
        if (box.isInside(heartPos)) {
            level.setBlock(heartPos, ModBlocks.LAIR_HEART.get().defaultBlockState(), live ? 3 : 2);
            if (level.getBlockEntity(heartPos) instanceof LairHeartBlockEntity heart) {
                heart.configure(ProjectZero.id("mismane"), GateRank.A, MismaneRules.ARENA_RADIUS + 2.0, seals);
            }
        }
    }
}
