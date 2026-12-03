package com.projectzero.economy;

import com.projectzero.ProjectZero;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncWalletPacket;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Server API for reading and changing the persistent Marks balance. */
public final class WalletService {
    private WalletService() {}
    public static final String DATA_KEY = ProjectZero.MOD_ID + ":wallet";

    /** Returns the current balance. */
    public static long balance(Player player) { return wallet(player).balance(); }

    /** Returns whether the player currently has enough Marks. */
    public static boolean canAfford(Player player, long amount) { return amount >= 0L && balance(player) >= amount; }

    /** Removes Marks if the server-side balance covers the amount. */
    public static boolean charge(ServerPlayer player, long amount) {
        if (amount < 0L) return false;
        PlayerWallet wallet = wallet(player);
        if (wallet.balance() < amount) return false;
        wallet.set(wallet.balance() - amount);
        store(player, wallet, -amount);
        return true;
    }

    /** Pays Marks to the player from a server-authorized reward or sale. */
    public static void pay(ServerPlayer player, long amount) {
        if (amount <= 0L) return;
        PlayerWallet wallet = wallet(player);
        long before = wallet.balance();
        wallet.add(amount);
        store(player, wallet, wallet.balance() - before);
    }

    /** Sets the balance to an exact non-negative amount. */
    public static void set(ServerPlayer player, long amount) {
        if (amount < 0L) return;
        PlayerWallet wallet = wallet(player);
        long change = amount - wallet.balance();
        wallet.set(amount);
        store(player, wallet, change);
    }

    public static void sync(ServerPlayer player) { ModNetwork.sendToPlayer(player, new SyncWalletPacket(balance(player))); }

    public static void copy(Player from, Player to) {
        to.getPersistentData().put(DATA_KEY, from.getPersistentData().getCompound(DATA_KEY).copy());
    }

    private static PlayerWallet wallet(Player player) { return PlayerWallet.load(player.getPersistentData().getCompound(DATA_KEY)); }

    private static void store(ServerPlayer player, PlayerWallet wallet, long change) {
        player.getPersistentData().put(DATA_KEY, wallet.save());
        sync(player);
        long magnitude = change == Long.MIN_VALUE ? Long.MAX_VALUE : Math.abs(change);
        if (magnitude > EconomyRules.NOTICE_CHANGE_THRESHOLD) {
            String sign = change >= 0L ? "+" : "-";
            long shown = change == Long.MIN_VALUE ? Long.MAX_VALUE : Math.abs(change);
            Component amount = Component.literal(sign + shown + " ")
                    .append(Component.translatable("currency.projectzero.name"));
            SystemNotices.send(player, NoticeType.ITEM, amount, amount);
        }
    }
}
