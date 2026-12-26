package com.projectzero.sea.swell;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The moving sea, for everything that floats, swims or flies over it (DESIGN-DOCUMENT §36l). Works on both sides; the
 * client's clock and storm come from {@code client/sea/swell/ClientSwell}.
 */
public final class SeaService {
    private SeaService() {}

    /** One level's sea on one side. */
    public static final class Sea {
        public final SeaCover cover;
        public final Swell swell = new Swell();
        /** 0 fair, 1 the worst storm; as of now and a tick ago. */
        public float rough, roughBefore;
        public final double share;
        /** Until this game time something in the water keeps the sea in a storm of its own (server). */
        public long stirredUntil;

        Sea(Level level) {
            cover = new SeaCover(level);
            share = SwellRules.share(level);
        }

        /** World height of the sea at x, z: the crest of a wave, or still water near a shore. */
        public double surface(double x, double z) {
            return cover.still() + swell.height(x, z, cover.open(x, z), null);
        }

        /** The way up out of the water there, by the slope over {@code span} blocks. */
        public Vec3 normal(double x, double z, double span) {
            double h = span * 0.5;
            double dx = surface(x + h, z) - surface(x - h, z), dz = surface(x, z + h) - surface(x, z - h);
            return new Vec3(-dx / span, 1, -dz / span).normalize();
        }

        /** The still water of the blocks at x, z: lower inside a whirlpool. */
        public double floor(double x, double z) {
            return cover.still() + Math.min(0, swell.whirl.dip(x, z));
        }

        /** Whether this is the sea at all, not a river, a lake or land. */
        public boolean here(double x, double z) {
            return cover.depth(x, z) > 0.5;
        }
    }

    private static final Map<Level, Sea> SERVER = new WeakHashMap<>(), CLIENT = new WeakHashMap<>();

    /** The sea of a continent; null in every other dimension. */
    public static @Nullable Sea of(@Nullable Level level) {
        if (level == null || SwellRules.share(level) <= 0) return null;
        Map<Level, Sea> all = level.isClientSide() ? CLIENT : SERVER;
        Sea sea = all.get(level);
        if (sea == null) all.put(level, sea = new Sea(level));
        return sea;
    }
}
