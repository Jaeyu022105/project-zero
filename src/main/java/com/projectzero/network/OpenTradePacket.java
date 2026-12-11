package com.projectzero.network;

import com.projectzero.association.HunterRank;
import com.projectzero.association.shop.ShopOffer;
import com.projectzero.client.AssociationClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

import java.util.ArrayList;
import java.util.List;

/** Server to client: opens or refreshes the Association buy/sell TradeScreen for an Appraiser NPC. */
public record OpenTradePacket(int entityId, String shopId, List<ShopOffer> offers, int[] stock) {
    public static void encode(OpenTradePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeUtf(msg.shopId, 64);
        buf.writeVarInt(msg.offers.size());
        for (int i = 0; i < msg.offers.size(); i++) {
            ShopOffer o = msg.offers.get(i);
            buf.writeResourceLocation(o.itemId());
            buf.writeBoolean(o.potionId() != null);
            if (o.potionId() != null) {
                buf.writeResourceLocation(o.potionId());
            }
            buf.writeVarInt(o.count());
            buf.writeVarLong(o.price());
            buf.writeVarInt(o.stockPerDay());
            buf.writeVarInt(o.minimumRank().ordinal());
            buf.writeBoolean(o.minStanding() != null);
            if (o.minStanding() != null) {
                buf.writeUtf(o.minStanding().factionId(), 64);
                buf.writeVarInt(o.minStanding().minBand().ordinal());
            }
            buf.writeVarInt(i < msg.stock.length ? msg.stock[i] : 0);
        }
    }

    public static OpenTradePacket decode(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        String shopId = buf.readUtf(64);
        int size = Math.min(buf.readVarInt(), 64);
        List<ShopOffer> offers = new ArrayList<>(Math.max(0, size));
        int[] stock = new int[Math.max(0, size)];
        HunterRank[] ranks = HunterRank.values();
        for (int i = 0; i < size; i++) {
            ResourceLocation itemId = buf.readResourceLocation();
            ResourceLocation potionId = buf.readBoolean() ? buf.readResourceLocation() : null;
            int count = buf.readVarInt();
            long price = buf.readVarLong();
            int stockPerDay = buf.readVarInt();
            int rankOrd = buf.readVarInt();
            HunterRank rank = rankOrd >= 0 && rankOrd < ranks.length ? ranks[rankOrd] : HunterRank.E;
            com.projectzero.standing.StandingRequirement minStanding = null;
            if (buf.readBoolean()) {
                String fId = buf.readUtf(64);
                int bOrd = buf.readVarInt();
                var bands = com.projectzero.standing.StandingBand.values();
                var b = bOrd >= 0 && bOrd < bands.length ? bands[bOrd] : com.projectzero.standing.StandingBand.NEUTRAL;
                minStanding = new com.projectzero.standing.StandingRequirement(fId, b);
            }
            offers.add(new ShopOffer(itemId, potionId, count, price, stockPerDay, rank, minStanding));
            stock[i] = buf.readVarInt();
        }
        return new OpenTradePacket(entityId, shopId, List.copyOf(offers), stock);
    }

    public static void handle(OpenTradePacket msg, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> AssociationClientHooks.openTrade(msg.entityId, msg.shopId, msg.offers, msg.stock));
        ctx.setPacketHandled(true);
    }
}
