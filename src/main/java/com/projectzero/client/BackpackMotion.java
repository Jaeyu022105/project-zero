package com.projectzero.client;

import com.projectzero.ProjectZero;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/** Small landing settle impulse shared by both player skin render layers. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class BackpackMotion {
    private BackpackMotion() {}
    private static final Map<Integer, State> STATES = new HashMap<>();
    private static final class State { boolean grounded; float landing, previousFallDistance; }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        for (AbstractClientPlayer player : mc.level.players()) {
            State state = STATES.computeIfAbsent(player.getId(), id -> new State());
            boolean grounded = player.onGround();
            if (grounded && !state.grounded) state.landing = Math.min(1F, 0.35F + state.previousFallDistance * 0.08F);
            if (!grounded) state.previousFallDistance = player.fallDistance;
            else state.previousFallDistance = 0F;
            state.grounded = grounded;
            state.landing = Math.max(0F, state.landing - 0.08F);
        }
        STATES.keySet().removeIf(id -> mc.level.getEntity(id) == null);
    }

    public static float landing(int entityId) {
        State state = STATES.get(entityId);
        return state == null ? 0F : state.landing;
    }

    public static void clear() { STATES.clear(); }
}
