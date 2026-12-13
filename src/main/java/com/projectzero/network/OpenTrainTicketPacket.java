package com.projectzero.network;

import com.projectzero.client.ScreenClientHooks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

import java.util.ArrayList;
import java.util.List;

/**
 * Server -> client: opens the System-styled train ticket window at a station (DESIGN-DOCUMENT.md §16f).
 */
public record OpenTrainTicketPacket(
        String stationTownId,
        String townName,
        int townTier,
        boolean hasStation,
        long playerMarks,
        boolean registered,
        boolean hasLicense,
        String playerRank,
        String nextDepartureClock,
        List<DepartureOption> options
) {
    public record DepartureOption(
            String direction,
            String destName,
            int destTier,
            int distanceBlocks,
            long fareMarks,
            String requiredRank,
            String nextDepartureClock,
            String rideTimeLabel,
            String blockReason
    ) {}

    public OpenTrainTicketPacket {
        options = options == null ? List.of() : List.copyOf(options);
    }

    public static void encode(OpenTrainTicketPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.stationTownId, 64);
        buf.writeUtf(msg.townName, 64);
        buf.writeVarInt(msg.townTier);
        buf.writeBoolean(msg.hasStation);
        buf.writeVarLong(msg.playerMarks);
        buf.writeBoolean(msg.registered);
        buf.writeBoolean(msg.hasLicense);
        buf.writeUtf(msg.playerRank, 8);
        buf.writeUtf(msg.nextDepartureClock, 16);
        buf.writeVarInt(msg.options.size());
        for (DepartureOption o : msg.options) {
            buf.writeUtf(o.direction, 8);
            buf.writeUtf(o.destName, 64);
            buf.writeVarInt(o.destTier);
            buf.writeVarInt(o.distanceBlocks);
            buf.writeVarLong(o.fareMarks);
            buf.writeUtf(o.requiredRank, 8);
            buf.writeUtf(o.nextDepartureClock, 16);
            buf.writeUtf(o.rideTimeLabel, 24);
            buf.writeUtf(o.blockReason, 96);
        }
    }

    public static OpenTrainTicketPacket decode(FriendlyByteBuf buf) {
        String id = buf.readUtf(64);
        String name = buf.readUtf(64);
        int tier = buf.readVarInt();
        boolean hasStation = buf.readBoolean();
        long marks = buf.readVarLong();
        boolean reg = buf.readBoolean();
        boolean lic = buf.readBoolean();
        String rank = buf.readUtf(8);
        String nextDep = buf.readUtf(16);
        int count = Math.min(8, buf.readVarInt());
        List<DepartureOption> opts = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            opts.add(new DepartureOption(
                    buf.readUtf(8),
                    buf.readUtf(64),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarLong(),
                    buf.readUtf(8),
                    buf.readUtf(16),
                    buf.readUtf(24),
                    buf.readUtf(96)
            ));
        }
        return new OpenTrainTicketPacket(id, name, tier, hasStation, marks, reg, lic, rank, nextDep, opts);
    }

    public static void handle(OpenTrainTicketPacket msg, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ScreenClientHooks.openTrainTicket(msg)));
        ctx.setPacketHandled(true);
    }
}
