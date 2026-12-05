package com.projectzero.network;

import com.projectzero.client.ClientSectCache;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Server to client: syncs the local player's Hanging Mist Sect rank, standing, and cold-shoulder flag. */
public record SyncSectPacket(int rankOrdinal, int standing, boolean coldShouldered) {
    public static void encode(SyncSectPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.rankOrdinal);
        buf.writeVarInt(msg.standing);
        buf.writeBoolean(msg.coldShouldered);
    }

    public static SyncSectPacket decode(FriendlyByteBuf buf) {
        return new SyncSectPacket(buf.readVarInt(), buf.readVarInt(), buf.readBoolean());
    }

    public static void handle(SyncSectPacket msg, CustomPayloadEvent.Context ctx) {
        ClientSectCache.update(msg.rankOrdinal, msg.standing, msg.coldShouldered);
        ctx.setPacketHandled(true);
    }
}
