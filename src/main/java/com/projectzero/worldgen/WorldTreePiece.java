package com.projectzero.worldgen;

import com.projectzero.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.List;

/**
 * The World Tree's blocks (DESIGN-DOCUMENT §15). The shape comes from {@link WorldTreeShape}: a dead,
 * bleached tree around 250 blocks tall with a braided trunk and a bare forking crown about 220 across.
 * Every chunk the structure touches draws only the part of each capsule inside it, so the tree can be
 * any size. Preview a seed offline with {@code tools/worldgen/world_tree_preview.py}.
 */
public class WorldTreePiece extends StructurePiece {
    private static final BlockState BARK = Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState();
    private static final BlockState HEART = Blocks.MUSHROOM_STEM.defaultBlockState();
    private static final BlockState BLEACHED = Blocks.CALCITE.defaultBlockState();

    private final BlockPos base;
    private final long seed;
    private volatile List<WorldTreeShape.Seg> shape;

    public WorldTreePiece(BlockPos base, long seed) {
        super(ModStructures.WORLD_TREE_PIECE.get(), 0, box(base));
        this.base = base;
        this.seed = seed;
    }

    public WorldTreePiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.WORLD_TREE_PIECE.get(), tag);
        this.base = new BlockPos(tag.getInt("bx"), tag.getInt("by"), tag.getInt("bz"));
        this.seed = tag.getLong("seed");
    }

    private static BoundingBox box(BlockPos base) {
        int reach = WorldTreeShape.REACH;
        return new BoundingBox(base.getX() - reach, base.getY() - WorldTreeShape.DOWN, base.getZ() - reach,
                base.getX() + reach, Math.max(base.getY() + 16, WorldTreeShape.MAX_TOP), base.getZ() + reach);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("bx", base.getX());
        tag.putInt("by", base.getY());
        tag.putInt("bz", base.getZ());
        tag.putLong("seed", seed);
    }

    private List<WorldTreeShape.Seg> shape() {
        List<WorldTreeShape.Seg> s = shape;
        if (s == null) {
            s = WorldTreeShape.build(base.getX() + 0.5, base.getY(), base.getZ() + 0.5, seed);
            shape = s;
        }
        return s;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (WorldTreeShape.Seg s : shape()) drawSeg(level, box, s, p);
    }

    /** The block for a part of the tree at a spot: pale stripped wood, grey in the braid's grooves, with bleached patches. */
    private static BlockState block(WorldTreeShape.Part part, int x, int y, int z) {
        if (part == WorldTreeShape.Part.HEART) return HEART;
        if (hash(x >> 2, y >> 2, z >> 2) % 100 < 9) return BLEACHED;
        return BARK;
    }

    private static void drawSeg(WorldGenLevel level, BoundingBox box, WorldTreeShape.Seg s, BlockPos.MutableBlockPos p) {
        double rmax = Math.max(s.r0(), s.r1());
        int minX = Mth.floor(Math.min(s.ax(), s.bx()) - rmax), maxX = Mth.ceil(Math.max(s.ax(), s.bx()) + rmax);
        int minY = Mth.floor(Math.min(s.ay(), s.by()) - rmax), maxY = Mth.ceil(Math.max(s.ay(), s.by()) + rmax);
        int minZ = Mth.floor(Math.min(s.az(), s.bz()) - rmax), maxZ = Mth.ceil(Math.max(s.az(), s.bz()) + rmax);
        minX = Math.max(minX, box.minX()); maxX = Math.min(maxX, box.maxX());
        minY = Math.max(minY, box.minY()); maxY = Math.min(maxY, box.maxY());
        minZ = Math.max(minZ, box.minZ()); maxZ = Math.min(maxZ, box.maxZ());
        if (minX > maxX || minY > maxY || minZ > maxZ) return;
        double dx = s.bx() - s.ax(), dy = s.by() - s.ay(), dz = s.bz() - s.az();
        double len2 = dx * dx + dy * dy + dz * dz;
        for (int x = minX; x <= maxX; x++) for (int y = minY; y <= maxY; y++) for (int z = minZ; z <= maxZ; z++) {
            double qx = x + 0.5 - s.ax(), qy = y + 0.5 - s.ay(), qz = z + 0.5 - s.az();
            double t = len2 == 0 ? 0 : Mth.clamp((qx * dx + qy * dy + qz * dz) / len2, 0, 1);
            double ex = qx - dx * t, ey = qy - dy * t, ez = qz - dz * t;
            double rr = s.r0() + (s.r1() - s.r0()) * t;
            if (ex * ex + ey * ey + ez * ez > rr * rr) continue;
            p.set(x, y, z);
            BlockState cur = level.getBlockState(p);
            BlockState want = block(s.part(), x, y, z);
            if (cur.is(Blocks.BEDROCK) || cur == want) continue;
            level.setBlock(p, want, 2);
        }
    }

    private static int hash(int x, int y, int z) {
        int h = x * 73856093 ^ y * 19349663 ^ z * 83492791;
        h ^= h >>> 13; h *= 0x5bd1e995; h ^= h >>> 15;
        return h & 0x7fffffff;
    }
}
