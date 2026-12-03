package com.projectzero.association.board;

import com.projectzero.ProjectZero;
import com.projectzero.association.PlayerQuests;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncObjectivePacket;
import com.projectzero.registry.ModItems;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles abandoning slip-based bounties when a player tosses their stamped slip or loses it
 * from their inventory for more than {@link BountyRules#MISSING_SLIP_GRACE_TICKS} (30s).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BountyEvents {
    private BountyEvents() {}

    private static final Map<UUID, Long> MISSING_SLIP_SINCE = new ConcurrentHashMap<>();

    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.level().isClientSide()) return;
        ItemStack stack = event.getEntity().getItem();
        if (!stack.is(ModItems.BOUNTY_SLIP.get()) || !BountySlipItem.isStamped(stack)) return;

        String owner = BountySlipItem.ownerUuid(stack);
        if (!player.getUUID().toString().equals(owner)) return;

        String active = PlayerQuests.active(player);
        String slipQuest = BountySlipItem.questId(stack);
        if (!active.isEmpty() && active.equals(slipQuest)) {
            abandonBounty(player, Component.translatable("message.projectzero.bounty.abandoned"));
            event.getEntity().discard();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player instanceof ServerPlayer player) || player.level().isClientSide()) return;
        long now = player.serverLevel().getGameTime();
        if (now % BountyRules.SLIP_CHECK_INTERVAL_TICKS != 0L) return;

        String active = PlayerQuests.active(player);
        if (active.isEmpty() || !PlayerQuests.fromSlip(player)) {
            MISSING_SLIP_SINCE.remove(player.getUUID());
            return;
        }

        if (hasMatchingStampedSlip(player, active)) {
            MISSING_SLIP_SINCE.remove(player.getUUID());
            return;
        }

        long firstMissing = MISSING_SLIP_SINCE.computeIfAbsent(player.getUUID(), id -> now);
        if (now - firstMissing >= BountyRules.MISSING_SLIP_GRACE_TICKS) {
            MISSING_SLIP_SINCE.remove(player.getUUID());
            abandonBounty(player, Component.translatable("message.projectzero.bounty.abandoned_lost"));
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        MISSING_SLIP_SINCE.remove(event.getEntity().getUUID());
        BountyBoardBlock.clearPendingAbandon(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        MISSING_SLIP_SINCE.clear();
        BountyBoardBlock.clearAllPendingAbandon();
    }

    private static boolean hasMatchingStampedSlip(ServerPlayer player, String questId) {
        String uuid = player.getUUID().toString();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(ModItems.BOUNTY_SLIP.get())
                    && BountySlipItem.isStamped(s)
                    && questId.equals(BountySlipItem.questId(s))
                    && uuid.equals(BountySlipItem.ownerUuid(s))) {
                return true;
            }
        }
        return false;
    }

    public static void abandonBounty(ServerPlayer player, Component notice) {
        String active = PlayerQuests.active(player);
        if (!active.isEmpty()) removeStampedSlips(player, active);
        PlayerQuests.clear(player);
        MISSING_SLIP_SINCE.remove(player.getUUID());
        ModNetwork.sendToPlayer(player, new SyncObjectivePacket("", null));
        SystemNotices.system(player, NoticeType.QUEST, notice);
    }

    /** Takes every stamped slip for {@code questId} owned by this player out of their inventory. */
    public static int removeStampedSlips(ServerPlayer player, String questId) {
        String uuid = player.getUUID().toString();
        int removed = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(ModItems.BOUNTY_SLIP.get()) && BountySlipItem.isStamped(s)
                    && questId.equals(BountySlipItem.questId(s)) && uuid.equals(BountySlipItem.ownerUuid(s))) {
                removed += s.getCount();
                player.getInventory().setItem(i, ItemStack.EMPTY);
            }
        }
        if (removed > 0) player.inventoryMenu.broadcastChanges();
        return removed;
    }
}
