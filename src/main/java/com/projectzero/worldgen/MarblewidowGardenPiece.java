package com.projectzero.worldgen;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.lairs.LairHeartBlockEntity;
import com.projectzero.myth.marblewidow.MarblewidowRules;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.decoration.ArmorStand;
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
 * Builds Marblewidow's ruined sculpture garden (40 blocks across), clipped strictly to each chunk's {@code box}.
 * TODO(claude-art): restyle petrified hunter statues beyond stone plinths + armor stands.
 */
public class MarblewidowGardenPiece extends StructurePiece {
    private final BlockPos origin;

    public MarblewidowGardenPiece(BlockPos origin) {
        super(ModStructures.MARBLEWIDOW_GARDEN_PIECE.get(), 0, boundsFor(origin));
        this.origin = origin.immutable();
    }

    public MarblewidowGardenPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.MARBLEWIDOW_GARDEN_PIECE.get(), tag);
        this.origin = new BlockPos(tag.getInt("ox"), tag.getInt("oy"), tag.getInt("oz"));
    }

    private static BoundingBox boundsFor(BlockPos o) {
        int r = MarblewidowRules.ARENA_RADIUS + 2;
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
        buildGarden(level, box, origin, false);
    }

    public static BlockPos buildGarden(ServerLevelAccessor level, BlockPos center) {
        buildGarden(level, boundsFor(center), center, true);
        return center;
    }

    private static void buildGarden(ServerLevelAccessor level, BoundingBox box, BlockPos center, boolean live) {
        int cx = center.getX();
        int cy = center.getY();
        int cz = center.getZ();
        int r = MarblewidowRules.ARENA_RADIUS;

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
                BlockState floor = ((Math.abs(x * 5 + z * 9) % 4) == 0)
                        ? Blocks.CALCITE.defaultBlockState()
                        : Blocks.QUARTZ_BRICKS.defaultBlockState();
                set(level, box, x, cy - 1, z, Blocks.DIORITE.defaultBlockState());
                set(level, box, x, cy, z, floor);

                boolean rim = dist >= r - 1.2;
                boolean gate = (Math.abs(dx) <= 2 && Math.abs(dz) >= r - 2)
                        || (Math.abs(dz) <= 2 && Math.abs(dx) >= r - 2);
                if (rim && !gate) {
                    int h = 3 + (Math.abs(x + z) % 3);
                    for (int dy = 1; dy <= h; dy++) {
                        set(level, box, x, cy + dy, z, Blocks.QUARTZ_PILLAR.defaultBlockState());
                    }
                }
            }
        }

        // Broken colonnades.
        for (int i = 0; i < 8; i++) {
            double ang = (Mth.TWO_PI * i) / 8.0 + (Math.PI / 8.0);
            int px = cx + Mth.floor(Math.cos(ang) * 16.0);
            int pz = cz + Mth.floor(Math.sin(ang) * 16.0);
            int h = 3 + (i % 4);
            for (int dy = 1; dy <= h; dy++) {
                set(level, box, px, cy + dy, pz,
                        dy == h ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState() : Blocks.QUARTZ_PILLAR.defaultBlockState());
            }
        }

        // 10 petrified hunter statue plinths around radius 12 (become loot chests on Marblewidow's death).
        for (int i = 0; i < MarblewidowRules.STATUE_COUNT; i++) {
            double ang = (Mth.TWO_PI * i) / MarblewidowRules.STATUE_COUNT;
            int sx = cx + Mth.floor(Math.cos(ang) * 12.0);
            int sz = cz + Mth.floor(Math.sin(ang) * 12.0);
            BlockPos plinth = new BlockPos(sx, cy + 1, sz);
            if (box.isInside(plinth)) {
                level.setBlock(plinth, Blocks.POLISHED_DIORITE.defaultBlockState(), 2);
                if (live) {
                    ArmorStand stand = new ArmorStand(level.getLevel(), sx + 0.5, cy + 2.0, sz + 0.5);
                    stand.setNoBasePlate(true);
                    stand.setYRot((float) (ang * Mth.RAD_TO_DEG + 90.0));
                    level.addFreshEntity(stand);
                }
            }
        }

        List<BlockPos> seals = new ArrayList<>();
        for (int s = -2; s <= 2; s++) {
            for (int dy = 1; dy <= 5; dy++) {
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
                heart.configure(ProjectZero.id("marblewidow"), GateRank.B, MarblewidowRules.ARENA_RADIUS + 2.0, seals);
            }
        }
    }
}
