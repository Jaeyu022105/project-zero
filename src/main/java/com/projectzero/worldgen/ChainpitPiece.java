package com.projectzero.worldgen;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.lairs.LairHeartBlockEntity;
import com.projectzero.mobs.varghast.VarghastEntity;
import com.projectzero.mobs.varghast.VarghastRules;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Builds the Chainpit, clipped to each chunk's box: a flat crater floor of radius {@link #FLOOR_RADIUS}, walls
 * sloping up to the plain by {@link #RIM_RADIUS}, the three blackstone chain anchors where
 * {@link VarghastEntity#anchor} puts them, the ribcage of an old giant half sunk in the south-west wall, broken
 * chain lying over the rim, and the lair heart that wakes Varghast when a player comes near.
 * Every random choice hashes the block position, so neighbouring chunks agree.
 */
public class ChainpitPiece extends StructurePiece {
    public static final int DEPTH = 11;
    public static final int FLOOR_RADIUS = 31;
    public static final int RIM_RADIUS = 47;

    private final BlockPos origin;

    public ChainpitPiece(BlockPos origin) {
        super(ModStructures.CHAINPIT_PIECE.get(), 0, boundsFor(origin));
        this.origin = origin.immutable();
    }

    public ChainpitPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.CHAINPIT_PIECE.get(), tag);
        this.origin = new BlockPos(tag.getInt("ox"), tag.getInt("oy"), tag.getInt("oz"));
    }

    private static BoundingBox boundsFor(BlockPos o) {
        int r = RIM_RADIUS + 2;
        return new BoundingBox(o.getX() - r, o.getY() - 6, o.getZ() - r,
                o.getX() + r, o.getY() + DEPTH + 30, o.getZ() + r);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("ox", origin.getX());
        tag.putInt("oy", origin.getY());
        tag.putInt("oz", origin.getZ());
    }

    private static int hash(int x, int z, int salt) {
        int h = x * 73428767 ^ z * 912931 ^ salt * 1664525;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        return (h ^ (h >>> 15)) & 0x7fffffff;
    }

    private void set(WorldGenLevel level, BoundingBox box, int x, int y, int z, BlockState state) {
        if (box.isInside(x, y, z)) level.setBlock(new BlockPos(x, y, z), state, 2);
    }

    private static BlockState floorBlock(int x, int z) {
        int h = hash(x, z, 1) % 100;
        if (h < 46) return Blocks.COARSE_DIRT.defaultBlockState();
        if (h < 66) return Blocks.PACKED_MUD.defaultBlockState();
        if (h < 80) return Blocks.ROOTED_DIRT.defaultBlockState();
        if (h < 92) return Blocks.RED_TERRACOTTA.defaultBlockState();
        return Blocks.GRAVEL.defaultBlockState();
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        int ox = origin.getX(), oy = origin.getY(), oz = origin.getZ();

        // 1. The bowl: flat floor, walls easing up to whatever height the plain has at each column.
        for (int x = Math.max(box.minX(), ox - RIM_RADIUS); x <= Math.min(box.maxX(), ox + RIM_RADIUS); x++) {
            for (int z = Math.max(box.minZ(), oz - RIM_RADIUS); z <= Math.min(box.maxZ(), oz + RIM_RADIUS); z++) {
                double r = Math.sqrt((x - ox) * (double) (x - ox) + (z - oz) * (double) (z - oz))
                        + (hash(x, z, 2) % 100) / 100.0 * 1.5;   // a ragged edge
                if (r > RIM_RADIUS) continue;
                int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                int top;
                if (r <= FLOOR_RADIUS) {
                    top = oy;
                } else {
                    double t = (r - FLOOR_RADIUS) / (RIM_RADIUS - FLOOR_RADIUS);
                    double ease = t * t * (3.0 - 2.0 * t);
                    top = (int) Math.round(Mth.lerp(ease, oy, Math.max(oy, surface)));
                }
                for (int y = oy - 4; y <= top; y++) {
                    BlockState s = y == top ? floorBlock(x, z)
                            : y >= top - 2 ? Blocks.DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState();
                    if (y < top && !level.getBlockState(new BlockPos(x, y, z)).isAir() && y < top - 2) continue;
                    set(level, box, x, y, z, s);
                }
                for (int y = top + 1; y <= Math.max(surface, oy + DEPTH) + 12; y++) {
                    set(level, box, x, y, z, Blocks.AIR.defaultBlockState());
                }
                // dead tufts and scattered bone on the floor
                if (r <= FLOOR_RADIUS + 4) {
                    int h = hash(x, z, 3) % 200;
                    if (h < 6) set(level, box, x, top + 1, z, Blocks.DEAD_BUSH.defaultBlockState());
                    else if (h < 8) set(level, box, x, top + 1, z, Blocks.BONE_BLOCK.defaultBlockState());
                }
            }
        }

        // 2. The three anchors: blackstone posts the chains are staked into, bone spikes on their corners.
        BlockPos home = origin;
        for (int i = 0; i < 3; i++) {
            Vec3 a = VarghastEntity.anchor(home, i);
            int ax = Mth.floor(a.x), az = Mth.floor(a.z);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    boolean corner = Math.abs(dx) == 1 && Math.abs(dz) == 1;
                    for (int y = oy - 2; y <= oy + 4; y++) {
                        BlockState s = y == oy + 4 ? Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState()
                                : Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
                        if (y == oy + 2 && !corner) s = Blocks.GILDED_BLACKSTONE.defaultBlockState();
                        set(level, box, ax + dx, y, az + dz, s);
                    }
                    if (corner) {
                        set(level, box, ax + dx, oy + 5, az + dz, Blocks.BONE_BLOCK.defaultBlockState());
                        if (hash(ax + dx, az + dz, 4) % 2 == 0) {
                            set(level, box, ax + dx, oy + 6, az + dz, Blocks.BONE_BLOCK.defaultBlockState());
                        }
                    }
                }
            }
            // a collar of iron chain wrapped round the post
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int cx = ax + d.getStepX() * 2, cz = az + d.getStepZ() * 2;
                set(level, box, cx, oy + 1, cz, Blocks.CHAIN.defaultBlockState()
                        .setValue(ChainBlock.AXIS, Direction.Axis.Y));
                set(level, box, cx, oy + 2, cz, Blocks.CHAIN.defaultBlockState()
                        .setValue(ChainBlock.AXIS, Direction.Axis.Y));
            }
        }

        // 3. The ribcage of something huge, half sunk into the south-west wall.
        BlockState bone = Blocks.BONE_BLOCK.defaultBlockState();
        for (int rib = 0; rib < 6; rib++) {
            double ang = Math.toRadians(140.0 + rib * 9.0);
            double ca = Math.cos(ang), sa = Math.sin(ang);
            int len = 15 - Math.abs(rib - 2) * 2;
            for (int s = 0; s <= 40; s++) {
                double t = s / 40.0;
                double rr = 41.0 - t * 13.0;
                double yy = oy + 3 + Math.sin(t * Math.PI * 0.85) * len - t * 4.0;
                int bx = ox + (int) Math.round(ca * rr), bz = oz + (int) Math.round(sa * rr), by = (int) Math.round(yy);
                set(level, box, bx, by, bz, bone);
                set(level, box, bx, by + 1, bz, bone);
            }
        }
        // the spine they hang from, along the wall
        for (int s = 0; s <= 60; s++) {
            double ang = Math.toRadians(132.0 + s);
            int bx = ox + (int) Math.round(Math.cos(ang) * 41.0), bz = oz + (int) Math.round(Math.sin(ang) * 41.0);
            set(level, box, bx, oy + 3, bz, bone);
            if (s % 4 == 0) set(level, box, bx, oy + 4, bz, bone);
        }

        // 4. Broken lengths of giant chain thrown over the rim.
        for (double deg : new double[]{30.0, 250.0, 330.0}) {
            double ang = Math.toRadians(deg);
            double ca = Math.cos(ang), sa = Math.sin(ang);
            Direction.Axis axis = Math.abs(ca) > Math.abs(sa) ? Direction.Axis.X : Direction.Axis.Z;
            for (int r = FLOOR_RADIUS - 6; r <= RIM_RADIUS + 1; r++) {
                int x = ox + (int) Math.round(ca * r), z = oz + (int) Math.round(sa * r);
                if (!box.isInside(x, oy, z)) continue;
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                set(level, box, x, y, z, Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, axis));
            }
        }

        // 5. The lair heart under Varghast's spot: wakes him when a player comes within range.
        BlockPos heartPos = origin.below();
        if (box.isInside(heartPos)) {
            level.setBlock(heartPos, ModBlocks.LAIR_HEART.get().defaultBlockState(), 2);
            if (level.getBlockEntity(heartPos) instanceof LairHeartBlockEntity heart) {
                heart.configure(ProjectZero.id("varghast"), GateRank.S, VarghastRules.ARENA_RADIUS, List.of());
            }
        }
    }
}
