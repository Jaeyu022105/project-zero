package com.projectzero.mobs.flight;

import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Shared flight feel for every ridden dragon, wyvern and drake (owner 2026-12-19: "this should be the standard
 * even if we add new dragons"). The flight loops in {@code YoungWyvernEntity} and {@code WyrmRiding} keep their
 * own energy rules; these helpers make the parts that felt like "a robot input" behave like a body in air:
 *
 * <ul>
 *   <li>Turns ease in and out: the turn rate the rider asks for saturates softly instead of hitting a hard cap,
 *       and the body's turn speed can only build up (or die away) at a limited rate.</li>
 *   <li>Control authority comes from the airflow: slow and the wings feel mushy, fast and they bite.</li>
 *   <li>Momentum: the flight path follows the nose a little behind it, so a hard turn carries the body wide and
 *       a pull-out from a dive sinks before it climbs. Banked turns bleed speed (induced drag).</li>
 *   <li>Wind: gusts drift the flyer and turbulence bumps its pitch and roll, more at height and in storms.</li>
 *   <li>Recovery: braking or slowing while upside down, on a knife edge or in a steep dive first rolls the
 *       body upright and pulls the nose to the horizon in its own frame, the way a flyer would, instead of
 *       swinging the whole body through a slerp.</li>
 * </ul>
 */
public final class FlightFeel {
    private FlightFeel() {}

    // ---- tuning knobs (DESIGN-DOCUMENT §13 flight feel)
    /** Most a turn rate (deg/tick) may change in one tick: the ease-in of every turn. */
    public static final float TURN_ACCEL_DEG = 0.55F;
    /** Most the roll rate (deg/tick) may change in one tick. */
    public static final float ROLL_ACCEL_DEG = 1.6F;
    /** Authority at a near stall, and the most at high speed (1 = the old fixed rate). */
    public static final float MIN_AUTHORITY = 0.55F, MAX_AUTHORITY = 1.1F;
    /** How quickly the flight path swings onto the nose each tick (0..1), slow and fast. */
    public static final double GRIP_SLOW = 0.22, GRIP_FAST = 0.42;
    /** Speed lost per tick at a full-rate turn, as a fraction of the airspeed. */
    public static final double INDUCED_DRAG = 0.006;
    /** Turbulence bump at full strength, degrees per tick on pitch / roll / yaw. */
    public static final float TURBULENCE_DEG = 0.35F;
    /** Roll rate (deg/tick) and pitch rate of the recovery half-roll and pull-out. */
    public static final float RECOVER_ROLL_DEG = 7.5F, RECOVER_PITCH_DEG = 3.6F;

    /** Soft saturation: about {@code err * gain} for small errors, easing to {@code maxRate} for big ones. */
    public static float shapeRate(float errDeg, float gain, float maxRate) {
        if (maxRate <= 1.0E-4F) return 0.0F;
        return maxRate * (float) Math.tanh(errDeg * gain / maxRate);
    }

    /**
     * Moves a turn rate toward the wanted rate: proportionally (so it eases out as it arrives) but never faster
     * than {@code maxAccel} per tick (so it eases in).
     */
    public static float easeRate(float current, float want, float response, float maxAccel) {
        float step = (want - current) * response;
        return current + Mth.clamp(step, -maxAccel, maxAccel);
    }

    /** How much the air answers the controls at this airspeed: mushy near a stall, crisp at speed. */
    public static float authority(double airspeed, double cruise) {
        double q = airspeed / Math.max(0.05, cruise);
        return (float) Mth.clamp(MIN_AUTHORITY + (1.0 - MIN_AUTHORITY) * q * q, MIN_AUTHORITY, MAX_AUTHORITY);
    }

    /** The flight path after one tick of momentum: {@code prev} swings toward {@code target}. */
    public static Vec3 carry(Vec3 prev, Vec3 target, double airspeed, double maxSpeed) {
        double f = Mth.clamp(airspeed / Math.max(0.1, maxSpeed), 0.0, 1.0);
        double grip = Mth.lerp(f, GRIP_SLOW, GRIP_FAST);
        // A stalled or fresh path (takeoff, just out of a hover) takes the target straight away.
        if (prev.lengthSqr() < 1.0E-4) return target;
        return prev.lerp(target, grip);
    }

    /** Airspeed after the drag of turning at {@code turnFrac} (0..1 of the full rate). */
    public static double inducedDrag(double airspeed, float turnFrac) {
        return airspeed * (1.0 - INDUCED_DRAG * turnFrac * turnFrac);
    }

    /**
     * Turbulence for one tick as (pitch, roll, yaw) degrees in the body frame, scaled by how much wing is open
     * to the air ({@code exposure} 0..1). Faster flight rides through it more steadily.
     */
    public static Vector3f bumps(Level level, Vec3 pos, int seed, double airspeed, float exposure) {
        double s = WindField.strength(level, pos.y);
        double g = WindField.gust(level, pos.x, pos.z, 0.0);
        Vec3 t = WindField.turbulence(level, pos, seed, 0.0F);
        double steady = 1.0 / (1.0 + airspeed * 0.6);
        float k = (float) (TURBULENCE_DEG * s * (0.35 + 0.65 * g) * steady) * exposure;
        return new Vector3f((float) t.x * k, (float) t.y * k * 1.4F, (float) t.z * k * 0.5F);
    }

    /** True when the body should right itself before it can flare: rolled past ~70°, or nose steep. */
    public static boolean needsRecovery(Quaternionf orient) {
        Vector3f back = orient.transform(new Vector3f(0, 1, 0));
        Vector3f nose = orient.transform(new Vector3f(0, 0, 1));
        return back.y < 0.35F || nose.y < -0.6F || nose.y > 0.8F;
    }

    /** 0..1, how upright and level the body is (1 = back up, nose on the horizon). */
    public static float uprightness(Quaternionf orient) {
        Vector3f back = orient.transform(new Vector3f(0, 1, 0));
        Vector3f nose = orient.transform(new Vector3f(0, 0, 1));
        return Mth.clamp(back.y, 0.0F, 1.0F) * (1.0F - Mth.clamp(Math.abs(nose.y) - 0.15F, 0.0F, 1.0F));
    }

    /**
     * One tick of recovery, in the body's own frame: roll the back toward the sky the short way round (a
     * half-roll when upside down), and once roughly upright, pull the nose to the horizon (a pull-out from a
     * dive, or easing over the top of a climb). {@code rates} holds the eased yaw, pitch and roll rates
     * (deg/tick) and is updated, so the move eases in and out and hands back to normal steering seamlessly.
     */
    public static void recoverStep(Quaternionf orient, float[] rates, float authority) {
        Vector3f nose = orient.transform(new Vector3f(0, 0, 1));
        Vector3f back = orient.transform(new Vector3f(0, 1, 0));
        // roll: angle from the back to world-up, both seen across the nose
        Vector3f up = new Vector3f(0, 1, 0).sub(new Vector3f(nose).mul(nose.y));
        float wantRoll = 0.0F;
        if (up.lengthSquared() > 1.0E-3F) {
            up.normalize();
            float err = (float) Math.toDegrees(Math.atan2(new Vector3f(back).cross(up).dot(nose), back.dot(up)));
            // upside down exactly: keep rolling the way it already turns
            if (Math.abs(err) > 170.0F && Math.abs(rates[2]) > 0.5F) err = Math.copySign(Math.abs(err), rates[2]);
            wantRoll = shapeRate(err, 0.3F, RECOVER_ROLL_DEG * authority);
        }
        // pitch: only once the back is mostly up, so an inverted dive rolls first and then pulls out belly-down
        float uprightK = Mth.clamp((back.y - 0.2F) / 0.6F, 0.0F, 1.0F);
        float pitchErr = (float) Math.toDegrees(Math.asin(Mth.clamp(nose.y, -1.0F, 1.0F)));   // + nose up
        float wantPitch = shapeRate(pitchErr, 0.25F, RECOVER_PITCH_DEG * authority) * uprightK;
        rates[0] = easeRate(rates[0], 0.0F, 0.25F, TURN_ACCEL_DEG * 2.0F);
        rates[1] = easeRate(rates[1], wantPitch, 0.3F, TURN_ACCEL_DEG * 1.5F);
        rates[2] = easeRate(rates[2], wantRoll, 0.3F, ROLL_ACCEL_DEG);
        orient.rotateY(rates[0] * Mth.DEG_TO_RAD);
        orient.rotateX(rates[1] * Mth.DEG_TO_RAD);
        orient.rotateZ(rates[2] * Mth.DEG_TO_RAD);
        orient.normalize();
    }

    /** Seconds for the A/D roll to build up to speed after a key goes down (ease-in). */
    public static final float ROLL_KEY_EASE_IN_S = 0.11F;
    /** Seconds for the A/D roll to die away after the key comes up (ease-out); the view stays where it stops. */
    public static final float ROLL_KEY_EASE_OUT_S = 0.14F;

    /**
     * Eases the A/D roll rate (owner 2026-12-20: full rate on press and a dead stop on release looked robotic).
     * Two smoothing stages in a row give an S-curve: the roll starts gently, reaches full rate, and on release
     * coasts a few degrees and settles. It only shapes the rate; nothing ever levels the roll back.
     * {@code state} is {stage1, rate} in deg/s and is updated; returns the degrees to roll this frame.
     */
    public static float easedRollStep(float[] state, float wantRateDegPerSec, float dt) {
        if (dt <= 0.0F) return 0.0F;
        boolean pressing = Math.abs(wantRateDegPerSec) > 1.0E-3F
                && (Math.abs(state[1]) < 1.0E-3F || Math.signum(wantRateDegPerSec) == Math.signum(state[1]));
        float tau = (pressing ? ROLL_KEY_EASE_IN_S : ROLL_KEY_EASE_OUT_S) * 0.5F;   // two stages share the time
        float a = 1.0F - (float) Math.exp(-dt / tau);
        state[0] += (wantRateDegPerSec - state[0]) * a;
        state[1] += (state[0] - state[1]) * a;
        if (wantRateDegPerSec == 0.0F && Math.abs(state[0]) < 0.05F && Math.abs(state[1]) < 0.05F) {
            state[0] = state[1] = 0.0F;
        }
        return state[1] * dt;
    }

    /** Smoothstep 0..1. */
    public static float smooth(float x) {
        x = Mth.clamp(x, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }
}
