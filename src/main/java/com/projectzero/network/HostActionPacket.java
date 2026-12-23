package com.projectzero.network;

import com.projectzero.den.shade.ShadeService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.UUID;

/** One button on the host screen. {@code id} is ignored by the buttons that mean everyone. */
public record HostActionPacket(Action action, UUID id) {
    public enum Action { REFRESH, CALL_OR_RETURN, MARK, RELEASE, CALL_ALL, RETURN_ALL }

    public static final UUID EVERYONE = new UUID(0, 0);

    public static void encode(HostActionPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.action);
        buf.writeUUID(msg.id);
    }

    public static HostActionPacket decode(FriendlyByteBuf buf) { return new HostActionPacket(buf.readEnum(Action.class), buf.readUUID()); }

    public static void handle(HostActionPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null) ShadeService.onScreen(player, msg.action, msg.id);
        ctx.setPacketHandled(true);
    }
}
