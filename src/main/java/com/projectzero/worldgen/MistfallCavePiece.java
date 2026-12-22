package com.projectzero.worldgen;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.lairs.LairHeartBlockEntity;
import com.projectzero.lairs.LairSealMarkerBlock;
import com.projectzero.mobs.ape.ApeRules;
import com.projectzero.mobs.ape.HouzhanArena;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Multi-chunk piece generating Mistfall Cave (~40 across, 24 high) and its static Pillar Way bridge
 * strictly clipped to the chunk {@link BoundingBox} passed to {@link #postProcess}.
 */
public class MistfallCavePiece extends StructurePiece {
    private final BlockPos origin;

    public MistfallCavePiece(BlockPos origin) {
        super(ModStructures.MISTFALL_CAVE_PIECE.get(), 0, boundsFor(origin));
        this.origin = origin.immutable();
    }

    public MistfallCavePiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.MISTFALL_CAVE_PIECE.get(), tag);
        this.origin = new BlockPos(tag.getInt("ox"), tag.getInt("oy"), tag.getInt("oz"));
    }

    private static BoundingBox boundsFor(BlockPos o) {
        int r = ApeRules.CAVE_RADIUS + 4;
        return new BoundingBox(
                o.getX() - r, o.getY() - 12, o.getZ() + HouzhanArena.OUTER_PILLAR_OFFSET_Z - 11,
                o.getX() + r, o.getY() + ApeRules.CAVE_HEIGHT + 4, o.getZ() + r);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("ox", origin.getX());
        tag.putInt("oy", origin.getY());
        tag.putInt("oz", origin.getZ());
    }

    private void setInBox(WorldGenLevel level, BoundingBox box, int x, int y, int z, BlockState state) {
        if (box.isInside(x, y, z)) {
            level.setBlock(new BlockPos(x, y, z), state, 2);
        }
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        int r = ApeRules.CAVE_RADIUS;
        int h = ApeRules.CAVE_HEIGHT;
        int ox = origin.getX();
        int oy = origin.getY();
        int oz = origin.getZ();

        // 1. Main cavern dome & banded pillar shell, clipped to this chunk box.
        int minX = Math.max(ox - r - 3, box.minX());
        int maxX = Math.min(ox + r + 3, box.maxX());
        int minZ = Math.max(oz - r - 3, box.minZ());
        int maxZ = Math.min(oz + r + 3, box.maxZ());
        for (int x = minX; x <= maxX; x++) {
            int dx = x - ox;
            for (int z = minZ; z <= maxZ; z++) {
                int dz = z - oz;
                double dist = Math.hypot(dx, dz);
                if (dist > r + 3.2) continue;
                for (int dy = -6; dy <= h + 3; dy++) {
                    int y = oy + dy;
                    if (y < box.minY() || y > box.maxY()) continue;
                    boolean inMouth = dz < -(r - 4) && Math.abs(dx) <= 7 && dy >= 0 && dy <= 14;
                    double domeNorm = (dx * dx + dz * dz) / (double) (r * r)
                            + Math.max(0, dy - 6) * Math.max(0, dy - 6) / (double) ((h - 6) * (h - 6));
                    if (dy < 0) {
                        if (dist <= r + 2.5) {
                            setInBox(level, box, x, y, z, HouzhanArena.bandedStone(y));
                        }
                    } else if (inMouth) {
                        setInBox(level, box, x, y, z, Blocks.AIR.defaultBlockState());
                    } else if (domeNorm <= 1.0) {
                        setInBox(level, box, x, y, z, Blocks.AIR.defaultBlockState());
                    } else if (domeNorm <= 1.38 && dy <= h + 2) {
                        setInBox(level, box, x, y, z, HouzhanArena.bandedStone(y));
                    }
                }
            }
        }

        // 2. Leap pillars.
        for (int[] off : HouzhanArena.PILLAR_OFFSETS) {
            int px = ox + off[0], py = off[1], pz = oz + off[2];
            for (int dy = 0; dy < py; dy++) {
                for (int ix = -1; ix <= 1; ix++) {
                    for (int iz = -1; iz <= 1; iz++) {
                        if (Math.abs(ix) == 1 && Math.abs(iz) == 1 && dy > 1 && dy < py - 1) continue;
                        setInBox(level, box, px + ix, oy + dy, pz + iz, HouzhanArena.bandedStone(oy + dy));
                    }
                }
            }
            for (int ix = -2; ix <= 2; ix++) {
                for (int iz = -2; iz <= 2; iz++) {
                    if (Math.abs(ix) == 2 && Math.abs(iz) == 2) continue;
                    BlockState cap = (ix == 0 && iz == 0)
                            ? Blocks.MOSS_BLOCK.defaultBlockState()
                            : Blocks.STONE_BRICKS.defaultBlockState();
                    setInBox(level, box, px + ix, oy + py - 1, pz + iz, cap);
                }
            }
        }

        // 3. Stacked pillar-stone throne dais.
        int tz = oz + HouzhanArena.THRONE_OFFSET_Z;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                setInBox(level, box, ox + dx, oy, tz + dz, Blocks.POLISHED_ANDESITE.defaultBlockState());
                if (Math.abs(dx) <= 3 && dz >= -2) {
                    setInBox(level, box, ox + dx, oy + 1, tz + dz, Blocks.TUFF_BRICKS.defaultBlockState());
                }
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = 2; dy <= 7; dy++) {
                if (Math.abs(dx) == 2 && dy > 6) continue;
                setInBox(level, box, ox + dx, oy + dy, tz + 2, HouzhanArena.bandedStone(oy + dy));
            }
        }
        for (int dy = 2; dy <= 4; dy++) {
            setInBox(level, box, ox - 2, oy + dy, tz + 1, Blocks.CALCITE.defaultBlockState());
            setInBox(level, box, ox + 2, oy + dy, tz + 1, Blocks.CALCITE.defaultBlockState());
        }

        // 4. Mist-plum trees.
        int[][] trees = {{-14, 12}, {14, 12}, {-14, -11}, {14, -11}};
        BlockState leaves = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int[] t : trees) {
            int tx = ox + t[0], ttz = oz + t[1];
            for (int dy = 0; dy <= 5; dy++) {
                setInBox(level, box, tx, oy + dy, ttz, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
            }
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int dy = 4; dy <= 6; dy++) {
                        if (Math.abs(dx) + Math.abs(dz) + Math.abs(dy - 5) <= 3 && !(dx == 0 && dz == 0 && dy <= 5)) {
                            setInBox(level, box, tx + dx, oy + dy, ttz + dz, leaves);
                        }
                    }
                }
            }
            setInBox(level, box, tx + 1, oy + 3, ttz, Blocks.SHROOMLIGHT.defaultBlockState());
            setInBox(level, box, tx - 1, oy + 3, ttz + 1, Blocks.SHROOMLIGHT.defaultBlockState());
        }

        // 5. Falling water curtain & LairSealMarker mist wall.
        int mouthZ = oz + HouzhanArena.MOUTH_OFFSET_Z;
        BlockState unsealed = ModBlocks.LAIR_SEAL_MARKER.get().defaultBlockState()
                .setValue(LairSealMarkerBlock.SEALED, false);
        for (int dx = -7; dx <= 7; dx++) {
            if (Math.abs(dx) >= 4) {
                setInBox(level, box, ox + dx, oy + 14, mouthZ - 1, Blocks.WATER.defaultBlockState());
            }
            for (int dy = 0; dy <= 14; dy++) {
                setInBox(level, box, ox + dx, oy + dy, mouthZ + 1, unsealed);
            }
        }

        // 6. Static Pillar Way bridge & neighbouring pillar top (TODO: swap deck for §15 physics bridge).
        int bridgeStart = mouthZ - 1;
        int bridgeEnd = oz + HouzhanArena.OUTER_PILLAR_OFFSET_Z + 7;
        int span = Math.max(1, bridgeStart - bridgeEnd);
        for (int z = bridgeEnd; z <= bridgeStart; z++) {
            float frac = (z - bridgeEnd) / (float) span;
            int sagHalf = HouzhanArena.bridgeSagHalf(frac);
            int sag = Math.floorDiv(sagHalf, 2) + (sagHalf & 1);
            for (int dx = -2; dx <= 2; dx++) {
                BlockState deck = Math.abs(dx) == 2 || (sagHalf & 1) == 1 ? Blocks.OAK_SLAB.defaultBlockState() : Blocks.OAK_PLANKS.defaultBlockState();
                setInBox(level, box, ox + dx, oy - 1 + sag, z, deck);
                for (int dy = 0; dy <= 6; dy++) {
                    setInBox(level, box, ox + dx, oy + dy + sag, z, Blocks.AIR.defaultBlockState());
                }
            }
            if (Math.floorMod(z, 3) == 0) {
                setInBox(level, box, ox - 2, oy + sag, z, Blocks.OAK_FENCE.defaultBlockState());
                setInBox(level, box, ox + 2, oy + sag, z, Blocks.OAK_FENCE.defaultBlockState());
            }
        }
        int outerZ = oz + HouzhanArena.OUTER_PILLAR_OFFSET_Z;
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -9; dz <= 9; dz++) {
                if (dx * dx + dz * dz > 86) continue;
                for (int dy = -10; dy <= -1; dy++) {
                    BlockState s = dy == -1 ? Blocks.MOSS_BLOCK.defaultBlockState() : HouzhanArena.bandedStone(oy + dy);
                    setInBox(level, box, ox + dx, oy + dy, outerZ + dz, s);
                }
                for (int dy = 0; dy <= 10; dy++) {
                    setInBox(level, box, ox + dx, oy + dy, outerZ + dz, Blocks.AIR.defaultBlockState());
                }
            }
        }

        // 7. Lair heart in the centre chunk.
        BlockPos heartPos = origin.below();
        if (box.isInside(heartPos)) {
            level.setBlock(heartPos, ModBlocks.LAIR_HEART.get().defaultBlockState(), 2);
            if (level.getBlockEntity(heartPos) instanceof LairHeartBlockEntity heart) {
                List<BlockPos> seals = new ArrayList<>();
                for (int dx = -7; dx <= 7; dx++) {
                    for (int dy = 0; dy <= 14; dy++) {
                        seals.add(new BlockPos(ox + dx, oy + dy, mouthZ + 1));
                    }
                }
                heart.configure(ProjectZero.id("houzhan"), GateRank.B, ApeRules.CAVE_RADIUS + 4.0, seals);
            }
        }
    }
}
