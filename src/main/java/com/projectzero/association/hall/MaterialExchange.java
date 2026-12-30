package com.projectzero.association.hall;

import com.projectzero.association.AssociationRules;
import com.projectzero.association.HunterRank;
import com.projectzero.materials.MaterialRules;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * What the exchange counter of a bigger hall pays. Both sides work it out from the shop id and the day, so the
 * trade window always shows the price the server will pay.
 */
public final class MaterialExchange {
    private MaterialExchange() {}

    public static final String SHOP = "material_exchange_";
    public static final String STORE = "hunter_store_";

    public static boolean is(String shopId) {
        return shopId.startsWith(SHOP);
    }

    /** Shops with a SELL side: the appraiser and the exchange. */
    public static boolean buysMaterials(String shopId) {
        return is(shopId) || shopId.equals(com.projectzero.association.shop.AssociationShopRegistry.FRONTIER_SUPPLIES);
    }

    public static int hallTier(String shopId) {
        char c = shopId.charAt(shopId.length() - 1);
        return Character.isDigit(c) ? c - '0' : 1;
    }

    /** Price of one item before standing and the clerk's own mood. */
    public static int price(String shopId, Item item, HunterRank rank, Level level) {
        int base = MaterialRules.sellValue(item);
        if (base <= 0) return 0;
        int price = AssociationRules.sellPrice(base, rank);
        if (!is(shopId)) return price;
        double times = HallRules.exchangeBonus(hallTier(shopId));
        if (demand(hallTier(shopId), level).contains(item)) times *= HallRules.DEMAND_BONUS;
        return Math.max(price, (int) Math.round(price * times));
    }

    /** The materials halls of this size are short of today. */
    public static List<Item> demand(int hallTier, Level level) {
        List<Item> pool = new ArrayList<>(MaterialRules.tradeGoods(HallRules.DEMAND_MAX_VALUE));
        Random rnd = new Random((level.getDayTime() / 24000L) * 7919L + hallTier * 104729L);
        List<Item> out = new ArrayList<>();
        while (out.size() < HallRules.DEMAND_COUNT && !pool.isEmpty()) {
            out.add(pool.remove(rnd.nextInt(pool.size())));
        }
        return out;
    }
}
