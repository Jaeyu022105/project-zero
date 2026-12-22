package com.projectzero.client.city;

import com.projectzero.ProjectZero;
import com.projectzero.city.BicycleEntity;
import com.projectzero.network.BicycleInputPacket;
import com.projectzero.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Sends rider throttle and steering input to the server while riding a {@link BicycleEntity} (§34h). */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class BicycleClient {
    private BicycleClient() {}

    private static float lastThrottle = 0.0F;
    private static float lastSteer = 0.0F;
    private static int sendTicker = 0;

    /** Both hands are on the handlebars: no swinging, hitting or digging while riding. */
    @SubscribeEvent
    public static void onAttack(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!event.isAttack() || player == null || !(player.getVehicle() instanceof BicycleEntity)) return;
        event.setCanceled(true);
        event.setSwingHand(false);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !(player.getVehicle() instanceof BicycleEntity bike)) {
            lastThrottle = 0.0F;
            lastSteer = 0.0F;
            sendTicker = 0;
            return;
        }
        float throttle = player.input != null ? player.input.forwardImpulse : 0.0F;
        float steer = player.input != null ? player.input.leftImpulse : 0.0F;
        bike.setRiderInput(throttle, steer);

        boolean changed = Math.abs(throttle - lastThrottle) > 0.01F || Math.abs(steer - lastSteer) > 0.01F;
        if (changed || (sendTicker++ % 2 == 0 && (Math.abs(throttle) > 0.01F || Math.abs(steer) > 0.01F))) {
            ModNetwork.CHANNEL.send(new BicycleInputPacket(throttle, steer),
                    net.minecraftforge.network.PacketDistributor.SERVER.noArg());
            lastThrottle = throttle;
            lastSteer = steer;
        }
    }
}
