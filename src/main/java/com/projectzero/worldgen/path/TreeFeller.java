package com.projectzero.worldgen.path;

import com.projectzero.worldgen.civ.TreeGround;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Takes whole trees out of the way of something built over land that is there already. */
public final class TreeFeller {
    private TreeFeller() {}

    private static final int REACH = 14, MOST = 900, LEAVES = 7, FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** The tree this log belongs to, crown and all; a giant that reaches further than {@value #REACH} blocks stays. */
    public static void fell(ServerLevel level, BlockPos log) {
        fell(level, log, level::isLoaded);
    }

    /**
     * The same while the land is still being made, as far as {@code canTouch} goes. False when it was left standing:
     * a giant, or wood without a single leaf by it, which somebody built.
     */
    public static boolean fell(LevelAccessor level, BlockPos log, Predicate<BlockPos> canTouch) {
        List<BlockPos> logs = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        next.add(log);
        seen.add(log);
        boolean grown = false;
        while (!next.isEmpty()) {
            BlockPos p = next.poll();
            if (Math.abs(p.getX() - log.getX()) > REACH || Math.abs(p.getZ() - log.getZ()) > REACH || logs.size() > MOST) return false;
            logs.add(p);
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
                if (seen.contains(q) || !canTouch.test(q)) continue;
                BlockState s = level.getBlockState(q);
                grown |= s.is(BlockTags.LEAVES) && loose(s);
                if (!s.is(BlockTags.LOGS)) continue;
                BlockPos at = q.immutable();
                seen.add(at);
                if (!TreeGround.isRoot(level, at, s, canTouch)) next.add(at);     // roots join whole woods together
                else logs.add(at);
            }
        }
        if (!grown) return false;
        BlockState air = Blocks.AIR.defaultBlockState();
        for (BlockPos p : logs) level.setBlock(p, air, FLAGS);
        TreeGround.heal(level, logs, canTouch, FLAGS);
        Set<BlockPos> crown = crown(level, logs, canTouch);
        for (BlockPos p : crown) level.setBlock(p, air, FLAGS);
        // and what grew on it: vines, roots, moss
        ArrayDeque<BlockPos> bare = new ArrayDeque<>(logs);
        bare.addAll(crown);
        while (!bare.isEmpty()) {
            BlockPos p = bare.poll();
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                if (!canTouch.test(q)) continue;
                BlockState s = level.getBlockState(q);
                if (s.isAir() || !s.getFluidState().isEmpty() || s.canSurvive(level, q)) continue;
                level.setBlock(q, air, FLAGS);
                bare.add(q);
            }
        }
        return true;
    }

    /** The leaves that hang on to this tree's wood, less those that another tree's wood stands by. */
    private static Set<BlockPos> crown(LevelAccessor level, List<BlockPos> logs, Predicate<BlockPos> canTouch) {
        Set<BlockPos> crown = new HashSet<>();
        List<BlockPos> edge = logs;
        for (int far = 0; far < LEAVES + 3 && !edge.isEmpty(); far++) {
            List<BlockPos> out = new ArrayList<>();
            for (BlockPos p : edge) {
                for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
                    if (crown.contains(q) || !canTouch.test(q) || !loose(level.getBlockState(q))) continue;
                    BlockPos at = q.immutable();
                    crown.add(at);
                    out.add(at);
                }
            }
            edge = out;
        }
        if (crown.isEmpty()) return crown;
        BlockPos.MutableBlockPos lo = new BlockPos.MutableBlockPos(Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE);
        BlockPos.MutableBlockPos hi = new BlockPos.MutableBlockPos(Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE);
        for (BlockPos p : crown) {
            lo.set(Math.min(lo.getX(), p.getX()), Math.min(lo.getY(), p.getY()), Math.min(lo.getZ(), p.getZ()));
            hi.set(Math.max(hi.getX(), p.getX()), Math.max(hi.getY(), p.getY()), Math.max(hi.getZ(), p.getZ()));
        }
        for (BlockPos w : BlockPos.betweenClosed(lo.offset(-3, -2, -3), hi.offset(3, 3, 3))) {
            if (!canTouch.test(w) || !level.getBlockState(w).is(BlockTags.LOGS)) continue;
            for (BlockPos q : BlockPos.betweenClosed(w.offset(-3, -2, -3), w.offset(3, 3, 3))) crown.remove(q);
        }
        return crown;
    }

    private static boolean loose(BlockState s) {
        return s.is(BlockTags.LEAVES) && !(s.hasProperty(LeavesBlock.PERSISTENT) && s.getValue(LeavesBlock.PERSISTENT))
                || s.is(Blocks.VINE) || s.is(Blocks.SNOW) || s.is(Blocks.BEE_NEST);
    }
}
