package com.projectzero.combat;

import com.projectzero.network.MeleeAttackPacket;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Bridges the custom strike-frame request with vanilla's immediate player attack event. */
@Mod.EventBusSubscriber(modid = "projectzero", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MeleeAttackEvents {
    private MeleeAttackEvents() {}

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        MeleeAttackPacket.cancelImmediateHit(event);
    }
}
