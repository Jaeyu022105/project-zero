package com.projectzero.arena;

import com.projectzero.ProjectZero;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** What makes a bout a show: nobody dies, nobody helps, and the monsters leave nothing behind. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ArenaEvents {
    private ArenaEvents() {}

    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level instanceof ServerLevel level)) return;
        ArenaService.tick(level);
        ArenaService.tickCrowds(level);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        if (!event.getEntity().level().isClientSide() && !ArenaService.mayHit(event.getEntity(), event.getSource().getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && ArenaService.knockedOut(p, event.getAmount())) {
            event.setAmount(0);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity().getPersistentData().getBoolean(ArenaService.MONSTER_KEY)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onXp(LivingExperienceDropEvent event) {
        if (event.getEntity().getPersistentData().getBoolean(ArenaService.MONSTER_KEY)) event.setCanceled(true);
    }

    /** Monsters of a bout that a crash left in the world go with it. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity().getPersistentData().getBoolean(ArenaService.MONSTER_KEY)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) ArenaService.forget(p);
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) { ArenaService.stop(event.getServer()); }
}
