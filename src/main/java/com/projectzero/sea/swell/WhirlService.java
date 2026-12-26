package com.projectzero.sea.swell;

import com.projectzero.network.ModNetwork;
import com.projectzero.network.WhirlPacket;
import com.projectzero.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Opens and shuts the whirlpool of a sea on the server (DESIGN-DOCUMENT §36o). Where the sheet of water sinks into the
 * funnel the blocks' own water has to go: it becomes {@link HollowSeaBlock}, and water again as the funnel closes.
 * Only water is ever touched, never the sea bed.
 */
public final class WhirlService {
    private WhirlService() {}

    /** Without a neighbour's update no water starts to run. */
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** Ticks between two rounds of taking out and putting back; every round makes the clients draw those chunks anew. */
    private static final int ROUND = 6;

    /** The lowest hollow block of each column round the middle, or Integer.MAX_VALUE where that isn't known. */
    private static final class Cut {
        int midX, midZ, half;
        int[] low = new int[0];
        long heldUntil;
        boolean told;
    }

    private static final Map<ServerLevel, Cut> CUTS = new WeakHashMap<>();

    /** Whoever keeps a whirlpool open says so again and again; when it stops, the sea closes. */
    public static void hold(ServerLevel level, double x, double z, float want, float pace, float pull, int ticks) {
        SeaService.Sea sea = SeaService.of(level);
        if (sea == null) return;
        Whirl w = sea.swell.whirl;
        Cut cut = CUTS.computeIfAbsent(level, l -> new Cut());
        if (Math.abs(w.x - x) + Math.abs(w.z - z) > 1) {
            if (!w.shut()) return;   // one at a time
            w.x = x;
            w.z = z;
        }
        w.want = want;
        w.pace = pace;
        w.pull = pull;
        cut.heldUntil = level.getGameTime() + ticks;
    }

    static void tick(ServerLevel level, SeaService.Sea sea) {
        Cut cut = CUTS.get(level);
        if (cut == null) return;
        Whirl w = sea.swell.whirl;
        if (level.getGameTime() > cut.heldUntil) {
            w.want = 0;
            w.pace = Math.max(w.pace, 0.012F);
        }
        if (w.shut() && !cut.told && cut.low.length == 0) return;
        w.tick();
        long now = level.getGameTime();
        if (now % 10 == 0 || w.shut()) {
            WhirlPacket packet = WhirlPacket.of(w);
            for (ServerPlayer p : level.players()) ModNetwork.sendToPlayer(p, packet);
            cut.told = !w.shut();
        }
        if (now % ROUND == 0 || w.shut()) {
            boolean whole = carve(level, sea, cut, w);
            if (w.shut() && whole) cut.low = new int[0];
        }
    }

    /** The lowest block that is hollow in a column; above the sea's top where none is. */
    private static int lowest(SeaService.Sea sea, int x, int z) {
        Whirl w = sea.swell.whirl;
        double r = Math.sqrt(Mth.square(x + 0.5 - w.x) + Mth.square(z + 0.5 - w.z)), down = w.depth * w.open * w.fall(r);
        if (down < 0.01) return sea.cover.seaY + 1;
        return Mth.floor(sea.cover.still() - down - Whirl.MARGIN - SwellRules.WATER_TOP) + 1;
    }

    static boolean hollow(ServerLevel level, int x, int y, int z) {
        SeaService.Sea sea = SeaService.of(level);
        return sea != null && !sea.swell.whirl.shut() && y >= lowest(sea, x, z) && y <= sea.cover.seaY;
    }

    static void fill(ServerLevel level, BlockPos pos) {
        level.setBlock(pos, Blocks.WATER.defaultBlockState(), QUIET);
    }

    /** True when every column of it was there to be worked on. */
    private static boolean carve(ServerLevel level, SeaService.Sea sea, Cut cut, Whirl w) {
        int half = Mth.ceil(w.radius) + 1, side = half * 2 + 1, mx = Mth.floor(w.x), mz = Mth.floor(w.z);
        if (cut.low.length != side * side || cut.midX != mx || cut.midZ != mz) {
            cut.low = new int[side * side];
            Arrays.fill(cut.low, Integer.MAX_VALUE);
            cut.midX = mx;
            cut.midZ = mz;
            cut.half = half;
        }
        BlockState hollow = ModBlocks.HOLLOW_SEA.get().defaultBlockState();
        int top = sea.cover.seaY, deepest = top - Mth.ceil(w.depth) - 3;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        boolean whole = true;
        for (int dz = -half; dz <= half; dz++) {
            for (int dx = -half; dx <= half; dx++) {
                int i = (dz + half) * side + dx + half, was = cut.low[i], to = lowest(sea, mx + dx, mz + dz);
                if (was == to || dx * dx + dz * dz > half * half) continue;
                if (!level.isLoaded(p.set(mx + dx, top, mz + dz))) {
                    whole = false;
                    cut.low[i] = Integer.MAX_VALUE;
                    continue;
                }
                // the first time round a column is put right from top to bottom, whatever an earlier day left in it
                int from = was == Integer.MAX_VALUE ? deepest : Math.min(was, to), end = was == Integer.MAX_VALUE ? top : Math.max(was, to) - 1;
                for (int y = Math.min(end, top); y >= from; y--) {
                    BlockState s = level.getBlockState(p.setY(y));
                    if (y >= to) {
                        if (s.getFluidState().is(FluidTags.WATER) && !s.blocksMotion()) level.setBlock(p, hollow, QUIET);
                    } else if (s.is(hollow.getBlock())) fill(level, p);
                }
                cut.low[i] = to;
            }
        }
        return whole;
    }
}
