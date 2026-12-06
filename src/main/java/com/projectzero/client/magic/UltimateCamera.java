package com.projectzero.client.magic;

import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import com.projectzero.magic.MagicRules;
import com.projectzero.network.SpellFxPacket;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Method;

/**
 * Ultimate cinematic (MAGIC-COMBAT-PLAN §9g): when you cast an ultimate, the camera eases up and back
 * until the whole spell is in frame (sky circle and ground), holds while it plays, then eases back to
 * you. 2-4 s by the spell's size; no slow motion, and you keep control of your character the whole
 * time (the camera only looks). Client option {@code magic.ultimateCinematic}: FULL, SHORT or OFF.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class UltimateCamera {
    private UltimateCamera() {}

    /** Share of the run spent pulling out, and easing back in at the end. */
    private static final float OUT = 0.3F, BACK = 0.25F;

    private static boolean running;
    private static int age, total;
    private static Vec3 focus = Vec3.ZERO;
    private static float radius;
    private static CameraType restore = CameraType.FIRST_PERSON;
    private static Method setPosition;
    private static boolean looked;

    public static boolean active() {
        return running;
    }

    /** A cinematic packet for this client (only the caster gets one). */
    public static void start(SpellFxPacket m) {
        Minecraft mc = Minecraft.getInstance();
        ClientConfig.CinematicLength len = ClientConfig.ULTIMATE_CINEMATIC.get();
        if (mc.player == null || len == ClientConfig.CinematicLength.OFF) return;
        if (!running) {
            restore = ShoulderCamera.switchedFromFirstPerson() ? CameraType.FIRST_PERSON : mc.options.getCameraType();
            ShoulderCamera.yieldCamera();
        }
        total = Math.max(1, len == ClientConfig.CinematicLength.SHORT ? Math.min(m.ticks(), MagicRules.CINEMATIC_SHORT_TICKS) : m.ticks());
        focus = new Vec3(m.x0(), m.y0(), m.z0());
        radius = m.width();
        age = 0;
        running = true;
        if (mc.options.getCameraType() == CameraType.FIRST_PERSON) mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
    }

    private static void stop() {
        if (!running) return;
        running = false;
        Minecraft.getInstance().options.setCameraType(restore);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!running || mc.isPaused()) return;
        if (mc.player == null || !mc.player.isAlive() || ++age >= total) stop();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        running = false;
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!running) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        float partial = (float) event.getPartialTick();
        float t = Mth.clamp((age + partial) / total, 0F, 1F);
        float e = smooth(Math.min(1F, t / OUT)) * smooth(Math.min(1F, (1F - t) / BACK));
        if (e <= 0.001F) return;

        Vec3 eye = mc.player.getEyePosition(partial);
        // Stand back from the spell on the caster's side of it, high enough to see the sky circle.
        Vec3 away = new Vec3(eye.x - focus.x, 0, eye.z - focus.z);
        if (away.lengthSqr() < 4.0) {
            Vec3 look = mc.player.getLookAngle();
            away = new Vec3(-look.x, 0, -look.z);
        }
        away = away.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : away.normalize();
        // The widest ultimates (Skyfall at high level, Winter's Verdict, Dawnbreak) pull out 60-80 blocks.
        double dist = Mth.clamp(radius * MagicRules.CINEMATIC_DISTANCE_PER_RADIUS + 6.0,
                MagicRules.CINEMATIC_MIN_DISTANCE, MagicRules.CINEMATIC_MAX_DISTANCE);
        Vec3 shot = focus.add(away.scale(dist)).add(0, dist * 0.55 + 4.0, 0);
        Vec3 target = focus.add(0, Math.min(MagicRules.ULT_SKY_HEIGHT * 0.4, 4.0 + radius * 0.3), 0);
        // Never through a hill or a ceiling: stop short of the first block on the way out from the eyes.
        HitResult hit = mc.level.clip(new ClipContext(eye, shot, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
        if (hit.getType() != HitResult.Type.MISS) {
            Vec3 h = hit.getLocation();
            shot = h.add(eye.subtract(h).normalize().scale(0.4));
        }

        Camera camera = event.getCamera();
        Vec3 pos = camera.getPosition().lerp(shot, e);
        Vec3 d = target.subtract(pos);
        double horiz = Math.sqrt(d.x * d.x + d.z * d.z);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.max(1.0E-3, horiz)));
        event.setYaw(Mth.rotLerp(e, event.getYaw(), yaw));
        event.setPitch(Mth.lerp(e, event.getPitch(), pitch));
        setPosition(camera, pos);
    }

    private static float smooth(float x) {
        x = Mth.clamp(x, 0F, 1F);
        return x * x * (3F - 2F * x);
    }

    private static void setPosition(Camera camera, Vec3 pos) {
        if (!looked) {
            looked = true;
            try {
                setPosition = Camera.class.getDeclaredMethod("setPosition", Vec3.class);
                setPosition.setAccessible(true);
            } catch (ReflectiveOperationException | RuntimeException ex) {
                ProjectZero.LOGGER.warn("Ultimate camera: Camera.setPosition not found; the cinematic only turns the view", ex);
            }
        }
        if (setPosition == null) return;
        try {
            setPosition.invoke(camera, pos);
        } catch (ReflectiveOperationException ex) {
            setPosition = null;
        }
    }
}
