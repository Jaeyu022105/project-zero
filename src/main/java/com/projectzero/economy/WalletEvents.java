package com.projectzero.economy;

import com.projectzero.ProjectZero;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Login, respawn, clone and dimension hooks for wallet persistence and sync. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WalletEvents {
    private WalletEvents() {}

    @SubscribeEvent public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) { WalletService.sync(player); com.projectzero.association.AssociationService.updateLicenseRank(player); com.projectzero.association.QuestService.syncObjective(player); }
    }
    @SubscribeEvent public static void onClone(PlayerEvent.Clone event) { WalletService.copy(event.getOriginal(), event.getEntity()); com.projectzero.association.AssociationService.copy(event.getOriginal(),event.getEntity()); com.projectzero.association.PlayerQuests.copy(event.getOriginal(),event.getEntity()); com.projectzero.association.shop.ShopStockData.copy(event.getOriginal(),event.getEntity()); }
    @SubscribeEvent public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) { WalletService.sync(player); com.projectzero.association.AssociationService.updateLicenseRank(player); com.projectzero.association.QuestService.syncObjective(player); }
    }
    @SubscribeEvent public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) WalletService.sync(player);
    }
    @SubscribeEvent public static void onRegisterCommands(RegisterCommandsEvent event) {
        WalletCommands.register(event.getDispatcher());
    }
}
