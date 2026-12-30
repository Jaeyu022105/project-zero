package com.projectzero.network;

import com.projectzero.land.build.Blueprint;
import com.projectzero.land.build.BuildSiteService;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

import java.util.ArrayList;
import java.util.List;

/** Plots, schematics and where a building is to stand (DESIGN-DOCUMENT §16e). */
public final class LandPackets {
    private LandPackets() {}

    /** One plot as the client draws it. {@code mine}: 0 for sale, 1 yours or a friend's, 2 somebody else's. */
    public record PlotView(int id, int kind, int x0, int y0, int z0, int x1, int y1, int z1, int mine) {}

    public record Plots(List<PlotView> plots) {
        public static void encode(Plots m, FriendlyByteBuf buf) {
            buf.writeVarInt(m.plots.size());
            for (PlotView p : m.plots) {
                buf.writeVarInt(p.id);
                buf.writeByte(p.kind);
                buf.writeInt(p.x0); buf.writeInt(p.y0); buf.writeInt(p.z0);
                buf.writeInt(p.x1); buf.writeInt(p.y1); buf.writeInt(p.z1);
                buf.writeByte(p.mine);
            }
        }

        public static Plots decode(FriendlyByteBuf buf) {
            List<PlotView> l = new ArrayList<>();
            for (int i = buf.readVarInt(); i > 0; i--) {
                l.add(new PlotView(buf.readVarInt(), buf.readByte(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readByte()));
            }
            return new Plots(l);
        }

        public static void handle(Plots m, CustomPayloadEvent.Context ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.projectzero.client.land.LandClient.plots(m.plots));
            ctx.setPacketHandled(true);
        }
    }

    /** Point out one plot for a while. */
    public record Show(int id) {
        public static void encode(Show m, FriendlyByteBuf buf) { buf.writeVarInt(m.id); }
        public static Show decode(FriendlyByteBuf buf) { return new Show(buf.readVarInt()); }
        public static void handle(Show m, CustomPayloadEvent.Context ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.projectzero.client.land.LandClient.show(m.id));
            ctx.setPacketHandled(true);
        }
    }

    /** The blocks of a schematic turned one way, for its hologram. */
    public record Shape(Blueprint blueprint) {
        public static void encode(Shape m, FriendlyByteBuf buf) { m.blueprint.encode(buf); }
        public static Shape decode(FriendlyByteBuf buf) { return new Shape(Blueprint.decode(buf)); }
        public static void handle(Shape m, CustomPayloadEvent.Context ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.projectzero.client.land.BlueprintClient.receive(m.blueprint));
            ctx.setPacketHandled(true);
        }
    }

    /** Client to server: build what the held schematic shows, its lowest corner here, turned this way. */
    public record Place(BlockPos origin, int facing) {
        public static void encode(Place m, FriendlyByteBuf buf) {
            buf.writeBlockPos(m.origin);
            buf.writeByte(m.facing);
        }
        public static Place decode(FriendlyByteBuf buf) { return new Place(buf.readBlockPos(), buf.readByte()); }
        public static void handle(Place m, CustomPayloadEvent.Context ctx) {
            ServerPlayer player = ctx.getSender();
            if (player != null) BuildSiteService.place(player, m.origin, m.facing);
            ctx.setPacketHandled(true);
        }
    }
}
