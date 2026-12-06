package com.projectzero.magic.tower;

import com.projectzero.ProjectZero;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Server hooks for the Azure Spire: the trial clock, the no-death rule, and loot-free wave mobs. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SpireEvents {
    private SpireEvents() {}

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent.Post event) {
        CircleTrialService.tick(event.getServer());
    }

    /** Runs last, after wards and resistances, so it sees the hit that actually lands. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent event) {
        if (event.isCanceled() || event.getEntity().level().isClientSide()) return;
        if (CircleTrialService.onHurt(event.getEntity(), event.getAmount())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Mob m && CircleTrialService.isWaveMob(m)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onXp(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof Mob m && CircleTrialService.isWaveMob(m)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) CircleTrialService.abort(p);
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) CircleTrialService.abort(p);
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        CircleTrialService.clearAll();
        SpireCharterItem.clearPending();
    }
}
