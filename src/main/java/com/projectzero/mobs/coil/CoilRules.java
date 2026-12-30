package com.projectzero.mobs.coil;

import com.projectzero.mobs.longbeast.LongShape;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Numbers for the Coil Beneath the Bay and its ring of karst towers (DESIGN-DOCUMENT §22e, §17d). Base values before {@code MobScaling}. */
public final class CoilRules {
    private CoilRules() {}

    public static final double BASE_HEALTH = 900.0;
    public static final double BASE_ATTACK_DAMAGE = 17.0;
    public static final double ARMOR = 12.0;
    public static final double FOLLOW_RANGE = 96.0;
    public static final double ARENA_RADIUS = 90.0;
    public static final float PHASE_TWO = 0.65F, PHASE_THREE = 0.30F;
    public static final int DEATH_TICKS = 140;

    /** 80 blocks long, 5 thick. */
    public static final LongShape SHAPE = new LongShape(0.13F, 27, 2.9, 2.9, 4.2F, 4.8F, 6.2, 8.0, Math.toRadians(20), 4, 0.70F, 0.36F);

    // ---- the ring of towers round the heart
    public static final int TOWERS = 6;
    public static final double RING = 38.0;
    public static final double TOWER_RADIUS = 11.0;
    /** The tower tops above the sea. */
    public static final int TOP = 22;
    /** Half the width of a sea cave, and how far its roof stands over the sea and its floor under it. */
    public static final double CAVE_HALF = 6.0;
    public static final int CAVE_UP = 5, CAVE_DOWN = 6;

    /** A boat or swimmer this near the heart brings it up. */
    public static final double WAKE_RADIUS = 58.0;

    // ---- swimming
    public static final double RING_SPEED = 0.62, HUNT_SPEED = 0.85;
    /** After a blow it goes back to its ring for this long, so the keystones get their chance. */
    public static final int RING_TICKS = 110;

    // ---- attacks (timing and damage are in data/projectzero/enemy_attacks/coil_beneath/)
    public static final double STRIKE_FROM = 17.0, STRIKE_SPEED = 2.0, STRIKE_RADIUS = 3.6;
    public static final double SQUEEZE_RADIUS = 14.5, SQUEEZE_SPEED = 1.75;
    /** Ticks into the squeeze at which the coil clenches. */
    public static final int CLENCH_TICK = 46;
    public static final double CLENCH_REACH = 16.5;
    public static final int GLOBE_FLIGHT = 28;
    public static final double GLOBE_RADIUS = 3.2;
    public static final double WAVE_SPEED = 1.5;
    public static final double WAVE_HEIGHT = 9.0;
    public static final double BREACH_REACH = 24.0, BREACH_HEIGHT = 34.0, BREACH_RADIUS = 4.4;

    // ---- the lesson: the keystone on a tower's top drops its cave on whatever lies in it
    public static final int PIN_TICKS = 140;
    public static final float PIN_HEALTH = 0.05F;
    public static final double PIN_POISE = 0.5;
    public static final float PINNED_MULT = 1.5F;

    /** The bearing of tower {@code k} seen from the heart. */
    public static double bearing(BlockPos heart, int k) {
        int turn = Math.floorMod(heart.getX() * 31 + heart.getZ() * 17, 60);
        return Math.toRadians(turn + k * 360.0 / TOWERS);
    }

    /** The middle of tower {@code k}, at the height of the sea. */
    public static Vec3 tower(BlockPos heart, int k, double sea) {
        double a = bearing(heart, k);
        return new Vec3(heart.getX() + 0.5 + Math.cos(a) * RING, sea, heart.getZ() + 0.5 + Math.sin(a) * RING);
    }

    /** Where the keystone of tower {@code k} stands. {@code sea} is the y of the first air over the water. */
    public static BlockPos keystone(BlockPos heart, int k, int sea) {
        Vec3 t = tower(heart, k, sea);
        return BlockPos.containing(t.x, sea + TOP, t.z);
    }

    /** Whether a spot lies in the sea cave of tower {@code k}, which follows the ring straight through the rock. */
    public static boolean inCave(BlockPos heart, int k, double x, double y, double z, int sea) {
        double dx = x - heart.getX() - 0.5, dz = z - heart.getZ() - 0.5, off = Math.hypot(dx, dz) - RING;
        double up = (y - sea + (CAVE_DOWN - CAVE_UP) * 0.5) / ((CAVE_DOWN + CAVE_UP) * 0.5), side = off / CAVE_HALF;
        if (side * side + up * up * up * up > 1) return false;       // a squat oval, flat of roof
        Vec3 t = tower(heart, k, sea);
        return Math.hypot(x - t.x, z - t.z) < TOWER_RADIUS + 5;
    }
}
