package com.projectzero.client.mount;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.wyvern.YoungWyvernEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Camera hook entry points while riding a flying {@link YoungWyvernEntity} (§23h).
 * Currently returns neutral values; Claude fills in chase-camera framing, FOV widening,
 * banking roll, wingtip wind streaks, and low-water downdraft splash.
 *
 * <p>TODO(claude-art): implement chase camera, FOV speed widening, camera roll, wind streaks, and water-skim splash.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class WyvernCameraHooks {
    private WyvernCameraHooks() {}

    /**
     * Additive FOV delta in degrees for the current flight {@code speed} (blocks/tick).
     * Neutral hook (returns 0.0); Claude fills in speed-based FOV widening.
     */
    public static double fov(float speed) {
        return 0.0;
    }

    /**
     * Additive camera roll in degrees for the current flight {@code bank} (degrees, +right / -left).
     * Neutral hook (returns 0.0F); Claude fills in banking roll feel.
     */
    public static float roll(float bank) {
        return 0.0F;
    }

    @SubscribeEvent
    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        YoungWyvernEntity wyvern = flyingMount();
        if (wyvern == null) return;
        float partial = (float) event.getPartialTick();
        double delta = fov(wyvern.airspeed(partial));
        if (delta != 0.0) {
            event.setFOV(event.getFOV() + delta);
        }
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        YoungWyvernEntity wyvern = flyingMount();
        if (wyvern == null) return;
        float partial = (float) event.getPartialTick();
        float r = roll(wyvern.bank(partial));
        if (r != 0.0F) {
            event.setRoll(event.getRoll() + r);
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
