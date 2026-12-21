package com.projectzero.training;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * C2S: the player just locked on to a training dummy (lock-on is client-side, so the yard's lock-on lesson
 * hears about it this way). The server checks the dummy is real and near before counting it.
 */
public record TrainingLockOnPacket(int entityId) {

    public static void encode(TrainingLockOnPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
    }

    public static TrainingLockOnPacket decode(FriendlyByteBuf buf) {
        return new TrainingLockOnPacket(buf.readVarInt());
    }

    public static void handle(TrainingLockOnPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null && player.level().getEntity(msg.entityId) instanceof TrainingDummyEntity dummy
                && dummy.distanceToSqr(player) < 32 * 32) {
            TrainingLessons.complete(player, TrainingLessons.Lesson.LOCK_ON);
        }
        ctx.setPacketHandled(true);
    }
}
