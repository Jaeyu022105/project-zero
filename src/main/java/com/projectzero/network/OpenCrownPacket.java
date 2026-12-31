package com.projectzero.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

import java.util.List;
import java.util.UUID;

/**
 * Opens the crown window: either a Monarch's own (what they hold, who stands near), or a question from one
 * ({@code asker} set): take this authority, or fight for it.
 */
public record OpenCrownPacket(List<ResourceLocation> crowns, List<Near> near, String asker, boolean challenge) {
    public static final int MOST = 8;

    /** Somebody close by. {@code why} has one line per crown: the reason they cannot have it, or nothing. */
    public record Near(UUID id, String name, int level, boolean monarch, List<String> why) {}

    public static OpenCrownPacket window(List<ResourceLocation> crowns, List<Near> near) { return new OpenCrownPacket(crowns, near, "", false); }
    public static OpenCrownPacket question(ResourceLocation crown, String asker, boolean challenge) { return new OpenCrownPacket(List.of(crown), List.of(), asker, challenge); }

    public static void encode(OpenCrownPacket m, FriendlyByteBuf buf) {
        buf.writeCollection(m.crowns, (b, c) -> b.writeResourceLocation(c));
        buf.writeCollection(m.near, (b, n) -> {
            b.writeUUID(n.id);
            b.writeUtf(n.name);
            b.writeVarInt(n.level);
            b.writeBoolean(n.monarch);
            b.writeCollection(n.why, (x, s) -> x.writeUtf(s));
        });
        buf.writeUtf(m.asker);
        buf.writeBoolean(m.challenge);
    }

    public static OpenCrownPacket decode(FriendlyByteBuf buf) {
        return new OpenCrownPacket(buf.readList(b -> b.readResourceLocation()),
                buf.readList(b -> new Near(b.readUUID(), b.readUtf(), b.readVarInt(), b.readBoolean(), b.readList(x -> x.readUtf()))), buf.readUtf(), buf.readBoolean());
    }

    public static void handle(OpenCrownPacket m, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.projectzero.client.CrownScreen.receive(m));
        ctx.setPacketHandled(true);
    }
}
