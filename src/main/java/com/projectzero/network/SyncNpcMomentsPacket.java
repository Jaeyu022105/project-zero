package com.projectzero.network;

import com.projectzero.npc.moments.NpcMomentDefinition;
import com.projectzero.npc.moments.NpcMomentRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

import java.util.ArrayList;
import java.util.List;

/**
 * Server to client: syncs all data-driven NPC Life Moments ({@code data/projectzero/npc_moments/*.json})
 * on login and {@code /reload} so client renderers animate JSON keyframes without Java edits.
 */
public record SyncNpcMomentsPacket(List<NpcMomentDefinition> moments) {
    public static void encode(SyncNpcMomentsPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.moments.size());
        for (NpcMomentDefinition def : msg.moments) {
            def.write(buf);
        }
    }

    public static SyncNpcMomentsPacket decode(FriendlyByteBuf buf) {
        int count = Math.min(buf.readVarInt(), 512);
        List<NpcMomentDefinition> list = new ArrayList<>(Math.max(0, count));
        for (int i = 0; i < count; i++) {
            list.add(NpcMomentDefinition.read(buf));
        }
        return new SyncNpcMomentsPacket(list);
    }

    public static void handle(SyncNpcMomentsPacket msg, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> NpcMomentRegistry.setClientMoments(msg.moments));
        ctx.setPacketHandled(true);
    }
}
