package com.projectzero.network;

import com.projectzero.client.ScreenClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

/**
 * Server -> client: triggers the ~3-second fade-to-black ride-skip overlay showing destination name
 * and ride time (DESIGN-DOCUMENT.md §16f; TODO(train-ride)).
 */
public record TrainFadePacket(String destName, String rideTimeLabel, int durationTicks) {
    public static void encode(TrainFadePacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.destName, 64);
        buf.writeUtf(msg.rideTimeLabel, 24);
        buf.writeVarInt(msg.durationTicks);
    }

    public static TrainFadePacket decode(FriendlyByteBuf buf) {
        return new TrainFadePacket(buf.readUtf(64), buf.readUtf(24), buf.readVarInt());
    }

    public static void handle(TrainFadePacket msg, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ScreenClientHooks.startTrainFade(msg.destName, msg.rideTimeLabel, msg.durationTicks)));
        ctx.setPacketHandled(true);
    }
}
