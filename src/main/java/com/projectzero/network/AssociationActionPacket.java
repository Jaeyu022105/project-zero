package com.projectzero.network;

import com.projectzero.association.AssociationService;
import com.projectzero.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/** Reception desk packet: handles registration and license reissue only (action 0). */
public record AssociationActionPacket(BlockPos desk, int action, int slot, int count) {
    public static void encode(AssociationActionPacket p, RegistryFriendlyByteBuf b) {
        b.writeBlockPos(p.desk);
        b.writeVarInt(p.action);
        b.writeVarInt(p.slot);
        b.writeVarInt(p.count);
    }

    public static AssociationActionPacket decode(RegistryFriendlyByteBuf b) {
        return new AssociationActionPacket(b.readBlockPos(), b.readVarInt(), b.readVarInt(), b.readVarInt());
    }

    public static void handle(AssociationActionPacket p, net.minecraftforge.event.network.CustomPayloadEvent.Context c) {
        c.enqueueWork(() -> run(p, c.getSender()));
        c.setPacketHandled(true);
    }

    private static void run(AssociationActionPacket a, ServerPlayer p) {
        if (p == null || a.action != 0
                || !p.serverLevel().getBlockState(a.desk).is(ModBlocks.ASSOCIATION_DESK.get())
                || p.distanceToSqr(a.desk.getX() + 0.5, a.desk.getY() + 0.5, a.desk.getZ() + 0.5) > 64) {
            return;
        }
        if (!AssociationService.registered(p)) {
            AssociationService.register(p);
        } else if (!AssociationService.hasLicense(p)) {
            AssociationService.reissue(p);
        }
        AssociationService.sync(p);
    }
}
