package com.projectzero.worldgen;

import com.projectzero.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A World Tree's blocks (DESIGN-DOCUMENT §15). The shape comes from {@link WorldTreeShape}; every chunk
 * the structure touches draws only the part of each shape inside it, so the tree can be any size.
 * Preview a seed offline with {@code tools/worldgen/world_tree_preview.py}.
 *
 * <ul>
 *   <li><b>Living</b> (Elderwood): warm jungle-wood bark, dark oak in the grooves, moss on the roots,
 *   a canopy of azalea leaves with pink blossoms, shroomlight fruit glowing inside the leaf clouds and
 *   glow berry vines hanging from them.</li>
 *   <li><b>Dead</b> (Mana Wastes): petrified into grey basalt with smooth patches, blackstone in the
 *   grooves, amethyst veins, and amethyst clusters growing from the twig ends.</li>
 * </ul>
 */
public class WorldTreePiece extends StructurePiece {
    private static final BlockState L_BARK = Blocks.JUNGLE_WOOD.defaultBlockState();
    private static final BlockState L_HEART = Blocks.DARK_OAK_WOOD.defaultBlockState();
    private static final BlockState L_MOSS = Blocks.MOSS_BLOCK.defaultBlockState();
    private static final BlockState L_LEAVES = Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    private static final BlockState L_BLOSSOM = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    private static final BlockState L_FRUIT = Blocks.SHROOMLIGHT.defaultBlockState();

    private static final BlockState D_BARK = Blocks.BASALT.defaultBlockState();
    private static final BlockState D_SMOOTH = Blocks.SMOOTH_BASALT.defaultBlockState();
    private static final BlockState D_HEART = Blocks.BLACKSTONE.defaultBlockState();
    private static final BlockState D_VEIN = Blocks.AMETHYST_BLOCK.defaultBlockState();

    private final BlockPos base;
    private final long seed;
    private final boolean dead;
    private volatile WorldTreeShape.Tree shape;

    public WorldTreePiece(BlockPos base, long seed, boolean dead) {
        super(ModStructures.WORLD_TREE_PIECE.get(), 0, box(base));
        this.base = base;
        this.seed = seed;
        this.dead = dead;
    }

    public WorldTreePiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.WORLD_TREE_PIECE.get(), tag);
        this.base = new BlockPos(tag.getInt("bx"), tag.getInt("by"), tag.getInt("bz"));
        this.seed = tag.getLong("seed");
        this.dead = tag.getBoolean("dead");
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
        tag.putBoolean("dead", dead);
    }

    private WorldTreeShape.Tree shape() {
        WorldTreeShape.Tree s = shape;
        if (s == null) {
            s = WorldTreeShape.build(base.getX() + 0.5, base.getY(), base.getZ() + 0.5, seed, dead);
            shape = s;
        }
        return s;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        WorldTreeShape.Tree tree = shape();
        for (WorldTreeShape.Seg s : tree.wood()) drawSeg(level, box, s, p);
        if (dead) {
            for (WorldTreeShape.Ball b : tree.tips()) crystal(level, box, b, p);
        } else {
            for (WorldTreeShape.Ball b : tree.tips()) leafCloud(level, box, b, p);
            for (WorldTreeShape.Ball b : tree.tips()) vines(level, box, b, p);
        }
    }

    /** The block for a part of the tree at a spot; 4-block cells give patches instead of noise. */
    private BlockState block(WorldTreeShape.Part part, int x, int y, int z) {
        int patch = hash(x >> 2, y >> 2, z >> 2) % 100;
        if (dead) {
            if (part == WorldTreeShape.Part.HEART) return D_HEART;
            if (patch < 4) return D_VEIN;
            return patch < 22 ? D_SMOOTH : D_BARK;
        }
        if (part == WorldTreeShape.Part.HEART) return L_HEART;
        if (part == WorldTreeShape.Part.ROOT && patch < 30 && y >= base.getY()) return L_MOSS;
        return L_BARK;
    }

    private void drawSeg(WorldGenLevel level, BoundingBox box, WorldTreeShape.Seg s, BlockPos.MutableBlockPos p) {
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

    /** A flattened, ragged cloud of leaves, mostly green with blossom patches and a glowing fruit or two inside. */
    private static void leafCloud(WorldGenLevel level, BoundingBox box, WorldTreeShape.Ball b, BlockPos.MutableBlockPos p) {
        int minX = Math.max(Mth.floor(b.x() - b.r()), box.minX()), maxX = Math.min(Mth.ceil(b.x() + b.r()), box.maxX());
        int minY = Math.max(Mth.floor(b.y() - b.r() * 0.7), box.minY()), maxY = Math.min(Mth.ceil(b.y() + b.r() * 0.7), box.maxY());
        int minZ = Math.max(Mth.floor(b.z() - b.r()), box.minZ()), maxZ = Math.min(Mth.ceil(b.z() + b.r()), box.maxZ());
        for (int x = minX; x <= maxX; x++) for (int y = minY; y <= maxY; y++) for (int z = minZ; z <= maxZ; z++) {
            double fx = x + 0.5 - b.x(), fy = (y + 0.5 - b.y()) / 0.7, fz = z + 0.5 - b.z();
            double d2 = fx * fx + fy * fy + fz * fz;
            if (d2 > b.r() * b.r()) continue;
            int h = hash(x, y, z) % 100;
            if (d2 > (b.r() - 1.5) * (b.r() - 1.5) && h < 35) continue;   // ragged edge
            p.set(x, y, z);
            BlockState cur = level.getBlockState(p);
            if (!(cur.isAir() || cur.canBeReplaced() && cur.getFluidState().isEmpty())) continue;
            BlockState leaf;
            if (d2 < (b.r() - 2.5) * (b.r() - 2.5) && h == 0) leaf = L_FRUIT;   // hidden glow inside the cloud
            else leaf = hash(x >> 2, y >> 1, z >> 2) % 100 < 22 ? L_BLOSSOM : L_LEAVES;
            level.setBlock(p, leaf, 2);
        }
    }

    /** Glow berry vines hanging from under a leaf cloud. */
    private static void vines(WorldGenLevel level, BoundingBox box, WorldTreeShape.Ball b, BlockPos.MutableBlockPos p) {
        int minX = Math.max(Mth.floor(b.x() - b.r()), box.minX()), maxX = Math.min(Mth.ceil(b.x() + b.r()), box.maxX());
        int minZ = Math.max(Mth.floor(b.z() - b.r()), box.minZ()), maxZ = Math.min(Mth.ceil(b.z() + b.r()), box.maxZ());
        for (int x = minX; x <= maxX; x++) for (int z = minZ; z <= maxZ; z++) {
            double fx = x + 0.5 - b.x(), fz = z + 0.5 - b.z();
            double h = b.r() * b.r() - fx * fx - fz * fz;
            if (h < 0) continue;
            int roll = hash(x, 7, z) % 100;
            if (roll >= 7) continue;
            int bottom = Mth.floor(b.y() - Math.sqrt(h) * 0.7);
            int len = 3 + hash(z, 3, x) % 12;
            for (int k = 1; k <= len; k++) {
                int y = bottom - k;
                if (y < box.minY() || y > box.maxY()) break;
                p.set(x, y, z);
                if (!level.getBlockState(p).isAir() || k == 1 && !level.getBlockState(p.above()).is(BlockTags.LEAVES)) break;
                boolean last = k == len || !level.getBlockState(p.below()).isAir();
                level.setBlock(p, (last ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState()
                        .setValue(CaveVines.BERRIES, roll < 3), 2);
                if (last) break;
            }
        }
    }

    /** An amethyst knot at a dead twig's end with a cluster growing out of its top. */
    private static void crystal(WorldGenLevel level, BoundingBox box, WorldTreeShape.Ball b, BlockPos.MutableBlockPos p) {
        int x = Mth.floor(b.x()), y = Mth.floor(b.y()), z = Mth.floor(b.z());
        if (!box.isInside(x, y, z) || !box.isInside(x, y + 1, z)) return;
        p.set(x, y, z);
        level.setBlock(p, D_VEIN, 2);
        p.set(x, y + 1, z);
        if (level.getBlockState(p).isAir()) {
            level.setBlock(p, Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP), 2);
        }
    }

    private static int hash(int x, int y, int z) {
        int h = x * 73856093 ^ y * 19349663 ^ z * 83492791;
        h ^= h >>> 13; h *= 0x5bd1e995; h ^= h >>> 15;
        return h & 0x7fffffff;
    }
}
