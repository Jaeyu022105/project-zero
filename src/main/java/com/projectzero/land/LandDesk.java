package com.projectzero.land;

import com.projectzero.board.Board;
import com.projectzero.board.BoardService;
import com.projectzero.economy.WalletService;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The realtor's desk: plots, flats, what you own and who may use it. */
public final class LandDesk implements BoardService.Desk {
    private final String townId;

    public LandDesk(String townId) { this.townId = townId; }

    @Override
    public Board board(ServerPlayer player, String wanted) {
        LandData data = LandData.get(player.serverLevel());
        TownSavedData.TownRecord town = TownSavedData.get(player.serverLevel()).byId(townId);
        List<Plot> here = data.in(townId), mine = data.of(player.getUUID());
        Board.Builder b = new Board.Builder(Component.translatable("screen.projectzero.land"));
        b.subtitle(Component.translatable("land.projectzero.desk.town", town == null ? "?" : town.name()));
        b.tab("land", Component.translatable("land.projectzero.tab.land"));
        if (here.stream().anyMatch(p -> p.kind == Plot.Kind.APARTMENT)) b.tab("flats", Component.translatable("land.projectzero.tab.flats"));
        b.tab("mine", Component.translatable("land.projectzero.tab.mine"));
        b.tab("guests", Component.translatable("land.projectzero.tab.guests"));
        String tab = b.open(wanted);
        switch (tab) {
            case "land", "flats" -> {
                Plot.Kind kind = tab.equals("land") ? Plot.Kind.LAND : Plot.Kind.APARTMENT;
                here.stream().filter(p -> p.kind == kind && p.owner == null).sorted(Comparator.comparingLong(p -> p.price)).forEach(p ->
                        b.row("p" + p.id, icon(p), LandService.name(p), Component.translatable("land.projectzero.offer", p.price, way(player, p)),
                                Board.button("show", "land.projectzero.button.show", true),
                                Board.button("buy", "land.projectzero.button.buy", WalletService.canAfford(player, p.price))));
                TownLand land = data.town(townId);
                b.footer(Component.translatable(kind == Plot.Kind.LAND ? land.surveyed ? "land.projectzero.desk.hint.land" : "land.projectzero.desk.surveying"
                        : "land.projectzero.desk.hint.flat"));
            }
            case "mine" -> {
                for (Plot p : mine) {
                    b.row("p" + p.id, icon(p), LandService.name(p), Component.translatable("land.projectzero.owned", p.townName, way(player, p)),
                            Board.button("show", "land.projectzero.button.show", true),
                            new Board.Button("sell", Component.translatable("land.projectzero.button.sell", LandRules.sellBack(p.price)), true));
                }
                b.footer(Component.translatable("land.projectzero.desk.hint.mine", mine.size(), LandRules.MAX_PLOTS_OWNED));
            }
            default -> {
                Map<UUID, String> guests = data.guests(player.getUUID()), all = new LinkedHashMap<>(guests);
                for (ServerPlayer o : player.server.getPlayerList().getPlayers()) if (o != player) all.putIfAbsent(o.getUUID(), o.getGameProfile().getName());
                all.forEach((id, name) -> b.row("g" + id, new ItemStack(Items.PLAYER_HEAD), Component.literal(name),
                        Component.translatable(guests.containsKey(id) ? "land.projectzero.guest.yes" : "land.projectzero.guest.no"),
                        guests.containsKey(id) ? Board.button("bar", "land.projectzero.button.bar", true) : Board.button("welcome", "land.projectzero.button.welcome", true)));
                b.footer(Component.translatable("land.projectzero.desk.hint.guests"));
            }
        }
        return b.build();
    }

    private static ItemStack icon(Plot p) {
        return new ItemStack(p.kind == Plot.Kind.APARTMENT ? Items.OAK_DOOR : p.width() >= 28 ? Items.GRASS_BLOCK : p.width() >= 22 ? Items.MOSS_BLOCK : Items.MOSS_CARPET);
    }

    /** "120 m north-east" */
    static Component way(ServerPlayer player, Plot p) {
        double dx = p.center().getX() - player.getX(), dz = p.center().getZ() - player.getZ();
        String d = new String[]{"n", "ne", "e", "se", "s", "sw", "w", "nw"}[Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(dx, -dz)) / 45), 8)];
        return Component.translatable("land.projectzero.way", (int) Math.hypot(dx, dz), Component.translatable("direction.projectzero." + d));
    }

    @Override
    public @Nullable Component press(ServerPlayer player, String tab, String row, String button, long amount) {
        LandData data = LandData.get(player.serverLevel());
        if (row.startsWith("g")) {
            UUID id;
            try {
                id = UUID.fromString(row.substring(1));
            } catch (IllegalArgumentException e) {
                return null;
            }
            ServerPlayer guest = player.server.getPlayerList().getPlayer(id);
            if (button.equals("welcome") && guest != null) data.setGuest(player.getUUID(), id, guest.getGameProfile().getName(), true);
            else if (button.equals("bar")) data.setGuest(player.getUUID(), id, "", false);
            return null;
        }
        Plot p = row.matches("p\\d{1,9}") ? data.plot(Integer.parseInt(row.substring(1))) : null;
        if (p == null || !p.townId.equals(townId) && !player.getUUID().equals(p.owner)) return null;
        return switch (button) {
            case "show" -> {
                LandService.show(player, p);
                yield Component.translatable("land.projectzero.shown", LandService.name(p));
            }
            case "buy" -> LandService.buy(player, p);
            case "sell" -> LandService.sell(player, p);
            default -> null;
        };
    }
}
