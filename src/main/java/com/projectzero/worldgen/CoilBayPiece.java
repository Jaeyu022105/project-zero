package com.projectzero.worldgen;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.lairs.LairHeartBlockEntity;
import com.projectzero.mobs.coil.CoilRules;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModNature;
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
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.projectzero.worldgen.ScaldingGatePiece.hash;
import static com.projectzero.worldgen.ScaldingGatePiece.noise;

/**
 * The Coil's bay (DESIGN-DOCUMENT §22e), clipped to each chunk's box: {@link CoilRules#TOWERS} karst towers in a ring.
 * <ol>
 *     <li>A sea cave runs through every tower along the ring, wide enough for the serpent.</li>
 *     <li>A ledge winds once round each tower in half steps, from the water on the side of the heart up to the top.</li>
 *     <li>The tops are level and joined by natural arches, so the whole ring can be walked without a jump. In the middle
 *     of each stands its keystone ({@link com.projectzero.mobs.coil.CoilKeystoneBlock}).</li>
 *     <li>A low rock in the middle of the ring carries the lair's heart.</li>
 * </ol>
 * Every random choice hashes the block position, so neighbouring chunks agree.
 */
public class CoilBayPiece extends StructurePiece {
    /** The deepest sea floor under the ring. */
    public static final int DEEPEST = 34;
    /** The ledge goes this far round a tower, and is this wide. */
    private static final double TURN = Math.PI * 2 * 0.93, LEDGE = 3.0;
    private static final double ISLET = 6.5;

    /** The middle of the ring, at the first air over the water. */
    private final BlockPos heart;

    public CoilBayPiece(BlockPos heart) {
        super(ModStructures.COIL_BAY_PIECE.get(), 0, bounds(heart));
        this.heart = heart.immutable();
    }

    public CoilBayPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.COIL_BAY_PIECE.get(), tag);
        this.heart = new BlockPos(tag.getInt("bx"), tag.getInt("by"), tag.getInt("bz"));
    }

    private static BoundingBox bounds(BlockPos b) {
        int r = 66;
        return new BoundingBox(b.getX() - r, b.getY() - DEEPEST - 4, b.getZ() - r, b.getX() + r, b.getY() + CoilRules.TOP + 8, b.getZ() + r);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("bx", heart.getX());
        tag.putInt("by", heart.getY());
        tag.putInt("bz", heart.getZ());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        int sea = heart.getY();
        BoundingBox mine = this.getBoundingBox();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        Vec3[] towers = new Vec3[CoilRules.TOWERS];
        for (int k = 0; k < towers.length; k++) towers[k] = CoilRules.tower(heart, k, sea);
        for (int x = Math.max(box.minX(), mine.minX()); x <= Math.min(box.maxX(), mine.maxX()); x++) {
            for (int z = Math.max(box.minZ(), mine.minZ()); z <= Math.min(box.maxZ(), mine.maxZ()); z++) {
                column(level, p, x, z, sea, towers);
            }
        }
        for (int k = 0; k < towers.length; k++) {
            BlockPos key = CoilRules.keystone(heart, k, sea);
            if (box.isInside(key)) level.setBlock(key, ModBlocks.COIL_KEYSTONE.get().defaultBlockState(), 2);
        }
        BlockPos h = heart.above(2);
        if (box.isInside(h)) {
            level.setBlock(h, ModBlocks.LAIR_HEART.get().defaultBlockState(), 2);
            if (level.getBlockEntity(h) instanceof LairHeartBlockEntity be) {
                be.configure(ProjectZero.id("coil_beneath"), GateRank.S, CoilRules.ARENA_RADIUS, List.of());
                be.setTriggerRadius(CoilRules.WAKE_RADIUS);
            }
        }
    }

    private void column(WorldGenLevel level, BlockPos.MutableBlockPos p, int x, int z, int sea, Vec3[] towers) {
        double cx = x + 0.5, cz = z + 0.5, dx = cx - heart.getX() - 0.5, dz = cz - heart.getZ() - 0.5, r = Math.hypot(dx, dz);
        int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1, top = sea + CoilRules.TOP - 1;
        double wobble = (noise(x, z, 9, 311) - 0.5) * 2.4 + (noise(x, z, 3.5, 312) - 0.5) * 1.2;

        // the way the serpent swims: open water all round the ring
        if (Math.abs(r - CoilRules.RING) < CoilRules.CAVE_HALF + wobble * 0.5) {
            for (int y = sea - CoilRules.CAVE_DOWN; y <= Math.max(floor, sea - 1); y++) {
                level.setBlock(p.set(x, y, z), (y < sea ? Blocks.WATER : Blocks.AIR).defaultBlockState(), 2);
            }
            floor = Math.min(floor, sea - CoilRules.CAVE_DOWN - 1);
        }
        // the rock in the middle
        double islet = ISLET + wobble;
        if (r < islet + 5) {
            int high = sea + (int) Math.round(1.4 - Math.max(0, r - islet * 0.45) * 0.8);
            for (int y = Math.max(floor, sea - DEEPEST); y <= high; y++) {
                if (r < islet + Math.max(0, sea - y) * 0.35) level.setBlock(p.set(x, y, z), rock(x, y, z, sea, false), 2);
            }
        }

        for (int k = 0; k < towers.length; k++) {
            Vec3 t = towers[k];
            double tx = cx - t.x, tz = cz - t.z, d = Math.hypot(tx, tz), edge = CoilRules.TOWER_RADIUS + wobble * 0.45;
            // ---- the arch to the next tower
            Vec3 n = towers[(k + 1) % towers.length], line = n.subtract(t);
            double len = Math.hypot(line.x, line.z), along = (tx * line.x + tz * line.z) / len, side = Math.abs(tx * line.z - tz * line.x) / len;
            double gap = len - 2 * (CoilRules.TOWER_RADIUS - 2);
            double u = (along - CoilRules.TOWER_RADIUS + 2) / gap;
            if (u > 0 && u < 1) {
                double thick = 2.2 + 10 * Math.pow(Math.abs(2 * u - 1), 3) + noise(x, z, 4, 313) * 1.4;
                for (int down = 0; down < thick; down++) {
                    double half = 2.7 + wobble * 0.25 - down * 0.12 + Math.pow(Math.abs(2 * u - 1), 3) * 1.6;
                    if (side <= half) level.setBlock(p.set(x, top - down, z), down == 0 ? turf(x, z) : rock(x, top - down, z, sea, side > half - 1), 2);
                }
            }
            if (d > edge + LEDGE + 1.5) continue;

            // ---- the tower itself: a wave-cut notch at the water, a foot that spreads below it
            for (int y = Math.max(floor - 1, sea - DEEPEST); y <= top; y++) {
                double rad = edge + (y < sea - 3 ? (sea - 3 - y) * 0.10 : y <= sea + 1 && y >= sea - 1 ? -1.4 : (noise(x + y * 0.7, z - y * 0.7, 5, 314) - 0.5) * 1.1);
                if (y > top - 2) rad -= (y - top + 2) * 0.5;
                if (d <= rad) level.setBlock(p.set(x, y, z), y == top ? turf(x, z) : rock(x, y, z, sea, d > rad - 1.4), 2);
            }

            // ---- the ledge: starts at the water on the heart's side
            double angle = Mth.positiveModulo(Math.atan2(tz, tx) - Math.atan2(-(t.z - heart.getZ() - 0.5), -(t.x - heart.getX() - 0.5)), Math.PI * 2);
            double climb = sea + CoilRules.TOP * Math.min(1, angle / TURN);
            boolean ledge = d > edge - 1.6 && d <= edge + LEDGE + wobble * 0.2;
            int step = Mth.floor(climb);
            if (ledge) {
                boolean half = climb - step >= 0.5 && step < sea + CoilRules.TOP;
                int solid = Math.min(top, step - 1);
                for (int down = 0; down < 4 && solid - down >= sea - 3; down++) {
                    if (d <= edge + LEDGE - down * 0.9) level.setBlock(p.set(x, solid - down, z), rock(x, solid - down, z, sea, false), 2);
                }
                for (int y = solid + 1; y <= solid + 4; y++) {
                    if (y <= top || y > top && d > edge) level.setBlock(p.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
                if (half) level.setBlock(p.set(x, step, z), Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM), 2);
            } else if (d > edge && d < edge + 1.6) {
                // bushes rooted in the cracks
                for (int y = sea + 7; y < top - 1; y++) {
                    if (y > climb - 5 && y < climb + 5) continue;
                    if (NatureDressing.patch(x, y, z, 4.5, 53) > 0.70 && level.getBlockState(p.set(x, y, z)).isAir()) level.setBlock(p, leaves(false), 2);
                }
            }

            // ---- the sea cave
            for (int y = sea - CoilRules.CAVE_DOWN; y <= sea + CoilRules.CAVE_UP; y++) {
                if (!CoilRules.inCave(heart, k, cx, y + 0.5, cz, sea) || ledge && y >= step - 1 && d > edge - 1.6) continue;
                level.setBlock(p.set(x, y, z), (y < sea ? Blocks.WATER : Blocks.AIR).defaultBlockState(), 2);
            }

            // ---- the top: open ground with green at the rim, and stones laid round the keystone
            if (d <= edge - 1) {
                int h = hash(x, z, 315) % 100;
                if (d < 2.4 && d > 0.9) level.setBlock(p.set(x, top, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
                else if (d > 7.2 && d < edge - 1.8 && noise(x, z, 3.2, 316) > 0.66 && !nearLedgeOrArch(tx, tz, angle, towers, k)) {
                    int up = 1 + (h > 50 ? 1 : 0);
                    for (int y = 1; y <= up; y++) level.setBlock(p.set(x, top + y, z), leaves(true), 2);
                } else if (d > 3 && h < 22 && level.getBlockState(p.set(x, top, z)).is(Blocks.GRASS_BLOCK)) {
                    level.setBlock(p.set(x, top + 1, z), (h < 14 ? Blocks.SHORT_GRASS : Blocks.FERN).defaultBlockState(), 2);
                }
            }
        }
    }

    /** Where people walk on and off a tower's top. */
    private static boolean nearLedgeOrArch(double tx, double tz, double angle, Vec3[] towers, int k) {
        if (angle > TURN - 1.0 || angle < 0.4) return true;
        for (int o : new int[]{1, towers.length - 1}) {
            Vec3 line = towers[(k + o) % towers.length].subtract(towers[k]);
            double len = Math.hypot(line.x, line.z);
            if (tx * line.x + tz * line.z > 0 && Math.abs(tx * line.z - tz * line.x) / len < 3.6) return true;
        }
        return false;
    }

    private static BlockState leaves(boolean top) {
        return (top ? Blocks.JUNGLE_LEAVES : Blocks.AZALEA_LEAVES).defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    private static BlockState turf(int x, int z) {
        return noise(x, z, 4.5, 317) > 0.36 ? Blocks.GRASS_BLOCK.defaultBlockState() : ModNature.LIMESTONE.get().defaultBlockState();
    }

    /** The bay's limestone as {@link KarstTowerFeature} weathers it. */
    private static BlockState rock(int x, int y, int z, int sea, boolean outer) {
        double tone = NatureDressing.patch(x, y * 2, z, 4.5, 51);
        if (outer && y > sea + 3 && NatureDressing.patch(x, y, z, 5.5, 53) > 0.7) return Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        return tone < 0.3 ? Blocks.STONE.defaultBlockState() : tone > 0.74 ? Blocks.DIORITE.defaultBlockState() : ModNature.LIMESTONE.get().defaultBlockState();
    }
}
