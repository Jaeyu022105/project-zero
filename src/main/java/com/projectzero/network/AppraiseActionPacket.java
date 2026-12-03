package com.projectzero.network;

import com.projectzero.association.AssociationRules;
import com.projectzero.association.AssociationService;
import com.projectzero.association.npc.AssociationStaffEntity;
import com.projectzero.association.npc.StaffRole;
import com.projectzero.economy.WalletService;
import com.projectzero.materials.MaterialRules;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/**
 * Client -> Server: sells monster materials to a nearby Association Appraiser NPC.
 * Action 0 = sell {@code count} items from {@code slot}; Action 1 = sell all sellable items.
 */
public record AppraiseActionPacket(int entityId, int action, int slot, int count) {
    public static final int ACTION_SELL_SLOT = 0;
    public static final int ACTION_SELL_ALL = 1;
    /** Minimum payout in Marks for the appraiser to speak a praise line. */
    public static final long PRAISE_THRESHOLD_MARKS = 50L;

    public static void encode(AppraiseActionPacket p, RegistryFriendlyByteBuf b) {
        b.writeVarInt(p.entityId);
        b.writeVarInt(p.action);
        b.writeVarInt(p.slot);
        b.writeVarInt(p.count);
    }

    public static AppraiseActionPacket decode(RegistryFriendlyByteBuf b) {
        return new AppraiseActionPacket(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt());
    }

    public static void handle(AppraiseActionPacket p, net.minecraftforge.event.network.CustomPayloadEvent.Context c) {
        c.enqueueWork(() -> run(p, c.getSender()));
        c.setPacketHandled(true);
    }

    /** Server-authoritative validation & payout (exposed for automated tests). */
    public static long run(AppraiseActionPacket a, ServerPlayer player) {
        if (player == null || !player.isAlive()) return 0L;
        if (a.action != ACTION_SELL_SLOT && a.action != ACTION_SELL_ALL) return 0L;

        Entity ent = player.serverLevel().getEntity(a.entityId);
        if (!(ent instanceof AssociationStaffEntity staff) || staff.role() != StaffRole.APPRAISER) return 0L;
        if (player.distanceToSqr(staff) > 64.0) return 0L; // max 8 blocks
        if (!AssociationService.hasLicense(player)) return 0L;

        long total = 0L;
        if (a.action == ACTION_SELL_SLOT) {
            total = sellSlot(player, a.slot, a.count);
        } else {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                total += sellSlot(player, i, 64);
            }
        }
        if (total > 0L) {
            WalletService.pay(player, total);
            if (total >= PRAISE_THRESHOLD_MARKS) {
                staff.say(player, Component.translatable("dialogue.projectzero.association.appraiser.sold", total));
            }
        }
        return total;
    }

    private static long sellSlot(ServerPlayer player, int slot, int count) {
        if (slot < 0 || slot >= player.getInventory().getContainerSize()) return 0L;
        ItemStack stack = player.getInventory().getItem(slot);
        int base = MaterialRules.sellValue(stack.getItem());
        if (base <= 0) return 0L;
        int n = Math.min(Math.max(1, count), stack.getCount());
        int price = AssociationRules.sellPrice(base, AssociationService.rank(player));
        long total = (long) price * n;
        if (total > 0L) {
            stack.shrink(n);
        }
        return total;
    }
}
