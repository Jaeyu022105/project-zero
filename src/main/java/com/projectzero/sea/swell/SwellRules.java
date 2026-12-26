package com.projectzero.sea.swell;

import com.projectzero.worldgen.continent.Continent;
import net.minecraft.world.level.Level;

/** Every number of the moving sea (DESIGN-DOCUMENT §36l). */
public final class SwellRules {
    private SwellRules() {}

    /** The waves that add up to the sea, longest first: blocks from crest to crest. */
    public static final double[] LENGTH = {121, 83, 57, 39, 26, 17.5, 11.3, 7.1};
    /** The way each runs, degrees off the prevailing direction. */
    private static final double[] SPREAD = {-6, 24, -31, 12, 47, -52, 33, -18};
    /** Half the height of each in fair weather and in the worst storm, blocks. */
    static final double[] FAIR = {0.42, 0.36, 0.27, 0.19, 0.13, 0.09, 0.06, 0.04};
    static final double[] STORM = {2.10, 1.50, 1.00, 0.62, 0.36, 0.21, 0.12, 0.07};
    static final double PREVAILING = Math.toRadians(34);
    /** How far the crests lean together. Higher is sharper; the sheet folds over itself near 2. */
    public static final double PINCH = 1.25;
    /** Fall, blocks per second squared: sets how fast a wave of some length runs. */
    private static final double GRAVITY = 9.8;

    public static final int WAVES = LENGTH.length;
    /** Unit direction, 2 pi / length, and radians per tick. */
    static final double[] DX = new double[WAVES], DZ = new double[WAVES], K = new double[WAVES], OMEGA = new double[WAVES];

    static {
        for (int i = 0; i < WAVES; i++) {
            double a = PREVAILING + Math.toRadians(SPREAD[i]);
            DX[i] = Math.cos(a);
            DZ[i] = Math.sin(a);
            K[i] = 2 * Math.PI / LENGTH[i];
            OMEGA[i] = Math.sqrt(GRAVITY * K[i]) / 20.0;
        }
    }

    /** The top of a still water block. */
    public static final double WATER_TOP = 8.0 / 9.0;
    /** Waves lie down over water shallower than this, and stand at full height over water this deep. */
    static final double SHALLOW = 1.5, DEEP = 16.0;
    /** Blocks from land (or from water that isn't sea) to where the waves reach their full height. */
    static final double SHORE = 44.0;

    /** A storm builds and dies down over this many ticks. */
    static final float STORM_TICKS = 20 * 50;

    /** The waves of a continent next to the fourth's: the sea is that one's own land, elsewhere it is a coast. */
    public static double share(Level level) {
        Continent c = Continent.of(level);
        return c == null ? 0.0 : c.number() >= 4 ? 1.0 : 0.5;
    }
}
