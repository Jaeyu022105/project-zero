package com.projectzero.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

import java.util.List;

/** Server to client: the landmarks known so far, World Trees, great builds and bridges, whose land is shown in detail from far off (§43). */
public record FarMarksPacket(ResourceLocation dimension, List<Mark> marks) {
    /** The ground it takes up, how high it stands over that, and the finest level it is shown at for its own sake. */
    public record Mark(int x0, int z0, int x1, int z1, int high, int finest) {}

    public static void encode(FarMarksPacket msg, FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.dimension);
        buf.writeCollection(msg.marks, (b, m) -> {
            b.writeInt(m.x0).writeInt(m.z0);
            b.writeVarInt(m.x1 - m.x0);
            b.writeVarInt(m.z1 - m.z0);
            b.writeVarInt(m.high);
            b.writeVarInt(m.finest);
        });
    }

    public static FarMarksPacket decode(FriendlyByteBuf buf) {
        return new FarMarksPacket(buf.readResourceLocation(), buf.readList(b -> {
            int x = b.readInt(), z = b.readInt();
            return new Mark(x, z, x + b.readVarInt(), z + b.readVarInt(), b.readVarInt(), b.readVarInt());
        }));
    }

    public static void handle(FarMarksPacket msg, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.projectzero.client.farview.FarView.marks(msg.dimension, msg.marks));
        ctx.setPacketHandled(true);
    }
}
