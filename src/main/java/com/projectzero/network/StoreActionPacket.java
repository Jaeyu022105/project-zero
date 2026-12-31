package com.projectzero.network;

import com.projectzero.store.StoreService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Client to server: open the System store, buy a line or sell from a slot. The server checks level, stock, Marks and slot. */
public record StoreActionPacket(int action, int index, int count) {
    public static final int OPEN = 0, BUY = 1, SELL = 2, SELL_ALL = 3;

    public static void encode(StoreActionPacket m, FriendlyByteBuf b) {
        b.writeByte(m.action);
        b.writeVarInt(m.index);
        b.writeVarInt(m.count);
    }

    public static StoreActionPacket decode(FriendlyByteBuf b) { return new StoreActionPacket(b.readByte(), b.readVarInt(), b.readVarInt()); }

    public static void handle(StoreActionPacket m, CustomPayloadEvent.Context ctx) {
        ServerPlayer p = ctx.getSender();
        if (p != null) switch (m.action) {
            case OPEN -> StoreService.show(p, true);
            case BUY -> StoreService.buy(p, m.index);
            case SELL -> { if (m.index >= 0) StoreService.sell(p, m.index, m.count); }
            case SELL_ALL -> StoreService.sell(p, -1, 0);
            default -> {}
        }
        ctx.setPacketHandled(true);
    }
}
