package com.projectzero.curio;

import com.projectzero.board.Board;
import com.projectzero.board.BoardService;
import com.projectzero.economy.WalletService;
import com.projectzero.equipment.AccessoryData;
import com.projectzero.registry.ModDataComponents;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** The curio dealer's shelf: accessories with rolled stats, new every day, and better in bigger towns. */
public final class CurioDesk implements BoardService.Desk {
    private final String townId;

    public CurioDesk(String townId) { this.townId = townId; }

    private int tier(ServerPlayer p) {
        TownSavedData.TownRecord t = TownSavedData.get(p.serverLevel()).byId(townId);
        return t == null ? 2 : t.tier();
    }

    private static long today(ServerPlayer p) { return p.server.overworld().getDayTime() / 24000L; }

    /** The same all day for everybody. */
    private List<ItemStack> shelf(ServerPlayer p) {
        RandomSource r = RandomSource.create((p.serverLevel().getSeed() ^ townId.hashCode() * 0x9E3779B97F4A7C15L) + today(p) * 0x632BE59BD9B4E019L);
        List<ItemStack> out = new ArrayList<>();
        int tier = tier(p);
        for (int i = 0; i < CurioRules.pieces(tier); i++) out.add(CurioRules.rollPiece(r, tier));
        return out;
    }

    /** "Rank C, Rare: Strength +4, Agility +3" */
    public static Component describe(ItemStack stack) {
        AccessoryData d = stack.get(ModDataComponents.ACCESSORY_DATA.get());
        if (d == null) return Component.empty();
        MutableComponent stats = Component.empty();
        d.stats().forEach((s, v) -> {
            if (!stats.getSiblings().isEmpty()) stats.append(", ");
            stats.append(Component.translatable("stat.projectzero." + s.key())).append(" +" + v);
        });
        d.special().ifPresent(s -> stats.append(", ").append(s.formatTooltip()));
        return Component.translatable("curio.projectzero.piece", d.rank().name(), d.rarity().displayName().copy().withStyle(d.rarity().chatColor()), stats);
    }

    @Override
    public Board board(ServerPlayer player, String wanted) {
        Board.Builder b = new Board.Builder(Component.translatable("screen.projectzero.curio"));
        b.subtitle(Component.translatable("curio.projectzero.sub"));
        b.tab("rolled", Component.translatable("curio.projectzero.tab.rolled")).tab("wares", Component.translatable("curio.projectzero.tab.wares"))
                .tab("sell", Component.translatable("curio.projectzero.tab.sell"));
        switch (b.open(wanted)) {
            case "rolled" -> {
                List<ItemStack> shelf = shelf(player);
                CurioData data = CurioData.get(player.server);
                for (int i = 0; i < shelf.size(); i++) {
                    if (data.gone(townId, today(player), i)) continue;
                    ItemStack s = shelf.get(i);
                    b.row("c" + i, s, s.getHoverName(), describe(s), buy(player, CurioRules.value(s)));
                }
                b.footer(Component.translatable("curio.projectzero.hint.rolled"));
            }
            case "wares" -> {
                int tier = tier(player);
                for (int i = 0; i < CurioRules.WARES.length; i++) {
                    CurioRules.Ware w = CurioRules.WARES[i];
                    if (w.tier() <= tier) b.row("w" + i, w.stack(), w.stack().getHoverName(), Component.translatable("curio.projectzero.count", w.count()), buy(player, w.price()));
                }
                b.footer(Component.translatable("curio.projectzero.hint.wares"));
            }
            default -> {
                Inventory inv = player.getInventory();
                for (int i = 0; i < inv.items.size(); i++) {
                    ItemStack s = inv.items.get(i);
                    if (!s.has(ModDataComponents.ACCESSORY_DATA.get())) continue;
                    b.row("i" + i, s, s.getHoverName(), describe(s),
                            new Board.Button("sell", Component.translatable("curio.projectzero.button.sell", offer(s)), true));
                }
                b.footer(Component.translatable("curio.projectzero.hint.sell"));
            }
        }
        return b.build();
    }

    private static Board.Button buy(ServerPlayer p, long price) {
        return new Board.Button("buy", Component.translatable("land.projectzero.button.price", price), WalletService.canAfford(p, price));
    }

    private static long offer(ItemStack s) { return Math.max(1, (long) (CurioRules.value(s) * CurioRules.BUYS_AT)); }

    @Override
    public @Nullable Component press(ServerPlayer player, String tab, String row, String button, long amount) {
        if (!row.matches("[cwi]\\d{1,2}")) return null;
        int i = Integer.parseInt(row.substring(1));
        switch (row.charAt(0)) {
            case 'c' -> {
                List<ItemStack> shelf = shelf(player);
                CurioData data = CurioData.get(player.server);
                if (!button.equals("buy") || i >= shelf.size() || data.gone(townId, today(player), i)) return null;
                ItemStack s = shelf.get(i);
                if (!WalletService.charge(player, CurioRules.value(s))) return poor(CurioRules.value(s));
                data.sell(townId, today(player), i);
                return bought(player, s);
            }
            case 'w' -> {
                if (!button.equals("buy") || i >= CurioRules.WARES.length || CurioRules.WARES[i].tier() > tier(player)) return null;
                CurioRules.Ware w = CurioRules.WARES[i];
                if (!WalletService.charge(player, w.price())) return poor(w.price());
                return bought(player, w.stack());
            }
            default -> {
                Inventory inv = player.getInventory();
                if (!button.equals("sell") || i >= inv.items.size() || !inv.items.get(i).has(ModDataComponents.ACCESSORY_DATA.get())) return null;
                ItemStack s = inv.items.get(i);
                long paid = offer(s);
                Component name = s.getHoverName();
                inv.items.set(i, ItemStack.EMPTY);
                WalletService.pay(player, paid);
                return Component.translatable("curio.projectzero.sold", name, paid);
            }
        }
    }

    private static Component poor(long price) { return Component.translatable("land.projectzero.poor", price); }

    private static Component bought(ServerPlayer player, ItemStack s) {
        Component said = Component.translatable("curio.projectzero.bought", s.getHoverName());
        if (!player.getInventory().add(s)) player.drop(s, false);
        return said;
    }
}
