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
    /** Step height per growth scale (adult 2.30 → 2.76 blocks, juvenile 1.50 → 1.8). */
    public static final float STEP_PER_GROWTH = 1.2F;
    /** A slow ridden wyvern with ground this close below (blocks × growth scale) just falls, no flight. */
    public static final float LEDGE_FALL_BLOCKS = 3.0F;
    /** Above this airspeed (after a take-off or hop) a drop is flight, not a ledge fall. */
    public static final double LEDGE_FALL_MAX_SPEED = 0.3;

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

    // ---- rider flame stream (hold R; owner 2026-12-12: keep shooting until it runs out of fire)
    /** Full fire reserve. */
    public static final float MAX_FIRE = 100.0F;
    /** Fire per bolt: 20 bolts, a bolt every 3 ticks, so a full reserve pours for about 3 seconds. */
    public static final float FIRE_COST_PER_BOLT = 5.0F;
    public static final int FIRE_STREAM_INTERVAL = 3;
    /** Fire refilled per tick once the stream has stopped for FIRE_REGEN_DELAY ticks (empty to full ~5 s). */
    public static final float FIRE_REGEN = 1.0F;
    public static final int FIRE_REGEN_DELAY = 20;
    /** After running dry the wyvern can't breathe again until this much fire is back. */
    public static final float FIRE_RESUME = 35.0F;
    /** The client repeats the fire packet every 4 ticks while R is held; this covers the gap. */
    public static final int FIRE_HOLD_GRACE = 6;
    /** Per-bolt damage as a multiple of attack damage (the single rider fireball was 1.15). */
    public static final float FIRE_STREAM_DAMAGE = 0.45F;
    public static final double FIRE_STREAM_KNOCKBACK = 0.15;
    public static final float FIRE_STREAM_SPEED = 2.6F;
    public static final float FIRE_STREAM_SPREAD = 2.5F;

    // ---- hover (hold back while flying): stop in the air, jump flaps upward
    /** Forward speed kept per tick while braking into a hover. */
    public static final double HOVER_SPEED_DRAG = 0.90;
    /** Duration (ticks) of the flared brake transition from free flight into hover (~0.8 s). */
    public static final int HOVER_TRANSITION_TICKS = 16;
    /** Forward speed threshold at which the flared brake settles into a full hover (blocks/tick). */
    public static final double HOVER_ENTER_SPEED = 0.28;
    /** Nose-up flare pitch while braking from free flight into hover (negative = nose up, degrees). */
    public static final float FLARE_PITCH_UP_DEG = -16.0F;
    /** Per-tick slerp weight levelling orientation during the S-brake flare transition only. */
    public static final float HOVER_ORIENT_SLERP = 0.16F;
    /** Camera slerp duration (seconds) between free-flight aim orientation and hover/ground view. */
    public static final float CAMERA_TRANSITION_SECONDS = 0.75F;
    /** Sideways drift speed from left/right while hovering (blocks/tick). */
    public static final double HOVER_STRAFE_SPEED = 0.18;
    /** Climb speed while flapping in a hover, and the slow sink without flapping (blocks/tick). */
    public static final double HOVER_RISE = 0.22;
    public static final double HOVER_SINK = 0.03;

    // ---- free flight (adults): look to steer (owner's reference flight video, 2026-12-07)
    /** Mouse look speed in free flight, relative to normal mouse look. */
    public static final float AIM_SENSITIVITY = 0.8F;
    /** Turn rate per degree of difference between where the wyvern points and where the rider looks. */
    public static final float STEER_GAIN = 0.12F;
    /** Fastest turn left/right and nose up/down (degrees per tick); about 30% slower at dive speed. */
    public static final float STEER_YAW_RATE_DEG = 4.5F;
    public static final float STEER_PITCH_RATE_DEG = 5.0F;
    /** How quickly the turn rate follows the steering (lower = heavier, more momentum). */
    public static final float STEER_INERTIA = 0.16F;
    /** Bank per degree/tick of turn, and the steepest bank in a turn. */
    public static final float STEER_BANK_PER_DEG = 14.0F;
    public static final float STEER_MAX_BANK_DEG = 70.0F;
    /** Roll per tick while A or D is held (degrees): a full barrel roll in about 1.5 s. */
    public static final float FREE_ROLL_RATE_DEG = 12.0F;
    /** Lift per (speed in blocks/tick) squared, and the pull of gravity, in flight: equal at cruise 1.0
     *  so level flight at cruise holds height. */
    public static final double LIFT_PER_SPEED2 = 0.045;
    public static final double FLIGHT_GRAVITY = 0.045;
    /** Stamina per tick while W keeps it beating at cruise speed. */
    public static final float STAMINA_DRAIN_CRUISE = 0.25F;

    // ---- server validation & rider attacks
    /** Server-side speed slack above MAX_DIVE_SPEED before clamping client flight speed. */
    public static final double SERVER_SPEED_TOLERANCE = 0.45;
    /** Distance behind the wyvern to detect a rear enemy for automatic tail-whip selection. */
    public static final double REAR_ENEMY_RANGE = 5.8;
    /** Distance in front of the wyvern to prefer bite over rear tail whip. */
    public static final double FRONT_ENEMY_RANGE = 5.0;

    // ---- client wingtip wind ribbons (WingtipTrailRenderer)
    /** Ring buffer sample cap per wingtip. */
    public static final int TRAIL_MAX_SAMPLES = 32;
    /** Sample lifetime in nanoseconds (~0.55 s). */
    public static final long TRAIL_LIFE_NANOS = 550_000_000L;
    /** Maximum age of a renderer-recorded wingtip before treating it as culled/stale. */
    public static final long TRAIL_STALE_NANOS = 120_000_000L;
    /** Minimum world distance squared before pushing a new history sample (prevents 240 Hz bunching). */
    public static final double TRAIL_MIN_SAMPLE_DIST_SQ = 0.06 * 0.06;
    /** Minimum time between history samples in nanoseconds (~12 ms). */
    public static final long TRAIL_MIN_SAMPLE_DT_NANOS = 12_000_000L;
    /** Wing fold fraction above which trails fade out completely (ground / perched). */
    public static final float TRAIL_MAX_FOLD = 0.35F;
    /** Minimum combined body/tip speed (blocks/tick) to emit visible wind vapour. */
    public static final float TRAIL_MIN_SPEED = 0.14F;
    /** Maximum ribbon opacity in fast turns, dives, or heavy downstrokes. */
    public static final float TRAIL_ALPHA_MAX = 0.28F;
    /** Base and peak ribbon width (blocks) before multiplying by visualScale(). */
    public static final float TRAIL_WIDTH_MIN = 0.075F;
    public static final float TRAIL_WIDTH_MAX = 0.135F;
}
