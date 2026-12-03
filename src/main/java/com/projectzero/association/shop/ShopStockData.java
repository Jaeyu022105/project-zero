package com.projectzero.association.shop;

import com.projectzero.ProjectZero;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/**
 * Per-player, per-Minecraft-day shop stock tracking stored under {@code projectzero:shop_stock}.
 * Stock resets automatically when the Overworld/current level day counter advances.
 */
public final class ShopStockData {
    private ShopStockData() {}

    public static final String DATA_KEY = ProjectZero.MOD_ID + ":shop_stock";

    public static int[] remaining(ServerPlayer player, String shopId, List<ShopOffer> offers) {
        long day = currentDay(player);
        CompoundTag shop = shopTag(player, shopId, day);
        int[] out = new int[offers.size()];
        for (int i = 0; i < offers.size(); i++) {
            int bought = shop.getInt("b" + i);
            out[i] = Math.max(0, offers.get(i).stockPerDay() - bought);
        }
        return out;
    }

    public static int remainingFor(ServerPlayer player, String shopId, List<ShopOffer> offers, int index) {
        if (index < 0 || index >= offers.size()) return 0;
        long day = currentDay(player);
        CompoundTag shop = shopTag(player, shopId, day);
        int bought = shop.getInt("b" + index);
        return Math.max(0, offers.get(index).stockPerDay() - bought);
    }

    public static void recordPurchase(ServerPlayer player, String shopId, int index, int quantity) {
        if (quantity <= 0) return;
        long day = currentDay(player);
        CompoundTag root = player.getPersistentData().getCompound(DATA_KEY);
        CompoundTag shop = root.getCompound(shopId);
        if (!shop.contains("day") || shop.getLong("day") != day) {
            shop = new CompoundTag();
            shop.putLong("day", day);
        }
        shop.putInt("b" + index, shop.getInt("b" + index) + quantity);
        root.put(shopId, shop);
        player.getPersistentData().put(DATA_KEY, root);
    }

    public static void copy(Player from, Player to) {
        if (from.getPersistentData().contains(DATA_KEY)) {
            to.getPersistentData().put(DATA_KEY, from.getPersistentData().getCompound(DATA_KEY).copy());
        }
    }

    private static long currentDay(ServerPlayer player) {
        return player.server.overworld().getDayTime() / 24000L;
    }

    private static CompoundTag shopTag(ServerPlayer player, String shopId, long day) {
        CompoundTag root = player.getPersistentData().getCompound(DATA_KEY);
        CompoundTag shop = root.getCompound(shopId);
        if (!shop.contains("day") || shop.getLong("day") != day) {
            return new CompoundTag();
        }
        return shop;
    }
}
