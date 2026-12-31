package com.projectzero.gates.red.world;

import com.projectzero.instance.InstanceRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * One chunk of a red gate world while it is being drawn. Coordinates are relative to the world's origin (y 0 is the
 * ground line, {@link com.projectzero.gates.red.RedGateRules#LAGOON_WATER_Y}); whatever falls outside the chunk is
 * dropped, so a building is drawn whole by every chunk it touches. Blocks go to the level once, at the end.
 */
public final class RedCanvas {
    public static final int MIN_Y = -InstanceRules.RED_WORLD_FLOOR_DEPTH;
    public static final int MAX_Y = InstanceRules.RED_WORLD_CEILING_OFFSET;
    private static final int H = MAX_Y - MIN_Y + 1;

    /** Corners of this chunk, relative to the origin. */
    public final int minX, minZ, maxX, maxZ;
    public final long seed;
    private final BlockPos origin;
    private final BlockState[] cells = new BlockState[16 * 16 * H];
    private final List<Consumer<ServerLevel>> after = new ArrayList<>();

    RedCanvas(BlockPos origin, int chunkX, int chunkZ, long seed) {
        this.origin = origin;
        this.minX = (chunkX << 4) - origin.getX();
        this.minZ = (chunkZ << 4) - origin.getZ();
        this.maxX = minX + 15;
        this.maxZ = minZ + 15;
        this.seed = seed;
    }

    private int at(int x, int y, int z) {
        return x < minX || x > maxX || z < minZ || z > maxZ || y < MIN_Y || y > MAX_Y ? -1 : ((y - MIN_Y) * 16 + (z - minZ)) * 16 + (x - minX);
    }

    public boolean inside(int x, int z) { return x >= minX && x <= maxX && z >= minZ && z <= maxZ; }

    /** True if a box this wide could touch the chunk; test it before drawing anything big. */
    public boolean touches(int x0, int z0, int x1, int z1) { return x1 >= minX && x0 <= maxX && z1 >= minZ && z0 <= maxZ; }

    public boolean near(int x, int z, int reach) { return touches(x - reach, z - reach, x + reach, z + reach); }

    public void set(int x, int y, int z, @Nullable BlockState state) {
        int i = at(x, y, z);
        if (i >= 0) cells[i] = state;
    }

    public void set(int x, int y, int z, Block block) { set(x, y, z, block.defaultBlockState()); }

    /** Only where there is nothing yet. */
    public void fill(int x, int y, int z, BlockState state) {
        int i = at(x, y, z);
        if (i >= 0 && cells[i] == null) cells[i] = state;
    }

    public @Nullable BlockState get(int x, int y, int z) {
        int i = at(x, y, z);
        return i < 0 ? null : cells[i];
    }

    public boolean empty(int x, int y, int z) { return get(x, y, z) == null; }

    public void box(int x0, int y0, int z0, int x1, int y1, int z1, @Nullable BlockState state) {
        for (int x = Math.max(x0, minX); x <= Math.min(x1, maxX); x++)
            for (int z = Math.max(z0, minZ); z <= Math.min(z1, maxZ); z++)
                for (int y = Math.max(y0, MIN_Y); y <= Math.min(y1, MAX_Y); y++) set(x, y, z, state);
    }

    /** Runs once the chunk's blocks are in the level, if the point lies in this chunk (chests, signs, creatures). */
    public void then(int x, int y, int z, java.util.function.BiConsumer<ServerLevel, BlockPos> what) {
        if (at(x, y, z) >= 0) after.add(l -> what.accept(l, world(x, y, z)));
    }

    public BlockPos world(int x, int y, int z) { return origin.offset(x, y, z); }

    // ---- numbers that are the same whichever chunk asks

    /** A steady random number 0..1 for a place. */
    public double rnd(int x, int z, int salt) { return (RedForestEdge.hash(x, z, seed + salt * 7919L) & 0xFFFFFF) / (double) 0x1000000; }

    public double rnd(int x, int y, int z, int salt) { return rnd(x + y * 1009, z - y * 613, salt); }

    /** Smooth noise, about -1..1. */
    public double noise(double x, double z, int salt) { return RedForestEdge.noise(x, z, seed + salt * 104729L); }

    // ---- into the level

    void flush(ServerLevel level) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        List<BlockPos> join = new ArrayList<>();
        int i = 0;
        for (int y = 0; y < H; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++, i++) {
            BlockState s = cells[i];
            if (s == null || s.isAir()) continue;
            p.set(origin.getX() + minX + x, origin.getY() + MIN_Y + y, origin.getZ() + minZ + z);
            level.setBlock(p, s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
            if (joins(s)) join.add(p.immutable());
        }
        // Panes, bars, fences and stairs take their shape from their neighbours, also from those of the chunk next door.
        for (BlockPos b : join) join(level, b);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int cx = (origin.getX() + minX >> 4) + d.getStepX(), cz = (origin.getZ() + minZ >> 4) + d.getStepZ();
            if (!level.hasChunk(cx, cz)) continue;
            for (int k = 0; k < 16; k++) {
                int x = d.getStepX() == 0 ? minX + k : d.getStepX() > 0 ? maxX + 1 : minX - 1;
                int z = d.getStepZ() == 0 ? minZ + k : d.getStepZ() > 0 ? maxZ + 1 : minZ - 1;
                for (int y = MIN_Y; y < MAX_Y; y++) {
                    if (!joins(cells[at(Mth.clamp(x, minX, maxX), y, Mth.clamp(z, minZ, maxZ))])) continue;
                    BlockPos b = world(x, y, z);
                    if (joins(level.getBlockState(b))) join(level, b);
                }
            }
        }
        for (var a : after) a.accept(level);
    }

    private static boolean joins(@Nullable BlockState s) {
        return s != null && (s.getBlock() instanceof CrossCollisionBlock || s.getBlock() instanceof WallBlock || s.getBlock() instanceof StairBlock);
    }

    private static void join(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos), n = Block.updateFromNeighbourShapes(s, level, pos);
        if (n != s) level.setBlock(pos, n, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
    }
}
