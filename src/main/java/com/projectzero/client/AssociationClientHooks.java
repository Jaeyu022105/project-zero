package com.projectzero.client;

import com.projectzero.association.shop.ShopOffer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.util.List;

public final class AssociationClientHooks {
    private AssociationClientHooks() {}

    public static void open(BlockPos pos) {
        Minecraft.getInstance().setScreen(new AssociationScreen(pos));
    }

    public static void openRanking(List<com.projectzero.network.OpenRankingPacket.Row> top,
                                   com.projectzero.network.OpenRankingPacket.Row self, int total,
                                   List<com.projectzero.network.OpenRankingPacket.GuildRow> topGuilds,
                                   int totalGuilds) {
        com.projectzero.client.menu.FloatingPanel.show(new RankingScreen(top, self, total, topGuilds, totalGuilds), RankingScreen.W, RankingScreen.H);
    }

    public static void openTrade(int entityId, String shopId, List<ShopOffer> offers, int[] stock) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof TradeScreen current && current.entityId() == entityId) {
            current.updateOffers(offers, stock);
        } else {
            mc.setScreen(new TradeScreen(entityId, shopId, offers, stock));
        }
    }

    public static void objective(String line, BlockPos pos, String questId, int progress, int count) {
        ClientAssociationCache.setActiveQuest(questId, progress, count);
        MinimapOverlay.setObjective(line.isEmpty() ? null : net.minecraft.network.chat.Component.literal(line), pos);
    }
}
