package com.projectzero.mobs.wyvern;

import com.projectzero.ProjectZero;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Prevents Shift-dismounting while airborne on a wyvern so Sneak acts as brake/flare and land (§23f).
 * Once grounded (and after the brief touchdown grace expires when Shift is released), Shift dismounts normally.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WyvernMountEvents {
    private WyvernMountEvents() {}

    @SubscribeEvent
    public static void onEntityMount(EntityMountEvent event) {
        if (!event.isDismounting()) return;
        if (!(event.getEntityMounting() instanceof Player player)) return;
        // The server decides; a client-side cancel left the rider seated on screen after the server let go.
        if (player.level().isClientSide()) return;
        if (event.getEntityBeingMounted() instanceof YoungWyvernEntity wyvern) {
            if (!player.isAlive() || player.isRemoved() || !wyvern.isAlive() || !wyvern.isSaddled()) return;
            if (wyvern.shouldBlockSneakDismount()) {
                event.setCanceled(true);
            }
        } else if (event.getEntityBeingMounted() instanceof com.projectzero.mobs.drake.AbstractWyrmEntity wyrm) {
            if (!player.isAlive() || player.isRemoved() || !wyrm.isAlive() || !wyrm.isSaddled()) return;
            if (wyrm.shouldBlockSneakDismount()) {
                event.setCanceled(true);
            }
        }
    }
}
