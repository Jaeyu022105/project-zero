package com.projectzero.worldgen.path;

import com.projectzero.worldgen.civ.TreeGround;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Takes whole trees out of the way of something built over land that is there already. */
public final class TreeFeller {
    private TreeFeller() {}

    private static final int REACH = 14, MOST = 900, LEAVES = 7, FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** The tree this log belongs to, crown and all; a giant that reaches further than {@value #REACH} blocks stays. */
    public static void fell(ServerLevel level, BlockPos log) {
        List<BlockPos> logs = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        next.add(log);
        seen.add(log);
        while (!next.isEmpty()) {
            BlockPos p = next.poll();
            if (Math.abs(p.getX() - log.getX()) > REACH || Math.abs(p.getZ() - log.getZ()) > REACH || logs.size() > MOST) return;
            logs.add(p);
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
                if (seen.contains(q) || !level.isLoaded(q)) continue;
                BlockState s = level.getBlockState(q);
                if (!s.is(BlockTags.LOGS)) continue;
                BlockPos at = q.immutable();
                seen.add(at);
                if (!TreeGround.isRoot(level, at, s, level::isLoaded)) next.add(at);     // roots join whole woods together
                else logs.add(at);
            }
        }
        BlockState air = Blocks.AIR.defaultBlockState();
        for (BlockPos p : logs) level.setBlock(p, air, FLAGS);
        TreeGround.heal(level, logs, level::isLoaded, FLAGS);
        // The crown: leaves next to this tree's wood that no other tree's wood stands by.
        Set<BlockPos> crown = new HashSet<>();
        for (BlockPos p : logs) {
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-LEAVES, -2, -LEAVES), p.offset(LEAVES, LEAVES, LEAVES))) {
                if (level.isLoaded(q) && loose(level.getBlockState(q))) crown.add(q.immutable());
            }
        }
        for (BlockPos p : crown) if (!woodNear(level, p)) level.setBlock(p, air, FLAGS);
    }

    private static boolean loose(BlockState s) {
        return s.is(BlockTags.LEAVES) && !(s.hasProperty(LeavesBlock.PERSISTENT) && s.getValue(LeavesBlock.PERSISTENT))
                || s.is(Blocks.VINE) || s.is(Blocks.SNOW) || s.is(Blocks.BEE_NEST);
    }

    private static boolean woodNear(ServerLevel level, BlockPos p) {
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-3, -3, -3), p.offset(3, 2, 3))) {
            if (level.isLoaded(q) && level.getBlockState(q).is(BlockTags.LOGS)) return true;
        }
        return false;
    }
}
