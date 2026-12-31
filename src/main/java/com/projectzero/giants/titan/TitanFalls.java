package com.projectzero.giants.titan;

import com.projectzero.ProjectZero;
import com.projectzero.giants.GiantRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Falling off the titan hurts, but never kills a healthy climber: it happens far too often for that. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID)
public final class TitanFalls {
    private TitanFalls() {}

    private static final Map<UUID, Long> FELL = new HashMap<>();

    static void leaving(ServerPlayer p) {
        p.fallDistance = 0;
        FELL.put(p.getUUID(), p.level().getGameTime());
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Long at = FELL.remove(p.getUUID());
        if (at == null || p.level().getGameTime() - at > 120) return;
        event.setDistance(Math.min(event.getDistance(), 3 + p.getMaxHealth() * GiantRules.FALL_SHARE));
    }

    @SubscribeEvent
    public static void onQuit(PlayerEvent.PlayerLoggedOutEvent event) { FELL.remove(event.getEntity().getUUID()); }
}
