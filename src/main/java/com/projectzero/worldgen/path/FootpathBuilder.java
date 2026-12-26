package com.projectzero.worldgen.path;

import com.projectzero.worldgen.civ.TreeGround;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.Tags;

import java.util.ArrayList;
import java.util.List;

/**
 * Lays a {@link Footpath} in one chunk: paving and steps on the land, a plank walk on posts where the land falls away or
 * is under water, banks at the sides, and lamps. What a column gets follows from the path alone, so chunks agree.
 */
final class FootpathBuilder {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final double HALF = 1.6, SIDE = 2.7, BANK = 6;
    /** Deeper than this under the path it is a plank walk; a hill higher than this over it is dug through, not off. */
    private static final int FILL = 4, CUT = 12, POSTS = 48, LAMPS = 30;

    private final ServerLevel level;
    private final Footpath path;
    private final int x0, z0;
    /** For the chunk and a block all round it: the nearest point of the path and how far it is. */
    private final int[] near = new int[18 * 18];
    private final double[] far = new double[18 * 18];
    private final List<BlockPos> joints = new ArrayList<>();

    private FootpathBuilder(ServerLevel level, Footpath path, ChunkPos c) {
        this.level = level;
        this.path = path;
        this.x0 = c.getMinBlockX();
        this.z0 = c.getMinBlockZ();
    }

    static void lay(ServerLevel level, Footpath path, ChunkPos c) {
        new FootpathBuilder(level, path, c).lay();
    }

    private void lay() {
        List<Integer> here = new ArrayList<>();
        for (int i = 0; i < path.x.length; i++) {
            if (path.x[i] >= x0 - 8 && path.x[i] <= x0 + 23 && path.z[i] >= z0 - 8 && path.z[i] <= z0 + 23) here.add(i);
        }
        if (here.isEmpty()) return;
        for (int k = 0; k < near.length; k++) {
            int x = x0 - 1 + k % 18, z = z0 - 1 + k / 18;
            far[k] = 1000;
            for (int i : here) {
                double d = Math.hypot(path.x[i] - x, path.z[i] - z);
                if (d < far[k]) {
                    far[k] = d;
                    near[k] = i;
                }
            }
        }
        // a block over the edge as well: what still hangs there would turn this chunk's corner steps plain
        for (int z = z0 - 1; z < z0 + 17; z++) for (int x = x0 - 1; x < x0 + 17; x++) if (far(x, z) <= SIDE) trees(x, z);
        for (int z = z0; z < z0 + 16; z++) for (int x = x0; x < x0 + 16; x++) {
            double d = far(x, z);
            if (d <= HALF) tread(x, z);
            else if (d <= BANK) bank(x, z, d);
        }
        for (int z = z0; z < z0 + 16; z++) for (int x = x0; x < x0 + 16; x++) {
            double d = far(x, z);
            if (d > HALF && d <= SIDE) railing(x, z);
        }
        for (int i : here) if (i % LAMPS == LAMPS / 2 && i > 6 && i < path.x.length - 6) lamp(i);
        if (path.arch) arch(Math.max(4, path.x.length - 10));
        for (BlockPos p : joints) {
            BlockState s = level.getBlockState(p), now = Block.updateFromNeighbourShapes(s, level, p);
            if (now != s) level.setBlock(p, now, FLAGS);
        }
    }

    private int at(int x, int z) { return (z - z0 + 1) * 18 + x - x0 + 1; }
    private double far(int x, int z) { return far[at(x, z)]; }
    private int high(int x, int z) { return path.y[near[at(x, z)]]; }
    private boolean mine(int x, int z) { return x >= x0 && z >= z0 && x < x0 + 16 && z < z0 + 16; }

    private void set(int x, int y, int z, BlockState s) {
        level.setBlock(new BlockPos(x, y, z), s, FLAGS);
    }

    private static boolean soft(BlockState s) {
        return s.isAir() || s.canBeReplaced() || !s.getFluidState().isEmpty() || s.is(BlockTags.LEAVES) || s.is(BlockTags.LOGS)
                || s.is(BlockTags.FLOWERS) || s.is(Blocks.BAMBOO) || s.is(Blocks.MOSSY_COBBLESTONE) || s.is(Blocks.COBBLESTONE) || s.is(Blocks.PUMPKIN)     // boulders and patches
                || s.is(Blocks.RED_MUSHROOM_BLOCK) || s.is(Blocks.BROWN_MUSHROOM_BLOCK) || s.is(Blocks.MUSHROOM_STEM)
                || s.is(Blocks.MOSS_CARPET) || s.is(Blocks.LILY_PAD) || s.is(com.projectzero.registry.ModNature.LOTUS_PAD.get()) || s.is(BlockTags.SAPLINGS) || s.is(Blocks.POINTED_DRIPSTONE) || s.is(Blocks.CACTUS) || s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
    }

    static boolean natural(BlockState s) {
        return TreeGround.isNaturalGround(s) || s.is(Tags.Blocks.ORES) || s.is(BlockTags.ICE) || s.is(BlockTags.SNOW)
                || s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.PACKED_MUD) || s.is(Blocks.SMOOTH_BASALT) || s.is(Blocks.DIRT_PATH);
    }

    /**
     * The top block of the land where the path comes by, or MIN_VALUE where something was built in its way. What stands
     * well over the path (a temple's deck on its stilts) is passed under.
     */
    private int ground(int x, int z) {
        int h = high(x, z);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, Math.min(h + CUT + 1, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1), z);
        boolean water = false;
        for (; p.getY() > level.getMinBuildHeight(); p.move(0, -1, 0)) {
            BlockState s = level.getBlockState(p);
            water |= !s.getFluidState().isEmpty();
            if (soft(s)) continue;
            if (water || natural(s)) return p.getY();
            if (p.getY() <= h + 4) return Integer.MIN_VALUE;
        }
        return Integer.MIN_VALUE;
    }

    private void trees(int x, int z) {
        int h = high(x, z);
        for (int y = h - 1; y <= h + 6; y++) {
            BlockPos p = new BlockPos(x, y, z);
            if (level.getBlockState(p).is(BlockTags.LOGS)) TreeFeller.fell(level, p);
            // leaves of trees that stay: each time they count how far their trunk is, corner steps beside them turn plain
            else if (y >= h && y <= h + 4 && TreeFeller.loose(level.getBlockState(p))) set(x, y, z, Blocks.AIR.defaultBlockState());
        }
    }

    // ------------------------------------------------------------------ the walked way

    private boolean lower(int x, int z, int h) {
        return far(x, z) <= HALF && high(x, z) == h - 1;
    }

    /**
     * {@code stair} where this column stands a block above one next to it, turned so that it can be walked up
     * from there, or null on the level: round an outer corner with two lower neighbours, into an inner one with a lower column only across the
     * corner. A path runs at any angle, and plain stairs were a wall to somebody coming at them from the side.
     */
    private BlockState stepped(int x, int z, int h, BlockState stair) {
        Direction one = null;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            Direction e = d.getClockWise();
            boolean a = lower(x + d.getStepX(), z + d.getStepZ(), h), b = lower(x + e.getStepX(), z + e.getStepZ(), h);
            if (a && b) return stair.setValue(StairBlock.FACING, d.getOpposite()).setValue(StairBlock.SHAPE, StairsShape.OUTER_RIGHT);
            if (a) one = d;
        }
        if (one != null) return stair.setValue(StairBlock.FACING, one.getOpposite());
        for (Direction d : Direction.Plane.HORIZONTAL) {
            Direction e = d.getClockWise();
            if (lower(x + d.getStepX() + e.getStepX(), z + d.getStepZ() + e.getStepZ(), h)) {
                return stair.setValue(StairBlock.FACING, d.getOpposite()).setValue(StairBlock.SHAPE, StairsShape.INNER_RIGHT);
            }
        }
        return null;
    }

    private void tread(int x, int z) {
        int h = high(x, z), g = ground(x, z);
        if (g == Integer.MIN_VALUE) return;
        boolean wet = !level.getFluidState(new BlockPos(x, g + 1, z)).isEmpty() && g < h;
        boolean deck = wet || h - g > FILL;
        for (int y = h + 1; y <= Math.max(h + 4, g <= h + CUT ? g + 1 : 0); y++) set(x, y, z, Blocks.AIR.defaultBlockState());
        for (int y = h + 5; y <= h + 9; y++) {                 // nothing is left hanging over it by a thread
            BlockState s = level.getBlockState(new BlockPos(x, y, z));
            if (s.canBeReplaced() && !s.isAir()) set(x, y, z, Blocks.AIR.defaultBlockState());
        }
        BlockState up = stepped(x, z, h, deck ? path.style.plankStep().defaultBlockState() : path.style.step(x, h, z));
        if (deck) {
            set(x, h, z, up == null ? path.style.plank().defaultBlockState() : up);
            if (up != null) set(x, h - 1, z, path.style.plank().defaultBlockState());
            int i = near[at(x, z)];
            if (i % 7 == 0 && far(x, z) > 0.9) {
                for (int y = h - 1 - (up != null ? 1 : 0); y > g && y > h - POSTS; y--) set(x, y, z, path.style.post().defaultBlockState());
            }
            return;
        }
        for (int y = g; y < h; y++) set(x, y, z, (h - y > 2 ? Blocks.STONE : Blocks.DIRT).defaultBlockState());
        set(x, h, z, up == null ? path.style.ground(x, h, z) : up);
        BlockState below = level.getBlockState(new BlockPos(x, h - 1, z));
        if (soft(below) || up != null && below.is(BlockTags.DIRT)) set(x, h - 1, z, Blocks.COBBLESTONE.defaultBlockState());
    }

    // ------------------------------------------------------------------ beside it

    /** Whether the path is a plank walk where this column lies beside it. */
    private boolean deckBeside(int x, int z, int h) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int nx = x + d.getStepX(), nz = z + d.getStepZ();
            if (far(nx, nz) <= HALF && level.isLoaded(new BlockPos(nx, 0, nz))) {
                BlockState s = level.getBlockState(new BlockPos(nx, high(nx, nz), nz));
                if (s.is(path.style.plank()) || s.is(path.style.plankStep())) return true;
            }
        }
        return false;
    }

    /** Eases the land beside the path up or down to it, keeping its own top block. */
    private void bank(int x, int z, double d) {
        int h = high(x, z), g = ground(x, z);
        if (g == Integer.MIN_VALUE || !level.getFluidState(new BlockPos(x, g + 1, z)).isEmpty()) return;
        if (level.getBlockState(new BlockPos(x, g + 1, z)).is(BlockTags.LOGS)) return;
        int least = h - (int) Math.ceil((d - HALF) * 1.1), most = h + (int) Math.floor((d - HALF) * 1.6);
        BlockState top = level.getBlockState(new BlockPos(x, g, z));
        if (g > most) {
            if (g - most > CUT) return;
            for (int y = most + 1; y <= g + 1; y++) set(x, y, z, Blocks.AIR.defaultBlockState());
            if (top.is(BlockTags.DIRT) || top.is(Blocks.SNOW_BLOCK)) set(x, most, z, top);
        } else if (g < least && least - g <= FILL) {
            for (int y = g; y < least; y++) set(x, y, z, top.is(BlockTags.DIRT) ? Blocks.DIRT.defaultBlockState() : top);
            set(x, least, z, top);
            BlockPos over = new BlockPos(x, least + 1, z);
            if (!soft(level.getBlockState(over))) return;
            level.setBlock(over, Blocks.AIR.defaultBlockState(), FLAGS);
        }
    }

    /** A rail along a plank walk and wherever the land drops away beside the path. */
    private void railing(int x, int z) {
        int h = high(x, z), g = ground(x, z);
        if (g == Integer.MIN_VALUE || g >= h - 3 && level.getFluidState(new BlockPos(x, g + 1, z)).isEmpty()) return;
        boolean deck = deckBeside(x, z, h);
        if (!deck && h - g < 4) return;
        BlockPos p = new BlockPos(x, h, z);
        if (!soft(level.getBlockState(p))) return;
        level.setBlock(p, (deck ? path.style.plank() : Blocks.COBBLESTONE).defaultBlockState(), FLAGS);
        set(x, h + 1, z, path.style.rail().defaultBlockState());
        for (int y = h + 2; y <= h + 4; y++) {
            if (soft(level.getBlockState(new BlockPos(x, y, z)))) set(x, y, z, Blocks.AIR.defaultBlockState());
        }
        joints.add(p.above());
    }

    /** The place {@code aside} blocks beside point i. */
    private int[] beside(int i, double aside) {
        int a = Math.max(0, i - 5), b = Math.min(path.x.length - 1, i + 5);
        double dx = path.x[b] - path.x[a], dz = path.z[b] - path.z[a], len = Math.max(1, Math.hypot(dx, dz));
        return new int[]{(int) Math.round(path.x[i] - dz / len * aside), (int) Math.round(path.z[i] + dx / len * aside)};
    }

    private void lamp(int i) {
        int[] w = beside(i, i / LAMPS % 2 == 0 ? 2.4 : -2.4);
        if (!mine(w[0], w[1]) || far(w[0], w[1]) <= HALF) return;
        BlockState lamp = path.style.lamp().setValue(LanternBlock.HANGING, false);
        BlockPos p = new BlockPos(w[0], high(w[0], w[1]) + 1, w[1]);
        if (level.getBlockState(p).is(path.style.rail())) {                 // on the rail of a plank walk
            level.setBlock(p.above(), lamp, FLAGS);
            return;
        }
        int g = ground(w[0], w[1]);
        if (g == Integer.MIN_VALUE || Math.abs(g - high(w[0], w[1])) > 3 || !level.getFluidState(new BlockPos(w[0], g + 1, w[1])).isEmpty()) return;
        for (int y = 1; y <= 2; y++) set(w[0], g + y, w[1], path.style.lampPost().defaultBlockState());
        set(w[0], g + 3, w[1], lamp);
    }

    /** Two posts and a roofed beam: here the way up to the old temple begins. */
    private void arch(int i) {
        if (i >= path.x.length) return;
        int h = path.y[i];
        BlockState post = path.style.post().defaultBlockState(), roof = path.style.roof().slab().get().defaultBlockState();
        for (double t = -4; t <= 4; t += 0.5) {
            int[] w = beside(i, t);
            if (!mine(w[0], w[1])) continue;
            boolean leg = Math.abs(t) == 3;
            if (leg) {
                int g = ground(w[0], w[1]);
                if (g == Integer.MIN_VALUE) g = h;
                for (int y = Math.max(g, h - 12) + 1; y <= h + 5; y++) set(w[0], y, w[1], post);
            }
            set(w[0], h + 6, w[1], com.projectzero.den.DenBlocks.COURT_LACQUER.get().defaultBlockState());
            set(w[0], h + 7, w[1], roof);
            if (t == 0) set(w[0], h + 5, w[1], path.style.lamp().setValue(LanternBlock.HANGING, true));
        }
    }
}
