package com.projectzero.worldgen;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.lairs.LairHeartBlockEntity;
import com.projectzero.mobs.hydra.HydraRules;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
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
 * Builds Vashra's drowned temple lair (60 blocks across), clipped strictly to each chunk's {@code box}
 * (AGENTS.md worldgen rule). Layout per DESIGN-DOCUMENT.md §33d:
 * <ul>
 *     <li>Sunken centre water pool (radius 8, 3 deep)</li>
 *     <li>5 side pools (radius 4, 3 deep) spaced evenly on radius 19</li>
 *     <li>Broken mossy stone-brick colonnades spaced wider than the 10-block hydra body</li>
 *     <li>6 {@code HydraBrazierBlock}s between the side pools</li>
 *     <li>3 {@code HydraCapstoneBlock}s around the centre pool rim</li>
 *     <li>4 gated seal entrances with {@code LairSealMarkerBlock} and central {@code LairHeartBlock}</li>
 * </ul>
 */
public class MireHydraTemplePiece extends StructurePiece {
    private final BlockPos origin;

    public MireHydraTemplePiece(BlockPos origin) {
        super(ModStructures.MIRE_HYDRA_TEMPLE_PIECE.get(), 0, boundsFor(origin));
        this.origin = origin.immutable();
    }

    public MireHydraTemplePiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.MIRE_HYDRA_TEMPLE_PIECE.get(), tag);
        this.origin = new BlockPos(tag.getInt("ox"), tag.getInt("oy"), tag.getInt("oz"));
    }

    private static BoundingBox boundsFor(BlockPos o) {
        int r = HydraRules.ARENA_RADIUS + 2;
        return new BoundingBox(o.getX() - r, o.getY() - 5, o.getZ() - r,
                o.getX() + r, o.getY() + 14, o.getZ() + r);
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
        buildFloorAndWalls(level, box, origin, false);
    }

    /** Shared builder used both by worldgen (clipped to {@code box}) and {@code /pz lair test mire_hydra}. */
    public static BlockPos buildTemple(ServerLevelAccessor level, BlockPos center) {
        BoundingBox full = boundsFor(center);
        buildFloorAndWalls(level, full, center, true);
        return center;
    }

    private static void buildFloorAndWalls(ServerLevelAccessor level, BoundingBox box, BlockPos center, boolean live) {
        int cx = center.getX();
        int cy = center.getY();
        int cz = center.getZ();
        int r = HydraRules.ARENA_RADIUS;

        double[] sideX = new double[HydraRules.SIDE_POOL_COUNT];
        double[] sideZ = new double[HydraRules.SIDE_POOL_COUNT];
        for (int i = 0; i < HydraRules.SIDE_POOL_COUNT; i++) {
            double ang = (Mth.TWO_PI * i) / HydraRules.SIDE_POOL_COUNT;
            sideX[i] = cx + Math.cos(ang) * HydraRules.SIDE_POOL_OFFSET;
            sideZ[i] = cz + Math.sin(ang) * HydraRules.SIDE_POOL_OFFSET;
        }

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int x = cx + dx;
                int z = cz + dz;
                if (x < box.minX() || x > box.maxX() || z < box.minZ() || z > box.maxZ()) continue;

                double distSq = dx * dx + dz * dz;
                if (distSq > (r + 0.5) * (r + 0.5)) continue;

                boolean inCentrePool = distSq <= HydraRules.CENTRE_POOL_RADIUS * HydraRules.CENTRE_POOL_RADIUS;
                boolean inSidePool = false;
                for (int i = 0; i < HydraRules.SIDE_POOL_COUNT; i++) {
                    double sdx = x - sideX[i];
                    double sdz = z - sideZ[i];
                    if (sdx * sdx + sdz * sdz <= HydraRules.SIDE_POOL_RADIUS * HydraRules.SIDE_POOL_RADIUS) {
                        inSidePool = true;
                        break;
                    }
                }

                // Clear open sky space above floor for boss arena clearance (§17d).
                for (int dy = 1; dy <= 12; dy++) {
                    set(level, box, x, cy + dy, z, Blocks.AIR.defaultBlockState());
                }

                if (inCentrePool || inSidePool) {
                    set(level, box, x, cy - 3, z, Blocks.MUD.defaultBlockState());
                    set(level, box, x, cy - 2, z, Blocks.WATER.defaultBlockState());
                    set(level, box, x, cy - 1, z, Blocks.WATER.defaultBlockState());
                    set(level, box, x, cy, z, Blocks.WATER.defaultBlockState());
                } else {
                    BlockState floor = ((Math.abs(x * 7 + z * 13) % 5) == 0)
                            ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState()
                            : Blocks.STONE_BRICKS.defaultBlockState();
                    set(level, box, x, cy - 1, z, Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    set(level, box, x, cy, z, floor);
                }

                // Perimeter wall with 4 cardinal entrances (width 5).
                boolean rim = Math.sqrt(distSq) >= r - 1.2;
                boolean gate = (Math.abs(dx) <= 2 && Math.abs(dz) >= r - 2)
                        || (Math.abs(dz) <= 2 && Math.abs(dx) >= r - 2);
                if (rim && !gate) {
                    int h = 6 + (Math.abs(x * 3 + z * 5) % 3);
                    for (int dy = 1; dy <= h; dy++) {
                        set(level, box, x, cy + dy, z,
                                dy % 3 == 0 ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.DEEPSLATE_BRICKS.defaultBlockState());
                    }
                }
            }
        }

        // Broken colonnades spaced wider than the 10-block body (8 pillars on radius 25).
        for (int i = 0; i < 8; i++) {
            double ang = (Mth.TWO_PI * i) / 8.0 + (Math.PI / 8.0);
            int px = cx + Mth.floor(Math.cos(ang) * 25.0);
            int pz = cz + Mth.floor(Math.sin(ang) * 25.0);
            int height = 4 + (i % 3) * 2;
            for (int dy = 1; dy <= height; dy++) {
                set(level, box, px, cy + dy, pz,
                        dy == height ? Blocks.MOSSY_STONE_BRICKS.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState());
            }
        }

        // 6 braziers around the arena between side pools.
        for (int i = 0; i < HydraRules.BRAZIER_COUNT; i++) {
            double ang = (Mth.TWO_PI * i) / HydraRules.BRAZIER_COUNT + 0.3;
            int bx = cx + Mth.floor(Math.cos(ang) * 14.0);
            int bz = cz + Mth.floor(Math.sin(ang) * 14.0);
            set(level, box, bx, cy + 1, bz, ModBlocks.HYDRA_BRAZIER.get().defaultBlockState());
        }

        // 3 capstones around the centre pool rim for sealing the Elder Head.
        for (int i = 0; i < HydraRules.CAPSTONE_COUNT; i++) {
            double ang = (Mth.TWO_PI * i) / HydraRules.CAPSTONE_COUNT;
            int kx = cx + Mth.floor(Math.cos(ang) * (HydraRules.CENTRE_POOL_RADIUS + 2.0));
            int kz = cz + Mth.floor(Math.sin(ang) * (HydraRules.CENTRE_POOL_RADIUS + 2.0));
            set(level, box, kx, cy + 1, kz, ModBlocks.HYDRA_CAPSTONE.get().defaultBlockState());
        }

        // Seal markers at cardinal entrances.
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

        // Lair heart in the centre (placed on a stone plinth above the pool floor).
        BlockPos heartPos = new BlockPos(cx, cy + 1, cz);
        if (box.isInside(heartPos)) {
            level.setBlock(heartPos, ModBlocks.LAIR_HEART.get().defaultBlockState(), live ? 3 : 2);
            if (level.getBlockEntity(heartPos) instanceof LairHeartBlockEntity heart) {
                heart.configure(ProjectZero.id("mire_hydra"), GateRank.B, HydraRules.ARENA_RADIUS + 2.0, seals);
            }
        }
    }
}
