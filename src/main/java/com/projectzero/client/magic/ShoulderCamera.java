package com.projectzero.client.magic;

import com.projectzero.ProjectZero;
import com.projectzero.client.SystemUi;
import com.projectzero.config.ClientConfig;
import com.projectzero.magic.CastType;
import com.projectzero.network.CastStatePacket;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Over-the-shoulder camera for charged, channel and ritual casts (MAGIC-COMBAT-PLAN §3d): from first
 * person it eases out behind the right shoulder while the charge runs, shows a small reticle, and
 * eases back after. Only the camera moves; aim still comes from the eyes. Toggle: {@code magic.shoulderCamera}.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ShoulderCamera {
    private ShoulderCamera() {}

    private static final int EASE_TICKS = 5;
    /** Distance behind the eyes, to the right, and up, at full ease (blocks). */
    private static final float BACK = 2.1F, RIGHT = 0.6F, UP = 0.15F;

    private static float ease, easeO;
    private static boolean switched;
    private static boolean installed;
    private static Method move;
    private static boolean moveLooked;

    private static boolean wanted(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || !ClientConfig.SHOULDER_CAMERA.get()) return false;
        ClientCastCache.Cast c = ClientCastCache.get(player.getId());
        if (c == null || c.ending()) return false;
        CastType type = CastType.byId(c.castType);
        boolean heldCast = type == CastType.CHARGED || type == CastType.CHANNEL || type == CastType.RITUAL;
        return heldCast && (c.phase == CastStatePacket.PHASE_CHARGING || c.phase == CastStatePacket.PHASE_CHANNEL);
    }

    public static boolean active() {
        return switched && ease > 0F;
    }

    /** True while this camera has the view in third person on the player's behalf (they were in first person). */
    public static boolean switchedFromFirstPerson() {
        return switched;
    }

    /** The ultimate cinematic takes the camera over: drop the shoulder ease without touching the view mode. */
    public static void yieldCamera() {
        switched = false;
        ease = easeO = 0F;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        installOverlay(mc);
        if (mc.isPaused() || UltimateCamera.active()) return;
        easeO = ease;
        boolean want = wanted(mc);
        if (want && !switched && mc.options.getCameraType() == CameraType.FIRST_PERSON) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            switched = true;
        }
        if (switched && mc.options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
            // The player pressed F5 mid-charge: hand the camera back to them.
            switched = false;
            ease = easeO = 0F;
            return;
        }
        ease = Mth.clamp(ease + (want ? 1F : -1F) / EASE_TICKS, 0F, 1F);
        if (switched && !want && ease <= 0F) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            switched = false;
        }
    }

    private static float pinch, pinchO;

    /** Pressure stage: the view pinches in a little while the last charge tier is held (owner, 2026-12-06). */
    @SubscribeEvent
    public static void onPinchTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        pinchO = pinch;
        ClientCastCache.Cast c = mc.player == null ? null : ClientCastCache.get(mc.player.getId());
        boolean want = c != null && ElementFx.pressure(c);
        pinch = Mth.clamp(pinch + (want ? 0.1F : -0.25F), 0F, 1F);
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        float k = Mth.lerp((float) event.getPartialTick(), pinchO, pinch);
        if (k <= 0.001F) return;
        k = k * k * (3F - 2F * k);
        event.setFOV(event.getFOV() * (1.0 - com.projectzero.magic.MagicRules.PRESSURE_FOV_PINCH * k));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        if (switched) Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON);
        switched = false;
        ease = easeO = 0F;
    }

    /** Pull vanilla's 4-block third-person camera in to the shoulder, eased. */
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (!switched || UltimateCamera.active()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Camera camera = event.getCamera();
        float e = Mth.lerp((float) event.getPartialTick(), easeO, ease);
        e = e * e * (3F - 2F * e);
        Vec3 eye = mc.player.getEyePosition((float) event.getPartialTick());
        float dist = (float) camera.getPosition().distanceTo(eye);   // vanilla already clipped this against walls
        float back = Math.min(dist, Mth.lerp(e, 0.15F, BACK));
        float side = RIGHT * e * Math.min(1F, dist / BACK);
        moveCamera(camera, dist - back, UP * e, side);
    }

    private static void moveCamera(Camera camera, float forward, float up, float right) {
        if (!moveLooked) {
            moveLooked = true;
            try {
                move = Camera.class.getDeclaredMethod("move", float.class, float.class, float.class);
                move.setAccessible(true);
            } catch (ReflectiveOperationException | RuntimeException ex) {
                ProjectZero.LOGGER.warn("Shoulder camera: Camera.move not found; using the plain third-person camera", ex);
            }
        }
        if (move == null) return;
        try {
            // Camera.move(zoom, dy, dx): +zoom is forward, +dx is to the right.
            move.invoke(camera, forward, up, right);
        } catch (ReflectiveOperationException ex) {
            move = null;
        }
    }

    // ---- reticle ----

    private static void installOverlay(Minecraft mc) {
        if (installed || mc.gui == null) return;
        installed = true;
        try {
            for (Field f : Gui.class.getDeclaredFields()) {
                if (f.getType() == LayeredDraw.class) {
                    f.setAccessible(true);
                    ((LayeredDraw) f.get(mc.gui)).add(ShoulderCamera::render);
                    return;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException ex) {
            ProjectZero.LOGGER.warn("Shoulder camera: could not attach the reticle", ex);
        }
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        if (!active() || Minecraft.getInstance().options.hideGui || SpellWheel.isOpen()) return;
        int x = g.guiWidth() / 2, y = g.guiHeight() / 2;
        int a = (int) (0xC0 * ease);
        int c = SystemUi.alpha(0xFF7FE8FF, a);
        g.fill(x - 4, y, x - 1, y + 1, c);
        g.fill(x + 2, y, x + 5, y + 1, c);
        g.fill(x, y - 4, x + 1, y - 1, c);
        g.fill(x, y + 2, x + 1, y + 5, c);
        g.fill(x, y, x + 1, y + 1, SystemUi.alpha(0xFFFFFFFF, a));
    }
}
