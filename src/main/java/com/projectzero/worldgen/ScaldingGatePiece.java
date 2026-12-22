package com.projectzero.worldgen;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.lairs.LairHeartBlockEntity;
import com.projectzero.mobs.trimaw.TrimawRules;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import java.util.List;

/**
 * Builds the Scalding Gate, clipped to each chunk's box, in its own coordinates: {@code f} blocks ahead of the spring
 * (toward the cavern) and {@code s} blocks to its side.
 * <ol>
 *     <li>The spring: a drained bowl ringed in the colours hot water leaves (white, yellow, orange, rust), stepping
 *     down in half blocks to a ramp that winds around its throat, a deep pool at the bottom of the drop.</li>
 *     <li>The gate: a tall blackstone arch with three lights set over it, one for each head.</li>
 *     <li>The cavern: {@link #FLOOR_RADIUS} blocks of open floor under a dome, hot pools, glowing cracks, lava falls,
 *     sinter pillars along the wall, stalactites, and one chimney of daylight over the far pool.</li>
 * </ol>
 * Every random choice hashes the block position, so neighbouring chunks agree. The rock around every hollow is
 * closed first, so no cave, lake or aquifer opens into it.
 */
public class ScaldingGatePiece extends StructurePiece {
    /** The spring's rim down to the cavern floor. */
    public static final int DEPTH = 48;
    /** The start chunk's middle lies between the spring and the cavern, so the lair stays in structure reach. */
    public static final int SPRING_BACK = 32;
    public static final int CAVERN_AHEAD = 28;
    public static final int FLOOR_RADIUS = 45;

    /** Spring to cavern centre. */
    private static final int CAVERN_F = SPRING_BACK + CAVERN_AHEAD;
    private static final int DOME_HEIGHT = 29;
    private static final int BOWL_DEPTH = 8, BOWL_RADIUS = 27, THROAT = 8, WELL = 4;
    /** The ramp drops this much for each turn round the throat. */
    private static final double DROP_PER_TURN = 16.0;
    private static final int GATE_HALF = 4, GATE_HEIGHT = 11;
    private static final int COVER = 6;

    /** Pools on the cavern floor: angle (degrees from straight ahead), distance, radius, depth. The first is under the chimney. */
    private static final double[][] POOLS = {
            {0, 29, 5.6, 4}, {62, 33, 4.2, 2}, {118, 30, 3.4, 2}, {-55, 31, 3.6, 2}, {-104, 34, 4.6, 2}, {150, 35, 3.0, 2}, {-28, 20, 2.4, 2}};
    private static final double[][] PILLARS = {{30, 40, 3.2}, {84, 41, 3.8}, {138, 40, 3.0}, {-35, 41, 3.6}, {-82, 40, 3.0}, {-135, 41, 3.8}};
    private static final double[] LAVA_FALLS = {48, 104, -68, -118};

    private static final Block[] RING = {Blocks.CALCITE, Blocks.SMOOTH_SANDSTONE, Blocks.SMOOTH_RED_SANDSTONE, Blocks.GRANITE};
    private static final Block[] RING_SLAB = {Blocks.DIORITE_SLAB, Blocks.SMOOTH_SANDSTONE_SLAB, Blocks.SMOOTH_RED_SANDSTONE_SLAB, Blocks.GRANITE_SLAB};

    private final BlockPos origin;
    private final Direction facing;

    public ScaldingGatePiece(BlockPos spring, Direction facing) {
        super(ModStructures.SCALDING_GATE_PIECE.get(), 0, boundsFor(spring, facing));
        this.origin = spring.immutable();
        this.facing = facing;
    }

    public ScaldingGatePiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.SCALDING_GATE_PIECE.get(), tag);
        this.origin = new BlockPos(tag.getInt("ox"), tag.getInt("oy"), tag.getInt("oz"));
        this.facing = Direction.from2DDataValue(tag.getInt("facing"));
    }

    private static BoundingBox boundsFor(BlockPos o, Direction d) {
        int side = FLOOR_RADIUS + 8;
        BlockPos a = o.relative(d, -(BOWL_RADIUS + 4)).relative(d.getClockWise(), -side).atY(o.getY() - DEPTH - 8);
        BlockPos b = o.relative(d, CAVERN_F + side).relative(d.getClockWise(), side).atY(o.getY() + 40);
        return BoundingBox.fromCorners(a, b);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("ox", origin.getX());
        tag.putInt("oy", origin.getY());
        tag.putInt("oz", origin.getZ());
        tag.putInt("facing", facing.get2DDataValue());
    }

    // ---------------------------------------------------------------- noise

    private static int hash(int x, int z, int salt) {
        int h = x * 73428767 ^ z * 912931 ^ salt * 1664525;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        return (h ^ (h >>> 15)) & 0x7fffffff;
    }

    /** Smooth value noise in [0, 1] with features about {@code size} blocks wide. */
    private static double noise(double x, double z, double size, int salt) {
        double gx = x / size, gz = z / size;
        int ix = Mth.floor(gx), iz = Mth.floor(gz);
        double fx = gx - ix, fz = gz - iz;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = (hash(ix, iz, salt) % 1000) / 1000.0, b = (hash(ix + 1, iz, salt) % 1000) / 1000.0;
        double c = (hash(ix, iz + 1, salt) % 1000) / 1000.0, d = (hash(ix + 1, iz + 1, salt) % 1000) / 1000.0;
        return Mth.lerp(fz, Mth.lerp(fx, a, b), Mth.lerp(fx, c, d));
    }

    // ---------------------------------------------------------------- building

    /** One column being built; keeps the box test and the world position together. */
    private static final class Column {
        final WorldGenLevel level;
        final BlockPos.MutableBlockPos pos;
        final int x, z;

        Column(WorldGenLevel level, int x, int z) {
            this.level = level;
            this.x = x;
            this.z = z;
            this.pos = new BlockPos.MutableBlockPos(x, 0, z);
        }

        void set(int y, BlockState s) {
            level.setBlock(pos.setY(y), s, 2);
        }

        void set(int y, Block b) {
            set(y, b.defaultBlockState());
        }

        /** Fills caves and water with rock, leaving what is solid already. */
        void close(int from, int to) {
            for (int y = from; y <= to; y++) {
                BlockState s = level.getBlockState(pos.setY(y));
                if (s.isAir() || !s.getFluidState().isEmpty()) level.setBlock(pos, wall(x, y, z), 2);
            }
        }

        void air(int from, int to) {
            for (int y = from; y <= to; y++) set(y, Blocks.CAVE_AIR);
        }

        void skin(int y) {
            set(y, wall(x, y, z));
        }
    }

    /** The rock of the lair, banded by height: sinter, tuff and rusty layers that wander up and down. */
    private static BlockState wall(int x, int y, int z) {
        double band = y + noise(x, z, 11, 21) * 5.0 + (hash(x * 31 + y, z, 22) % 100) / 60.0;
        return switch (Math.floorMod(Mth.floor(band / 1.7), 9)) {
            case 0, 4 -> Blocks.CALCITE.defaultBlockState();
            case 1 -> Blocks.WHITE_TERRACOTTA.defaultBlockState();
            case 2 -> Blocks.GRANITE.defaultBlockState();
            case 3 -> Blocks.TERRACOTTA.defaultBlockState();
            case 5 -> Blocks.ORANGE_TERRACOTTA.defaultBlockState();
            case 6 -> Blocks.DRIPSTONE_BLOCK.defaultBlockState();
            default -> Blocks.TUFF.defaultBlockState();
        };
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        int floor = origin.getY() - DEPTH;
        Direction side = facing.getClockWise();
        BoundingBox mine = this.getBoundingBox();
        for (int x = Math.max(box.minX(), mine.minX()); x <= Math.min(box.maxX(), mine.maxX()); x++) {
            for (int z = Math.max(box.minZ(), mine.minZ()); z <= Math.min(box.maxZ(), mine.maxZ()); z++) {
                int dx = x - origin.getX(), dz = z - origin.getZ();
                int f = dx * facing.getStepX() + dz * facing.getStepZ();
                int s = dx * side.getStepX() + dz * side.getStepZ();
                int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                Column c = new Column(level, x, z);
                cavern(c, f - CAVERN_F, s, floor, surface);
                spring(c, f, s, floor, surface);
                gate(c, f, s, floor);
            }
        }
        BlockPos heart = origin.relative(facing, CAVERN_F).atY(floor);
        if (box.isInside(heart)) {
            level.setBlock(heart, ModBlocks.LAIR_HEART.get().defaultBlockState(), 2);
            if (level.getBlockEntity(heart) instanceof LairHeartBlockEntity be) {
                be.configure(ProjectZero.id("trimaw"), GateRank.S, TrimawRules.ARENA_RADIUS, List.of());
            }
        }
    }

    private static double polar(double[] p, double f, double s) {
        double a = Math.toRadians(p[0]);
        return Math.hypot(f - Math.cos(a) * p[1], s - Math.sin(a) * p[1]);
    }

    // ---- the cavern: f and s from its centre

    private static void cavern(Column c, int f, int s, int floor, int surface) {
        double r = Math.hypot(f, s);
        if (r > FLOOR_RADIUS + 7) return;
        double edge = FLOOR_RADIUS + (noise(c.x, c.z, 9, 1) - 0.5) * 5.0;
        double chimney = polar(POOLS[0], f, s);
        if (r > edge) {
            c.close(floor - 3, Math.min(floor + DOME_HEIGHT + 3, surface - 3));
            return;
        }
        // the dome, held below the ground above; it meets the floor in a curved wall
        double t = r / edge;
        int ceiling = floor + Mth.floor(4.0 + (DOME_HEIGHT - 4.0) * Math.sqrt(1.0 - t * t) + (noise(c.x, c.z, 6, 2) - 0.5) * 4.0);
        ceiling = Math.min(ceiling, surface - COVER);
        c.close(floor - 5, floor - 1);
        c.close(ceiling + 1, Math.min(ceiling + 4, surface - 3));
        c.skin(ceiling + 1);
        c.skin(ceiling + 2);
        if (r > edge - 1.5) {
            for (int y = floor + 1; y <= ceiling; y++) c.skin(y);     // the curved foot of the wall
            c.skin(floor);
            sulfurCrystals(c, floor + 1);
            return;
        }
        c.air(floor + 1, ceiling);
        stalactite(c, ceiling, r);
        floorAt(c, f, s, r, floor);

        for (double[] p : PILLARS) {
            double d = polar(p, f, s);
            int tall = ceiling - floor;
            for (int y = floor + 1; y <= ceiling && d < p[2] + 2.5; y++) {
                double h = (y - floor) / (double) tall;                    // wide foot, narrow waist, wide crown
                double w = p[2] * (0.55 + 0.75 * Math.pow(Math.abs(h - 0.55) / 0.55, 1.6)) + (hash(c.x + y * 7, c.z, 5) % 100) / 160.0;
                if (d <= w) c.set(y, (y + hash(c.x, c.z, 6) % 2) % 5 == 0 ? Blocks.ORANGE_TERRACOTTA : hash(c.x, c.z + y, 7) % 4 == 0 ? Blocks.DRIPSTONE_BLOCK : Blocks.CALCITE);
            }
        }
        for (double a : LAVA_FALLS) {
            double[] p = {a, edge - 3.2};
            double d = polar(p, f, s);
            if (d < 0.8) {
                int top = Math.min(ceiling, floor + 17);
                c.skin(top + 1);
                c.set(top, Blocks.LAVA);
                for (int y = floor + 1; y < top; y++) c.set(y, Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 8));
            } else if (d < 1.8) {
                c.skin(Math.min(ceiling, floor + 17));                     // the lip it pours from
            }
            if (d < 2.3) c.set(floor, Blocks.LAVA);
            else if (d < 3.5) {
                c.set(floor, Blocks.MAGMA_BLOCK);
                c.set(floor + 1, Blocks.BLACKSTONE);                       // a kerb, so nobody backs into it
            }
        }
        glow(c, floor, ceiling);
        // the chimney: a round shaft of daylight down onto the far pool
        if (chimney < 5.0 && surface - ceiling > 0) {
            if (chimney < 2.8) c.air(ceiling + 1, surface + 3);
            else {
                c.close(ceiling + 1, surface);
                for (int y = ceiling + 1; y <= surface; y++) c.skin(y);
                c.set(surface, chimney < 3.9 ? Blocks.CALCITE : Blocks.SMOOTH_SANDSTONE);
                if (chimney < 3.9) c.set(surface + 1, Blocks.CALCITE);     // a raised rim, so it is seen before it is met
            }
        }
    }

    /** The heat haze lights the cavern: unseen light blocks on a grid, so the whole floor can be fought on. */
    private static void glow(Column c, int floor, int ceiling) {
        if (Math.floorMod(c.x, 8) != 0 || Math.floorMod(c.z, 8) != 0) return;
        for (int up : new int[]{5, 16}) {
            int y = floor + up;
            if (y < ceiling && c.level.getBlockState(c.pos.setY(y)).isAir()) {
                c.set(y, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, up == 5 ? 13 : 10));
            }
        }
    }

    private static void floorAt(Column c, int f, int s, double r, int floor) {
        double pool = 99;
        double[] in = null;
        for (double[] p : POOLS) {
            double d = polar(p, f, s) + (noise(c.x, c.z, 3, 9) - 0.5) * 0.9 - p[2];
            if (d < pool) {
                pool = d;
                in = p;
            }
        }
        for (int y = floor - 5; y < floor; y++) c.skin(y);
        if (pool <= 0) {
            int depth = pool < -1.4 ? (int) in[3] : 1;
            boolean vent = in != POOLS[0] && polar(in, f, s) < 0.75;
            for (int y = floor; y > floor - depth; y--) {
                c.set(y, vent ? Blocks.BUBBLE_COLUMN.defaultBlockState().setValue(BubbleColumnBlock.DRAG_DOWN, false) : Blocks.WATER.defaultBlockState());
            }
            c.set(floor - depth, vent ? Blocks.SOUL_SAND : depth == 1 ? Blocks.SMOOTH_SANDSTONE : Blocks.CALCITE);
            return;
        }
        double ring = pool + (hash(c.x, c.z, 10) % 100) / 120.0;
        double crack = Math.abs(noise(c.x, c.z, 13, 11) - 0.5) + Math.abs(noise(c.x + 400, c.z, 5, 12) - 0.5) * 0.12;
        Block b;
        if (ring < 1.2) b = Blocks.SMOOTH_SANDSTONE;
        else if (ring < 2.4) b = Blocks.SMOOTH_RED_SANDSTONE;
        else if (ring < 3.6) b = Blocks.TERRACOTTA;
        else if (r > 12 && crack < 0.022) b = Blocks.MAGMA_BLOCK;
        else if (r > 12 && crack < 0.055) b = Blocks.BLACKSTONE;
        else {
            double n = noise(c.x, c.z, 8, 13) + (hash(c.x, c.z, 14) % 100) / 400.0;
            b = n < 0.42 ? Blocks.CALCITE : n < 0.62 ? Blocks.WHITE_TERRACOTTA : n < 0.80 ? Blocks.TUFF : n < 0.98 ? Blocks.GRANITE : Blocks.TERRACOTTA;
        }
        c.set(floor, b);
        if (r > 36 && ring > 3.6) sulfurCrystals(c, floor + 1);
    }

    /** Small heaps of glowing yellow crystal at the foot of the wall: the cavern's lamps. */
    private static void sulfurCrystals(Column c, int y) {
        double n = noise(c.x, c.z, 4, 15);
        if (n < 0.80) return;
        int h = 1 + hash(c.x, c.z, 16) % (n > 0.9 ? 3 : 2);
        for (int i = 0; i < h; i++) c.set(y + i, i == h - 1 ? Blocks.OCHRE_FROGLIGHT : Blocks.YELLOW_TERRACOTTA);
    }

    private static void stalactite(Column c, int ceiling, double r) {
        int cell = 7, gx = Math.floorDiv(c.x, cell), gz = Math.floorDiv(c.z, cell);
        double best = 0;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                int h = hash(gx + i, gz + j, 17);
                if (h % 10 < 4) continue;
                double px = (gx + i + 0.5) * cell + (h / 10 % 5) - 2, pz = (gz + j + 0.5) * cell + (h / 50 % 5) - 2;
                double len = 3 + h / 250 % 7, d = Math.hypot(c.x - px, c.z - pz);
                best = Math.max(best, len * (1.0 - d / (0.9 + len * 0.22)));
            }
        }
        int len = (int) Math.min(best, r > 30 ? 3 : 9);
        for (int i = 0; i < len; i++) c.set(ceiling - i, i == len - 1 ? Blocks.DRIPSTONE_BLOCK : Blocks.CALCITE);
    }

    // ---- the spring: f and s from its centre

    private void spring(Column c, int f, int s, int floor, int surface) {
        double r = Math.hypot(f, s);
        int rim = origin.getY(), bowl = rim - BOWL_DEPTH;
        if (r > BOWL_RADIUS + 2) return;
        if (r <= THROAT + 3.2) {
            throat(c, f, s, r, floor, bowl);
            for (int y = bowl + 1; y <= Math.max(surface, rim) + 14; y++) c.set(y, Blocks.AIR);
            if (r > THROAT + 0.4) {
                c.close(bowl - 4, bowl);
                c.set(bowl, r > THROAT + 1.6 ? RING[3] : Blocks.CALCITE);
            }
            return;
        }
        // the bowl: half-block steps from the throat up to the ground around it
        double t = Mth.clamp((r - THROAT - 3.2) / (BOWL_RADIUS - THROAT - 3.2), 0.0, 1.0);
        double height = Mth.lerp(t * t * (3 - 2 * t) * 0.35 + t * 0.65, bowl, Mth.lerp(t * t, rim, surface));
        double half = Math.round(height * 2.0) / 2.0;
        int full = Mth.floor(half);
        boolean slab = half - full > 0.25;
        int ring = Mth.clamp((int) ((1.0 - t) * 4.4 + (noise(c.x, c.z, 4, 31) - 0.5) * 1.3), 0, 3);
        for (int y = bowl - 4; y <= full; y++) {
            if (y >= full - 1) c.set(y, RING[ring]);
            else c.close(y, y);
        }
        for (int y = full + 1; y <= Math.max(surface, rim) + 14; y++) c.set(y, Blocks.AIR);
        if (slab) c.set(full + 1, RING_SLAB[ring]);
        // sinter teeth standing round the rim
        if (r > BOWL_RADIUS - 4 && r < BOWL_RADIUS && noise(c.x, c.z, 3.4, 32) > 0.83) {
            int h = 1 + hash(c.x, c.z, 33) % 4;
            for (int i = slab ? 1 : 1; i <= h; i++) c.set(full + i, i == h ? Blocks.SMOOTH_SANDSTONE : Blocks.CALCITE);
        }
    }

    /** The throat: a round shaft with a ramp winding down its wall and a pool at the bottom to land in. */
    private static void throat(Column c, int f, int s, double r, int floor, int bowl) {
        if (r > THROAT + 0.4) {
            for (int y = floor - 3; y < bowl; y++) c.skin(y);
            if (hash(c.x, c.z, 35) % 9 == 0) {
                for (int y = floor + 4; y < bowl - 2; y += 9) c.set(y + hash(c.x, c.z, 36) % 6, Blocks.OCHRE_FROGLIGHT);
            }
            return;
        }
        for (int y = floor - 5; y <= floor; y++) c.skin(y);
        for (int y = floor + 1; y <= bowl; y++) c.set(y, Blocks.CAVE_AIR);
        if (r <= WELL - 0.4) {
            for (int y = floor; y > floor - 4; y--) c.set(y, Blocks.WATER);
            c.set(floor - 4, Blocks.CALCITE);
            return;
        }
        c.set(floor, r <= WELL + 0.8 ? Blocks.SMOOTH_SANDSTONE : Blocks.CALCITE);
        // measured backwards from the gate, straight ahead, where the ramp meets the floor
        double turns = (bowl - floor) / DROP_PER_TURN;
        double ahead = Math.atan2(s, f) / (Math.PI * 2.0);                 // 0 at the gate
        double back = Mth.positiveModulo(-ahead, 1.0);
        if (r <= WELL + 0.3) return;
        for (int n = 0; back + n <= turns; n++) {
            double half = Math.round((floor + (back + n) * DROP_PER_TURN) * 2.0) / 2.0;
            int full = Mth.floor(half);
            boolean slab = half - full > 0.25;
            if (full > floor) {
                c.set(full, wallOrStep(c, full));
                if (full - 1 > floor) c.set(full - 1, wall(c.x, full - 1, c.z));
            }
            if (slab) c.set(full + 1, Blocks.SMOOTH_SANDSTONE_SLAB);
        }
    }

    private static BlockState wallOrStep(Column c, int y) {
        return (hash(c.x, c.z + y, 37) % 3 == 0 ? Blocks.CALCITE : Blocks.SMOOTH_SANDSTONE).defaultBlockState();
    }

    // ---- the gate, between the throat and the cavern

    private static void gate(Column c, int f, int s, int floor) {
        int near = THROAT - 1, far = CAVERN_F - FLOOR_RADIUS + 4;
        int a = Math.abs(s);
        if (f < near || f > far + 2 || a > GATE_HALF + 4) return;
        int mouth = far - 1;                                               // the arch stands at the cavern's wall
        boolean arch = f >= mouth && f <= mouth + 2;
        if (f <= far) {
            for (int y = floor - 2; y <= floor + GATE_HEIGHT + 2; y++) {
                int crown = GATE_HEIGHT - (a > GATE_HALF - 2 ? (a - GATE_HALF + 2) * 2 : 0);
                boolean open = y > floor && a <= GATE_HALF && y - floor <= crown;
                if (f < THROAT + 1 && !(y > floor && a <= GATE_HALF)) continue;   // the throat's own wall stays
                if (open) c.set(y, Blocks.CAVE_AIR);
                else if (y == floor && a <= GATE_HALF) c.set(y, a <= 1 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.CALCITE);
                else if (y <= floor + GATE_HEIGHT + 2) c.skin(y);
            }
            // rusted bars torn open, still hanging from the arch
            if (f == mouth - 2 && a <= GATE_HALF) {
                int hang = GATE_HEIGHT - (a > GATE_HALF - 2 ? (a - GATE_HALF + 2) * 2 : 0);
                int drop = a <= 1 ? 1 : a == 2 ? 3 : 5;
                for (int i = 0; i < drop; i++) c.set(floor + hang - i, Blocks.IRON_BARS);
            }
        }
        if (arch) {
            for (int y = floor + 1; y <= floor + GATE_HEIGHT + 5; y++) {
                int up = y - floor;
                boolean open = a <= GATE_HALF && up <= GATE_HEIGHT - (a > GATE_HALF - 2 ? (a - GATE_HALF + 2) * 2 : 0);
                if (open) {
                    c.set(y, Blocks.CAVE_AIR);
                    continue;
                }
                if (a > GATE_HALF + 3) continue;
                if (up > GATE_HEIGHT + 4 - a / 3) continue;
                c.set(y, up % 5 == 0 ? Blocks.CHISELED_POLISHED_BLACKSTONE : hash(c.x + y, c.z, 41) % 5 == 0
                        ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS);
            }
            // three lights over the arch, on both faces: fire, steam and sulfur
            if (f != mouth + 1) {
                int y = floor + GATE_HEIGHT + 2;
                if (s == -3) c.set(y, Blocks.SHROOMLIGHT);
                if (s == 0) c.set(y + 1, Blocks.SEA_LANTERN);
                if (s == 3) c.set(y, Blocks.OCHRE_FROGLIGHT);
            }
        }
    }
}
