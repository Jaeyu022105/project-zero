package com.projectzero.client.mount;

import com.projectzero.ProjectZero;
import com.projectzero.client.ModKeyBindings;
import com.projectzero.mobs.drake.AbstractWyrmEntity;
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
    private static byte lastSurface = WyvernControlPacket.NO_SURFACE;
    private static int syncTicker = 0;

    /** True while the local player is the controlling rider of a saddled wyvern or drake. */
    public static boolean isRidingWyvern() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return false;
        if (player.getVehicle() instanceof YoungWyvernEntity wyvern) {
            return wyvern.getControllingPassenger() == player;
        }
        if (player.getVehicle() instanceof AbstractWyrmEntity wyrm) {
            return wyrm.getControllingPassenger() == player;
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) return;
        if (!isRidingWyvern()) {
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
        boolean riding = mc.screen == null && isRidingWyvern();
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
        boolean isEmber = player.getVehicle() instanceof YoungWyvernEntity w && w.getControllingPassenger() == player;
        boolean isWyrm = player.getVehicle() instanceof AbstractWyrmEntity d && d.getControllingPassenger() == player;
        if (!isEmber && !isWyrm) {
            lastFlap = false;
            lastBrake = false;
            syncTicker = 0;
            return;
        }

        boolean screenOpen = mc.screen != null;
        boolean flapHeld = !screenOpen && mc.options.keyJump.isDown();
        boolean brakeHeld = !screenOpen && mc.options.keyShift.isDown();
        float lookYaw;
        float lookPitch;
        float roll;
        if (isEmber) {
            YoungWyvernEntity wyvern = (YoungWyvernEntity) player.getVehicle();
            boolean free = wyvern.isFreeFlying();
            lookYaw = free ? wyvern.getYRot() : player.getYRot();
            lookPitch = free ? wyvern.flightTiltPitch() : player.getXRot();
            roll = free ? wyvern.flightTiltRoll() : Float.NaN;
            wyvern.setLocalRiderControls(flapHeld, brakeHeld, player.getYRot(), player.getXRot());
        } else {
            AbstractWyrmEntity wyrm = (AbstractWyrmEntity) player.getVehicle();
            boolean free = wyrm.isFreeFlying();
            lookYaw = free ? wyrm.getYRot() : player.getYRot();
            lookPitch = free ? wyrm.flightTiltPitch() : player.getXRot();
            roll = free ? wyrm.flightTiltRoll() : Float.NaN;
            wyrm.setLocalRiderControls(flapHeld, brakeHeld, player.getYRot(), player.getXRot());
        }

        boolean changed = (flapHeld != lastFlap) || (brakeHeld != lastBrake);
        // A ridden climber's wall/ceiling grip is decided here (the client moves the mount) and told to the server.
        byte surface = WyvernControlPacket.NO_SURFACE;
        if (!isEmber) surface = ((AbstractWyrmEntity) player.getVehicle()).riderSurfaceByte();
        if (changed || ++syncTicker >= 2 || surface != lastSurface) {
            syncTicker = 0;
            lastFlap = flapHeld;
            lastBrake = brakeHeld;
            lastSurface = surface;
            ModNetwork.sendToServer(new WyvernControlPacket(flapHeld, brakeHeld, lookYaw, lookPitch, roll, surface));
        }

        // Hold to keep attacking: left click keeps biting, the fireball key keeps firing.
        if (attackRepeat > 0) attackRepeat--;
        if (fireRepeat > 0) fireRepeat--;
        if (!screenOpen && mc.options.keyAttack.isDown() && attackRepeat == 0) {
            attackRepeat = HOLD_ATTACK_INTERVAL;
            ModNetwork.sendToServer(new WyvernAttackPacket(WyvernAttackPacket.PRIMARY));
        }
        if (!screenOpen && fireKeyHeld(mc) && fireRepeat == 0) {
            fireRepeat = HOLD_FIRE_INTERVAL;
            ModNetwork.sendToServer(new WyvernAttackPacket(WyvernAttackPacket.FIREBALL));
        }
    }

    /**
     * R is shared with preset cycling, and only one of two mappings on the same key is guaranteed to see it,
     * so also read the physical key: holding it keeps the flame stream pouring (owner, 2026-12-12).
     */
    private static boolean fireKeyHeld(Minecraft mc) {
        if (ModKeyBindings.MOUNT_FIREBALL.isDown()) return true;
        com.mojang.blaze3d.platform.InputConstants.Key key = ModKeyBindings.MOUNT_FIREBALL.getKey();
        if (key.getType() != com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM
                || key.getValue() == com.mojang.blaze3d.platform.InputConstants.UNKNOWN.getValue()) {
            return false;
        }
        return com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow().getWindow(), key.getValue());
    }

    /** Ticks between repeated rider attacks while the button is held (the server's cooldowns still apply). */
    private static final int HOLD_ATTACK_INTERVAL = 4;
    private static final int HOLD_FIRE_INTERVAL = 4;
    private static int attackRepeat = 0;
    private static int fireRepeat = 0;
}
