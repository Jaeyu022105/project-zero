package com.projectzero.network;

import com.projectzero.client.ScreenClientHooks;
import com.projectzero.guilds.GuildData;
import com.projectzero.guilds.GuildSavedData;
import com.projectzero.guilds.GuildService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;

import java.util.ArrayList;
import java.util.List;

/**
 * Server -> client packet opening the System-styled Guild Directory screen (§26b).
 */
public record OpenGuildDirectoryPacket(
        boolean inGuild,
        String pendingAppliedTag,
        long leaveCooldownTicks,
        List<SyncGuildPacket.DirectoryEntry> entries
) {
    public static OpenGuildDirectoryPacket from(MinecraftServer server, ServerPlayer viewer) {
        GuildSavedData data = GuildSavedData.get(server);
        long now = server.overworld().getGameTime();
        boolean inGuild = data.byPlayer(viewer.getUUID()) != null;
        GuildData appGuild = data.findPendingApplicationGuild(viewer.getUUID(), now);
        String pendingTag = appGuild != null ? appGuild.tag() : "";
        long cd = GuildService.remainingLeaveCooldownTicks(viewer);
        List<SyncGuildPacket.DirectoryEntry> list = SyncGuildPacket.buildDirectoryEntries(data);
        return new OpenGuildDirectoryPacket(inGuild, pendingTag, cd, list);
    }

    public static void encode(OpenGuildDirectoryPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.inGuild);
        buf.writeUtf(msg.pendingAppliedTag, 8);
        buf.writeVarLong(msg.leaveCooldownTicks);
        buf.writeVarInt(msg.entries.size());
        for (SyncGuildPacket.DirectoryEntry e : msg.entries) {
            SyncGuildPacket.encodeDirectoryEntry(e, buf);
        }
    }

    public static OpenGuildDirectoryPacket decode(FriendlyByteBuf buf) {
        boolean inGuild = buf.readBoolean();
        String pendingTag = buf.readUtf(8);
        long cd = buf.readVarLong();
        int count = Math.min(buf.readVarInt(), 256);
        List<SyncGuildPacket.DirectoryEntry> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(SyncGuildPacket.decodeDirectoryEntry(buf));
        }
        return new OpenGuildDirectoryPacket(inGuild, pendingTag, cd, List.copyOf(list));
    }

    public static void handle(OpenGuildDirectoryPacket msg, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ScreenClientHooks.openGuildDirectory(msg)));
        ctx.setPacketHandled(true);
    }
}
