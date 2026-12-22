package com.projectzero.city;

import com.projectzero.economy.WalletService;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.OpenVendingPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

/** Server-owned vending menus and purchases. */
public final class VendingService {
    private VendingService() {}

    public static void open(ServerPlayer player, BlockPos pos) {
        if (!isMachine(player, pos) || player.distanceToSqr(Vec3.atCenterOf(pos)) > 36.0) return;
        ModNetwork.sendToPlayer(player, OpenVendingPacket.of(pos, VendingCatalog.at(pos)));
    }

    /** Validates block, reach, assortment, inventory space and balance before taking Marks. */
    public static boolean buy(ServerPlayer player, BlockPos pos, int index) {
        if (!isMachine(player, pos) || player.distanceToSqr(Vec3.atCenterOf(pos)) > 36.0) {
            message(player, "system.projectzero.vending.too_far");
            return false;
        }
        var offers = VendingCatalog.at(pos);
        if (index < 0 || index >= offers.size()) return false;
        VendingOffer offer = offers.get(index);
        var stack = offer.stack();
        if (stack.isEmpty() || !hasRoom(player, stack)) {
            message(player, "system.projectzero.vending.inventory_full");
            return false;
        }
        if (!WalletService.canAfford(player, offer.price())) {
            message(player, "system.projectzero.vending.insufficient_marks");
            return false;
        }
        if (!WalletService.charge(player, offer.price())) return false;
        if (!player.getInventory().add(stack)) {
            // canAdd above makes this unreachable absent an inventory mutation in the same tick.
            WalletService.pay(player, offer.price());
            message(player, "system.projectzero.vending.inventory_full");
            return false;
        }
        player.level().playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.55F, 1.0F);
        message(player, "system.projectzero.vending.purchase");
        return true;
    }

    private static boolean isMachine(ServerPlayer player, BlockPos pos) {
        var state = player.level().getBlockState(pos);
        if (!state.is(com.projectzero.registry.ModStreetscape.VENDING_MACHINE.get())) return false;
        if (state.getValue(VendingMachineBlock.HALF) == DoubleBlockHalf.UPPER) pos = pos.below();
        return player.level().getBlockState(pos).is(com.projectzero.registry.ModStreetscape.VENDING_MACHINE.get());
    }

    private static boolean hasRoom(ServerPlayer player, net.minecraft.world.item.ItemStack wanted) {
        int remaining = wanted.getCount();
        int max = Math.min(wanted.getMaxStackSize(), player.getInventory().getMaxStackSize());
        // Inventory.add searches only the 36 main slots; offhand and armor must not count as room.
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            var current = player.getInventory().items.get(i);
            if (current.isEmpty()) remaining -= max;
            else if (net.minecraft.world.item.ItemStack.isSameItemSameComponents(current, wanted)) {
                remaining -= Math.max(0, Math.min(max, current.getMaxStackSize()) - current.getCount());
            }
            if (remaining <= 0) return true;
        }
        return false;
    }

    private static void message(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }
}
