package com.projectzero.wave.base;

import com.projectzero.gates.CorruptionSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** World checks the wave shares. */
public final class WaveWorld {
    private WaveWorld() {}

    /** Margin past a corruption zone's grown radius where wildlife still turns Rift-touched. */
    public static final int RIFT_MARGIN = 24;

    /** True inside (or just outside) a growing dungeon-break corruption zone. */
    public static boolean nearCorruption(ServerLevel level, BlockPos pos) {
        for (CorruptionSavedData.CorruptionZone z : CorruptionSavedData.get(level).zones()) {
            if (z.receding) continue;
            int r = z.maxRadius + RIFT_MARGIN;
            if (z.anchor.distSqr(pos) <= (double) r * r) return true;
        }
        return false;
    }
}
