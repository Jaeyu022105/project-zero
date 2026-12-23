package com.projectzero.network;

import com.projectzero.client.ClientRiteCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

/**
 * A Monarch's Daily Rite for the small panel on the screen. {@code reckoning} is 0 for none, 1 for the warning ({@code clock}
 * seconds until it opens, 0 while it waits for open ground) and 2 while the ground is open ({@code clock} seconds left).
 */
public record SyncRitePacket(boolean active, int fought, int fights, int gathered, int gathers, int walked, int steps,
                             boolean done, int streak, int reckoning, int clock, int foes, int outside) {
    public static final SyncRitePacket NONE = new SyncRitePacket(false, 0, 1, 0, 1, 0, 1, false, 0, 0, 0, 0, 0);

    public static void encode(SyncRitePacket m, FriendlyByteBuf b) {
        b.writeBoolean(m.active);
        for (int v : new int[]{m.fought, m.fights, m.gathered, m.gathers, m.walked, m.steps}) b.writeVarInt(v);
        b.writeBoolean(m.done);
        for (int v : new int[]{m.streak, m.reckoning, m.clock, m.foes, m.outside}) b.writeVarInt(v);
    }

    public static SyncRitePacket decode(FriendlyByteBuf b) {
        return new SyncRitePacket(b.readBoolean(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(),
                b.readBoolean(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt());
    }

    public static void handle(SyncRitePacket m, CustomPayloadEvent.Context ctx) {
        ClientRiteCache.set(m);
        ctx.setPacketHandled(true);
    }
}
