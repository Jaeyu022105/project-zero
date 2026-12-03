package com.projectzero.network;

import com.projectzero.client.AssociationClientHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

/** Server to client: syncs current objective banner text, optional map marker, and active bounty progress. */
public record SyncObjectivePacket(String line, @Nullable BlockPos target, String questId, int progress, int count) {
    public SyncObjectivePacket(String line, @Nullable BlockPos target) {
        this(line, target, "", 0, 0);
    }

    public static void encode(SyncObjectivePacket p, RegistryFriendlyByteBuf b) {
        b.writeUtf(p.line, 256);
        b.writeBoolean(p.target != null);
        if (p.target != null) b.writeBlockPos(p.target);
        b.writeUtf(p.questId, 64);
        b.writeVarInt(p.progress);
        b.writeVarInt(p.count);
    }

    public static SyncObjectivePacket decode(RegistryFriendlyByteBuf b) {
        String s = b.readUtf(256);
        BlockPos pos = b.readBoolean() ? b.readBlockPos() : null;
        String qid = b.readUtf(64);
        int prog = b.readVarInt();
        int cnt = b.readVarInt();
        return new SyncObjectivePacket(s, pos, qid, prog, cnt);
    }

    public static void handle(SyncObjectivePacket p, CustomPayloadEvent.Context c) {
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> AssociationClientHooks.objective(p.line, p.target, p.questId, p.progress, p.count)));
        c.setPacketHandled(true);
    }
}
