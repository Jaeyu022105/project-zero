package com.projectzero.worldgen.town;

import com.projectzero.economy.EconomyRules;
import com.projectzero.economy.WalletService;
import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.registry.ModItems;
import com.projectzero.registry.ModMaterials;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

/**
 * Pieces an artisan makes to order from materials the hunter brings (DESIGN-DOCUMENT.md §16b): worn accessories,
 * finer ones in bigger towns.
 */
final class ArtisanOrders {
    private ArtisanOrders() {}

    static final String ORDER = "order_";

    /** {@code setting} is the stone, bone or crystal that goes with the metal. */
    private enum Order {
        COPPER_RING(1, () -> ModItems.COPPER_RING.get(), () -> Items.COPPER_INGOT, 8, () -> ModMaterials.MONSTER_CRYSTAL_E.get(), 1, 45),
        BONE_AMULET(1, () -> ModItems.BONE_AMULET.get(), () -> Items.BONE, 12, () -> ModMaterials.MONSTER_CRYSTAL_E.get(), 2, 70),
        SILVER_RING(2, () -> ModItems.SILVER_RING.get(), () -> Items.IRON_INGOT, 8, () -> ModMaterials.MONSTER_CRYSTAL_D.get(), 1, 130),
        GOLD_RING(3, () -> ModItems.GOLD_RING.get(), () -> Items.GOLD_INGOT, 8, () -> ModMaterials.MONSTER_CRYSTAL_C.get(), 1, 280),
        OBSIDIAN_EARRINGS(3, () -> ModItems.OBSIDIAN_EARRINGS.get(), () -> Items.OBSIDIAN, 4, () -> ModMaterials.MONSTER_CRYSTAL_C.get(), 2, 340);

        final int tier;
        final Supplier<Item> result, metal, setting;
        final int metalCount, settingCount;
        final long price;

        Order(int tier, Supplier<Item> result, Supplier<Item> metal, int metalCount, Supplier<Item> setting, int settingCount, long price) {
            this.tier = tier;
            this.result = result;
            this.metal = metal;
            this.metalCount = metalCount;
            this.setting = setting;
            this.settingCount = settingCount;
            this.price = price;
        }

        String id() { return name().toLowerCase(java.util.Locale.ROOT); }

        boolean has(ServerPlayer p) {
            return SmithWork.count(p, metal.get()) >= metalCount && SmithWork.count(p, setting.get()) >= settingCount;
        }
    }

    /** The orders this town's artisan takes: what the player has the materials for first, then the finest. */
    static List<DialogueOption> options(ServerPlayer player, TownsfolkEntity folk) {
        List<DialogueOption> out = new ArrayList<>();
        java.util.Arrays.stream(Order.values()).filter(o -> o.tier <= folk.townTier())
                .sorted(Comparator.comparing((Order o) -> !o.has(player)).thenComparing(o -> -o.ordinal()))
                .limit(TownServiceRules.MAX_ORDERS)
                .forEach(o -> out.add(new DialogueOption(ORDER + o.id(), Component.translatable("dialogue.projectzero.townsfolk.choice.order_one",
                        o.result.get().getDescription(), o.metalCount, o.metal.get().getDescription(), o.settingCount,
                        o.setting.get().getDescription(), cost(player, folk, o)), DialogueOption.OptionKind.ACTION)));
        return out;
    }

    static Component make(ServerPlayer player, TownsfolkEntity folk, String id) {
        for (Order o : Order.values()) {
            if (!o.id().equals(id) || o.tier > folk.townTier()) continue;
            if (!o.has(player)) {
                return Component.translatable("dialogue.projectzero.townsfolk.order.need", o.result.get().getDescription(),
                        o.metalCount, o.metal.get().getDescription(), o.settingCount, o.setting.get().getDescription());
            }
            if (!WalletService.charge(player, cost(player, folk, o))) return TownServices.poor();
            SmithWork.take(player, o.metal.get(), o.metalCount);
            SmithWork.take(player, o.setting.get(), o.settingCount);
            SmithWork.give(player, new ItemStack(o.result.get()));
            TownServices.done(player, folk, SoundEvents.UI_STONECUTTER_TAKE_RESULT);
            if (!folk.isForcedAnim()) folk.playTimedAnim(com.projectzero.npc.anim.NpcAnimId.WORK_APPRAISER_WEIGH, 40);
            return Component.translatable("dialogue.projectzero.townsfolk.order.done", o.result.get().getDescription());
        }
        return Component.translatable("dialogue.projectzero.townsfolk.order.list");
    }

    private static long cost(ServerPlayer player, TownsfolkEntity folk, Order o) {
        return EconomyRules.adjustBuyPriceForNpc(o.price, player, folk);
    }
}
