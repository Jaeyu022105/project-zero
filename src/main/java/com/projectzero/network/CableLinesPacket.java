package com.projectzero.network;

import com.projectzero.client.CableRopes;
import com.projectzero.transport.CableLine;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

import java.util.ArrayList;
import java.util.List;

/** Server -> client: every open cable car line of the player's dimension, for drawing the ropes. */
public record CableLinesPacket(CompoundTag tag) {
    public static CableLinesPacket of(List<CableLine> lines) {
        ListTag l = new ListTag();
        for (CableLine c : lines) l.add(c.save());
        CompoundTag t = new CompoundTag();
        t.put("Lines", l);
        return new CableLinesPacket(t);
    }

    public static void encode(CableLinesPacket msg, FriendlyByteBuf buf) {
        buf.writeNbt(msg.tag);
    }

    public static CableLinesPacket decode(FriendlyByteBuf buf) {
        CompoundTag t = buf.readNbt();
        return new CableLinesPacket(t == null ? new CompoundTag() : t);
    }

    public static void handle(CableLinesPacket msg, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> {
            List<CableLine> lines = new ArrayList<>();
            ListTag l = msg.tag.getList("Lines", Tag.TAG_COMPOUND);
            for (int i = 0; i < l.size(); i++) lines.add(CableLine.load(l.getCompound(i)));
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> CableRopes.set(lines));
        });
        ctx.setPacketHandled(true);
    }
}
