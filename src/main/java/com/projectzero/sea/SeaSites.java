package com.projectzero.sea;

import com.projectzero.transport.SeaLanes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

import java.util.function.DoubleUnaryOperator;

/** Finds the one spot of a world's sea where a great beast lives, from the land's own formula: the same for a seed every time. */
public final class SeaSites {
    private SeaSites() {}

    private static final double NEAREST = 1600, FARTHEST = 9000;
    private static final int TRIES = 900, STEP = 35;

    /**
     * The first spot on a spiral out from the middle of the continent where the sea bed lies under {@code bed} at every
     * distance out to {@code reach}, at least {@code apart} from {@code other}. ZERO when there is none.
     */
    public static BlockPos find(SeaLanes.Ground ground, long seed, double turn, DoubleUnaryOperator bed, int reach, BlockPos other, double apart) {
        double start = (Mth.murmurHash3Mixer((int) (seed ^ seed >>> 32)) & 0xFFFF) / 65536.0 * Math.PI * 2 + turn;
        for (int i = 0; i < TRIES; i++) {
            double r = Mth.lerp(i / (double) TRIES, NEAREST, FARTHEST), a = start + i * 2.399963;
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r);
            if (other != BlockPos.ZERO && Mth.square((double) x - other.getX()) + Mth.square((double) z - other.getZ()) < apart * apart) continue;
            if (under(ground, x, z, bed, reach)) return new BlockPos(x, 62, z);
        }
        return BlockPos.ZERO;
    }

    private static boolean under(SeaLanes.Ground ground, int x, int z, DoubleUnaryOperator bed, int reach) {
        if (ground.at(x, z) > bed.applyAsDouble(0)) return false;
        for (int r = STEP; r <= reach; r += r < 70 ? STEP : 50) {
            for (int k = 0; k < 12; k++) {
                double a = k * Math.PI / 6;
                if (ground.at(x + (int) (Math.cos(a) * r), z + (int) (Math.sin(a) * r)) > bed.applyAsDouble(r)) return false;
            }
        }
        return true;
    }

    /** The sea as a skipper sees it who keeps {@code berth} away from {@code p}. */
    public static double shunned(double ground, int x, int z, BlockPos p, double berth) {
        return p != BlockPos.ZERO && Mth.square((double) x - p.getX()) + Mth.square((double) z - p.getZ()) < berth * berth ? Math.max(ground, 70) : ground;
    }
}
