package com.projectzero.network;

import com.projectzero.manners.Gesture;
import com.projectzero.manners.MannersService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

/**
 * Both ways: a player asks to make a gesture (entity id and ticks are ignored), and the server tells everyone who
 * can see a player that they make one (0 ticks: they stop).
 */
public record GesturePacket(int entityId, int gesture, int ticks) {
    public static void encode(GesturePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeVarInt(msg.gesture);
        buf.writeVarInt(msg.ticks);
    }

    public static GesturePacket decode(FriendlyByteBuf buf) {
        return new GesturePacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(GesturePacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer sender = ctx.getSender();
        if (sender != null) MannersService.requestGesture(sender, Gesture.byId(msg.gesture));
        else DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.projectzero.client.manners.PlayerManners.gesture(msg.entityId, Gesture.byId(msg.gesture), msg.ticks));
        ctx.setPacketHandled(true);
    }
}
