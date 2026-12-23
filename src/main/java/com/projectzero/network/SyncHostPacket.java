package com.projectzero.network;

import com.projectzero.client.HostScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The Umbral Monarch's host as their screen shows it. {@code open} asks the client to put the screen up. */
public record SyncHostPacket(boolean open, int bossesOut, int bossesMost, int soldiersOut, int soldiersMost, int bossCap, int soldierCap, List<Row> rows) {
    /** {@code state}: 0 at the Monarch's side, 1 resting ({@code number} seconds), 2 ready ({@code number} percent whole). */
    public record Row(UUID id, ResourceLocation type, boolean boss, int rank, int grade, int kills, boolean marked, int health, int attack, int state, int number) {}

    public static void encode(SyncHostPacket m, FriendlyByteBuf buf) {
        buf.writeBoolean(m.open);
        for (int i : new int[]{m.bossesOut, m.bossesMost, m.soldiersOut, m.soldiersMost, m.bossCap, m.soldierCap}) buf.writeVarInt(i);
        buf.writeVarInt(m.rows.size());
        for (Row r : m.rows) {
            buf.writeUUID(r.id);
            buf.writeResourceLocation(r.type);
            buf.writeBoolean(r.boss);
            buf.writeBoolean(r.marked);
            for (int i : new int[]{r.rank, r.grade, r.kills, r.health, r.attack, r.state, r.number}) buf.writeVarInt(i);
        }
    }

    public static SyncHostPacket decode(FriendlyByteBuf buf) {
        boolean open = buf.readBoolean();
        int a = buf.readVarInt(), b = buf.readVarInt(), c = buf.readVarInt(), d = buf.readVarInt(), e = buf.readVarInt(), f = buf.readVarInt();
        int n = buf.readVarInt();
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            UUID id = buf.readUUID();
            ResourceLocation type = buf.readResourceLocation();
            boolean boss = buf.readBoolean(), marked = buf.readBoolean();
            rows.add(new Row(id, type, boss, buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), marked, buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));
        }
        return new SyncHostPacket(open, a, b, c, d, e, f, rows);
    }

    public static void handle(SyncHostPacket msg, CustomPayloadEvent.Context ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> HostScreen.receive(msg));
        ctx.setPacketHandled(true);
    }
}
