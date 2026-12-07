package com.projectzero.client.mount;

import com.projectzero.ProjectZero;
import com.projectzero.client.ModKeyBindings;
import com.projectzero.mobs.wyvern.YoungWyvernEntity;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.WyvernAttackPacket;
import com.projectzero.network.WyvernControlPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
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
        ModNetwork.sendToServer(new WyvernAttackPacket(WyvernAttackPacket.PRIMARY));
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        boolean riding = player != null && mc.screen == null
                && player.getVehicle() instanceof YoungWyvernEntity wyvern
                && wyvern.getControllingPassenger() == player;
        while (ModKeyBindings.MOUNT_FIREBALL.consumeClick()) {
            if (riding) {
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
        float lookYaw = player.getYRot();
        float lookPitch = player.getXRot();

        wyvern.setLocalRiderControls(flapHeld, brakeHeld, lookYaw, lookPitch);

        boolean changed = (flapHeld != lastFlap) || (brakeHeld != lastBrake);
        if (changed || ++syncTicker >= 2) {
            syncTicker = 0;
            lastFlap = flapHeld;
            lastBrake = brakeHeld;
            ModNetwork.sendToServer(new WyvernControlPacket(flapHeld, brakeHeld, lookYaw, lookPitch));
        }
    }
}
