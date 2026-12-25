package com.projectzero.transport.track;

import com.projectzero.registry.ModTransit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Setting the points (DESIGN-DOCUMENT §16f): the blades, the levers and the signals change together. Trains set them
 * for themselves; a player who pulls a lever decides for the next train that comes to them.
 */
public final class Points {
    private Points() {}

    private static @Nullable TrackBendBlockEntity tip(ServerLevel level, BlockPos tip) {
        if (!level.isLoaded(tip)) return null;
        return level.getBlockEntity(tip) instanceof TrackBendBlockEntity e && e.blades.length > 0 ? e : null;
    }

    /** The way the points at {@code tip} lie (0: the line itself), or -1 when there are none or they are not loaded. */
    public static int route(ServerLevel level, BlockPos tip) {
        return tip(level, tip) == null ? -1 : level.getBlockState(tip).getValue(TrackBendBlock.ROUTE);
    }

    /** The way a player set them for the next train, or -1. */
    public static int byHand(ServerLevel level, BlockPos tip) {
        TrackBendBlockEntity e = tip(level, tip);
        return e != null && e.byHand ? route(level, tip) : -1;
    }

    /** A train sets the points for itself; whatever a player had set is used up. */
    public static void set(ServerLevel level, BlockPos tip, int route) {
        throwTo(level, tip, route, false);
    }

    /** Puts back what a player had set, after a train that had to go another way. */
    public static void byHandAgain(ServerLevel level, BlockPos tip, int route) {
        throwTo(level, tip, route, true);
    }

    /** Lays blades, levers and signals the way the tip says again, after some of them were put back by the station. */
    public static void refresh(ServerLevel level, BlockPos tip) {
        TrackBendBlockEntity e = tip(level, tip);
        if (e != null) move(level, tip, e, route(level, tip));
    }

    static boolean throwTo(ServerLevel level, BlockPos tip, int route, boolean byHand) {
        TrackBendBlockEntity e = tip(level, tip);
        if (e == null || route < 0 || route > 6) return false;
        if (e.byHand != byHand) {
            e.byHand = byHand;
            e.setChanged();
        }
        if (route(level, tip) == route) return true;
        move(level, tip, e, route);
        level.playSound(null, tip, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.8F, 0.6F);
        return true;
    }

    private static void move(ServerLevel level, BlockPos tip, TrackBendBlockEntity e, int route) {
        BlockState at = level.getBlockState(tip);
        level.setBlock(tip, at.setValue(TrackBendBlock.ROUTE, route), 2 | 16);
        for (long k : e.blades) {
            BlockPos p = BlockPos.of(k);
            if (!level.isLoaded(p)) continue;
            BlockState s = level.getBlockState(p);
            if (s.is(ModTransit.TRACK_BEND.get())) level.setBlock(p, s.setValue(TrackBendBlock.ROUTE, route), 2 | 16);
        }
        for (int i = 0; i < e.stands.length; i++) {
            BlockPos p = BlockPos.of(e.stands[i]);
            if (!level.isLoaded(p)) continue;
            BlockState s = level.getBlockState(p);
            if (s.is(ModTransit.SWITCH_STAND.get())) level.setBlock(p, s.setValue(SwitchStandBlock.THROWN, route == i + 1), 2 | 16);
        }
        TrackSignalBlock.Way way = route == 0 ? TrackSignalBlock.Way.STRAIGHT : e.right ? TrackSignalBlock.Way.RIGHT : TrackSignalBlock.Way.LEFT;
        for (long k : e.signals) {
            BlockPos p = BlockPos.of(k);
            if (!level.isLoaded(p)) continue;
            BlockState s = level.getBlockState(p);
            if (s.is(ModTransit.TRACK_SIGNAL.get())) level.setBlock(p, s.setValue(TrackSignalBlock.WAY, way), 2 | 16);
        }
    }
}
