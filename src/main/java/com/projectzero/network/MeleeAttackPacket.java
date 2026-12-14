package com.projectzero.network;

import com.projectzero.combat.WeaponFeelRules;
import com.projectzero.combat.moves.MoveInput;
import com.projectzero.combat.moves.MoveRunner;
import com.projectzero.magic.CatalystItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * C2S melee move request: client reports move input, swing id, facing yaw, and fall distance (or cancel);
 * server {@link MoveRunner} validates stamina, timing, shapes, and hits authoritatively
 * (DESIGN-DOCUMENT.md §26a, Tasks 1–3).
 */
public record MeleeAttackPacket(boolean cancel, int inputOrdinal, int swingId, float yaw, float fallDistance) {

    /** Cancels vanilla's immediate melee entity hit for every melee weapon so all melee runs through {@link MoveRunner}. */
    public static void cancelImmediateHit(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.isPassenger()) return;
        ItemStack held = player.getMainHandItem();
        if (CatalystItem.isCatalyst(held)) return;
        if (WeaponFeelRules.isMelee(held)) {
            event.setCanceled(true);
        }
    }

    public static void encode(MeleeAttackPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.cancel);
        buf.writeVarInt(msg.inputOrdinal);
        buf.writeVarInt(msg.swingId);
        buf.writeFloat(msg.yaw);
        buf.writeFloat(msg.fallDistance);
    }

    public static MeleeAttackPacket decode(FriendlyByteBuf buf) {
        return new MeleeAttackPacket(
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readFloat(),
                buf.readFloat());
    }

    public static void handle(MeleeAttackPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null) handleServer(player, msg);
        ctx.setPacketHandled(true);
    }

    public static void handleServer(ServerPlayer player, MeleeAttackPacket msg) {
        if (!player.isAlive() || player.serverLevel() == null) return;
        if (msg.cancel) {
            MoveRunner.handleCancel(player, msg.swingId);
        } else {
            MoveRunner.handleAttackStart(player, MoveInput.byOrdinal(msg.inputOrdinal),
                    msg.swingId, msg.yaw, msg.fallDistance);
        }
    }

    /** Cancels any active melee wind-up on {@code player} unless the move has super armor. */
    public static boolean interruptWindup(ServerPlayer player) {
        return MoveRunner.interruptWindup(player);
    }

    public static boolean hasPendingWindup(ServerPlayer player) {
        return MoveRunner.hasActiveMove(player);
    }
}
