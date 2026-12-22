package com.projectzero.city;

import com.projectzero.registry.ModCity;
import com.projectzero.registry.ModStreetscape;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Tuning numbers and surface-speed table for {@link BicycleEntity} (DESIGN-DOCUMENT §34h).
 */
public final class BicycleRules {
    private BicycleRules() {}

    /** Vanilla player sprint speed on flat ground, in blocks per tick (~5.61 m/s). */
    public static final double SPRINT_SPEED_BPT = 0.2806;

    /** Speed multipliers relative to sprint speed by ground surface. */
    public static final double PAVED_MULT = 1.6;
    public static final double DIRT_MULT = 1.0;
    public static final double SOFT_MULT = 0.6;

    /** Acceleration, coasting friction, braking drag, and gentle reverse cap. */
    public static final double ACCEL = 0.032;
    public static final double COAST_DRAG = 0.94;
    public static final double BRAKE_DRAG = 0.80;
    public static final double REVERSE_MULT = 0.30;
    public static final double STOP_EPS = 0.004;

    /** Steering & lean feel: bike will not turn on the spot below {@link #MIN_SPEED_FOR_TURN}. */
    public static final double MIN_SPEED_FOR_TURN = 0.025;
    public static final float MAX_STEER_DEG = 28.0F;
    public static final float STEER_RATE_DEG = 5.5F;
    public static final float STEER_RETURN_RATE = 4.0F;
    public static final float TURN_RATE_SCALE = 0.5F;
    public static final float MAX_LEAN_DEG = 16.0F;
    public static final float LEAN_LERP = 0.22F;

    /** Wheel radius (in blocks) used to convert travel distance into wheel-turn radians. */
    public static final float WHEEL_RADIUS = 0.35F;

    /** Wheel turns for one turn of the pedals. */
    public static final float GEAR = 2.2F;

    /** Where the rider sits: the vehicle attachment point (0.6 above the feet), and how far behind the middle. */
    public static final double SEAT_HEIGHT = 0.757;
    public static final double SADDLE_BACK = 0.22;
    /** How far a rider can look to either side of the way the bicycle goes. */
    public static final float MAX_LOOK_ASIDE = 100.0F;

    /** Climbs 0.5-block slabs and gentle slopes without stopping; stops against a 1.0 full block. */
    public static final float STEP_HEIGHT = 0.55F;

    /** Gravity applied per tick when airborne. */
    public static final double GRAVITY = 0.08;
    public static final double MAX_FALL_SPEED = 1.6;

    /** Rider fall-damage immunity ticks after being knocked off by a hit. */
    public static final int KNOCKOFF_FALL_IMMUNITY_TICKS = 20;

    /** Speed multiplier for the surface block beneath the bicycle tyres. */
    public static double surfaceMultiplier(BlockState state) {
        Block b = state.getBlock();
        if (b == ModCity.ASPHALT.get()
                || b == ModCity.ASPHALT_SLAB.get()
                || b == ModCity.ASPHALT_LINE.get()
                || b == ModCity.ASPHALT_CROSSING.get()
                || b == ModCity.PAVING_SLABS.get()
                || b == ModCity.PAVING_SLAB.get()
                || b == ModCity.CAST_CONCRETE.get()
                || b == ModStreetscape.BOARDWALK_PLANKS.get()
                || b == ModStreetscape.BOARDWALK_SLAB.get()
                || b == ModStreetscape.QUAY_CONCRETE.get()) {
            return PAVED_MULT;
        }
        if (state.is(BlockTags.SAND)
                || state.is(BlockTags.SNOW)
                || b == Blocks.SAND
                || b == Blocks.RED_SAND
                || b == Blocks.SNOW
                || b == Blocks.SNOW_BLOCK
                || b == Blocks.POWDER_SNOW
                || b == Blocks.SOUL_SAND) {
            return SOFT_MULT;
        }
        return DIRT_MULT;
    }
}
