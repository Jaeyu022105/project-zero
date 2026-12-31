package com.projectzero.store;

import com.projectzero.ProjectZero;
import com.projectzero.association.AssociationService;
import com.projectzero.economy.WalletService;
import com.projectzero.gates.GateRank;
import com.projectzero.leveling.LevelingService;
import com.projectzero.materials.MaterialRules;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncStorePacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** The System's own store: open anywhere, from the status window (DESIGN-DOCUMENT.md §51c). */
public final class StoreService {
    private StoreService() {}

    public static final String KEY = ProjectZero.MOD_ID + ":system_store";

    private static long day(ServerPlayer p) { return Math.floorDiv(p.server.overworld().getDayTime(), 24000L); }

    /** What this hunter has bought today, by line. */
    private static int[] bought(ServerPlayer p, int lines) {
        CompoundTag c = p.getPersistentData().getCompound(KEY);
        int[] had = c.getLong("Day") == day(p) ? c.getIntArray("Bought") : new int[0];
        return java.util.Arrays.copyOf(had, lines);
    }

    private static List<StoreRules.Offer> offers(ServerPlayer p) {
        GateRank rank = GateRank.byName(AssociationService.rank(p).name());
        return StoreRules.offers(p.getUUID(), day(p), rank == null ? GateRank.E : rank);
    }

    private static boolean may(ServerPlayer p) { return p.isAlive() && !p.isSpectator() && StoreRules.open(LevelingService.get(p).level()); }

    /** Sends the shelves; {@code show} opens the window. */
    public static void show(ServerPlayer p, boolean show) {
        if (!may(p)) return;
        var offers = offers(p);
        int[] had = bought(p, offers.size()), left = new int[offers.size()];
        for (int i = 0; i < left.length; i++) left[i] = Math.max(0, offers.get(i).daily() - had[i]);
        ModNetwork.sendToPlayer(p, new SyncStorePacket(show, offers, left));
    }

    public static boolean buy(ServerPlayer p, int line) {
        if (!may(p)) return false;
        var offers = offers(p);
        if (line < 0 || line >= offers.size()) return false;
        int[] had = bought(p, offers.size());
        var o = offers.get(line);
        if (had[line] >= o.daily() || !WalletService.charge(p, o.price())) return false;
        had[line]++;
        CompoundTag c = new CompoundTag();
        c.putLong("Day", day(p));
        c.putIntArray("Bought", had);
        p.getPersistentData().put(KEY, c);
        ItemStack s = o.stack().copy();
        if (!p.getInventory().add(s)) p.drop(s, false);
        p.inventoryMenu.broadcastChanges();
        p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1.2F);
        show(p, false);
        return true;
    }

    /** Sells {@code count} from an inventory slot, or everything with a price for slot -1. */
    public static boolean sell(ServerPlayer p, int slot, int count) {
        if (!may(p)) return false;
        long paid = 0;
        for (int i = slot < 0 ? 0 : slot; i < (slot < 0 ? 36 : Math.min(36, slot + 1)); i++) {
            ItemStack s = p.getInventory().getItem(i);
            long each = StoreRules.sell(MaterialRules.sellValue(s.getItem()));
            if (s.isEmpty() || each <= 0) continue;
            int n = slot < 0 ? s.getCount() : Math.max(1, Math.min(count, s.getCount()));
            s.shrink(n);
            paid += each * n;
        }
        if (paid == 0) return false;
        WalletService.pay(p, paid);
        p.inventoryMenu.broadcastChanges();
        p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5F, 1.1F);
        return true;
    }
}
