package com.projectzero.network;

import com.projectzero.sea.swell.ClientSeaState;
import com.projectzero.sea.swell.Whirl;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

/** Server to client: the whirlpool in the player's sea (§36o). */
public record WhirlPacket(double x, double z, float radius, float depth, float open, float want, float pace, float pull, float turned, float hole,
                          float ringAge, float ringHigh) {
    public static WhirlPacket of(Whirl w) {
        return new WhirlPacket(w.x, w.z, (float) w.radius, (float) w.depth, w.open, w.want, w.pace, w.pull, (float) w.turned, w.hole, w.ringAge, w.ringHigh);
    }

    public static void encode(WhirlPacket m, FriendlyByteBuf buf) {
        buf.writeDouble(m.x).writeDouble(m.z);
        for (float f : new float[]{m.radius, m.depth, m.open, m.want, m.pace, m.pull, m.turned, m.hole, m.ringAge, m.ringHigh}) buf.writeFloat(f);
    }

    public static WhirlPacket decode(FriendlyByteBuf buf) {
        return new WhirlPacket(buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    public static void handle(WhirlPacket msg, CustomPayloadEvent.Context ctx) {
        ClientSeaState.told(msg);
        ctx.setPacketHandled(true);
    }
}
