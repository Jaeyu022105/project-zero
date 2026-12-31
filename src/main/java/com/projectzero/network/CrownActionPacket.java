package com.projectzero.network;

import com.projectzero.den.shade.CrownService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.UUID;

/** A button in the crown window. */
public record CrownActionPacket(Action action, ResourceLocation crown, UUID player) {
    public enum Action { OPEN, PASS, CHALLENGE, ACCEPT, DECLINE }

    private static final UUID NOBODY = new UUID(0, 0);

    public static CrownActionPacket of(Action action) { return new CrownActionPacket(action, ResourceLocation.withDefaultNamespace("none"), NOBODY); }

    public static void encode(CrownActionPacket m, FriendlyByteBuf buf) {
        buf.writeEnum(m.action);
        buf.writeResourceLocation(m.crown);
        buf.writeUUID(m.player);
    }

    public static CrownActionPacket decode(FriendlyByteBuf buf) { return new CrownActionPacket(buf.readEnum(Action.class), buf.readResourceLocation(), buf.readUUID()); }

    public static void handle(CrownActionPacket m, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player != null) CrownService.onAction(player, m);
        ctx.setPacketHandled(true);
    }
}
