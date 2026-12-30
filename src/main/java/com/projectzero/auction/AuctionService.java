package com.projectzero.auction;

import com.projectzero.ProjectZero;
import com.projectzero.auction.AuctionData.Claim;
import com.projectzero.auction.AuctionData.Lot;
import com.projectzero.curio.CurioRules;
import com.projectzero.economy.WalletService;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.UUID;

/**
 * The auction (DESIGN-DOCUMENT §16d). All halls sell the same lots. A bid is paid at once and handed back when
 * somebody goes higher, so a winner can always pay; whoever is away finds their Marks or goods at the desk.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AuctionService {
    private AuctionService() {}

    private static final String[] FOLK = {"a merchant", "a retired hunter", "a collector", "a guild's buyer", "a noble's steward", "a ship's captain"};

    static long now(MinecraftServer s) { return s.overworld().getGameTime(); }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent.Post event) {
        MinecraftServer s = event.getServer();
        if (s.getTickCount() % 20 != 7 || s.getPlayerList().getPlayerCount() == 0) return;
        AuctionData d = AuctionData.get(s);
        long now = now(s);
        RandomSource r = s.overworld().random;
        int house = 0;
        for (Lot l : List.copyOf(d.lots.values())) {
            if (l.ends <= now) {
                close(s, d, l);
                continue;
            }
            if (l.seller == null) house++;
            boolean last = l.ends - now < AuctionRules.LAST_CALL;
            // the folk never outbid each other, or every lot would end at their limit
            if (l.least() <= l.folkLimit && (l.bid == 0 || l.bidder != null) && r.nextDouble() < (last ? AuctionRules.FOLK_LAST_CHANCE : AuctionRules.FOLK_CHANCE)) {
                raise(s, d, l, null, FOLK[r.nextInt(FOLK.length)], l.least());
            }
        }
        if (house < AuctionRules.HOUSE_LOTS) stock(s, d, r);
    }

    /** Puts one more thing of the house's own under the hammer. */
    static void stock(MinecraftServer s, AuctionData d, RandomSource r) {
        CurioRules.Ware[] rare = CurioRules.RARITIES;
        ItemStack stack = r.nextFloat() < 0.7F ? CurioRules.rollAuctionPiece(r) : rare[r.nextInt(rare.length)].stack();
        long value = CurioRules.value(stack);
        long ends = now(s) + AuctionRules.HOUSE_MIN_TICKS + r.nextInt((int) (AuctionRules.HOUSE_MAX_TICKS - AuctionRules.HOUSE_MIN_TICKS));
        Lot l = new Lot(d.takeId(), stack, null, "", Math.max(5, Math.round(value * AuctionRules.OPENS_AT / 5) * 5), ends,
                limit(r, value, AuctionRules.FOLK_LOW, AuctionRules.FOLK_HIGH));
        d.lots.put(l.id, l);
    }

    private static long limit(RandomSource r, long value, double low, double high) { return Math.round(value * (low + r.nextDouble() * (high - low))); }

    /** Puts what a player holds up for sale. */
    public static Component list(ServerPlayer p, long start) {
        AuctionData d = AuctionData.get(p.server);
        ItemStack held = p.getMainHandItem();
        if (held.isEmpty()) return Component.translatable("auction.projectzero.empty_hand");
        if (start < 1 || start > AuctionRules.MAX_BID) return Component.translatable("auction.projectzero.bad_price");
        if (d.lots.values().stream().filter(l -> p.getUUID().equals(l.seller)).count() >= AuctionRules.MAX_LISTINGS)
            return Component.translatable("auction.projectzero.too_many", AuctionRules.MAX_LISTINGS);
        ItemStack stack = held.copy();
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        Lot l = new Lot(d.takeId(), stack, p.getUUID(), p.getGameProfile().getName(), start, now(p.server) + AuctionRules.LISTING_TICKS,
                limit(p.getRandom(), CurioRules.value(stack), AuctionRules.FOLK_LISTING_LOW, AuctionRules.FOLK_LISTING_HIGH));
        d.lots.put(l.id, l);
        return Component.translatable("auction.projectzero.listed", stack.getHoverName(), start);
    }

    /** Takes a listing back, as long as nobody has bid. */
    public static Component withdraw(ServerPlayer p, int id) {
        AuctionData d = AuctionData.get(p.server);
        Lot l = d.lots.get(id);
        if (l == null || !p.getUUID().equals(l.seller)) return Component.translatable("auction.projectzero.gone");
        if (l.bid > 0) return Component.translatable("auction.projectzero.has_bids");
        d.lots.remove(id);
        d.setDirty();
        if (!p.getInventory().add(l.stack)) p.drop(l.stack, false);
        return Component.translatable("auction.projectzero.withdrawn");
    }

    public static Component bid(ServerPlayer p, int id, long amount) {
        AuctionData d = AuctionData.get(p.server);
        Lot l = d.lots.get(id);
        if (l == null || l.ends <= now(p.server)) return Component.translatable("auction.projectzero.gone");
        if (p.getUUID().equals(l.seller)) return Component.translatable("auction.projectzero.own");
        if (p.getUUID().equals(l.bidder)) return Component.translatable("auction.projectzero.leading");
        if (amount < l.least()) return Component.translatable("auction.projectzero.too_low", l.least());
        if (amount > AuctionRules.MAX_BID || !WalletService.charge(p, amount)) return Component.translatable("land.projectzero.poor", amount);
        raise(p.server, d, l, p.getUUID(), p.getGameProfile().getName(), amount);
        return Component.translatable("auction.projectzero.bid_placed", amount);
    }

    private static void raise(MinecraftServer s, AuctionData d, Lot l, UUID by, String name, long amount) {
        if (l.bidder != null) pay(s, d, l.bidder, l.bid, "auction.projectzero.why.outbid",
                Component.translatable("auction.projectzero.outbid", l.stack.getHoverName(), amount));
        l.bid = amount;
        l.bidder = by;
        l.bidderName = name;
        l.ends = Math.max(l.ends, now(s) + AuctionRules.LAST_CALL);
        d.setDirty();
    }

    /** Marks to a player: into the wallet, or into the box at the desk while they are away. */
    private static void pay(MinecraftServer s, AuctionData d, UUID who, long marks, String why, Component notice) {
        ServerPlayer p = s.getPlayerList().getPlayer(who);
        if (p == null) {
            d.claim(who, new Claim(ItemStack.EMPTY, marks, why));
            return;
        }
        WalletService.pay(p, marks);
        SystemNotices.system(p, NoticeType.ITEM, notice);
    }

    private static void close(MinecraftServer s, AuctionData d, Lot l) {
        d.lots.remove(l.id);
        d.setDirty();
        if (l.bid > 0) {
            if (l.bidder != null) hand(s, d, l.bidder, l.stack, "auction.projectzero.why.won", Component.translatable("auction.projectzero.won", l.stack.getHoverName(), l.bid));
            if (l.seller != null) {
                long gets = AuctionRules.afterFee(l.bid);
                pay(s, d, l.seller, gets, "auction.projectzero.why.sold", Component.translatable("auction.projectzero.sold", l.stack.getHoverName(), l.bidderName, gets));
            }
        } else if (l.seller != null) {
            hand(s, d, l.seller, l.stack, "auction.projectzero.why.unsold", Component.translatable("auction.projectzero.unsold", l.stack.getHoverName()));
        }
    }

    /** Goods always wait at the desk, so a thing can't be lost on the road or into a full pack. */
    private static void hand(MinecraftServer s, AuctionData d, UUID who, ItemStack stack, String why, Component notice) {
        d.claim(who, new Claim(stack, 0, why));
        ServerPlayer p = s.getPlayerList().getPlayer(who);
        if (p != null) SystemNotices.system(p, NoticeType.ITEM, notice);
    }

    /** Collects one thing from the box. */
    public static Component collect(ServerPlayer p, int i) {
        AuctionData d = AuctionData.get(p.server);
        List<Claim> all = d.claims(p.getUUID());
        if (i < 0 || i >= all.size()) return null;
        if (!all.get(i).stack().isEmpty() && p.getInventory().getFreeSlot() < 0) return Component.translatable("auction.projectzero.full");
        Claim c = d.take(p.getUUID(), i);
        if (c.marks() > 0) WalletService.pay(p, c.marks());
        if (!c.stack().isEmpty() && !p.getInventory().add(c.stack())) p.drop(c.stack(), false);
        return Component.translatable("auction.projectzero.collected");
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        int n = AuctionData.get(p.server).claims(p.getUUID()).size();
        if (n > 0) SystemNotices.system(p, NoticeType.ITEM, Component.translatable("auction.projectzero.waiting", n));
    }
}
