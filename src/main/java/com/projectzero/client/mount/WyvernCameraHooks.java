package com.projectzero.client.mount;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.wyvern.WyvernRidingRules;
import com.projectzero.mobs.drake.AbstractWyrmEntity;
import com.projectzero.mobs.drake.WyrmRiding;
import com.projectzero.mobs.wyvern.YoungWyvernEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * Riding camera for a {@link YoungWyvernEntity} (§23f, §23h).
 *
 * <ul>
 *   <li>First or third person: F5 picks the view as usual. The view you ride in is remembered, so
 *       mounting a wyvern switches to it (third person the first time) and dismounting puts back the
 *       view you had on foot.</li>
 *   <li>Third person is a chase camera: it sits further back as the wyvern grows and speeds up,
 *       eases in and out, looks over the wyvern's back, and never clips into walls.</li>
 *   <li>The scroll wheel moves the third-person camera closer or further while riding.</li>
 *   <li>Flight widens the field of view with speed. In free flight the view takes the wyvern's whole
 *       orientation, so loops, rolls and flying on its back turn the world around you.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class WyvernCameraHooks {
    private WyvernCameraHooks() {}

    private static CameraType ridingView = CameraType.THIRD_PERSON_BACK;
    private static CameraType viewOnFoot = null;
    private static boolean wasRiding = false;
    private static double chaseDistance = -1.0;
    /** Chase distance multiplier from the scroll wheel (1 = default). */
    private static float zoom = 1.0F;
    /** 0..1: how far the camera has slid aside for the breath. */
    private static float breathSide = 0.0F;
    private static long lastBreathNanos = 0L;

    private static boolean wasFree = false;
    private static boolean wasClimb = false;
    private static long lastRollNanos = 0L;
    /** Eased A/D roll rate, {stage1, rate} in deg/s (see FlightFeel.easedRollStep). */
    private static final float[] rollEase = new float[2];
    private static long lastFrameNanos = 0L;
    private static float freeBlend = 0.0F;
    private static final org.joml.Quaternionf lastFreeAim = new org.joml.Quaternionf();
    private static float lastLookYaw = 0.0F;
    private static float lastLookPitch = 0.0F;

    private static Field positionField;
    private static Field blockPosField;
    private static boolean reflectionFailed = false;

    /** Additive FOV in degrees for the flight {@code speed} (blocks/tick): up to +14 at dive speed. */
    public static double fov(float speed) {
        return Mth.clamp((speed - 0.55F) * 9.0F, 0.0F, 14.0F);
    }

    /** Forge camera roll (+ = left) in degrees for the flight {@code bank} (degrees, +right / -left). */
    public static float roll(float bank) {
        return -bank * 0.35F;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        boolean riding = player != null && (player.getVehicle() instanceof YoungWyvernEntity
                || player.getVehicle() instanceof AbstractWyrmEntity);
        if (riding && !wasRiding) {
            viewOnFoot = mc.options.getCameraType();
            mc.options.setCameraType(ridingView);
            chaseDistance = -1.0;
        } else if (riding) {
            ridingView = mc.options.getCameraType();   // F5 while riding picks the riding view
        } else if (wasRiding && viewOnFoot != null) {
            mc.options.setCameraType(viewOnFoot);
            viewOnFoot = null;
            freeBlend = 0.0F;
            wasFree = false;
            wasClimb = false;
            lastFrameNanos = 0L;
        }
        wasRiding = riding;
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        float partial = (float) event.getPartialTick();
        float speed = 0.0F;
        if (player.getVehicle() instanceof YoungWyvernEntity wyvern
                && wyvern.getControllingPassenger() == player && wyvern.isAirborneFlying()) {
            speed = wyvern.airspeed(partial);
        } else if (player.getVehicle() instanceof AbstractWyrmEntity wyrm
                && wyrm.getControllingPassenger() == player && wyrm.isAirborneFlying()) {
            speed = wyrm.airspeed(partial);
        } else {
            return;
        }
        double delta = fov(speed);
        if (delta != 0.0) {
            event.setFOV(event.getFOV() + delta);
        }
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        if (player.getVehicle() instanceof AbstractWyrmEntity wyrm) {
            computeWyrmCameraAngles(event, mc, player, wyrm);
            return;
        }
        if (!(player.getVehicle() instanceof YoungWyvernEntity wyvern)) return;
        float partial = (float) event.getPartialTick();
        CameraType view = mc.options.getCameraType();
        boolean front = view == CameraType.THIRD_PERSON_FRONT;

        long frameNow = System.nanoTime();
        float frameDt = lastFrameNanos == 0L ? 0.016F : Math.min(0.1F, (frameNow - lastFrameNanos) / 1.0E9F);
        lastFrameNanos = frameNow;
        float blendRate = 1.0F / Math.max(0.1F, WyvernRidingRules.CAMERA_TRANSITION_SECONDS);

        boolean free = wyvern.isFreeFlying() && wyvern.getControllingPassenger() == player;
        if (free) {
            // Look to steer: the mouse turns the view every frame; the wyvern turns toward it each tick.
            if (wasFree && mc.screen == null) {
                float dYaw = Mth.wrapDegrees(player.getYRot() - lastLookYaw);
                float dPitch = player.getXRot() - lastLookPitch;
                if (dYaw != 0.0F || dPitch != 0.0F) wyvern.turnAim(dYaw, dPitch);
                // A/D roll the view (and the wyvern with it), smoothly every frame; it stays where you leave it.
                long now = System.nanoTime();
                float dt = lastRollNanos == 0L ? 0.0F : Math.min(0.1F, (now - lastRollNanos) / 1.0E9F);
                lastRollNanos = now;
                float rollIn = (mc.options.keyRight.isDown() ? 1F : 0F) - (mc.options.keyLeft.isDown() ? 1F : 0F);
                float dRoll = com.projectzero.mobs.flight.FlightFeel.easedRollStep(rollEase,
                        rollIn * WyvernRidingRules.FREE_ROLL_RATE_DEG * 20.0F, dt);
                if (dRoll != 0.0F) wyvern.turnAimRoll(dRoll);
            } else {
                lastRollNanos = 0L;
                rollEase[0] = rollEase[1] = 0.0F;
            }
            lastFreeAim.set(wyvern.aim());
            freeBlend = Math.min(1.0F, freeBlend + frameDt * blendRate);
            // Park the rider's own look on the nose so the game's straight-up/down look limit never binds.
            player.setXRot(0.0F);
            player.xRotO = 0.0F;
            player.setYRot(wyvern.getYRot());
            player.yRotO = wyvern.getYRot();
            // Over the top of a loop the heading flips 180° in one tick. Keep the rider's body, head and
            // hand sway on exactly the wyvern's heading so nothing swings round to catch up.
            player.yBodyRot = player.yHeadRot = wyvern.yBodyRot;
            player.yBodyRotO = player.yHeadRotO = wyvern.yBodyRotO;
            player.yBob = player.yBobO = player.getYRot();
            player.xBob = player.xBobO = 0.0F;
        } else {
            if (wasFree) {
                // Leaving free flight into hover/ground: align the player's look to the last free-flight view
                // so the eased camera blend ends seamlessly on the exact heading they had.
                float[] prev = aimAngles(lastFreeAim);
                float pClamped = Mth.clamp(prev[1], -80.0F, 80.0F);
                player.setYRot(prev[0]);
                player.yRotO = prev[0];
                player.setXRot(pClamped);
                player.xRotO = pClamped;
                event.setYaw(prev[0]);
                event.setPitch(pClamped);
            }
            freeBlend = Math.max(0.0F, freeBlend - frameDt * blendRate);
        }
        wasFree = free;
        lastLookYaw = player.getYRot();
        lastLookPitch = player.getXRot();

        // Build blended camera orientation quaternion across free-flight <-> hover/ground transitions.
        float smoothBlend = freeBlend * freeBlend * (3.0F - 2.0F * freeBlend);
        org.joml.Quaternionf viewQuat = null;
        if (freeBlend > 0.001F) {
            if (free && smoothBlend >= 0.999F) {
                viewQuat = new org.joml.Quaternionf(wyvern.aim());
            } else {
                org.joml.Quaternionf normalQ = new org.joml.Quaternionf()
                        .rotationY(-event.getYaw() * Mth.DEG_TO_RAD)
                        .rotateX(event.getPitch() * Mth.DEG_TO_RAD);
                org.joml.Quaternionf freeTarget = free ? wyvern.aim() : lastFreeAim;
                viewQuat = new org.joml.Quaternionf(normalQ).slerp(freeTarget, smoothBlend).normalize();
            }
        }

        if (!front) {
            if (viewQuat != null) {
                float[] angles = aimAngles(viewQuat);
                event.setYaw(angles[0]);
                event.setPitch(angles[1]);
                // Wrap-free relative bank from quaternion axes (never wraps ±180° when inverted).
                // Forge's camera roll is + = roll LEFT (rotation about the camera's +z, which points back).
                float relBank = wyvern.relativeBankDeg(partial) * 0.15F * smoothBlend;
                event.setRoll(-Mth.wrapDegrees(angles[2] + relBank));
            } else if (wyvern.isAirborneFlying()) {
                event.setRoll(event.getRoll() + roll(wyvern.bank(partial)));
            }
        }

        Camera camera = event.getCamera();
        if (view != CameraType.FIRST_PERSON) {
            // Seen from the front too: the game's own four blocks would put the camera inside the neck.
            Vec3 forward, up;
            if (viewQuat != null && !front) {
                // The view's own axes: yaw/pitch angles flip 180° straight up or down (the camera itself
                // doesn't, roll makes up for it), and an "up" rebuilt from them would throw the camera
                // to the other side of the wyvern mid-loop.
                org.joml.Vector3f f = viewQuat.transform(new org.joml.Vector3f(0, 0, 1));
                org.joml.Vector3f u = viewQuat.transform(new org.joml.Vector3f(0, 1, 0));
                forward = new Vec3(f.x, f.y, f.z);
                up = new Vec3(u.x, u.y, u.z);
            } else {
                float yr = event.getYaw() * Mth.DEG_TO_RAD;
                float pr = event.getPitch() * Mth.DEG_TO_RAD;
                forward = new Vec3(-Mth.sin(yr) * Mth.cos(pr), -Mth.sin(pr), Mth.cos(yr) * Mth.cos(pr));
                up = new Vec3(-Mth.sin(yr) * Mth.sin(pr), Mth.cos(pr), Mth.cos(yr) * Mth.sin(pr));
            }
            chase(camera, wyvern, player, forward, up, partial);
        } else if (view == CameraType.FIRST_PERSON && (wyvern.bodyTurnedByRenderer() || viewQuat != null)) {
            // On its side or back the rider's eyes are not straight above the feet; use quaternion riderUp directly.
            Vec3 eyeUp = viewQuat != null
                    ? wyvern.riderUp(partial)
                    : wyvern.riderUp(partial);
            Vec3 eye = wyvern.riderSeat(partial).add(eyeUp.scale(player.getEyeHeight() - 0.6));
            setCameraPosition(camera, eye);
        }
        if (view == CameraType.FIRST_PERSON) leanOut(camera, wyvern, event);
    }

    /** Scroll wheel while riding in third person moves the chase camera closer or further. */
    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null
                || !(mc.player.getVehicle() instanceof YoungWyvernEntity || mc.player.getVehicle() instanceof AbstractWyrmEntity)) return;
        if (mc.options.getCameraType() == CameraType.FIRST_PERSON) return;
        zoom = Mth.clamp(zoom - (float) event.getDeltaY() * 0.1F, 0.4F, 2.5F);
        event.setCanceled(true);
    }

    /** Dedicated chase &amp; free-flight camera path for mounted {@link AbstractWyrmEntity} wyverns &amp; drakes. */
    private static void computeWyrmCameraAngles(ViewportEvent.ComputeCameraAngles event, Minecraft mc,
                                                LocalPlayer player, AbstractWyrmEntity wyrm) {
        float partial = (float) event.getPartialTick();
        CameraType view = mc.options.getCameraType();
        boolean front = view == CameraType.THIRD_PERSON_FRONT;

        long frameNow = System.nanoTime();
        float frameDt = lastFrameNanos == 0L ? 0.016F : Math.min(0.1F, (frameNow - lastFrameNanos) / 1.0E9F);
        lastFrameNanos = frameNow;
        float blendRate = 1.0F / Math.max(0.1F, WyrmRiding.CAMERA_TRANSITION_SECONDS);

        boolean free = wyrm.isFreeFlying() && wyrm.getControllingPassenger() == player;
        // Climbing views like flight (owner 2026-12-14): the mouse looks around in the body's own frame and
        // the horizon turns with it up walls and over ceilings.
        boolean climb = !free && wyrm.getControllingPassenger() == player && wyrm.isRiderClimbing();
        if (climb) {
            if (wasClimb && mc.screen == null) {
                float dYaw = Mth.wrapDegrees(player.getYRot() - lastLookYaw);
                float dPitch = player.getXRot() - lastLookPitch;
                if (dYaw != 0.0F || dPitch != 0.0F) wyrm.turnClimbView(dYaw, dPitch);
            }
            org.joml.Quaternionf cv = wyrm.climbView(partial);
            lastFreeAim.set(cv);
            freeBlend = Math.min(1.0F, freeBlend + frameDt * blendRate);
            // The player's look follows the view (attacks and fire aim where the rider looks); the body sits
            // the saddle facing the mount's heading.
            float[] a = aimAngles(cv);
            float p = Mth.clamp(a[1], -89.0F, 89.0F);
            player.setYRot(a[0]);
            player.yRotO = a[0];
            player.setXRot(p);
            player.xRotO = p;
            player.yBodyRot = player.yHeadRot = wyrm.yBodyRot;
            player.yBodyRotO = player.yHeadRotO = wyrm.yBodyRotO;
        } else if (free) {
            if (wasFree && mc.screen == null) {
                float dYaw = Mth.wrapDegrees(player.getYRot() - lastLookYaw);
                float dPitch = player.getXRot() - lastLookPitch;
                if (dYaw != 0.0F || dPitch != 0.0F) wyrm.turnAim(dYaw, dPitch);
                long now = System.nanoTime();
                float dt = lastRollNanos == 0L ? 0.0F : Math.min(0.1F, (now - lastRollNanos) / 1.0E9F);
                lastRollNanos = now;
                float rollIn = (mc.options.keyRight.isDown() ? 1F : 0F) - (mc.options.keyLeft.isDown() ? 1F : 0F);
                float dRoll = com.projectzero.mobs.flight.FlightFeel.easedRollStep(rollEase,
                        rollIn * WyrmRiding.FREE_ROLL_RATE_DEG * 20.0F, dt);
                if (dRoll != 0.0F) wyrm.turnAimRoll(dRoll);
            } else {
                lastRollNanos = 0L;
                rollEase[0] = rollEase[1] = 0.0F;
            }
            lastFreeAim.set(wyrm.aim());
            freeBlend = Math.min(1.0F, freeBlend + frameDt * blendRate);
            player.setXRot(0.0F);
            player.xRotO = 0.0F;
            player.setYRot(wyrm.getYRot());
            player.yRotO = wyrm.getYRot();
            player.yBodyRot = player.yHeadRot = wyrm.yBodyRot;
            player.yBodyRotO = player.yHeadRotO = wyrm.yBodyRotO;
        } else {
            if (wasFree || wasClimb) {
                float[] prev = aimAngles(lastFreeAim);
                float pClamped = Mth.clamp(prev[1], -80.0F, 80.0F);
                player.setYRot(prev[0]);
                player.yRotO = prev[0];
                player.setXRot(pClamped);
                player.xRotO = pClamped;
                event.setYaw(prev[0]);
                event.setPitch(pClamped);
            }
            freeBlend = Math.max(0.0F, freeBlend - frameDt * blendRate);
        }
        wasFree = free;
        wasClimb = climb;
        lastLookYaw = player.getYRot();
        lastLookPitch = player.getXRot();

        float smoothBlend = freeBlend * freeBlend * (3.0F - 2.0F * freeBlend);
        org.joml.Quaternionf viewQuat = null;
        if (freeBlend > 0.001F) {
            if ((free || climb) && smoothBlend >= 0.999F) {
                viewQuat = new org.joml.Quaternionf(free ? wyrm.aim() : lastFreeAim);
            } else {
                org.joml.Quaternionf normalQ = new org.joml.Quaternionf()
                        .rotationY(-event.getYaw() * Mth.DEG_TO_RAD)
                        .rotateX(event.getPitch() * Mth.DEG_TO_RAD);
                org.joml.Quaternionf freeTarget = free ? wyrm.aim() : lastFreeAim;
                viewQuat = new org.joml.Quaternionf(normalQ).slerp(freeTarget, smoothBlend).normalize();
            }
        }

        if (!front) {
            if (viewQuat != null) {
                float[] angles = aimAngles(viewQuat);
                event.setYaw(angles[0]);
                event.setPitch(angles[1]);
                float relBank = wyrm.relativeBankDeg(partial) * 0.15F * smoothBlend;
                event.setRoll(-Mth.wrapDegrees(angles[2] + relBank));
            } else if (wyrm.isAirborneFlying()) {
                event.setRoll(event.getRoll() + roll(wyrm.bank(partial)));
            }
        }

        Camera camera = event.getCamera();
        if (view != CameraType.FIRST_PERSON) {
            // Seen from the front too: the game's own four blocks would put the camera inside the neck.
            Vec3 forward, up;
            if (viewQuat != null && !front) {
                org.joml.Vector3f f = viewQuat.transform(new org.joml.Vector3f(0, 0, 1));
                org.joml.Vector3f u = viewQuat.transform(new org.joml.Vector3f(0, 1, 0));
                forward = new Vec3(f.x, f.y, f.z);
                up = new Vec3(u.x, u.y, u.z);
            } else {
                float yr = event.getYaw() * Mth.DEG_TO_RAD;
                float pr = event.getPitch() * Mth.DEG_TO_RAD;
                forward = new Vec3(-Mth.sin(yr) * Mth.cos(pr), -Mth.sin(pr), Mth.cos(yr) * Mth.cos(pr));
                up = new Vec3(-Mth.sin(yr) * Mth.sin(pr), Mth.cos(pr), Mth.cos(yr) * Mth.sin(pr));
            }
            float v = wyrm.visualScale();
            float speed = wyrm.isAirborneFlying() ? wyrm.airspeed(partial) : 0.0F;
            double target = (2.8 + 2.8 * v) * zoom + Mth.clamp(speed, 0.0F, 2.2F) * 2.2;
            chaseDistance = chaseDistance < 0.0 ? target : Mth.lerp(0.08, chaseDistance, target);
            Vec3 centre = wyrm.riderSeat(partial).subtract(wyrm.riderUp(partial).scale(0.25 * v));
            Vec3 pivot = centre.add(up.scale(0.55 * v + 0.4)).add(breathShift(wyrm, forward, up, v));
            Vec3 want = pivot.subtract(forward.scale(chaseDistance));
            BlockHitResult hit = wyrm.level().clip(new ClipContext(pivot, want, ClipContext.Block.VISUAL,
                    ClipContext.Fluid.NONE, player));
            if (hit.getType() != HitResult.Type.MISS) {
                want = hit.getLocation().add(forward.scale(0.35));
            }
            setCameraPosition(camera, want);
        } else if (view == CameraType.FIRST_PERSON && viewQuat != null) {
            Vec3 eye = wyrm.riderSeat(partial).add(wyrm.riderUp(partial).scale(player.getEyeHeight() - 0.6));
            setCameraPosition(camera, eye);
        }
        if (view == CameraType.FIRST_PERSON) leanOut(camera, wyrm, event);
    }

    /** The rider's own eyes: leaning out past the neck, half as far as the chase camera slides. */
    private static void leanOut(Camera camera, net.minecraft.world.entity.LivingEntity mount, ViewportEvent.ComputeCameraAngles event) {
        float yr = event.getYaw() * Mth.DEG_TO_RAD, pr = event.getPitch() * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(yr) * Mth.cos(pr), -Mth.sin(pr), Mth.cos(yr) * Mth.cos(pr));
        Vec3 up = new Vec3(-Mth.sin(yr) * Mth.sin(pr), Mth.cos(pr), Mth.cos(yr) * Mth.sin(pr));
        Vec3 shift = breathShift(mount, forward, up, mount.getBbWidth() / 2.0F).scale(0.45);
        if (shift.lengthSqr() < 1.0E-6) return;
        Vec3 from = camera.getPosition();
        // never through a wall beside the saddle
        BlockHitResult hit = mount.level().clip(new ClipContext(from, from.add(shift.scale(1.3)), ClipContext.Block.VISUAL,
                ClipContext.Fluid.NONE, mount));
        if (hit.getType() != HitResult.Type.MISS) shift = hit.getLocation().subtract(from).scale(0.6);
        setCameraPosition(camera, from.add(shift));
    }

    /**
     * While the mount breathes, the chase camera slides over its right shoulder and up. From straight
     * behind, the head hides the whole stream from the one person aiming it.
     */
    private static Vec3 breathShift(Object mount, Vec3 forward, Vec3 up, float v) {
        long now = System.nanoTime();
        float dt = lastBreathNanos == 0L ? 0.0F : Math.min(0.1F, (now - lastBreathNanos) / 1.0E9F);
        lastBreathNanos = now;
        boolean breathing = mount instanceof com.projectzero.mobs.flight.BreathStream.Breather b && b.isBreathing();
        breathSide = breathing ? Math.min(1.0F, breathSide + dt / 0.45F) : Math.max(0.0F, breathSide - dt / 0.9F);
        if (breathSide <= 0.0F || Minecraft.getInstance().options.getCameraType() == CameraType.THIRD_PERSON_FRONT) return Vec3.ZERO;
        float ease = breathSide * breathSide * (3.0F - 2.0F * breathSide);
        Vec3 right = forward.cross(up).normalize();
        return right.scale(ease * (0.9 + 1.3 * v)).add(up.scale(ease * (0.35 + 0.5 * v)));
    }

    /** Chase camera: behind and above the wyvern along the view direction, eased, wall-safe. */
    private static void chase(Camera camera, YoungWyvernEntity wyvern, LocalPlayer player,
                              Vec3 forward, Vec3 up, float partial) {
        float v = wyvern.visualScale();
        float speed = wyvern.isAirborneFlying() ? wyvern.airspeed(partial) : 0.0F;
        double target = (2.6 + 2.7 * v) * zoom + Mth.clamp(speed, 0.0F, 2.2F) * 2.2;
        chaseDistance = chaseDistance < 0.0 ? target : Mth.lerp(0.08, chaseDistance, target);

        Vec3 centre = wyvern.riderSeat(partial).subtract(wyvern.riderUp(partial).scale(0.25 * v));
        // Look over the wyvern's back so it sits in the lower half of the screen.
        Vec3 pivot = centre.add(up.scale(0.55 * v + 0.4)).add(breathShift(wyvern, forward, up, v));
        Vec3 want = pivot.subtract(forward.scale(chaseDistance));

        BlockHitResult hit = wyvern.level().clip(new ClipContext(pivot, want, ClipContext.Block.VISUAL,
                ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.MISS) {
            want = hit.getLocation().add(forward.scale(0.35));
        }
        setCameraPosition(camera, want);
    }

    /** Camera yaw, pitch and roll (degrees, roll + = right) of a view orientation (+z forward, +y up). */
    private static float[] aimAngles(org.joml.Quaternionf q) {
        org.joml.Vector3f f = q.transform(new org.joml.Vector3f(0, 0, 1)).normalize();
        org.joml.Vector3f u = q.transform(new org.joml.Vector3f(0, 1, 0)).normalize();
        float pitch = (float) Math.toDegrees(Math.asin(Mth.clamp(-f.y, -1F, 1F)));
        float yaw;
        if (f.x * f.x + f.z * f.z > 1.0E-4F) {
            yaw = (float) Math.toDegrees(Math.atan2(-f.x, f.z));
        } else {
            float sign = f.y > 0 ? 1F : -1F;   // straight up/down: heading from the view's up
            yaw = (float) Math.toDegrees(Math.atan2(sign * u.x, -sign * u.z));
        }
        float yr = yaw * Mth.DEG_TO_RAD, pr = pitch * Mth.DEG_TO_RAD;
        org.joml.Vector3f u0 = new org.joml.Vector3f(-Mth.sin(yr) * Mth.sin(pr), Mth.cos(pr), Mth.cos(yr) * Mth.sin(pr));
        // Project u onto the plane perpendicular to f for exact orthogonality near steep pitches.
        org.joml.Vector3f uOrtho = new org.joml.Vector3f(u).sub(new org.joml.Vector3f(f).mul(u.dot(f)));
        if (uOrtho.lengthSquared() > 1.0E-6F) uOrtho.normalize();
        else uOrtho.set(u);
        org.joml.Vector3f c = new org.joml.Vector3f(u0).cross(uOrtho);
        float roll = (float) Math.toDegrees(Math.atan2(c.dot(f), u0.dot(uOrtho)));
        return new float[]{yaw, pitch, roll};
    }

    private static void setCameraPosition(Camera camera, Vec3 pos) {
        if (reflectionFailed) return;
        try {
            if (positionField == null) {
                for (Field f : Camera.class.getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers())) continue;
                    if (f.getType() == Vec3.class && positionField == null) {
                        f.setAccessible(true);
                        positionField = f;
                    } else if (f.getType() == BlockPos.MutableBlockPos.class && blockPosField == null) {
                        f.setAccessible(true);
                        blockPosField = f;
                    }
                }
                if (positionField == null) throw new NoSuchFieldException("Camera Vec3 position");
            }
            positionField.set(camera, pos);
            if (blockPosField != null) {
                ((BlockPos.MutableBlockPos) blockPosField.get(camera)).set(pos.x, pos.y, pos.z);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            reflectionFailed = true;
            ProjectZero.LOGGER.warn("Wyvern chase camera disabled: could not move the camera", e);
        }
    }

    private static YoungWyvernEntity flyingMount() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return null;
        if (player.getVehicle() instanceof YoungWyvernEntity wyvern
                && wyvern.getControllingPassenger() == player
                && wyvern.isAirborneFlying()) {
            return wyvern;
        }
        return null;
    }
}
