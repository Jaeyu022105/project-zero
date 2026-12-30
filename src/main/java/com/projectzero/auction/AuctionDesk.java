package com.projectzero.auction;

import com.projectzero.auction.AuctionData.Claim;
import com.projectzero.auction.AuctionData.Lot;
import com.projectzero.board.Board;
import com.projectzero.board.BoardService;
import com.projectzero.curio.CurioDesk;
import com.projectzero.curio.CurioRules;
import com.projectzero.economy.WalletService;
import com.projectzero.registry.ModDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/** The auctioneer's desk: what is up, what is yours, what you hold, and the box with your winnings. */
public final class AuctionDesk implements BoardService.Desk {
    @Override
    public Board board(ServerPlayer p, String wanted) {
        AuctionData d = AuctionData.get(p.server);
        List<Claim> box = d.claims(p.getUUID());
        Board.Builder b = new Board.Builder(Component.translatable("screen.projectzero.auction"));
        b.subtitle(Component.translatable("auction.projectzero.sub"));
        b.tab("lots", Component.translatable("auction.projectzero.tab.lots")).tab("mine", Component.translatable("auction.projectzero.tab.mine"))
                .tab("offer", Component.translatable("auction.projectzero.tab.offer")).tab("box", Component.translatable("auction.projectzero.tab.box", box.size()));
        switch (b.open(wanted)) {
            case "lots" -> {
                d.lots.values().stream().filter(l -> !p.getUUID().equals(l.seller)).sorted(Comparator.comparingLong(l -> l.ends)).forEach(l -> {
                    boolean leading = p.getUUID().equals(l.bidder);
                    b.row("l" + l.id, l.stack, title(l.stack), detail(p, l), leading ? -1 : l.least(),
                            Board.button("bid", leading ? "auction.projectzero.button.leading" : "auction.projectzero.button.bid", !leading && WalletService.canAfford(p, l.least())));
                });
                b.footer(Component.translatable("auction.projectzero.hint.lots"));
            }
            case "mine" -> {
                for (Lot l : d.lots.values()) {
                    if (p.getUUID().equals(l.seller)) b.row("l" + l.id, l.stack, title(l.stack), detail(p, l), Board.button("withdraw", "auction.projectzero.button.withdraw", l.bid == 0));
                    else if (p.getUUID().equals(l.bidder)) b.row("l" + l.id, l.stack, title(l.stack), detail(p, l));
                }
                b.footer(Component.translatable("auction.projectzero.hint.mine"));
            }
            case "offer" -> {
                ItemStack held = p.getMainHandItem();
                if (!held.isEmpty()) {
                    long value = CurioRules.value(held);
                    b.row("held", held, title(held), Component.translatable(value > 0 ? "auction.projectzero.worth" : "auction.projectzero.worth_unknown", value),
                            Math.max(10, value / 2), Board.button("list", "auction.projectzero.button.list", true));
                }
                b.footer(Component.translatable("auction.projectzero.hint.offer", (int) Math.round(AuctionRules.FEE * 100), AuctionRules.MAX_LISTINGS));
            }
            default -> {
                for (int i = 0; i < box.size(); i++) {
                    Claim c = box.get(i);
                    b.row("b" + i, c.stack().isEmpty() ? new ItemStack(Items.GOLD_NUGGET) : c.stack(),
                            c.stack().isEmpty() ? Component.translatable("auction.projectzero.marks", c.marks()) : title(c.stack()),
                            Component.translatable(c.why()), Board.button("collect", "auction.projectzero.button.collect", true));
                }
                b.footer(Component.translatable("auction.projectzero.hint.box"));
            }
        }
        return b.build();
    }

    private static Component title(ItemStack s) {
        Component name = s.getCount() > 1 ? Component.translatable("auction.projectzero.stack", s.getCount(), s.getHoverName()) : s.getHoverName();
        return s.has(ModDataComponents.ACCESSORY_DATA.get()) ? Component.translatable("auction.projectzero.rolled", name, CurioDesk.describe(s)) : name;
    }

    private static Component detail(ServerPlayer p, Lot l) {
        long left = Math.max(0, l.ends - AuctionService.now(p.server)) / 20;
        Component time = left >= 60 ? Component.translatable("auction.projectzero.minutes", (left + 59) / 60) : Component.translatable("auction.projectzero.seconds", left);
        if (l.bid == 0) return Component.translatable("auction.projectzero.detail.none", l.start, time);
        return Component.translatable(p.getUUID().equals(l.bidder) ? "auction.projectzero.detail.yours" : "auction.projectzero.detail.bid", l.bid, l.bidderName, time);
    }

    @Override
    public @Nullable Component press(ServerPlayer p, String tab, String row, String button, long amount) {
        if (button.equals("list") && row.equals("held")) return AuctionService.list(p, amount);
        if (!row.matches("[lb]\\d{1,9}")) return null;
        int id = Integer.parseInt(row.substring(1));
        return switch (button) {
            case "bid" -> AuctionService.bid(p, id, amount);
            case "withdraw" -> AuctionService.withdraw(p, id);
            case "collect" -> row.charAt(0) == 'b' ? AuctionService.collect(p, id) : null;
            default -> null;
        };
    }
}
