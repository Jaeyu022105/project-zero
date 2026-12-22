package com.projectzero.worldgen;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.lairs.LairHeartBlockEntity;
import com.projectzero.mobs.nithrak.NithrakRules;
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
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.List;

import static com.projectzero.worldgen.ScaldingGatePiece.hash;
import static com.projectzero.worldgen.ScaldingGatePiece.noise;

/**
 * The Root Hollow: Nithrak's lair under the Dead World Tree (DESIGN-DOCUMENT §22e), clipped to each chunk's box.
 * <ol>
 *     <li>The burrow: a round tunnel the wyrm gnawed. It opens beside the tree, curls down round the hollow in half
 *     steps, and turns in through the wall at the bottom.</li>
 *     <li>The hollow: {@link #FLOOR_RADIUS} blocks of open floor. The tree's gnawed taproot hangs from the middle of
 *     the roof; six great roots of polished basalt still stand, floor to roof, and Nithrak's tusks stick in them.</li>
 * </ol>
 * Every random choice hashes the block position, so neighbouring chunks agree. The rock round every hollow is closed
 * first, so no cave or aquifer opens into it.
 */
public class RootHollowPiece extends StructurePiece {
    /** The tree's foot down to the hollow's floor, at the least. */
    public static final int DEPTH = 62;
    /** Ground this high over the floor covers the dome where it comes down to the wall. */
    static final int ROOF_AT_WALL = 24;
    public static final int FLOOR_RADIUS = 44;
    /** The burrow runs this far from the tree's axis, at most once round. */
    static final double BURROW_RADIUS = 58, BURROW_LONGEST = 320;

    private static final int DOME_HEIGHT = 28, COVER = 6;
    private static final double BURROW_HALF = 4.3;
    private static final int ROOTS = 6;
    private static final double ROOT_RING = 25, ROOT_TURN = 0.26;
    /** Old burrows bored through the hollow's wall: angle in degrees, height of the middle, radius. */
    private static final double[][] BORES = {{20, 9, 4.2}, {95, 13, 3.6}, {150, 7, 4.0}, {215, 14, 3.4}, {290, 9, 4.4}};

    /** The middle of the hollow's floor. */
    private final BlockPos heart;
    private final int mouthY;
    private final double length;
    private final double angle;
    private final int dir;

    public RootHollowPiece(BlockPos heart, int mouthY, double angle, int dir) {
        super(ModStructures.ROOT_HOLLOW_PIECE.get(), 0, bounds(heart, mouthY));
        this.heart = heart.immutable();
        this.mouthY = mouthY;
        this.length = burrowLength(mouthY - heart.getY());
        this.angle = angle;
        this.dir = dir;
    }

    public RootHollowPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.ROOT_HOLLOW_PIECE.get(), tag);
        this.heart = new BlockPos(tag.getInt("bx"), tag.getInt("by"), tag.getInt("bz"));
        this.mouthY = tag.getInt("mouth");
        this.length = burrowLength(mouthY - heart.getY());
        this.angle = tag.getDouble("angle");
        this.dir = tag.getInt("dir");
    }

    /** Long enough that half steps carry the whole drop. */
    static double burrowLength(int drop) {
        return Math.max(150, drop * 2.1);
    }

    private static BoundingBox bounds(BlockPos b, int mouthY) {
        int r = (int) BURROW_RADIUS + 9;
        return new BoundingBox(b.getX() - r, b.getY() - 7, b.getZ() - r,
                b.getX() + r, mouthY + 24, b.getZ() + r);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("bx", heart.getX());
        tag.putInt("by", heart.getY());
        tag.putInt("bz", heart.getZ());
        tag.putInt("mouth", mouthY);
        tag.putDouble("angle", angle);
        tag.putInt("dir", dir);
    }

    /** One column being built; keeps the world position in one place. */
    private record Column(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z) {
        void set(int y, BlockState s) {
            level.setBlock(pos.set(x, y, z), s, 2);
        }

        void set(int y, Block b) {
            set(y, b.defaultBlockState());
        }

        BlockState get(int y) {
            return level.getBlockState(pos.set(x, y, z));
        }

        void close(int from, int to) {
            for (int y = from; y <= to; y++) {
                BlockState s = get(y);
                if (s.isAir() || !s.getFluidState().isEmpty()) skin(y);
            }
        }

        void air(int from, int to) {
            for (int y = from; y <= to; y++) set(y, Blocks.CAVE_AIR);
        }

        void skin(int y) {
            set(y, rock(x, y, z));
        }
    }

    /** Petrified ground: basalt and deepslate in slanting layers, blackstone in the creases, a rare vein of amethyst. */
    private static BlockState rock(int x, int y, int z) {
        double vein = Math.abs(noise(x + y * 0.8, z - y * 0.6, 9, 51) - 0.5);
        if (vein < 0.018) return Blocks.AMETHYST_BLOCK.defaultBlockState();
        double band = y * 0.7 + noise(x, z, 10, 52) * 9.0 + (hash(x * 31 + y, z, 53) % 100) / 90.0;
        return switch (Math.floorMod(Mth.floor(band), 8)) {
            case 0, 3 -> Blocks.SMOOTH_BASALT.defaultBlockState();
            case 1 -> Blocks.BLACKSTONE.defaultBlockState();
            case 2, 6 -> Blocks.DEEPSLATE.defaultBlockState();
            case 5 -> Blocks.TUFF.defaultBlockState();
            default -> Blocks.BASALT.defaultBlockState();
        };
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        int floor = heart.getY();
        BoundingBox mine = this.getBoundingBox();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(box.minX(), mine.minX()); x <= Math.min(box.maxX(), mine.maxX()); x++) {
            for (int z = Math.max(box.minZ(), mine.minZ()); z <= Math.min(box.maxZ(), mine.maxZ()); z++) {
                double dx = x - heart.getX(), dz = z - heart.getZ(), r = Math.hypot(dx, dz);
                int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                Column c = new Column(level, pos, x, z);
                hollow(c, dx, dz, r, floor, surface);
                burrow(c, dx, dz, r, floor, surface);
            }
        }
        if (box.isInside(heart)) {
            level.setBlock(heart, ModBlocks.LAIR_HEART.get().defaultBlockState(), 2);
            if (level.getBlockEntity(heart) instanceof LairHeartBlockEntity be) {
                be.configure(ProjectZero.id("nithrak"), GateRank.S, NithrakRules.ARENA_RADIUS, List.of());
            }
        }
    }

    // ---------------------------------------------------------------- the hollow

    private static void hollow(Column c, double dx, double dz, double r, int floor, int surface) {
        if (r > FLOOR_RADIUS + 9) return;
        double edge = FLOOR_RADIUS + (noise(c.x, c.z, 9, 54) - 0.5) * 5.0;
        double a = Math.atan2(dz, dx);
        if (r > edge) {
            c.close(floor - 3, Math.min(floor + DOME_HEIGHT + 3, surface - 3));
            bores(c, a, r, edge, floor);
            return;
        }
        double t = r / edge;
        int ceiling = floor + Mth.floor(5.0 + (DOME_HEIGHT - 5.0) * Math.sqrt(1.0 - t * t) + (noise(c.x, c.z, 6, 55) - 0.5) * 4.0);
        ceiling = Math.min(ceiling, surface - COVER);
        c.close(floor - 6, floor - 1);
        c.close(ceiling + 1, Math.min(ceiling + 4, surface - 3));
        c.skin(ceiling + 1);
        c.skin(ceiling + 2);
        floorAt(c, r, floor);
        if (r > edge - 1.5) {
            for (int y = floor + 1; y <= ceiling; y++) c.skin(y);
            bores(c, a, r, edge, floor);
            return;
        }
        c.air(floor + 1, ceiling);
        hangingRoots(c, r, a, ceiling, floor);
        if (r > 35) crystals(c, floor + 1);

        // the wall's own roots, half sunk in the rock
        double lobe = Math.abs(Math.sin(a * 7 + Math.sin(a * 3) * 0.6));
        if (r > edge - 2 - lobe * 3.2 && lobe > 0.55) {
            for (int y = floor + 1; y <= ceiling; y++) c.set(y, hash(c.x, c.z + y, 56) % 7 == 0 ? Blocks.SMOOTH_BASALT : Blocks.BASALT);
        }
        // the taproot, gnawed through: it hangs from the roof and ends in splinters
        double hang = 6.6 - (hash(c.x, c.z, 57) % 100) / 130.0;
        for (int y = ceiling; y > floor + 11; y--) {
            double w = hang * (0.42 + 0.58 * Mth.clamp((y - floor - 12) / 13.0, 0, 1));
            double cut = floor + 12 + (hash(c.x, c.z, 58) % 5) + r * 0.5;
            if (r > w || y < cut) continue;
            boolean inside = r < w - 1.6;
            c.set(y, inside ? (hash(c.x + y, c.z, 59) % 3 == 0 ? Blocks.AMETHYST_BLOCK : Blocks.BLACKSTONE) : Blocks.BASALT);
            if (y - 1 < cut && inside && hash(c.x, c.z, 60) % 2 == 0) {
                c.set(y - 1, Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.DOWN));
            }
        }
        greatRoots(c, dx, dz, floor, ceiling);
        glow(c, floor, ceiling);
    }

    /** Six roots, floor to roof: a waist a player can circle, and toes that spread over the floor. */
    private static void greatRoots(Column c, double dx, double dz, int floor, int ceiling) {
        for (int i = 0; i < ROOTS; i++) {
            double ra = ROOT_TURN + i * Math.PI * 2 / ROOTS;
            int tall = ceiling - floor;
            double px = Math.cos(ra) * ROOT_RING, pz = Math.sin(ra) * ROOT_RING;
            if (Math.hypot(dx - px, dz - pz) > 9) continue;
            for (int y = floor + 1; y <= ceiling; y++) {
                double h = (y - floor) / (double) tall;
                // leans a little as it climbs
                double ex = dx - px - Math.sin(h * 3.0 + i) * 1.4 + Math.sin(i) * 1.4, ez = dz - pz - Math.cos(h * 2.6 + i * 2) * 1.2 + Math.cos(i * 2) * 1.2;
                double d = Math.hypot(ex, ez), around = Math.atan2(ez, ex);
                double toes = Math.max(0, Math.cos(around * 5 + i)) * 3.4 * Math.pow(Math.max(0, 1 - h * 7), 1.4);
                double w = 2.5 + toes + 2.2 * Math.pow(Math.max(0, h - 0.6) / 0.4, 2) + 0.35 * Math.sin(around * 3 + h * 9);
                if (d <= w) c.set(y, d < w - 1.3 ? Blocks.BLACKSTONE : Blocks.POLISHED_BASALT);
            }
        }
    }

    private static void floorAt(Column c, double r, int floor) {
        for (int y = floor - 6; y < floor; y++) c.skin(y);
        double crack = Math.abs(noise(c.x, c.z, 12, 61) - 0.5) + Math.abs(noise(c.x + 400, c.z, 5, 62) - 0.5) * 0.12;
        Block b;
        if (crack < 0.020) b = Blocks.AMETHYST_BLOCK;
        else if (crack < 0.050) b = Blocks.BLACKSTONE;
        else {
            double n = noise(c.x, c.z, 8, 63) + (hash(c.x, c.z, 64) % 100) / 400.0;
            b = n < 0.34 ? Blocks.SMOOTH_BASALT : n < 0.48 ? Blocks.DEEPSLATE : n < 0.70 ? Blocks.TUFF : n < 0.80 ? Blocks.ANDESITE : n < 0.88 ? Blocks.TUFF : n < 1.0 ? Blocks.COBBLED_DEEPSLATE : Blocks.GRAVEL;
        }
        c.set(floor, b);
    }

    /** Amethyst growing in beds along the foot of the wall. */
    private static void crystals(Column c, int y) {
        double n = noise(c.x, c.z, 5, 65);
        if (n < 0.76) return;
        int h = n > 0.88 ? 1 + hash(c.x, c.z, 66) % 3 : 0;
        for (int i = 0; i < h; i++) c.set(y + i, i == h - 1 && h > 1 ? Blocks.PEARLESCENT_FROGLIGHT : Blocks.AMETHYST_BLOCK);
        if (hash(c.x, c.z, 67) % 3 != 0) c.set(y + h, Blocks.AMETHYST_CLUSTER);
    }

    /** Dead rootlets hanging from the roof. */
    private static void hangingRoots(Column c, double r, double a, int ceiling, int floor) {
        double strand = noise(c.x, c.z, 2.6, 68);
        if (strand < 0.80 || r < 8) return;
        int len = 2 + (int) ((strand - 0.80) * 45) + hash(c.x, c.z, 69) % 3;
        for (int i = 0; i < Math.min(len, ceiling - floor - 12); i++) c.set(ceiling - i, Blocks.BASALT);
    }

    /** Round holes in the wall where the wyrm has come through before. They end in the dark. */
    private static void bores(Column c, double a, double r, double edge, int floor) {
        if (r > edge + 7) return;
        for (double[] b : BORES) {
            double off = Mth.wrapDegrees(Math.toDegrees(a) - b[0]) * Mth.DEG_TO_RAD * r;
            if (Math.abs(off) > b[2] + 1) continue;
            for (int y = floor + 1; y <= floor + b[1] + b[2]; y++) {
                double d = Math.hypot(off, y - floor - b[1]);
                if (d < b[2] - 0.2) c.set(y, Blocks.CAVE_AIR);
                else if (d < b[2] + 0.9 && r < edge + 1) c.set(y, hash(c.x + y, c.z, 70) % 4 == 0 ? Blocks.AMETHYST_BLOCK : Blocks.BLACKSTONE);
            }
        }
    }

    /** The veins' light: unseen light blocks on a grid, so the whole floor can be fought on. */
    private static void glow(Column c, int floor, int ceiling) {
        if (Math.floorMod(c.x, 7) != 0 || Math.floorMod(c.z, 7) != 0) return;
        for (int up : new int[]{5, 16}) {
            int y = floor + up;
            if (y < ceiling && c.get(y).isAir()) c.set(y, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, up == 5 ? 15 : 13));
        }
    }

    // ---------------------------------------------------------------- the burrow

    private void burrow(Column c, double dx, double dz, double r, int floor, int surface) {
        double turn = Mth.positiveModulo((Math.atan2(dz, dx) - angle) * dir, Math.PI * 2);
        double along = turn * BURROW_RADIUS;
        double around = Math.PI * 2 * BURROW_RADIUS;
        if (along > around - 14) along -= around;                          // the level ground in front of the mouth
        double side = r - BURROW_RADIUS;

        // the way in: straight toward the tree from the burrow's end
        double endTurn = length / BURROW_RADIUS;
        double across = Math.sin(turn - endTurn) * r;
        boolean inward = Math.cos(turn - endTurn) > 0 && r < BURROW_RADIUS && r > FLOOR_RADIUS - 5 && Math.abs(across) < BURROW_HALF + 2;
        boolean tunnel = Math.abs(side) < BURROW_HALF + 2 && along > -9 && along < length + BURROW_HALF;
        if (!tunnel && !inward) return;

        double wobble = (noise(c.x, c.z, 4, 71) - 0.5) * 1.1;
        double at = tunnel ? Mth.clamp(along / length, 0, 1) : 1;
        double wide = tunnel ? Math.abs(side) : Math.abs(across);
        if (tunnel && inward) wide = Math.min(Math.abs(side), Math.abs(across));
        if (tunnel && along > length) wide = Math.max(wide, Math.hypot(side, along - length));
        double half = Math.round(Mth.lerp(at, mouthY, floor) * 2.0) / 2.0;
        int full = Mth.floor(half);
        boolean slab = half - full > 0.25;
        double open = BURROW_HALF + wobble * 0.5;
        if (wide > open) {
            if (at > 0.12) c.close(full - 1, Math.min(full + 8, surface - 2));
            mouthTeeth(c, along, wide, full, surface);
            return;
        }
        int top = full + 2 + Mth.floor(4.8 * Math.sqrt(Math.max(0, 1 - Math.pow(wide / (BURROW_HALF + 0.6), 2))) + wobble);
        c.close(full - 2, full - 1);
        c.skin(full);
        for (int y = full + 1; y <= top; y++) c.set(y, Blocks.CAVE_AIR);
        if (top >= surface - 2) {
            for (int y = top; y <= Math.max(surface, full) + 9; y++) c.set(y, Blocks.AIR);
        } else {
            c.close(top + 1, Math.min(top + 3, surface - 2));
            // scored by its tusks: bands of blackstone round the bore
            if (Math.floorMod(Mth.floor(along), 5) == 0) c.set(top + 1, Blocks.BLACKSTONE);
        }
        if (slab) c.set(full + 1, Blocks.POLISHED_BLACKSTONE_SLAB);
        else if (Math.floorMod(Mth.floor(along / 2), 3) == 0 && wide < 1.5) c.set(full, Blocks.POLISHED_BLACKSTONE);
        // lamps the Duskborn hang for the thing they worship
        if (along > 6 && wide < 0.71 && top < surface - 3 && Math.floorMod(Mth.floor(along), 17) == 0 && c.get(top + 1).isSolid()) {
            c.set(top, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
    }

    /** Broken roots curling up out of the ground either side of the way in, like a jaw. */
    private static void mouthTeeth(Column c, double along, double wide, int full, int surface) {
        if (along < -7 || along > 13 || wide > BURROW_HALF + 1.9) return;
        double cell = Mth.positiveModulo(along + 7, 5);
        if (Math.abs(cell - 2.5) > 1.0) return;
        int tall = 4 + Mth.floor((along + 7) / 3.4);
        for (int y = Math.min(full, surface) - 1; y <= surface + tall; y++) {
            c.set(y, y == surface + tall ? Blocks.AMETHYST_BLOCK : hash(c.x, c.z + y, 72) % 4 == 0 ? Blocks.SMOOTH_BASALT : Blocks.BASALT);
        }
    }
}
