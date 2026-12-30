package com.projectzero.peoples.settle;

import com.projectzero.peoples.FolkMarkerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A whole settlement of one of the peoples, drawn once and then laid down chunk by chunk (DESIGN-DOCUMENT.md §48).
 * Drawing works in world coordinates and never looks at the world; what depends on the land under it (posts that go
 * down to the ground, paths that follow it) is settled per column when the chunk is made, so chunks agree whatever
 * order they come in.
 */
public final class Blueprint {
    /** How a cell meets what is already there. */
    public enum Mode {
        /** Replaces anything but bedrock. */
        FIRM,
        /** Leaves tree wood standing: decks and walls that meet a trunk. */
        ROUND_TREE,
        /** Only into air, plants, leaves and water. */
        SOFT,
        /** As {@link #SOFT}, but may cut through tree wood too: steps that wind past roots. */
        STEP,
        /** Takes away tree wood, leaves and plants, never the land. */
        CLEAR_TREE,
        /** This block, and the same again below it until the ground. */
        POST,
        /** The top block of the ground in this column; y is ignored. */
        GROUND,
        /** So many blocks over the ground of this column (y = 1 stands on it), if nothing is in the way. */
        ON_GROUND
    }

    private record Cell(int x, int y, int z, BlockState state, Mode mode, CompoundTag data) {}

    /** Deepest a post goes to find the ground. */
    private static final int POST_DEPTH = 80;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final Set<Block> TREE = Set.of(Blocks.JUNGLE_WOOD, Blocks.DARK_OAK_WOOD, Blocks.MOSS_BLOCK, Blocks.SHROOMLIGHT,
            Blocks.STRIPPED_BIRCH_LOG, Blocks.STRIPPED_BIRCH_WOOD, Blocks.BIRCH_WOOD);

    private final Map<Long, List<Cell>> chunks = new HashMap<>();
    private int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;

    public void put(int x, int y, int z, BlockState s, Mode mode) {
        add(new Cell(x, y, z, s, mode, null));
    }

    public void put(int x, int y, int z, BlockState s) {
        put(x, y, z, s, Mode.FIRM);
    }

    public void air(int x, int y, int z) {
        put(x, y, z, AIR, Mode.FIRM);
    }

    /** A block with block entity data. */
    public void put(int x, int y, int z, BlockState s, CompoundTag data) {
        add(new Cell(x, y, z, s, Mode.FIRM, data));
    }

    private void add(Cell c) {
        chunks.computeIfAbsent(key(c.x >> 4, c.z >> 4), k -> new ArrayList<>()).add(c);
        if (c.mode != Mode.GROUND && c.mode != Mode.ON_GROUND) {
            minY = Math.min(minY, c.y);
            maxY = Math.max(maxY, c.y);
        }
    }

    private static long key(int cx, int cz) {
        return (long) cx << 32 ^ cz & 0xffffffffL;
    }

    public int minY() { return minY; }
    public int maxY() { return maxY; }

    /** Lays down what falls inside {@code box} (one chunk in world generation, everything for a live build). */
    public void place(LevelAccessor level, BoundingBox box) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
            List<Cell> cells = chunks.get(key(cx, cz));
            if (cells == null) continue;
            Map<Integer, Integer> ground = new HashMap<>();
            for (Cell c : cells) {
                if (c.x < box.minX() || c.x > box.maxX() || c.z < box.minZ() || c.z > box.maxZ()) continue;
                cell(level, box, c, p, ground);
            }
        }
    }

    private static void cell(LevelAccessor level, BoundingBox box, Cell c, BlockPos.MutableBlockPos p, Map<Integer, Integer> ground) {
        int y = c.y;
        if (c.mode == Mode.GROUND || c.mode == Mode.ON_GROUND) {
            int top = ground.computeIfAbsent((c.x & 15) << 4 | c.z & 15, k -> groundTop(level, c.x, c.z, p));
            if (top == Integer.MIN_VALUE) return;
            y = c.mode == Mode.GROUND ? top : top + c.y;
        }
        if (y < box.minY() || y > box.maxY()) return;
        p.set(c.x, y, c.z);
        BlockState cur = level.getBlockState(p);
        if (cur.is(Blocks.BEDROCK)) return;
        switch (c.mode) {
            case FIRM -> set(level, p, cur, c.state);
            case ROUND_TREE -> { if (!wood(cur)) set(level, p, cur, c.state); }
            case SOFT -> { if (open(cur) && !wood(cur)) set(level, p, cur, c.state); }
            case STEP -> { if (open(cur) || wood(cur)) set(level, p, cur, c.state); }
            case CLEAR_TREE -> { if (!cur.isAir() && cur.getFluidState().isEmpty() && (open(cur) || wood(cur))) set(level, p, cur, AIR); }
            case POST -> {
                for (int k = 0; k < POST_DEPTH && y - k >= box.minY(); k++) {
                    p.set(c.x, y - k, c.z);
                    BlockState under = level.getBlockState(p);
                    if (k > 0 && !(open(under) || wood(under) && !under.is(Blocks.MOSS_BLOCK))) break;
                    set(level, p, under, c.state);
                }
            }
            case GROUND -> {
                if (!cur.getFluidState().isEmpty()) return;
                set(level, p, cur, c.state);
                p.move(Direction.UP);
                if (!level.getBlockState(p).isAir() && level.getBlockState(p).canBeReplaced()) level.setBlock(p, AIR, 2);
            }
            case ON_GROUND -> { if (open(cur) && cur.getFluidState().isEmpty()) set(level, p, cur, c.state); }
        }
        if (c.data != null && level.getBlockEntity(p) instanceof FolkMarkerBlockEntity be) be.read(c.data);
    }

    private static void set(LevelAccessor level, BlockPos.MutableBlockPos p, BlockState cur, BlockState s) {
        if (cur == s) return;
        level.setBlock(p, s, 2 | 16);
        if (!s.getFluidState().isEmpty()) level.scheduleTick(p.immutable(), s.getFluidState().getType(), 0);
        // fences, walls and stairs join up with their neighbours once the chunk around them is there
        if (joins(s) && level.getChunk(p) instanceof ProtoChunk proto) proto.markPosForPostprocessing(p.immutable());
    }

    private static boolean joins(BlockState s) {
        return s.getBlock() instanceof CrossCollisionBlock || s.getBlock() instanceof WallBlock || s.getBlock() instanceof StairBlock;
    }

    /** After a live build: fences, walls and stairs look at their neighbours. World generation does this by itself. */
    public void join(LevelAccessor level) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (List<Cell> cells : chunks.values()) for (Cell c : cells) {
            if (!joins(c.state) || c.mode == Mode.ON_GROUND) continue;
            p.set(c.x, c.y, c.z);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() != c.state.getBlock() || s.getBlock() instanceof DoorBlock) continue;
            BlockState joined = Block.updateFromNeighbourShapes(s, level, p);
            if (joined != s) level.setBlock(p, joined, 2 | 16);
        }
    }

    /** Y of the top block of the land in a column, looking through trees and plants; MIN_VALUE for open water. */
    private static int groundTop(LevelAccessor level, int x, int z, BlockPos.MutableBlockPos p) {
        int y = level.getHeight(level instanceof net.minecraft.server.level.WorldGenRegion ? Heightmap.Types.WORLD_SURFACE_WG
                : Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        for (int k = 0; k < 300; k++, y--) {
            BlockState s = level.getBlockState(p.set(x, y, z));
            if (!s.getFluidState().isEmpty()) return Integer.MIN_VALUE;
            if (s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT) || s.is(Blocks.PODZOL) || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.STONE)
                    || s.is(Blocks.GRAVEL) || s.is(Blocks.ANDESITE) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.ROOTED_DIRT) || s.is(Blocks.SAND)
                    || s.is(Blocks.CALCITE) || s.is(Blocks.TUFF) || s.is(Blocks.PACKED_ICE)) return y;
        }
        return Integer.MIN_VALUE;
    }

    static boolean wood(BlockState s) {
        return s.is(BlockTags.LOGS) || TREE.contains(s.getBlock());
    }

    static boolean open(BlockState s) {
        return s.isAir() || s.canBeReplaced() || !s.getFluidState().isEmpty() || s.getBlock() instanceof LeavesBlock
                || s.is(Blocks.CAVE_VINES) || s.is(Blocks.CAVE_VINES_PLANT) || !s.canOcclude() && s.getDestroySpeed(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO) == 0F;
    }
}
