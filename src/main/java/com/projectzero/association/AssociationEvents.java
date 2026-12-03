package com.projectzero.association;
import com.projectzero.ProjectZero;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid=ProjectZero.MOD_ID,bus=Mod.EventBusSubscriber.Bus.FORGE)
public final class AssociationEvents {
    private AssociationEvents(){}
    @SubscribeEvent public static void level(com.projectzero.leveling.PlayerLevelUpEvent e){AssociationService.updateLicenseRank(e.getPlayer()); AssociationRankingData.record(e.getPlayer());}
    @SubscribeEvent public static void login(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e){if(e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p) AssociationRankingData.record(p);}
    @SubscribeEvent public static void kill(net.minecraftforge.event.entity.living.LivingDeathEvent e){if(e.getSource().getEntity() instanceof net.minecraft.server.level.ServerPlayer p)QuestService.hunt(p,e.getEntity().getType());}
}
