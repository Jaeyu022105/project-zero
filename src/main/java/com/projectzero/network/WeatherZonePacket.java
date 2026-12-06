package com.projectzero.network;

import com.projectzero.client.magic.ClientWeatherZones;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.ArrayList;
import java.util.List;

/** Server -> client: every conjured weather zone in the player's dimension (MAGIC-COMBAT-PLAN §7b). */
public record WeatherZonePacket(List<View> zones) {
    /** @param element {@code MagicElement} ordinal; ticksLeft counts down on the client. */
    public record View(double x, double y, double z, float radius, int element, int ownerLevel, int ticksLeft) {}

    public static void encode(WeatherZonePacket m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.zones.size());
        for (View v : m.zones) {
            buf.writeDouble(v.x); buf.writeDouble(v.y); buf.writeDouble(v.z);
            buf.writeFloat(v.radius);
            buf.writeVarInt(v.element);
            buf.writeVarInt(v.ownerLevel);
            buf.writeVarInt(v.ticksLeft);
        }
    }

    public static WeatherZonePacket decode(FriendlyByteBuf buf) {
        int n = Math.min(64, buf.readVarInt());
        List<View> list = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            list.add(new View(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(),
                    buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));
        }
        return new WeatherZonePacket(list);
    }

    public static void handle(WeatherZonePacket m, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> ClientWeatherZones.set(m.zones));
        ctx.setPacketHandled(true);
    }
}
