package com.projectzero.arena;

import com.projectzero.board.Board;
import com.projectzero.board.BoardService;
import com.projectzero.combat.pvp.PvpService;
import com.projectzero.economy.WalletService;
import com.projectzero.gates.GateRank;
import com.projectzero.land.LandData;
import com.projectzero.land.TownLand;
import com.projectzero.worldgen.town.TownsfolkEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/** The arena master's desk: bouts by rank, duels with hunters who are near, and the ladder. */
public final class ArenaDesk implements BoardService.Desk {
    private static final Item[] ICONS = {Items.WOODEN_SWORD, Items.STONE_SWORD, Items.IRON_SWORD, Items.GOLDEN_SWORD, Items.DIAMOND_SWORD, Items.NETHERITE_SWORD};

    private final TownsfolkEntity master;

    public ArenaDesk(TownsfolkEntity master) { this.master = master; }

    /** The sand this master looks after. */
    private @Nullable TownLand.Arena arena() {
        if (!(master.level() instanceof ServerLevel level)) return null;
        return LandData.get(level).town(master.npcPlaces().townId()).arenas.stream()
                .min(Comparator.comparingDouble(a -> a.master().distToCenterSqr(master.position()))).orElse(null);
    }

    @Override
    public Board board(ServerPlayer p, String wanted) {
        ArenaData data = ArenaData.get(p.server);
        ArenaData.Fighter me = data.of(p);
        Board.Builder b = new Board.Builder(Component.translatable("screen.projectzero.arena"));
        b.subtitle(Component.translatable("arena.projectzero.sub", me.points, me.won, me.lost));
        b.tab("bouts", Component.translatable("arena.projectzero.tab.bouts")).tab("duels", Component.translatable("arena.projectzero.tab.duels"))
                .tab("ladder", Component.translatable("arena.projectzero.tab.ladder"));
        switch (b.open(wanted)) {
            case "bouts" -> {
                TownLand.Arena a = arena();
                boolean busy = a == null || ArenaService.busy(p.serverLevel(), a);
                GateRank open = data.open(p);
                for (GateRank r : GateRank.values()) {
                    boolean may = r.ordinal() <= open.ordinal();
                    b.row(r.name(), new ItemStack(ICONS[r.ordinal()]), Component.translatable("arena.projectzero.bout", r.name()).withStyle(r.chatColor()),
                            may ? Component.translatable("arena.projectzero.bout.prize", ArenaRules.WAVES, ArenaRules.prize(r, me.wonToday), r.minLevel(), r.maxLevel())
                                    : Component.translatable("arena.projectzero.bout.locked"),
                            new Board.Button("enter", Component.translatable("arena.projectzero.button.enter", ArenaRules.fee(r)),
                                    may && !busy && WalletService.canAfford(p, ArenaRules.fee(r))));
                }
                b.footer(Component.translatable(busy ? "arena.projectzero.busy" : "arena.projectzero.hint.bouts"));
            }
            case "duels" -> {
                for (ServerPlayer o : near(p)) b.row("d" + o.getUUID(), new ItemStack(Items.PLAYER_HEAD), o.getDisplayName(),
                        Component.translatable("arena.projectzero.sub", data.of(o).points, data.of(o).won, data.of(o).lost), Board.button("duel", "arena.projectzero.button.duel", true));
                b.footer(Component.translatable("arena.projectzero.hint.duels"));
            }
            default -> {
                List<ArenaData.Fighter> l = data.ladder();
                for (int i = 0; i < Math.min(20, l.size()); i++) {
                    ArenaData.Fighter f = l.get(i);
                    b.row("f" + i, new ItemStack(i == 0 ? Items.GOLD_INGOT : i == 1 ? Items.IRON_INGOT : i == 2 ? Items.COPPER_INGOT : Items.PAPER),
                            Component.translatable("arena.projectzero.place", i + 1, f.name), Component.translatable("arena.projectzero.sub", f.points, f.won, f.lost));
                }
                b.footer(Component.translatable("arena.projectzero.hint.ladder"));
            }
        }
        return b.build();
    }

    private static List<ServerPlayer> near(ServerPlayer p) {
        return p.serverLevel().getPlayers(o -> o != p && !o.isSpectator() && o.distanceToSqr(p) < ArenaRules.CHALLENGE_REACH * ArenaRules.CHALLENGE_REACH);
    }

    @Override
    public @Nullable Component press(ServerPlayer p, String tab, String row, String button, long amount) {
        if (button.equals("duel") && row.startsWith("d")) {
            for (ServerPlayer o : near(p)) if (row.equals("d" + o.getUUID())) {
                return PvpService.requestDuel(p, o) ? Component.translatable("duel.projectzero.sent", o.getDisplayName()) : null;
            }
            return null;
        }
        GateRank r = GateRank.byName(row);
        TownLand.Arena a = arena();
        if (!button.equals("enter") || r == null || a == null) return null;
        Component said = ArenaService.enter(p, a, r);
        if (ArenaService.fighting(p)) BoardService.close(p);
        return said;
    }
}
