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
    private boolean aimInitialized = false;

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
        float p = Mth.lerp(partial, prevFlightPitch, flightPitch);
        float r = Mth.lerp(partial, prevFlightRoll, flightRoll);
        return new Quaternionf()
                .rotateX(p * Mth.DEG_TO_RAD)
                .rotateZ(r * Mth.DEG_TO_RAD);
    }

    public Vec3 riderUp(float partial) {
        Quaternionf q = new Quaternionf()
                .rotationY(-Mth.rotLerp(partial, wyrm.yBodyRotO, wyrm.yBodyRot) * Mth.DEG_TO_RAD)
                .mul(bodyTilt(partial, Mth.rotLerp(partial, wyrm.yBodyRotO, wyrm.yBodyRot)));
        Vector3f u = q.transform(new Vector3f(0.0F, 1.0F, 0.0F));
        return new Vec3(u.x, u.y, u.z);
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

    // ---- Ridden climbing (owner 2026-12-14, the cave-climbing clip in the learning set) ----
    public static final double CLIMB_SPEED = 0.20;
    public static final double CLIMB_STICK = 0.08;
    private boolean prevClimbJump = false;

    /**
     * Climber kinds (Gloomhollow, Cragback) ridden into a climbable wall take hold of it and carry the rider
     * up walls and across ceilings. W goes where the rider looks, projected onto the surface (look up a wall
     * to climb it, look along a ceiling to cross it), A/D sidestep, jump lets go with a push off the stone
     * (a flier then takes off). Corners are taken by re-probing the faces around the body each tick. The
     * client moves the mount; WyvernControlPacket tells the server which surface it holds.
     *
     * @return true if this tick was a climbing tick (the ground walk is skipped).
     */
    private boolean travelClimb(Player rider) {
        net.minecraft.world.level.Level level = wyrm.level();
        com.projectzero.mobs.drake.climb.SurfaceFrame f = wyrm.surfaceFrame();
        boolean jump = flapHeld && !prevClimbJump;
        prevClimbJump = flapHeld;
        float fwd = rider.zza, strafe = rider.xxa;
        boolean holding = f.isAttached() && f.isOnWallOrCeiling();

        if (!holding) {
            if (fwd <= 0.0F || !wyrm.horizontalCollision || flapHeld) return false;
            net.minecraft.core.Direction facing = net.minecraft.core.Direction.fromYRot(wyrm.getYRot());
            double reach = wyrm.getBbWidth() * 0.5 + 0.35;
            int rows = Math.max(1, Mth.ceil(wyrm.getBbHeight()));
            for (int dy = 0; dy < rows && !holding; dy++) {
                net.minecraft.core.BlockPos wall = net.minecraft.core.BlockPos.containing(
                        wyrm.getX() + facing.getStepX() * reach, wyrm.getY() + 0.4 + dy, wyrm.getZ() + facing.getStepZ() * reach);
                if (com.projectzero.mobs.drake.climb.SurfaceFrame.isClimbableFace(level, wall, facing.getOpposite())) {
                    f.attach(wall, facing);
                    holding = true;
                }
            }
            if (!holding) return false;
            if (!level.isClientSide()) {
                level.playSound(null, wyrm.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(),
                        SoundSource.NEUTRAL, 0.5F, 0.7F);
            }
        }

        // Let go: push off the surface. A flier's takeoff then runs from travelRidden next tick.
        if (jump) {
            Vec3 n = f.targetNormal();
            f.detach();
            wyrm.setNoGravity(false);
            wyrm.setDeltaMovement(n.x * 0.55, Math.max(0.25, n.y * 0.4 + 0.25), n.z * 0.55);
            wyrm.setMoveState(WyrmKind.MoveState.GROUND);
            return true;
        }

        // Keep a grip: the support may end (a ledge top, an outer corner) or meet another face (inner corner).
        net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(wyrm.getX(), wyrm.getY() + 0.2, wyrm.getZ());
        net.minecraft.core.Direction sup = f.supportDirection();
        if (sup == null || !com.projectzero.mobs.drake.climb.SurfaceFrame.isClimbableFace(level, at.relative(sup), sup.getOpposite())) {
            net.minecraft.core.Direction other = com.projectzero.mobs.drake.climb.SurfaceFrame.findSupportFace(level, at, sup);
            if (other == null || other == net.minecraft.core.Direction.DOWN) {
                // Over the top of the wall (or off the ceiling's edge): back onto the ground, with a little hop
                // up and over the lip when climbing.
                Vec3 n = f.targetNormal();
                f.detach();
                wyrm.setNoGravity(false);
                if (n.y > -0.5) wyrm.setDeltaMovement(-n.x * 0.25, 0.42, -n.z * 0.25);
                wyrm.setMoveState(WyrmKind.MoveState.GROUND);
                return true;
            }
            f.attach(at.relative(other), other);
        }
        // Walked into another face while climbing (wall into ceiling, wall into wall): move onto it.
        if ((wyrm.verticalCollision && !wyrm.onGround() && f.targetNormal().y > -0.5
                && com.projectzero.mobs.drake.climb.SurfaceFrame.isClimbableFace(level, at.above(), net.minecraft.core.Direction.DOWN))) {
            f.attach(at.above(), net.minecraft.core.Direction.UP);
        }
        // Reached the floor going down a wall: stand on it.
        if (wyrm.onGround() && f.targetNormal().y > -0.5 && fwd != 0.0F) {
            Vec3 look0 = rider.getLookAngle();
            if (look0.y < -0.2) {
                f.detach();
                wyrm.setNoGravity(false);
                wyrm.setMoveState(WyrmKind.MoveState.GROUND);
                return false;
            }
        }

        Vec3 n = f.targetNormal();
        Vec3 look = rider.getLookAngle();
        Vec3 dir = look.subtract(n.scale(look.dot(n)));
        if (dir.lengthSqr() < 0.02) {
            dir = n.y > -0.5 ? new Vec3(0, 1, 0).subtract(n.scale(n.y)) : Vec3.directionFromRotation(0, rider.getYRot());
        }
        dir = dir.normalize();
        Vec3 left = n.cross(dir);
        if (left.lengthSqr() > 1.0E-6) left = left.normalize();
        double speed = CLIMB_SPEED * Mth.clamp(wyrm.getScale(), 0.75, 1.35);
        Vec3 move = dir.scale(fwd * speed).add(left.scale(strafe * speed * 0.7)).subtract(n.scale(CLIMB_STICK));
        wyrm.setNoGravity(true);
        wyrm.fallDistance = 0.0F;
        wyrm.setDeltaMovement(move);
        wyrm.move(net.minecraft.world.entity.MoverType.SELF, move);

        // Point the body along the travel direction, in the frame the renderer tilts it into
        // (SurfaceFrame.surfaceTiltQuaternion): yaw is the heading before that tilt.
        if (fwd != 0.0F || strafe != 0.0F) {
            Vec3 travel = move.add(n.scale(CLIMB_STICK));
            if (fwd < 0.0F) travel = travel.scale(-1.0);
            if (travel.lengthSqr() > 1.0E-6) {
                Quaternionf tilt = f.surfaceTiltQuaternion(1.0F);
                Vector3f h = new Quaternionf(tilt).conjugate().transform(new Vector3f((float) travel.x, (float) travel.y, (float) travel.z));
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
        f.tickSmooth();
        return true;
    }

    private void travelGround(Player rider, Vec3 input) {
        if (wyrm.wyrmKind().canClimb() && travelClimb(rider)) return;
        if (wyrm.wyrmKind().canClimb() && wyrm.surfaceFrame().isAttached() && wyrm.surfaceFrame().isOnWallOrCeiling()) {
            wyrm.surfaceFrame().detach();
        }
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

        // ---- Free mouse-steered flight ----
        float targetYaw = riderLookYaw;
        float targetPitch = Mth.clamp(riderLookPitch, -70.0F, 70.0F);
        if (wyrm.level().isClientSide() && aimInitialized) {
            Vector3f f = aim.transform(new Vector3f(0.0F, 0.0F, 1.0F)).normalize();
            targetPitch = (float) Math.toDegrees(Math.asin(Mth.clamp(-f.y, -1.0F, 1.0F)));
            if (f.x * f.x + f.z * f.z > 1.0E-4F) {
                targetYaw = (float) Math.toDegrees(Math.atan2(-f.x, f.z));
            }
        }

        double speedFrac = Mth.clamp((airspeed - MIN_FLIGHT_SPEED) / (MAX_DIVE_SPEED - MIN_FLIGHT_SPEED), 0.0, 1.0);
        float maxYawRate = (float) Mth.lerp(speedFrac, STEER_YAW_RATE_DEG, STEER_YAW_RATE_DEG * 0.65F);
        float yawErr = Mth.wrapDegrees(targetYaw - wyrm.getYRot());
        float desiredYawRate = Mth.clamp(yawErr * STEER_GAIN, -maxYawRate, maxYawRate);
        yawRateSmoothed = Mth.lerp(STEER_INERTIA, yawRateSmoothed, desiredYawRate);

        float pitchErr = targetPitch - flightPitch;
        float desiredPitchRate = Mth.clamp(pitchErr * STEER_GAIN, -STEER_PITCH_RATE_DEG, STEER_PITCH_RATE_DEG);
        pitchRateSmoothed = Mth.lerp(STEER_INERTIA, pitchRateSmoothed, desiredPitchRate);

        float newYaw = wyrm.getYRot() + yawRateSmoothed;
        flightPitch = Mth.clamp(flightPitch + pitchRateSmoothed, -75.0F, 75.0F);
        float targetBank = !Float.isNaN(riderSyncedRoll) && !wyrm.level().isClientSide()
                ? riderSyncedRoll
                : Mth.clamp(yawRateSmoothed * STEER_BANK_PER_DEG, -STEER_MAX_BANK_DEG, STEER_MAX_BANK_DEG);
        flightRoll = Mth.lerp(0.20F, flightRoll, targetBank);

        wyrm.setYRot(newYaw);
        wyrm.yBodyRot = newYaw;
        wyrm.yHeadRot = newYaw;
        wyrm.setXRot(flightPitch);

        // Energy conservation: dive builds speed, climb spends speed, flapping adds lift + thrust.
        double sinPitch = Math.sin(flightPitch * Mth.DEG_TO_RAD); // + when nose down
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

        Vec3 dir = Vec3.directionFromRotation(flightPitch, newYaw);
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
