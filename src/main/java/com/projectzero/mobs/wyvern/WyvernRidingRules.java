package com.projectzero.mobs.wyvern;

/**
 * Momentum-based wyvern riding and flight tuning (DESIGN-DOCUMENT.md §13, §23f, §23h).
 * Tuned for heavy, fast, energy-conserving flight (dive to build speed, climb spends speed,
 * flapping costs mount stamina, gliding regenerates stamina, sneak brakes/flares to land).
 */
public final class WyvernRidingRules {
    private WyvernRidingRules() {}

    // ---- ground riding (all growth stages)
    /** Ground walk/trot speed while ridden (blocks/tick base attribute input). */
    public static final float GROUND_SPEED = 0.30F;
    /** Maximum yaw turn rate while walking on the ground (degrees/tick). */
    public static final float GROUND_TURN_RATE_DEG = 14.0F;
    /** Step-up height while ridden so large wyverns climb 1-block ridges smoothly. */
    public static final float RIDDEN_STEP_HEIGHT = 1.5F;

    // ---- takeoff & young/juvenile hop-glide
    /** Upward velocity impulse when an adult wyvern launches off the ground. */
    public static final double ADULT_TAKEOFF_LIFT = 0.72;
    /** Initial forward speed on adult takeoff (blocks/tick). */
    public static final double ADULT_TAKEOFF_SPEED = 0.78;
    /** Stamina consumed by an adult ground takeoff beat. */
    public static final float TAKEOFF_STAMINA_COST = 15.0F;
    /** Upward hop velocity for a ridden young wyvern (cannot sustain flight). */
    public static final double YOUNG_HOP_LIFT = 0.56;
    /** Upward hop velocity for a ridden juvenile wyvern. */
    public static final double JUVENILE_HOP_LIFT = 0.64;
    /** Forward glide speed for a ridden young wyvern during a short glide (blocks/tick). */
    public static final double YOUNG_GLIDE_SPEED = 0.48;
    /** Forward glide speed for a ridden juvenile wyvern during a short glide (blocks/tick). */
    public static final double JUVENILE_GLIDE_SPEED = 0.62;
    /** Gentle descent speed for young/juvenile short glides (blocks/tick). */
    public static final double YOUNG_GLIDE_SINK = 0.085;
    public static final double JUVENILE_GLIDE_SINK = 0.065;

    // ---- adult momentum flight (starting point from brief: cruise 1.0, dive 2.2, sink 0.04, lift 0.12, 6s flap)
    /** Target cruising airspeed in level flight (blocks/tick = 20 blocks/s). */
    public static final double CRUISE_SPEED = 1.00;
    /** Minimum forward speed before stall sink kicks in (blocks/tick). */
    public static final double MIN_FLIGHT_SPEED = 0.30;
    /** Maximum forward airspeed gained from steep diving (blocks/tick = 44 blocks/s). */
    public static final double MAX_DIVE_SPEED = 2.20;
    /** Maximum speed achievable from horizontal flapping alone (without diving). */
    public static final double FLAP_SPEED_CAP = 1.25;
    /** Speed gained per tick when diving straight down (scaled by sin(pitch)). */
    public static final double DIVE_SPEED_GAIN = 0.068;
    /** Speed lost per tick when climbing straight up (scaled by -sin(pitch)). */
    public static final double CLIMB_SPEED_COST = 0.044;
    /** Slow passive speed bleed per tick while gliding above cruise. */
    public static final double GLIDE_BLEED_ABOVE_CRUISE = 0.008;
    /** Gentle passive speed bleed per tick while gliding at or below cruise. */
    public static final double GLIDE_BLEED_LEVEL = 0.003;
    /** Passive downward sink while gliding (blocks/tick). */
    public static final double GLIDE_SINK = 0.04;
    /** Extra downward sink when stalling near minimum airspeed. */
    public static final double STALL_EXTRA_SINK = 0.09;
    /** Upward lift added each tick while holding jump to flap (blocks/tick). */
    public static final double FLAP_LIFT = 0.12;
    /** Forward thrust added each tick while flapping below flap speed cap. */
    public static final double FLAP_THRUST = 0.036;
    /** Maximum vertical upward velocity while flapping/climbing (blocks/tick). */
    public static final double MAX_CLIMB_VY = 0.58;
    /** Maximum vertical downward velocity while diving (blocks/tick). */
    public static final double MAX_DIVE_VY = 1.45;
    /** Ticks between heavy wingbeat flap sounds while flapping. */
    public static final int FLAP_SOUND_INTERVAL = 12;

    // ---- steering, pitch lag, and banking
    /** Pitch smoothing factor per tick toward rider's look pitch (lower = heavier lag). */
    public static final float PITCH_SMOOTH = 0.14F;
    /** Maximum pitch angle up/down in degrees during flight. */
    public static final float MAX_PITCH_DEG = 68.0F;
    /** Yaw turn rate limit at low speed (degrees/tick). */
    public static final float TURN_RATE_LOW_SPEED_DEG = 9.5F;
    /** Yaw turn rate limit at dive speed (degrees/tick) — wide sweeping turns at high speed. */
    public static final float TURN_RATE_HIGH_SPEED_DEG = 3.0F;
    /** Visual/camera bank angle per degree/tick of yaw turn. */
    public static final float BANK_PER_TURN_DEG = 5.2F;
    /** Maximum bank roll angle in degrees. */
    public static final float MAX_BANK_DEG = 42.0F;
    /** Smoothing factor per tick for bank angle settling. */
    public static final float BANK_SMOOTH = 0.22F;

    // ---- brake / flare / land (sneak while airborne)
    /** Multiplicative speed drag per tick while holding sneak to brake/flare. */
    public static final double BRAKE_SPEED_DRAG = 0.86;
    /** Controlled descent rate while flaring to land (blocks/tick). */
    public static final double BRAKE_FLARE_SINK = 0.13;
    /** Landing grace ticks after touchdown while braking so sneak does not immediately dismount. */
    public static final int LANDING_DISMOUNT_GRACE_TICKS = 14;

    // ---- high-speed wall collision
    /** Minimum horizontal airspeed to trigger a wall impact hurt & stop (blocks/tick). */
    public static final double WALL_CRASH_SPEED = 1.25;
    /** Damage dealt to the wyvern on a high-speed wall impact. */
    public static final float WALL_CRASH_DAMAGE = 4.0F;
    /** Cooldown ticks between wall-crash damage ticks. */
    public static final int WALL_CRASH_COOLDOWN = 20;

    // ---- flight stamina (mount's stamina, NOT player's; 20 s continuous flapping on a full bar)
    /** Full stamina bar = 400 ticks = 20 seconds of continuous flapping (owner: 6 s ran out too fast). */
    public static final float MAX_FLIGHT_STAMINA = 400.0F;
    /** Stamina spent per tick while holding jump to flap. */
    public static final float STAMINA_DRAIN_FLAP = 1.0F;
    /** Stamina regenerated per tick while gliding (not flapping). */
    public static final float STAMINA_REGEN_GLIDE = 0.60F;
    /** Stamina regenerated per tick while grounded or in water. */
    public static final float STAMINA_REGEN_GROUND = 2.50F;

    // ---- hover (hold back while flying): stop in the air, jump flaps upward
    /** Forward speed kept per tick while braking into a hover. */
    public static final double HOVER_SPEED_DRAG = 0.90;
    /** Sideways drift speed from left/right while hovering (blocks/tick). */
    public static final double HOVER_STRAFE_SPEED = 0.18;
    /** Climb speed while flapping in a hover, and the slow sink without flapping (blocks/tick). */
    public static final double HOVER_RISE = 0.22;
    public static final double HOVER_SINK = 0.03;

    // ---- stunts: pull up past vertical to loop, tap left/right to barrel roll
    /** Rider look pitch (degrees up) and flight pitch that start a loop. */
    public static final float LOOP_TRIGGER_LOOK_DEG = 75.0F;
    public static final float LOOP_TRIGGER_PITCH_DEG = 50.0F;
    /** Minimum airspeed to loop or roll (blocks/tick). */
    public static final double LOOP_MIN_SPEED = 0.70;
    public static final double ROLL_MIN_SPEED = 0.45;
    /** Length of a full loop and a barrel roll in ticks. */
    public static final int LOOP_TICKS = 40;
    public static final int ROLL_TICKS = 14;
    /** Peak sideways speed of the barrel roll's dodge (blocks/tick). */
    public static final double ROLL_SIDESTEP = 0.45;
    /** Stamina spent per loop or roll. */
    public static final float STUNT_STAMINA_COST = 12.0F;

    // ---- server validation & rider attacks
    /** Server-side speed slack above MAX_DIVE_SPEED before clamping client flight speed. */
    public static final double SERVER_SPEED_TOLERANCE = 0.45;
    /** Distance behind the wyvern to detect a rear enemy for automatic tail-whip selection. */
    public static final double REAR_ENEMY_RANGE = 5.8;
    /** Distance in front of the wyvern to prefer bite over rear tail whip. */
    public static final double FRONT_ENEMY_RANGE = 5.0;
}
