package com.projectzero.mobs.drake;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Standalone riding &amp; momentum-based free-flight physics for mounted {@link AbstractWyrmEntity}
 * wyverns and drakes (DESIGN-DOCUMENT.md §26d, Task 1).
 *
 * <p>Ideas mirrored from the Ember Wyvern's riding feel without calling into or modifying
 * {@code YoungWyvernEntity} or {@code WyvernRidingRules}. Juveniles ride on the ground only;
 * adults walk, launch into mouse-steered free flight with barrel roll, brake into hover, flare
 * to land, and spend mount flight stamina when flapping.
 */
public final class WyrmRiding {
    // ---- Ground & takeoff constants ----
    public static final float GROUND_SPEED = 0.30F;
    public static final float GROUND_TURN_RATE_DEG = 13.5F;
    public static final double ADULT_TAKEOFF_LIFT = 0.70;
    public static final double ADULT_TAKEOFF_SPEED = 0.78;
    public static final float TAKEOFF_STAMINA_COST = 15.0F;

    // ---- Free-flight momentum constants ----
    public static final double CRUISE_SPEED = 0.98;
    public static final double MIN_FLIGHT_SPEED = 0.30;
    public static final double MAX_DIVE_SPEED = 2.15;
    public static final double FLAP_SPEED_CAP = 1.22;
    public static final double DIVE_SPEED_GAIN = 0.065;
    public static final double CLIMB_SPEED_COST = 0.042;
    public static final double GLIDE_BLEED_ABOVE_CRUISE = 0.008;
    public static final double GLIDE_BLEED_LEVEL = 0.003;
    public static final double GLIDE_SINK = 0.038;
    public static final double STALL_EXTRA_SINK = 0.085;
    public static final double FLAP_LIFT = 0.12;
    public static final double FLAP_THRUST = 0.035;
    public static final double MAX_CLIMB_VY = 0.56;
    public static final double MAX_DIVE_VY = 1.40;
    public static final int FLAP_SOUND_INTERVAL = 12;

    // ---- Steering, hover & flare ----
    public static final float AIM_SENSITIVITY = 0.8F;
    public static final float STEER_GAIN = 0.12F;
    public static final float STEER_YAW_RATE_DEG = 4.4F;
    public static final float STEER_PITCH_RATE_DEG = 4.8F;
    public static final float STEER_INERTIA = 0.16F;
    public static final float STEER_BANK_PER_DEG = 13.5F;
    public static final float STEER_MAX_BANK_DEG = 68.0F;
    public static final float FREE_ROLL_RATE_DEG = 12.0F;
    public static final double HOVER_SPEED_DRAG = 0.88;
    public static final double HOVER_ENTER_SPEED = 0.28;
    public static final double HOVER_STRAFE_SPEED = 0.18;
    public static final double HOVER_RISE = 0.22;
    public static final double HOVER_SINK = 0.03;
    public static final double BRAKE_SPEED_DRAG = 0.86;
    public static final double BRAKE_FLARE_SINK = 0.13;
    public static final int LANDING_DISMOUNT_GRACE_TICKS = 14;
    public static final float CAMERA_TRANSITION_SECONDS = 0.75F;

    // ---- Mount flight stamina ----
    public static final float MAX_FLIGHT_STAMINA = 400.0F;
    public static final float STAMINA_DRAIN_FLAP = 1.0F;
    public static final float STAMINA_DRAIN_CRUISE = 0.25F;
    public static final float STAMINA_REGEN_GLIDE = 0.60F;
    public static final float STAMINA_REGEN_GROUND = 2.50F;

    private final AbstractWyrmEntity wyrm;

    // Rider input state (populated from client or WyvernControlPacket on server).
    private boolean flapHeld = false;
    private boolean brakeHeld = false;
    private boolean prevFlapHeld = false;
    private float riderLookYaw = 0.0F;
    private float riderLookPitch = 0.0F;
    private float riderSyncedRoll = Float.NaN;

    // Flight state & orientation.
    private double airspeed = 0.0;
    private float prevAirspeed = 0.0F;
    private float flightPitch = 0.0F, prevFlightPitch = 0.0F;
    private float flightRoll = 0.0F, prevFlightRoll = 0.0F;
    private float yawRateSmoothed = 0.0F;
    private float pitchRateSmoothed = 0.0F;
    private boolean freeFlying = false;
    private boolean airborneFlying = false;
    private int landingGraceTicks = 0;
    private int flapSoundTicker = 0;
    private int takeoffCooldown = 0;

    // Client-side free-flight aim quaternion (updated per frame by WyvernCameraHooks).
    private final Quaternionf aim = new Quaternionf();
    private final Quaternionf bodyQuat = new Quaternionf();
    private final Quaternionf prevBodyQuat = new Quaternionf();
    /** bodyQuat is the free-flight orientation (world = bodyQuat * local, +z nose, +y back), Ember-style. */
    private boolean orientLive = false;
    private float yawVel = 0.0F, pitchVel = 0.0F, rollVel = 0.0F;
    private boolean aimInitialized = false;

    // Ridden climbing view (owner 2026-12-14: "the climb should have the same viewing as if I were flying"):
    // the rider looks around in the body's own frame, yaw about the surface normal and pitch off the
    // surface, so the horizon turns with the body on walls and ceilings as it does in flight.
    private float climbYaw = 0.0F, climbPitch = 0.0F;

    public WyrmRiding(AbstractWyrmEntity wyrm) {
        this.wyrm = wyrm;
    }

    public void setControls(boolean flap, boolean brake, float lookYaw, float lookPitch, float roll) {
        this.flapHeld = flap;
        this.brakeHeld = brake;
        this.riderLookYaw = lookYaw;
        this.riderLookPitch = lookPitch;
        this.riderSyncedRoll = roll;
    }

    public void setLocalControls(boolean flap, boolean brake, float lookYaw, float lookPitch) {
        this.flapHeld = flap;
        this.brakeHeld = brake;
        this.riderLookYaw = lookYaw;
        this.riderLookPitch = lookPitch;
    }

    public boolean isAirborneFlying() { return airborneFlying; }
    public boolean isFreeFlying() { return freeFlying; }
    public boolean isFlapping() { return airborneFlying && flapHeld && wyrm.flightStamina() > 1.0F; }
    public float airspeed(float partial) { return Mth.lerp(partial, prevAirspeed, (float) airspeed); }
    public float flightTiltPitch() { return flightPitch; }
    public float flightTiltRoll() { return flightRoll; }
    public float bank(float partial) { return Mth.lerp(partial, prevFlightRoll, flightRoll); }

    public Quaternionf aim() { return aim; }

    /** True while the local rider's mount crawls the stone (walls, ceilings, steep rock): the view hugs it. */
    public boolean isRiderClimbing() {
        return !airborneFlying && wyrm.wyrmKind().canClimb() && wyrm.surfaceFrame().isAttached();
    }

    /** The climbing view in world space: the surface tilt, then the rider's yaw and pitch in that frame. */
    public Quaternionf climbView(float partial) {
        return new Quaternionf(wyrm.surfaceFrame().surfaceTiltQuaternion(partial))
                .rotateY(-climbYaw * Mth.DEG_TO_RAD)
                .rotateX(climbPitch * Mth.DEG_TO_RAD);
    }

    public void turnClimbView(float dYawDeg, float dPitchDeg) {
        climbYaw = Mth.wrapDegrees(climbYaw + dYawDeg);
        climbPitch = Mth.clamp(climbPitch + dPitchDeg, -85.0F, 85.0F);
    }

    public void turnAim(float dYawDeg, float dPitchDeg) {
        aim.rotateLocalY(-dYawDeg * AIM_SENSITIVITY * Mth.DEG_TO_RAD);
        aim.rotateX(dPitchDeg * AIM_SENSITIVITY * Mth.DEG_TO_RAD);
        aim.normalize();
    }

    public void turnAimRoll(float dRollDeg) {
        aim.rotateZ(dRollDeg * Mth.DEG_TO_RAD);
        aim.normalize();
    }

    public float relativeBankDeg(float partial) {
        return Mth.clamp(bank(partial) * 0.35F, -45.0F, 45.0F);
    }

    public boolean shouldBlockSneakDismount() {
        return airborneFlying || landingGraceTicks > 0;
    }

    public Quaternionf bodyTilt(float partial, float headingDeg) {
        if (!airborneFlying) return new Quaternionf();
        if (freeFlying && orientLive) {
            // As the Ember Wyvern: the whole body is the flight orientation, heading taken back out.
            Quaternionf q = new Quaternionf(prevBodyQuat).slerp(bodyQuat, partial).normalize();
            return new Quaternionf().rotationY(headingDeg * Mth.DEG_TO_RAD).mul(q);
        }
        float p = Mth.lerp(partial, prevFlightPitch, flightPitch);
        float r = Mth.lerp(partial, prevFlightRoll, flightRoll);
        return new Quaternionf()
                .rotateX(p * Mth.DEG_TO_RAD)
                .rotateZ(r * Mth.DEG_TO_RAD);
    }

    public Vec3 riderUp(float partial) {
        Vector3f u = bodyWorldRotation(partial).transform(new Vector3f(0.0F, 1.0F, 0.0F));
        return new Vec3(u.x, u.y, u.z);
    }

    /**
     * The body's whole rotation in world space, about the middle of the hitbox, as WyrmRenderer turns the
     * model: the climbing surface tilt, then the heading, then the flight tilt.
     */
    public Quaternionf bodyWorldRotation(float partial) {
        float heading = partial >= 1.0F ? wyrm.yBodyRot : Mth.rotLerp(partial, wyrm.yBodyRotO, wyrm.yBodyRot);
        return new Quaternionf(wyrm.surfaceFrame().surfaceTiltQuaternion(partial))
                .rotateY(-heading * Mth.DEG_TO_RAD)
                .mul(bodyTilt(partial, heading));
    }

    public void resetOnDismount() {
        flapHeld = false;
        brakeHeld = false;
        prevFlapHeld = false;
        airborneFlying = false;
        freeFlying = false;
        airspeed = 0.0;
        flightPitch = 0.0F;
        flightRoll = 0.0F;
        landingGraceTicks = 0;
        aimInitialized = false;
        orientLive = false;
        yawVel = pitchVel = rollVel = 0.0F;
        crawlNormal = new Vec3(0.0, 1.0, 0.0);
        wyrm.setNoGravity(false);
        wyrm.setSyncedFlightState(false, false, false, 0.0F, 0.0F, 0.0F);
    }

    /** Called every tick when not ridden so flight stamina recovers smoothly on the ground. */
    public void tickUnridden() {
        if (landingGraceTicks > 0) landingGraceTicks--;
        if (takeoffCooldown > 0) takeoffCooldown--;
        if (airborneFlying) resetOnDismount();
        float stam = wyrm.flightStamina();
        if (stam < MAX_FLIGHT_STAMINA) {
            wyrm.setFlightStamina(Math.min(MAX_FLIGHT_STAMINA, stam + STAMINA_REGEN_GROUND));
        }
    }

    /** Executes one tick of ridden travel (ground walk for juveniles & adults; free flight for adults). */
    public void travelRidden(Player rider, Vec3 input) {
        prevAirspeed = (float) airspeed;
        prevFlightPitch = flightPitch;
        prevFlightRoll = flightRoll;
        prevBodyQuat.set(bodyQuat);
        if (landingGraceTicks > 0) landingGraceTicks--;
        if (takeoffCooldown > 0) takeoffCooldown--;

        boolean canFly = wyrm.canFlyMounted();
        float stam = wyrm.flightStamina();

        // Adult takeoff when pressing jump on ground or while falling.
        if (canFly && !airborneFlying && flapHeld && !prevFlapHeld && takeoffCooldown <= 0
                && stam >= TAKEOFF_STAMINA_COST) {
            airborneFlying = true;
            freeFlying = true;
            takeoffCooldown = 10;
            airspeed = ADULT_TAKEOFF_SPEED;
            stam = Math.max(0.0F, stam - TAKEOFF_STAMINA_COST);
            wyrm.setFlightStamina(stam);
            wyrm.setNoGravity(true);
            if (wyrm.surfaceFrame().isAttached()) wyrm.surfaceFrame().detach();   // launching off a wall

            // Initialize aim quaternion from rider's current yaw/pitch.
            aim.identity()
                    .rotationY(-rider.getYRot() * Mth.DEG_TO_RAD)
                    .rotateX(Mth.clamp(rider.getXRot(), -45.0F, 45.0F) * Mth.DEG_TO_RAD);
            aimInitialized = true;
            bodyQuat.rotationY(-wyrm.getYRot() * Mth.DEG_TO_RAD);
            prevBodyQuat.set(bodyQuat);
            orientLive = true;
            yawVel = pitchVel = rollVel = 0.0F;

            Vec3 fwd = Vec3.directionFromRotation(0.0F, wyrm.getYRot());
            wyrm.setDeltaMovement(fwd.x * ADULT_TAKEOFF_SPEED, ADULT_TAKEOFF_LIFT, fwd.z * ADULT_TAKEOFF_SPEED);
            wyrm.setMoveState(WyrmKind.MoveState.FLYING);
            if (!wyrm.level().isClientSide()) {
                wyrm.level().playSound(null, wyrm.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP,
                        SoundSource.NEUTRAL, 1.0F, 0.85F);
            }
        }
        prevFlapHeld = flapHeld;

        if (!canFly || !airborneFlying) {
            travelGround(rider, input);
            if (stam < MAX_FLIGHT_STAMINA) {
                wyrm.setFlightStamina(Math.min(MAX_FLIGHT_STAMINA, stam + STAMINA_REGEN_GROUND));
            }
        } else {
            travelFlight(rider, input);
        }

        if (!wyrm.level().isClientSide()) {
            wyrm.setSyncedFlightState(airborneFlying, freeFlying, isFlapping(), flightPitch, flightRoll, (float) airspeed);
        }
    }

    // ---- Ridden climbing (owner 2026-12-14, reference clip of a dragon crawling a cave: floor, walls and
    // ceiling in one flowing motion, body and camera hugging the rough stone) ----
    public static final double CLIMB_SPEED = 0.27;
    public static final double CLIMB_STICK = 0.09;
    private boolean prevClimbJump = false;
    /** The smoothed surface normal the crawl holds (averaged over the stone around the body). */
    private Vec3 crawlNormal = new Vec3(0.0, 1.0, 0.0);
    private int crawlLostTicks = 0;

    /**
     * Climber kinds (Gloomhollow, Cragback) crawl over any rough stone: the surface is not one block face but
     * the averaged normal of the solid blocks around the body, leaning toward the stone ahead, so walking into
     * a cave wall tilts the body up it, the top of the wall tilts it back level, and a wall running into the
     * ceiling carries it overhead, with no grab or let-go steps. The rider looks around in the body's own
     * frame (climbView) and W goes where that view faces along the surface; A/D sidestep; jump pushes off (a
     * flier then takes off). The client moves the mount; WyvernControlPacket sends the normal to the server.
     *
     * @return true if this tick was a crawling tick (the ground walk is skipped).
     */
    private boolean travelClimb(Player rider) {
        net.minecraft.world.level.Level level = wyrm.level();
        com.projectzero.mobs.drake.climb.SurfaceFrame f = wyrm.surfaceFrame();
        boolean jump = flapHeld && !prevClimbJump;
        prevClimbJump = flapHeld;
        float fwd = rider.zza, strafe = rider.xxa;
        boolean crawling = f.isAttached();

        Vec3 ahead = crawling ? headingOnSurface(crawlNormal) : Vec3.directionFromRotation(0.0F, wyrm.getYRot());
        Vec3 est = estimateSurfaceNormal(level, ahead.scale(Math.max(0.0F, fwd)));

        if (!crawling) {
            // On the floor the usual walk runs until the stone ahead tilts the surface well up (a wall).
            if (est == null || fwd <= 0.0F || flapHeld || est.y > 0.86 || est.dot(ahead) > -0.25) return false;
            climbYaw = wyrm.getYRot();
            climbPitch = 12.0F;
            crawlNormal = est;
            crawlLostTicks = 0;
            level.playSound(rider, wyrm.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(),
                    SoundSource.NEUTRAL, 0.5F, 0.7F);
        } else if (est == null) {
            // Nothing to hold for a few ticks (pushed off a lip into the open): fall.
            if (++crawlLostTicks > 3) {
                releaseCrawl();
                return false;
            }
        } else {
            crawlLostTicks = 0;
            crawlNormal = crawlNormal.lerp(est, 0.3).normalize();
            if (crawlNormal.y > 0.95 && wyrm.onGround()) {
                // Level ground again: the ground walk takes over, the body settles level.
                releaseCrawl();
                return false;
            }
        }
        f.attachNormal(crawlNormal);

        Vec3 n = crawlNormal;
        if (jump) {
            releaseCrawl();
            wyrm.setDeltaMovement(n.x * 0.55, Math.max(0.25, n.y * 0.4 + 0.25), n.z * 0.55);
            return true;
        }

        Vec3 dir = headingOnSurface(n);
        Vec3 left = n.cross(dir);
        if (left.lengthSqr() > 1.0E-6) left = left.normalize();
        double speed = CLIMB_SPEED * Mth.clamp(wyrm.getScale(), 0.75, 1.35);
        Vec3 want = dir.scale(fwd * speed).add(left.scale(strafe * speed * 0.7));
        Vec3 move = want.subtract(n.scale(CLIMB_STICK));
        wyrm.setNoGravity(true);
        wyrm.fallDistance = 0.0F;
        Vec3 before = wyrm.position();
        wyrm.setDeltaMovement(move);
        wyrm.move(net.minecraft.world.entity.MoverType.SELF, move);
        // Snagged on a ledge of the rough stone: lift off it a little and go on (the normal turns over it).
        if (want.lengthSqr() > 1.0E-4) {
            double made = wyrm.position().subtract(before).dot(want.normalize());
            if (made < want.length() * 0.3) {
                Vec3 lift = n.scale(0.14).add(want.scale(0.6));
                wyrm.move(net.minecraft.world.entity.MoverType.SELF, lift);
            }
        }

        // Point the body along the travel direction, in the frame the renderer tilts it into: yaw is the
        // heading before that tilt.
        if (fwd != 0.0F || strafe != 0.0F) {
            Vec3 travel = fwd < 0.0F ? want.scale(-1.0) : want;
            if (travel.lengthSqr() > 1.0E-6) {
                Vector3f h = new Quaternionf(surfaceTilt(n)).conjugate()
                        .transform(new Vector3f((float) travel.x, (float) travel.y, (float) travel.z));
                if (h.x * h.x + h.z * h.z > 1.0E-6) {
                    float yaw = (float) (Mth.atan2(-h.x, h.z) * Mth.RAD_TO_DEG);
                    float next = Mth.approachDegrees(wyrm.getYRot(), yaw, GROUND_TURN_RATE_DEG);
                    wyrm.setYRot(next);
                    wyrm.yRotO = next;
                    wyrm.yBodyRot = next;
                    wyrm.yHeadRot = next;
                }
            }
        }
        wyrm.setXRot(0.0F);
        wyrm.setMoveState(WyrmKind.MoveState.CLIMBING);
        wyrm.calculateEntityAnimation(true);   // the crawl's stride (super.travel is skipped while climbing)
        return true;   // the frame is smoothed once a tick in AbstractWyrmEntity.aiStep
    }

    private void releaseCrawl() {
        wyrm.surfaceFrame().detach();
        crawlNormal = new Vec3(0.0, 1.0, 0.0);
        crawlLostTicks = 0;
        wyrm.setNoGravity(false);
        wyrm.setMoveState(WyrmKind.MoveState.GROUND);
    }

    /** The climbing view's heading laid onto the surface with normal n (W goes this way). */
    private Vec3 headingOnSurface(Vec3 n) {
        Vector3f h0 = surfaceTilt(n).transform(new Vector3f(-Mth.sin(climbYaw * Mth.DEG_TO_RAD), 0.0F,
                Mth.cos(climbYaw * Mth.DEG_TO_RAD)));
        Vec3 dir = new Vec3(h0.x, h0.y, h0.z);
        dir = dir.subtract(n.scale(dir.dot(n)));
        if (dir.lengthSqr() < 1.0E-4) {
            dir = n.y > -0.5 ? new Vec3(0, 1, 0).subtract(n.scale(n.y)) : Vec3.directionFromRotation(0, wyrm.getYRot());
        }
        return dir.normalize();
    }

    /**
     * The averaged outward normal of the solid stone around the body: every solid block within reach pushes
     * the normal away from itself, nearer ones harder, and blocks in the direction of travel count extra so
     * the body starts turning onto a wall or ceiling before it touches it. Null when nothing is in reach.
     */
    private Vec3 estimateSurfaceNormal(net.minecraft.world.level.Level level, Vec3 bias) {
        double hw = wyrm.getBbWidth() * 0.5, hh = wyrm.getBbHeight() * 0.5;
        double reach = Math.max(hw, hh) + 0.8;
        double cx = wyrm.getX(), cy = wyrm.getY() + hh, cz = wyrm.getZ();
        Vec3 b = bias.lengthSqr() > 1.0E-6 ? bias.normalize() : Vec3.ZERO;
        int steps = 6;
        double step = reach * 2.0 / steps;
        double sx = 0, sy = 0, sz = 0;
        int hits = 0;
        net.minecraft.core.BlockPos.MutableBlockPos pos = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int i = 0; i <= steps; i++) {
            double dx = -reach + i * step;
            for (int j = 0; j <= steps; j++) {
                double dy = -reach + j * step;
                for (int k = 0; k <= steps; k++) {
                    double dz = -reach + k * step;
                    double d2 = dx * dx + dy * dy + dz * dz;
                    if (d2 > reach * reach || d2 < 0.04) continue;
                    pos.set(cx + dx, cy + dy, cz + dz);
                    if (!level.isLoaded(pos)) continue;
                    net.minecraft.world.level.block.state.BlockState st = level.getBlockState(pos);
                    if (st.isAir() || st.getCollisionShape(level, pos).isEmpty()) continue;
                    if (!st.getFluidState().isEmpty()) continue;
                    double d = Math.sqrt(d2);
                    double ahead = (dx * b.x + dy * b.y + dz * b.z) / d;
                    double w = (1.0 / d2) * (1.0 + 1.4 * Math.max(0.0, ahead));
                    sx -= dx / d * w;
                    sy -= dy / d * w;
                    sz -= dz / d * w;
                    hits++;
                }
            }
        }
        if (hits == 0) return null;
        Vec3 n = new Vec3(sx, sy, sz);
        if (n.lengthSqr() < 1.0E-6) return crawlNormal;   // boxed in all round: keep the last
        return n.normalize();
    }

    /** The surface tilt for a face normal (as SurfaceFrame turns the model once its normal has settled). */
    private Quaternionf surfaceTilt(Vec3 n) {
        Vector3f to = new Vector3f((float) n.x, (float) n.y, (float) n.z).normalize();
        float dot = to.y;
        if (dot > 0.999F) return new Quaternionf();
        if (dot < -0.999F) return new Quaternionf().fromAxisAngleRad(wyrm.surfaceFrame().flipAxis(), (float) Math.PI);
        return new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), to);
    }

    private void travelGround(Player rider, Vec3 input) {
        if (wyrm.wyrmKind().canClimb() && travelClimb(rider)) return;
        if (wyrm.wyrmKind().canClimb() && wyrm.surfaceFrame().isAttached()) releaseCrawl();
        wyrm.setNoGravity(false);
        freeFlying = false;
        flightPitch = Mth.lerp(0.25F, flightPitch, 0.0F);
        flightRoll = Mth.lerp(0.25F, flightRoll, 0.0F);
        airspeed = wyrm.getDeltaMovement().horizontalDistance();

        float targetYaw = rider.getYRot();
        float nextYaw = Mth.approachDegrees(wyrm.getYRot(), targetYaw, GROUND_TURN_RATE_DEG);
        wyrm.setYRot(nextYaw);
        wyrm.yRotO = nextYaw;
        wyrm.yBodyRot = nextYaw;
        wyrm.yHeadRot = nextYaw;
        wyrm.setXRot(Mth.clamp(rider.getXRot() * 0.4F, -30.0F, 30.0F));

        float fwd = rider.zza;
        float strafe = rider.xxa * 0.5F;
        if (fwd < 0.0F) fwd *= 0.45F;

        // Juvenile jump (ground hop only, never enters sustained flight).
        if (!wyrm.canFlyMounted() && flapHeld && wyrm.onGround()) {
            Vec3 dm = wyrm.getDeltaMovement();
            wyrm.setDeltaMovement(dm.x, 0.50, dm.z);
        }

        wyrm.setSpeed(GROUND_SPEED * (float) Mth.clamp(wyrm.getScale(), 0.75, 1.35));
        wyrm.callSuperTravel(new Vec3(strafe, input.y, fwd));
        wyrm.setMoveState(wyrm.isInWater() ? WyrmKind.MoveState.SWIMMING : WyrmKind.MoveState.GROUND);
    }

    private void travelFlight(Player rider, Vec3 input) {
        wyrm.setNoGravity(true);
        wyrm.fallDistance = 0.0F;
        float stam = wyrm.flightStamina();

        // Touchdown detection -> land cleanly.
        if (wyrm.onGround() && (brakeHeld || wyrm.getDeltaMovement().y <= 0.05) && takeoffCooldown <= 0) {
            airborneFlying = false;
            freeFlying = false;
            orientLive = false;
            landingGraceTicks = brakeHeld ? LANDING_DISMOUNT_GRACE_TICKS : 0;
            flightPitch = 0.0F;
            flightRoll = 0.0F;
            wyrm.setNoGravity(false);
            wyrm.setMoveState(WyrmKind.MoveState.GROUND);
            return;
        }

        // Back (S) slows into hover; Forward (W) or flapping resumes free flight.
        boolean pressingBack = rider.zza < -0.1F;
        boolean pressingFwd = rider.zza > 0.1F;
        if (pressingBack) {
            airspeed *= HOVER_SPEED_DRAG;
            if (airspeed < HOVER_ENTER_SPEED) {
                freeFlying = false;
            }
        } else if (pressingFwd || (flapHeld && stam > 5.0F)) {
            freeFlying = true;
            if (!aimInitialized) {
                aim.identity()
                        .rotationY(-rider.getYRot() * Mth.DEG_TO_RAD)
                        .rotateX(Mth.clamp(rider.getXRot(), -50.0F, 50.0F) * Mth.DEG_TO_RAD);
                aimInitialized = true;
            }
        }

        if (brakeHeld) {
            // Flare & descend to land.
            freeFlying = false;
            orientLive = false;
            airspeed *= BRAKE_SPEED_DRAG;
            float nextYaw = Mth.approachDegrees(wyrm.getYRot(), rider.getYRot(), 6.0F);
            wyrm.setYRot(nextYaw);
            wyrm.yBodyRot = nextYaw;
            wyrm.yHeadRot = nextYaw;
            flightPitch = Mth.lerp(0.18F, flightPitch, -14.0F);
            flightRoll = Mth.lerp(0.22F, flightRoll, 0.0F);
            Vec3 fwd = Vec3.directionFromRotation(0.0F, wyrm.getYRot());
            wyrm.setDeltaMovement(fwd.x * airspeed, -BRAKE_FLARE_SINK, fwd.z * airspeed);
            wyrm.move(net.minecraft.world.entity.MoverType.SELF, wyrm.getDeltaMovement());
            wyrm.setMoveState(WyrmKind.MoveState.GLIDING);
            wyrm.setFlightStamina(Math.min(MAX_FLIGHT_STAMINA, stam + STAMINA_REGEN_GLIDE));
            return;
        }

        if (!freeFlying) {
            orientLive = false;
            // Hovering: steer yaw gently toward rider, strafe with A/D, Jump rises, else slow sink.
            float nextYaw = Mth.approachDegrees(wyrm.getYRot(), rider.getYRot(), 8.0F);
            wyrm.setYRot(nextYaw);
            wyrm.yBodyRot = nextYaw;
            wyrm.yHeadRot = nextYaw;
            flightPitch = Mth.lerp(0.18F, flightPitch, -8.0F);
            flightRoll = Mth.lerp(0.22F, flightRoll, 0.0F);

            double vy = -HOVER_SINK;
            if (flapHeld && stam > 0.0F) {
                vy = HOVER_RISE;
                stam = Math.max(0.0F, stam - STAMINA_DRAIN_FLAP);
                playFlapSoundIfDue();
            } else {
                stam = Math.min(MAX_FLIGHT_STAMINA, stam + STAMINA_REGEN_GLIDE * 0.5F);
            }
            wyrm.setFlightStamina(stam);

            Vec3 right = Vec3.directionFromRotation(0.0F, wyrm.getYRot() + 90.0F);
            Vec3 vel = right.scale(-rider.xxa * HOVER_STRAFE_SPEED).add(0.0, vy, 0.0);
            wyrm.setDeltaMovement(vel);
            wyrm.move(net.minecraft.world.entity.MoverType.SELF, vel);
            wyrm.setMoveState(WyrmKind.MoveState.FLYING);
            return;
        }

        // ---- Free flight, steered the Ember Wyvern's way (owner 2026-12-14: "the model doesn't move with
        // my mouse or A/D"): the rider's free view `aim` is the target; the body turns toward it with
        // momentum, pitching and yawing in its own frame, and rolls to keep its back toward the view's up
        // (A/D roll that view), leaning into turns. The renderer turns the whole model by bodyQuat.
        if (!orientLive) {
            bodyQuat.rotationY(-wyrm.getYRot() * Mth.DEG_TO_RAD).rotateX(flightPitch * Mth.DEG_TO_RAD);
            prevBodyQuat.set(bodyQuat);
            orientLive = true;
        }
        double speedFrac = Mth.clamp((airspeed - MIN_FLIGHT_SPEED) / (MAX_DIVE_SPEED - MIN_FLIGHT_SPEED), 0.0, 1.0);
        float rateScale = 1.0F - 0.3F * (float) speedFrac;
        Quaternionf target = aimInitialized ? aim
                : new Quaternionf().rotationY(-riderLookYaw * Mth.DEG_TO_RAD).rotateX(Mth.clamp(riderLookPitch, -70.0F, 70.0F) * Mth.DEG_TO_RAD);
        Vector3f look = new Quaternionf(bodyQuat).conjugate().transform(target.transform(new Vector3f(0, 0, 1)));
        float errLeft, errUp;
        if (look.z < 0.0F && Math.abs(look.y) >= Math.abs(look.x)) {
            errUp = (float) Math.toDegrees(Math.atan2(look.y, look.z));
            errLeft = (float) Math.toDegrees(Math.atan2(look.x, Math.abs(look.y)));
        } else {
            errLeft = (float) Math.toDegrees(Math.atan2(look.x, look.z));
            errUp = (float) Math.toDegrees(Math.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z)));
        }
        float wantYaw = Mth.clamp(errLeft * STEER_GAIN, -STEER_YAW_RATE_DEG * rateScale, STEER_YAW_RATE_DEG * rateScale);
        float wantPitch = Mth.clamp(-errUp * STEER_GAIN, -STEER_PITCH_RATE_DEG * rateScale, STEER_PITCH_RATE_DEG * rateScale);
        yawVel += (wantYaw - yawVel) * STEER_INERTIA;
        pitchVel += (wantPitch - pitchVel) * STEER_INERTIA;
        bodyQuat.rotateY(yawVel * Mth.DEG_TO_RAD);
        bodyQuat.rotateX(pitchVel * Mth.DEG_TO_RAD);

        Vector3f nose = bodyQuat.transform(new Vector3f(0, 0, 1));
        Vector3f back = bodyQuat.transform(new Vector3f(0, 1, 0));
        Vector3f viewUp = target.transform(new Vector3f(0, 1, 0));
        viewUp.sub(new Vector3f(nose).mul(viewUp.dot(nose)));
        float wantRoll = 0.0F;
        if (viewUp.lengthSquared() > 1.0E-4F) {
            viewUp.normalize();
            float lean = Mth.clamp(-yawVel * STEER_BANK_PER_DEG, -STEER_MAX_BANK_DEG, STEER_MAX_BANK_DEG);
            Vector3f desiredUp = new Quaternionf().fromAxisAngleRad(nose, lean * Mth.DEG_TO_RAD).transform(new Vector3f(viewUp));
            float rollErr = (float) Math.toDegrees(Math.atan2(new Vector3f(back).cross(desiredUp).dot(nose), back.dot(desiredUp)));
            if (Math.abs(rollErr) > 165.0F && Math.abs(rollVel) > 1.0F) rollErr = Math.copySign(Math.abs(rollErr), rollVel);
            wantRoll = Mth.clamp(rollErr * 0.35F, -FREE_ROLL_RATE_DEG * 1.4F, FREE_ROLL_RATE_DEG * 1.4F);
        }
        rollVel += (wantRoll - rollVel) * 0.3F;
        bodyQuat.rotateZ(rollVel * Mth.DEG_TO_RAD);
        bodyQuat.normalize();

        Vector3f noseNow = bodyQuat.transform(new Vector3f(0, 0, 1));
        float newYaw = headingOf(bodyQuat);
        float[] tilt = tiltOf(bodyQuat);
        flightPitch = tilt[0];
        flightRoll = tilt[1];
        yawRateSmoothed = yawVel;
        pitchRateSmoothed = pitchVel;
        wyrm.setYRot(newYaw);
        wyrm.yBodyRot = newYaw;
        wyrm.yHeadRot = newYaw;
        wyrm.setXRot(Mth.clamp(flightPitch, -90.0F, 90.0F));

        // Energy conservation: dive builds speed, climb spends speed, flapping adds lift + thrust.
        double sinPitch = -noseNow.y; // + when nose down
        if (sinPitch > 0.0) {
            airspeed += sinPitch * DIVE_SPEED_GAIN;
        } else {
            airspeed += sinPitch * CLIMB_SPEED_COST;
        }

        boolean flapping = flapHeld && stam > 0.0F;
        if (flapping) {
            if (airspeed < FLAP_SPEED_CAP) {
                airspeed = Math.min(FLAP_SPEED_CAP, airspeed + FLAP_THRUST);
            }
            stam = Math.max(0.0F, stam - STAMINA_DRAIN_FLAP);
            playFlapSoundIfDue();
        } else if (pressingFwd && stam > 0.0F) {
            if (airspeed < CRUISE_SPEED) {
                airspeed = Math.min(CRUISE_SPEED, airspeed + 0.020);
            }
            stam = Math.max(0.0F, stam - STAMINA_DRAIN_CRUISE);
        } else {
            airspeed -= airspeed > CRUISE_SPEED ? GLIDE_BLEED_ABOVE_CRUISE : GLIDE_BLEED_LEVEL;
            stam = Math.min(MAX_FLIGHT_STAMINA, stam + STAMINA_REGEN_GLIDE);
        }
        wyrm.setFlightStamina(stam);
        airspeed = Mth.clamp(airspeed, MIN_FLIGHT_SPEED, MAX_DIVE_SPEED);

        Vec3 dir = new Vec3(noseNow.x, noseNow.y, noseNow.z);
        double vx = dir.x * airspeed;
        double vz = dir.z * airspeed;
        double vy = dir.y * airspeed;
        if (flapping) {
            vy = Math.min(MAX_CLIMB_VY, vy + FLAP_LIFT);
        } else {
            double sink = GLIDE_SINK + (airspeed < MIN_FLIGHT_SPEED + 0.12 ? STALL_EXTRA_SINK : 0.0);
            vy = Mth.clamp(vy - sink, -MAX_DIVE_VY, MAX_CLIMB_VY);
        }

        Vec3 vel = new Vec3(vx, vy, vz);
        wyrm.setDeltaMovement(vel);
        wyrm.move(net.minecraft.world.entity.MoverType.SELF, vel);
        wyrm.setMoveState(flapping || pressingFwd ? WyrmKind.MoveState.FLYING : WyrmKind.MoveState.GLIDING);
    }

    private static float headingOf(Quaternionf q) {
        Vector3f f = q.transform(new Vector3f(0, 0, 1));
        if (f.x * f.x + f.z * f.z < 1.0E-4F) {
            Vector3f u = q.transform(new Vector3f(0, 1, 0));
            float sign = f.y > 0 ? 1.0F : -1.0F;
            return (float) Math.toDegrees(Math.atan2(sign * u.x, -sign * u.z));
        }
        return (float) Math.toDegrees(Math.atan2(-f.x, f.z));
    }

    /** Pitch and roll (degrees) relative to the heading: q = Ry(-heading) Rx(pitch) Rz(roll). */
    private static float[] tiltOf(Quaternionf q) {
        float heading = headingOf(q);
        Quaternionf r = new Quaternionf().rotationY(heading * Mth.DEG_TO_RAD).mul(q);
        Vector3f f = r.transform(new Vector3f(0, 0, 1));
        float pitch = (float) Math.atan2(-f.y, f.z);
        Vector3f x = new Quaternionf().rotationX(-pitch).mul(r).transform(new Vector3f(1, 0, 0));
        float roll = (float) Math.toDegrees(Math.atan2(x.y, x.x));
        return new float[]{(float) Math.toDegrees(pitch), roll};
    }

    private void playFlapSoundIfDue() {
        if (wyrm.level().isClientSide()) return;
        if (++flapSoundTicker >= FLAP_SOUND_INTERVAL) {
            flapSoundTicker = 0;
            wyrm.level().playSound(null, wyrm.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP,
                    SoundSource.NEUTRAL, 0.8F, 0.88F);
        }
    }

    /** Client sync helper for remote observers watching a ridden wyrm fly. */
    public void syncFromServer(boolean airborne, boolean free, float pitch, float roll, float speed) {
        if (wyrm.getControllingPassenger() == null || !wyrm.isControlledByLocalInstance()) {
            this.prevAirspeed = (float) this.airspeed;
            this.prevFlightPitch = this.flightPitch;
            this.prevFlightRoll = this.flightRoll;
            this.airborneFlying = airborne;
            this.freeFlying = free;
            this.flightPitch = pitch;
            this.flightRoll = roll;
            this.airspeed = speed;
        }
    }
}
