package com.projectzero.mobs.flight;

import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How the air is acting on a flyer this tick, smoothed for the model (owner 2026-12-19: "the way the wings and
 * tails interact with the air, like air resistance and pushing against the air, also what happens if tails tuck
 * or fins tuck"). Every dragon kind keeps one on the client and feeds it the body's real motion each tick, so the
 * rider's own mount, other players' mounts and wild flyers all read the same:
 *
 * <ul>
 *   <li>{@link #effort} how hard the wings work (1 = beating for height, ~0.35 cruising, ~0.05 gliding), eased
 *       so the beat winds up and dies away instead of switching, and a {@link #phase} that runs faster the
 *       harder they beat, so a takeoff thrashes and a cruise rows slowly.</li>
 *   <li>{@link #tuck} wings swept back and tail streamlined in a dive or at high speed.</li>
 *   <li>{@link #flare} wings spread forward and cupped, tail fanned down as an air brake (braking, landing,
 *       slowing into a hover, or a pull at low speed).</li>
 *   <li>{@link #turn} and {@link #roll} the body's own turn rates, so the wing on the outside of a turn works
 *       harder, the inside one drops, and the tail rudders against the turn.</li>
 *   <li>{@link #pull} the g of a pull-up (+) or push-over (-): wingtips bend with the load.</li>
 *   <li>{@link #gust} the wind on the membranes; {@link #gear} legs reaching down to land; {@link #kick} and
 *       {@link #impact} the takeoff spring and the touchdown.</li>
 * </ul>
 */
public final class AeroState {
    private final Quaternionf prevRot = new Quaternionf();
    private boolean hasPrev = false;
    private boolean wasAirborne = false;

    private float effort = 0F, effortO = 0F;
    private float phase = 0F, phaseO = 0F;
    private float tuck = 0F, tuckO = 0F;
    private float flare = 0F, flareO = 0F;
    private float turn = 0F, turnO = 0F;
    private float roll = 0F, rollO = 0F;
    private float pull = 0F, pullO = 0F;
    private float gust = 0F, gustO = 0F;
    private float gear = 0F, gearO = 0F;
    private float kick = 0F, kickO = 0F;
    private float impact = 0F, impactO = 0F;
    private float slip = 0F, slipO = 0F;

    /** Ticks into the current cruise cycle: a few deep beats, then a long glide on set wings. */
    private int cadence = 0;
    private static final int CADENCE_BEATS = 46, CADENCE_GLIDE = 64;

    /** What the flyer is doing this tick. */
    public record Input(Quaternionf worldRot, Vec3 velocity, double airspeed, double cruise, boolean airborne,
                        boolean wingsOpen, boolean flapping, boolean cruising, boolean braking, double groundBelow) {}

    /**
     * One client tick. {@code worldRot} is the body's whole turn in the world (+z nose, +y back);
     * {@code groundBelow} is the height of the belly above ground or water (large if far).
     */
    public void tick(Level level, Vec3 pos, int seed, Input in) {
        effortO = effort; phaseO = phase; tuckO = tuck; flareO = flare; turnO = turn; rollO = roll;
        pullO = pull; gustO = gust; gearO = gear; kickO = kick; impactO = impact; slipO = slip;

        // body-frame turn rates from the change of orientation (deg/tick)
        float yawRate = 0F, pitchRate = 0F, rollRate = 0F;
        if (hasPrev) {
            Quaternionf d = new Quaternionf(prevRot).conjugate().mul(in.worldRot());
            if (d.w < 0F) d.set(-d.x, -d.y, -d.z, -d.w);
            float s = 2F * Mth.RAD_TO_DEG;
            yawRate = Mth.clamp(d.y * s, -30F, 30F);
            pitchRate = Mth.clamp(d.x * s, -30F, 30F);   // + nose down
            rollRate = Mth.clamp(d.z * s, -30F, 30F);
        }
        prevRot.set(in.worldRot());
        hasPrev = true;

        Vector3f nose = in.worldRot().transform(new Vector3f(0, 0, 1));
        Vector3f left = in.worldRot().transform(new Vector3f(1, 0, 0));
        double sp = in.velocity().length();
        float open = in.wingsOpen() ? 1F : 0F;
        float speedFrac = (float) Mth.clamp((in.airspeed() - in.cruise()) / Math.max(0.1, in.cruise()), 0.0, 1.0);

        // effort: beating hard, rowing at cruise, or gliding; eased up quickly and down slowly
        // cruising it does not row without end: two or three deep beats, then it rides the speed they gave
        boolean cruise = in.airborne() && in.cruising() && !in.flapping() && !in.braking();
        cadence = cruise ? (cadence + 1) % (CADENCE_BEATS + CADENCE_GLIDE + (seed & 15)) : 0;
        float cruiseEffort = cadence < CADENCE_BEATS ? 0.62F : 0.05F;
        float effortTarget = !in.airborne() ? 0F : in.flapping() ? 1F : in.braking() ? 0.75F : cruise ? cruiseEffort : 0.05F;
        effort += (effortTarget - effort) * (effortTarget > effort ? 0.18F : 0.07F);
        float freq = in.airborne() ? Mth.lerp(effort, 0.16F, 0.36F) + 0.04F * flare : 0.12F;
        phase += freq;
        if (phase > 1000F) {   // keep the float precise; whole beats only, so nothing jumps
            float wrap = (float) (Math.floor(phase / Mth.TWO_PI) * Mth.TWO_PI);
            phase -= wrap;
            phaseO -= wrap;
        }

        // tuck: a steep dive or speed well above cruise, unless braking
        float dive = Mth.clamp((-nose.y - 0.35F) / 0.45F, 0F, 1F) * Mth.clamp((float) sp / 0.9F, 0F, 1F);
        float tuckTarget = in.braking() || !in.airborne() ? 0F : Math.max(dive, speedFrac * 0.7F) * (1F - effort * 0.6F);
        tuck += (tuckTarget - tuck) * 0.12F;

        // flare: braking / hover / landing, or a hard pull at low speed
        float slow = (float) Mth.clamp((0.45 - in.airspeed()) / 0.35, 0.0, 1.0);
        float flareTarget = !in.airborne() ? 0F
                : Math.max(in.braking() ? 1F : 0F, Math.max(slow * 0.6F, Mth.clamp(-pitchRate / 3F, 0F, 1F) * slow));
        flare += (flareTarget - flare) * 0.14F;

        // turning and the g of a pull
        float turnTarget = Mth.clamp(yawRate / 4.5F, -1F, 1F) * open;
        turn += (turnTarget - turn) * 0.25F;
        roll += (Mth.clamp(rollRate / 9F, -1F, 1F) * open - roll) * 0.3F;
        pull += (Mth.clamp(-pitchRate / 4F, -1F, 1F) * open - pull) * 0.25F;
        // sideslip: the path to the side of the nose, which the tail and fins work against
        float slipTarget = 0F;
        if (sp > 0.15) slipTarget = Mth.clamp((float) (in.velocity().x * left.x + in.velocity().y * left.y
                + in.velocity().z * left.z) / (float) sp * 2.5F, -1F, 1F) * open;
        slip += (slipTarget - slip) * 0.2F;

        // wind on the membranes
        float g = (float) (WindField.gust(level, pos.x, pos.z, 0.0) * Math.min(1.5, WindField.strength(level, pos.y)));
        gust += (g * open - gust) * 0.1F;

        // landing gear: legs reach down near the ground when slowing or descending
        boolean low = in.airborne() && in.groundBelow() < 4.5 && (in.velocity().y < 0.05 || in.braking());
        gear += ((low ? 1F : 0F) - gear) * (low ? 0.15F : 0.08F);

        // takeoff spring and touchdown
        if (in.airborne() && !wasAirborne) kick = 1F;
        if (!in.airborne() && wasAirborne) impact = Mth.clamp((float) sp * 1.4F + 0.35F, 0.35F, 1F);
        wasAirborne = in.airborne();
        kick *= 0.86F;
        impact *= 0.84F;
    }

    // ---- the tail in the air (owner 2026-12-26: "like its getting traction in the air")

    /**
     * Pitch of tail link {@code i} of {@code n} from the wing beat {@code phase}: a whip wave from root to tip. The root
     * is pulled first, against the wings (up as they go down); every link follows a little later, so while the root
     * drives down the tip is still bent up by the air it pushes, and flicks through at the bottom. {@code drive} is
     * how hard it works, 0..1. Positive lifts the tail.
     */
    public static float tailBeat(int i, int n, float phase, float drive) {
        float t = n <= 1 ? 1F : i / (float) (n - 1);
        float size = i == 0 ? 0.17F : Mth.lerp(t, 0.07F, 0.17F);
        float lag = 1.9F * t;
        float w = Mth.cos(phase - lag);
        // the drive down is quicker and harder than the drift back up
        return drive * size * (w + 0.22F * Mth.cos(2F * (phase - lag)));
    }

    /** Roll of a tail link: the fan turns its broad side to the air on the drive, and its edge on the way back. */
    public static float tailTwist(int i, int n, float phase, float drive) {
        float t = n <= 1 ? 1F : i / (float) (n - 1);
        return drive * 0.30F * t * t * Math.max(0F, Mth.cos(phase - 1.9F * t));
    }

    /** How much the whole body rides up (+) on the beat, in model pixels: lifted by the downstroke, sinking after it. */
    public static float heave(float phase, float flapAmp) {
        return Mth.sin(phase - 0.5F) * flapAmp * 3.2F;
    }

    private static float l(float p, float a, float b) { return Mth.lerp(p, a, b); }

    public float effort(float p) { return l(p, effortO, effort); }
    public float phase(float p) { return l(p, phaseO, phase); }
    public float tuck(float p) { return l(p, tuckO, tuck); }
    public float flare(float p) { return l(p, flareO, flare); }
    /** + turning left (yaw toward +x), -1..1. */
    public float turn(float p) { return l(p, turnO, turn); }
    /** + rolling toward the right wing down, -1..1 (body frame). */
    public float roll(float p) { return l(p, rollO, roll); }
    /** + pulling up (nose rising in the body frame), -1..1. */
    public float pull(float p) { return l(p, pullO, pull); }
    /** + the flight path slips to the left of the nose, -1..1. */
    public float slip(float p) { return l(p, slipO, slip); }
    public float gust(float p) { return l(p, gustO, gust); }
    public float gear(float p) { return l(p, gearO, gear); }
    public float kick(float p) { return l(p, kickO, kick); }
    public float impact(float p) { return l(p, impactO, impact); }
}
