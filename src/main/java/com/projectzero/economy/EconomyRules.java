package com.projectzero.economy;

import com.projectzero.association.shop.ShopOffer;
import com.projectzero.npc.mind.NpcMind;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Central balance values and NPC-mind price hooks for the Marks economy (§16d, §26c). */
public final class EconomyRules {
    private EconomyRules() {}

    public static final ResourceLocation CURRENCY_ID = ResourceLocation.fromNamespaceAndPath("projectzero", "currency");
    public static final long NOTICE_CHANGE_THRESHOLD = 100L;
    public static final long LICENSE_REISSUE_FEE = 250L;

    /** Applies an NPC's Warmth + memory multiplier (±10% cap) to a buy price. */
    public static long adjustBuyPriceForNpc(long basePrice, ServerPlayer player, @Nullable Entity npc) {
        if (basePrice <= 0L || !(npc instanceof NpcMind.Holder holder)) return basePrice;
        double mult = holder.npcMind().buyPriceMultiplier(player.getUUID(), player.serverLevel().getGameTime());
        return Math.max(1L, Math.round(basePrice * mult));
    }

    /** Applies an NPC's Warmth + memory multiplier (±10% cap) to a sell price. */
    public static int adjustSellPriceForNpc(int basePrice, ServerPlayer player, @Nullable Entity npc) {
        if (basePrice <= 0 || !(npc instanceof NpcMind.Holder holder)) return basePrice;
        double mult = holder.npcMind().sellPriceMultiplier(player.getUUID(), player.serverLevel().getGameTime());
        return Math.max(1, (int) Math.round(basePrice * mult));
    }

    /** Returns a copy of {@code offers} with per-NPC Warmth/memory price adjustment (±10% max). */
    public static List<ShopOffer> adjustShopOffersForNpc(ServerPlayer player, @Nullable Entity npc, List<ShopOffer> offers) {
        if (!(npc instanceof NpcMind.Holder)) return offers;
        List<ShopOffer> out = new ArrayList<>(offers.size());
        for (ShopOffer o : offers) {
            long adj = adjustBuyPriceForNpc(o.price(), player, npc);
            out.add(new ShopOffer(o.itemId(), o.potionId(), o.count(), adj, o.stockPerDay(),
                    o.minimumRank(), o.minStanding()));
        }
        return List.copyOf(out);
    }
}
