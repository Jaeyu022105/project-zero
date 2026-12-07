package com.projectzero.client.mount;

import com.projectzero.ProjectZero;
import com.projectzero.client.ModKeyBindings;
import com.projectzero.mobs.wyvern.YoungWyvernEntity;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.WyvernAttackPacket;
import com.projectzero.network.WyvernControlPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-side riding input for a mounted {@link YoungWyvernEntity}:
 * streams jump (flap/takeoff) and sneak (brake/flare) to the entity & server,
 * routes left-click to rider bite/tail-whip, and routes the fireball key (default R) to wyvern fireball.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientWyvernInput {
    private ClientWyvernInput() {}

    private static boolean lastFlap = false;
    private static boolean lastBrake = false;
    private static int syncTicker = 0;

    /** True while the local player is the controlling rider of a saddled wyvern. */
    public static boolean isRidingWyvern() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        return player != null
                && player.getVehicle() instanceof YoungWyvernEntity wyvern
                && wyvern.getControllingPassenger() == player;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) return;
        if (!(player.getVehicle() instanceof YoungWyvernEntity wyvern) || wyvern.getControllingPassenger() != player) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        if (attackRepeat == 0) {
            attackRepeat = HOLD_ATTACK_INTERVAL;
            ModNetwork.sendToServer(new WyvernAttackPacket(WyvernAttackPacket.PRIMARY));
        }
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        boolean riding = player != null && mc.screen == null
                && player.getVehicle() instanceof YoungWyvernEntity wyvern
                && wyvern.getControllingPassenger() == player;
        while (ModKeyBindings.MOUNT_FIREBALL.consumeClick()) {
            if (riding && fireRepeat == 0) {
                fireRepeat = HOLD_FIRE_INTERVAL;
                ModNetwork.sendToServer(new WyvernAttackPacket(WyvernAttackPacket.FIREBALL));
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.isPaused()) return;
        if (!(player.getVehicle() instanceof YoungWyvernEntity wyvern) || wyvern.getControllingPassenger() != player) {
            lastFlap = false;
            lastBrake = false;
            syncTicker = 0;
            return;
        }

        boolean screenOpen = mc.screen != null;
        boolean flapHeld = !screenOpen && mc.options.keyJump.isDown();
        boolean brakeHeld = !screenOpen && mc.options.keyShift.isDown();
        // Free flight: the mouse turns the wyvern itself. Read how far the mouse turned the rider's view
        // since last tick, hand that to the wyvern, then point the rider back along the nose so the
        // game's straight-up/straight-down look limit never stops a loop.
        if (wyvern.isFreeFlying() && wasFreeFlying) {
            float dYaw = Mth.wrapDegrees(player.getYRot() - lastLookYaw);
            float dPitch = player.getXRot() - lastLookPitch;
            if (!screenOpen) wyvern.addFlightInput(dYaw, dPitch);
        }
        if (wyvern.isFreeFlying()) {
            player.setXRot(0.0F);
            player.xRotO = 0.0F;
            player.setYRot(wyvern.getYRot());
            player.yRotO = wyvern.getYRot();
            player.setYHeadRot(wyvern.getYRot());
        }
        wasFreeFlying = wyvern.isFreeFlying();
        lastLookYaw = player.getYRot();
        lastLookPitch = player.getXRot();

        boolean free = wyvern.isFreeFlying();
        float lookYaw = free ? wyvern.getYRot() : player.getYRot();
        float lookPitch = free ? wyvern.flightTiltPitch() : player.getXRot();
        float roll = free ? wyvern.flightTiltRoll() : Float.NaN;   // NaN = not in free flight

        wyvern.setLocalRiderControls(flapHeld, brakeHeld, player.getYRot(), player.getXRot());

        boolean changed = (flapHeld != lastFlap) || (brakeHeld != lastBrake);
        if (changed || ++syncTicker >= 2) {
            syncTicker = 0;
            lastFlap = flapHeld;
            lastBrake = brakeHeld;
            ModNetwork.sendToServer(new WyvernControlPacket(flapHeld, brakeHeld, lookYaw, lookPitch, roll));
        }

        // Hold to keep attacking: left click keeps biting, the fireball key keeps firing.
        if (attackRepeat > 0) attackRepeat--;
        if (fireRepeat > 0) fireRepeat--;
        if (!screenOpen && mc.options.keyAttack.isDown() && attackRepeat == 0) {
            attackRepeat = HOLD_ATTACK_INTERVAL;
            ModNetwork.sendToServer(new WyvernAttackPacket(WyvernAttackPacket.PRIMARY));
        }
        if (!screenOpen && ModKeyBindings.MOUNT_FIREBALL.isDown() && fireRepeat == 0) {
            fireRepeat = HOLD_FIRE_INTERVAL;
            ModNetwork.sendToServer(new WyvernAttackPacket(WyvernAttackPacket.FIREBALL));
        }
    }

    /** Ticks between repeated rider attacks while the button is held (the server's cooldowns still apply). */
    private static final int HOLD_ATTACK_INTERVAL = 4;
    private static final int HOLD_FIRE_INTERVAL = 4;
    private static int attackRepeat = 0;
    private static int fireRepeat = 0;
    private static boolean wasFreeFlying = false;
    private static float lastLookYaw = 0.0F;
    private static float lastLookPitch = 0.0F;
}
