package com.projectzero.network;

import com.projectzero.association.AssociationRules;
import com.projectzero.association.AssociationService;
import com.projectzero.association.HunterRank;
import com.projectzero.association.npc.AssociationStaffEntity;
import com.projectzero.association.npc.StaffRole;
import com.projectzero.association.shop.AssociationShopRegistry;
import com.projectzero.association.shop.ShopOffer;
import com.projectzero.association.shop.ShopStockData;
import com.projectzero.economy.WalletService;
import com.projectzero.materials.MaterialRules;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.List;

/**
 * Client to server: buy an offer or sell monster materials at an Association Appraiser NPC.
 * Server validates entity role, 6-block distance, hunter license, rank, daily stock, and Marks balance.
 */
public record TradeActionPacket(int entityId, int action, int index, int count) {
    public static final int ACTION_BUY = 0;
    public static final int ACTION_SELL_SLOT = 1;
    public static final int ACTION_SELL_ALL = 2;

    public static void encode(TradeActionPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeVarInt(msg.action);
        buf.writeVarInt(msg.index);
        buf.writeVarInt(msg.count);
    }

    public static TradeActionPacket decode(FriendlyByteBuf buf) {
        return new TradeActionPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(TradeActionPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null) {
            process(player, msg.entityId, msg.action, msg.index, msg.count);
        }
        ctx.setPacketHandled(true);
    }

    /** Server-authoritative trade execution (callable directly in tests). */
    public static boolean process(ServerPlayer player, int entityId, int action, int index, int count) {
        Entity target = player.serverLevel().getEntity(entityId);
        if (target instanceof com.projectzero.magic.tower.SpireMageEntity mage && mage.isAlive()
                && (mage.role() == com.projectzero.magic.tower.SpireRole.TAILOR
                || mage.role() == com.projectzero.magic.tower.SpireRole.ARCHIVIST)) {
            if (mage.distanceToSqr(player) > AssociationRules.TRADE_MAX_DISTANCE_SQR) return false;
            if (action != ACTION_BUY) return false;
            String shopId = com.projectzero.magic.tower.SpireShop.shopFor(mage.role());
            return handleListBuy(player, mage, shopId, com.projectzero.magic.tower.SpireShop.offers(shopId), index, count);
        }
        if (target instanceof com.projectzero.worldgen.town.TownsfolkEntity folk && folk.isAlive()
                && com.projectzero.worldgen.town.TownServices.shopFor(folk.job()) != null) {
            if (folk.distanceToSqr(player) > AssociationRules.TRADE_MAX_DISTANCE_SQR) return false;
            if (action != ACTION_BUY) return false;
            String shopId = com.projectzero.worldgen.town.TownServices.shopFor(folk.job());
            List<ShopOffer> adjusted = com.projectzero.worldgen.town.TownServices.offers(player, folk);
            boolean bought = handleListBuy(player, folk, shopId, adjusted, index, count);
            if (bought) {
                if (folk.job() == com.projectzero.worldgen.town.TownJob.TAVERNKEEP) {
                    com.projectzero.npc.anim.NpcAnimController.onTavernDrinkBought(folk);
                }
                com.projectzero.npc.mind.NpcMind.recordHelped(folk, player, 0.6F);
            }
            return bought;
        }
        if (target instanceof com.projectzero.reach.folk.ReachFolkEntity seller && seller.isAlive() && seller.role().trader() && seller.role().realm != null) {
            if (seller.distanceToSqr(player) > AssociationRules.TRADE_MAX_DISTANCE_SQR || action != ACTION_BUY) return false;
            List<ShopOffer> raw = com.projectzero.reach.folk.ReachShop.offers(seller.role().realm);
            if (index < 0 || index >= raw.size() || raw.get(index).minStanding() != null && !raw.get(index).minStanding().isMet(player)) return false;
            String people = seller.role().realm.faction;
            boolean bought = handleListBuy(player, seller, com.projectzero.reach.folk.ReachShop.id(seller.role().realm),
                    com.projectzero.standing.StandingService.adjustShopOffers(player, people, raw), index, count);
            if (bought) com.projectzero.standing.StandingService.onTrade(player, people, com.projectzero.standing.StandingRules.TRADE_BUY_GAIN);
            return bought;
        }
        if (target instanceof com.projectzero.sect.SectMemberEntity member && member.isAlive()
                && member.role() == com.projectzero.sect.SectRole.HERBALIST) {
            if (member.distanceToSqr(player) > AssociationRules.TRADE_MAX_DISTANCE_SQR) return false;
            if (action == ACTION_BUY) {
                return handleSectBuy(player, member, index, count);
            }
            return false;
        }
        if (!(target instanceof AssociationStaffEntity staff) || !staff.isAlive()
                || staff.role() != StaffRole.APPRAISER) {
            return false;
        }
        if (staff.distanceToSqr(player) > AssociationRules.TRADE_MAX_DISTANCE_SQR) {
            return false;
        }
        if (!AssociationService.hasLicense(player)) {
            return false;
        }

        if (action == ACTION_BUY) {
            return handleBuy(player, staff, index, count);
        }
        if (action == ACTION_SELL_SLOT) {
            return handleSellSlot(player, staff, index, count);
        }
        if (action == ACTION_SELL_ALL) {
            return handleSellAll(player, staff);
        }
        return false;
    }

    private static boolean handleBuy(ServerPlayer player, AssociationStaffEntity staff, int index, int requested) {
        String shopId = AssociationShopRegistry.FRONTIER_SUPPLIES;
        List<ShopOffer> offers = AssociationShopRegistry.offers(shopId);
        if (index < 0 || index >= offers.size()) return false;

        ShopOffer offer = offers.get(index);
        HunterRank rank = AssociationService.rank(player);
        if (rank.ordinal() < offer.minimumRank().ordinal()) return false;
        if (offer.minStanding() != null && !offer.minStanding().isMet(player)) return false;

        int remaining = ShopStockData.remainingFor(player, shopId, offers, index);
        if (remaining <= 0) return false;

        int qty = Math.max(1, Math.min(Math.min(requested, AssociationRules.BUY_SHIFT_COUNT), remaining));
        var band = com.projectzero.standing.StandingService.band(player, com.projectzero.standing.StandingService.FACTION_ASSOCIATION);
        long unitPrice = com.projectzero.economy.EconomyRules.adjustBuyPriceForNpc(
                com.projectzero.standing.StandingRules.buyPrice(offer.price(), band), player, staff);
        long totalCost = unitPrice * (long) qty;
        if (!WalletService.charge(player, totalCost)) {
            return false;
        }

        ShopStockData.recordPurchase(player, shopId, index, qty);
        for (int i = 0; i < qty; i++) {
            ItemStack stack = offer.createStack();
            if (!stack.isEmpty() && !player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
        player.inventoryMenu.broadcastChanges();
        com.projectzero.standing.StandingService.onTrade(player,
                com.projectzero.standing.StandingService.FACTION_ASSOCIATION,
                com.projectzero.standing.StandingRules.TRADE_BUY_GAIN);
        com.projectzero.npc.mind.NpcMind.recordHelped(staff, player, 0.6F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS, 0.55F, 1.2F);
        int[] updatedStock = ShopStockData.remaining(player, shopId, offers);
        List<ShopOffer> adjusted = com.projectzero.economy.EconomyRules.adjustShopOffersForNpc(player, staff,
                com.projectzero.standing.StandingService.adjustShopOffers(
                        player, com.projectzero.standing.StandingService.FACTION_ASSOCIATION, offers));
        ModNetwork.sendToPlayer(player, new OpenTradePacket(staff.getId(), shopId, adjusted, updatedStock));
        return true;
    }

    /** Buy from a fixed offer list (no rank gate): the Spire's tailor and archivist. */
    private static boolean handleListBuy(ServerPlayer player, Entity npc, String shopId, List<ShopOffer> offers, int index, int requested) {
        if (index < 0 || index >= offers.size()) return false;
        ShopOffer offer = offers.get(index);
        int remaining = ShopStockData.remainingFor(player, shopId, offers, index);
        if (remaining <= 0) return false;
        int qty = Math.max(1, Math.min(Math.min(requested, AssociationRules.BUY_SHIFT_COUNT), remaining));
        if (!WalletService.charge(player, offer.price() * (long) qty)) return false;
        ShopStockData.recordPurchase(player, shopId, index, qty);
        for (int i = 0; i < qty; i++) {
            ItemStack stack = offer.createStack();
            if (!stack.isEmpty() && !player.getInventory().add(stack)) player.drop(stack, false);
        }
        player.inventoryMenu.broadcastChanges();
        player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.55F, 1.2F);
        ModNetwork.sendToPlayer(player, new OpenTradePacket(npc.getId(), shopId, offers, ShopStockData.remaining(player, shopId, offers)));
        return true;
    }

    private static boolean handleSectBuy(ServerPlayer player, com.projectzero.sect.SectMemberEntity member, int index, int requested) {
        String shopId = com.projectzero.sect.SectShop.SECT_HERBS;
        List<ShopOffer> offers = com.projectzero.sect.SectShop.offers();
        if (index < 0 || index >= offers.size()) return false;

        ShopOffer offer = offers.get(index);
        if (offer.minStanding() != null && !offer.minStanding().isMet(player)) return false;
        int remaining = ShopStockData.remainingFor(player, shopId, offers, index);
        if (remaining <= 0) return false;

        int qty = Math.max(1, Math.min(Math.min(requested, AssociationRules.BUY_SHIFT_COUNT), remaining));
        var band = com.projectzero.standing.StandingService.band(player, com.projectzero.standing.StandingService.FACTION_HANGING_MIST);
        long unitPrice = com.projectzero.economy.EconomyRules.adjustBuyPriceForNpc(
                com.projectzero.standing.StandingRules.buyPrice(offer.price(), band), player, member);
        long totalCost = unitPrice * (long) qty;
        if (!WalletService.charge(player, totalCost)) {
            return false;
        }

        ShopStockData.recordPurchase(player, shopId, index, qty);
        for (int i = 0; i < qty; i++) {
            ItemStack stack = offer.createStack();
            if (!stack.isEmpty() && !player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
        player.inventoryMenu.broadcastChanges();
        com.projectzero.standing.StandingService.onTrade(player,
                com.projectzero.standing.StandingService.FACTION_HANGING_MIST,
                com.projectzero.standing.StandingRules.TRADE_BUY_GAIN);
        com.projectzero.npc.mind.NpcMind.recordHelped(member, player, 0.6F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS, 0.55F, 1.2F);
        int[] updatedStock = ShopStockData.remaining(player, shopId, offers);
        List<ShopOffer> adjusted = com.projectzero.economy.EconomyRules.adjustShopOffersForNpc(player, member,
                com.projectzero.standing.StandingService.adjustShopOffers(
                        player, com.projectzero.standing.StandingService.FACTION_HANGING_MIST, offers));
        ModNetwork.sendToPlayer(player, new OpenTradePacket(member.getId(), shopId, adjusted, updatedStock));
        return true;
    }

    private static boolean handleSellSlot(ServerPlayer player, AssociationStaffEntity staff, int slot, int count) {
        if (slot < 0 || slot >= player.getInventory().getContainerSize()) return false;
        ItemStack stack = player.getInventory().getItem(slot);
        int base = MaterialRules.sellValue(stack.getItem());
        if (base <= 0 || stack.isEmpty()) return false;

        int sold = Math.max(1, Math.min(count, stack.getCount()));
        var band = com.projectzero.standing.StandingService.band(player, com.projectzero.standing.StandingService.FACTION_ASSOCIATION);
        int unit = com.projectzero.economy.EconomyRules.adjustSellPriceForNpc(
                com.projectzero.standing.StandingRules.sellPrice(AssociationRules.sellPrice(base, AssociationService.rank(player)), band),
                player, staff);
        long total = (long) unit * sold;
        stack.shrink(sold);
        WalletService.pay(player, total);
        player.inventoryMenu.broadcastChanges();
        com.projectzero.standing.StandingService.onTrade(player,
                com.projectzero.standing.StandingService.FACTION_ASSOCIATION,
                com.projectzero.standing.StandingRules.TRADE_SELL_GAIN);
        com.projectzero.npc.mind.NpcMind.recordHelped(staff, player, 0.5F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS, 0.5F, 1.15F);
        return true;
    }

    private static boolean handleSellAll(ServerPlayer player, AssociationStaffEntity staff) {
        HunterRank rank = AssociationService.rank(player);
        var band = com.projectzero.standing.StandingService.band(player, com.projectzero.standing.StandingService.FACTION_ASSOCIATION);
        long total = 0L;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            int base = MaterialRules.sellValue(stack.getItem());
            if (base > 0 && !stack.isEmpty()) {
                int unit = com.projectzero.economy.EconomyRules.adjustSellPriceForNpc(
                        com.projectzero.standing.StandingRules.sellPrice(AssociationRules.sellPrice(base, rank), band),
                        player, staff);
                total += (long) unit * stack.getCount();
                player.getInventory().setItem(i, ItemStack.EMPTY);
            }
        }
        if (total <= 0L) return false;
        WalletService.pay(player, total);
        player.inventoryMenu.broadcastChanges();
        com.projectzero.standing.StandingService.onTrade(player,
                com.projectzero.standing.StandingService.FACTION_ASSOCIATION,
                com.projectzero.standing.StandingRules.TRADE_SELL_GAIN);
        com.projectzero.npc.mind.NpcMind.recordHelped(staff, player, 0.6F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS, 0.65F, 1.2F);
        return true;
    }
}
