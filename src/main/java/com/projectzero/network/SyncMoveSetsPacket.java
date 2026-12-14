package com.projectzero.network;

import com.projectzero.combat.moves.MoveSet;
import com.projectzero.combat.moves.MoveSetLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Syncs all datapack-loaded weapon {@link MoveSet}s from server to client on login and reload. */
public record SyncMoveSetsPacket(List<MoveSet> moveSets) {

    public static SyncMoveSetsPacket fromServer() {
        return new SyncMoveSetsPacket(List.copyOf(MoveSetLoader.allServerSets()));
    }

    public static void encode(SyncMoveSetsPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.moveSets.size());
        for (MoveSet set : msg.moveSets) {
            set.write(buf);
        }
    }

    public static SyncMoveSetsPacket decode(FriendlyByteBuf buf) {
        int n = Math.min(64, Math.max(0, buf.readVarInt()));
        List<MoveSet> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(MoveSet.read(buf));
        }
        return new SyncMoveSetsPacket(list);
    }

    public static void handle(SyncMoveSetsPacket msg, CustomPayloadEvent.Context ctx) {
        MoveSetLoader.setClientSets(msg.moveSets);
        ctx.setPacketHandled(true);
    }
}
