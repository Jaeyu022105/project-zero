package com.projectzero.client.transit;

import com.projectzero.ProjectZero;
import com.projectzero.city.transit.ElevatorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps you standing on the elevator floor and opens its buttons. Runs after everything else in the tick has moved, so
 * you and the car go up by the same amount and the view does not shake.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ElevatorClient {
    private ElevatorClient() {}

    private static @Nullable ElevatorBlockEntity riding;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        if (me == null || mc.level == null || mc.isPaused()) return;
        ElevatorBlockEntity in = null;
        for (ElevatorBlockEntity e : ElevatorBlockEntity.clientLoaded()) {
            if (e.getLevel() != mc.level) continue;
            double floor = e.floorY(), step = e.carSpeed();
            if (e.car().inflate(0, 0.5, 0).contains(me.position())) in = e;
            if (me.isPassenger() || me.isSpectator() || me.getAbilities().flying || !e.holds(me, floor, step)) continue;
            me.setPos(me.getX(), floor, me.getZ());
            Vec3 v = me.getDeltaMovement();
            me.setDeltaMovement(v.x, Math.max(0, v.y), v.z);
            me.setOnGround(true);
            me.resetFallDistance();
            in = e;
        }
        if (in != null && in != riding && in.stops().size() > 1) {
            me.displayClientMessage(Component.translatable("message.projectzero.elevator.hint", mc.options.keyUse.getTranslatedKeyMessage()), true);
        }
        riding = in;
    }

    /** Anywhere inside the car, the use key brings up the floor buttons. */
    @SubscribeEvent
    public static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || riding == null || riding.isRemoved() || riding.stops().size() < 2) return;
        event.setCanceled(true);
        event.setSwingHand(event.getHand() == InteractionHand.MAIN_HAND);
        Minecraft.getInstance().setScreen(new ElevatorScreen(riding));
    }
}
