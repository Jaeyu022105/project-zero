package com.projectzero.client;

import com.projectzero.network.SyncGuildPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Client-side cache of the player's guild and active public gate claims (§23d).
 */
public final class ClientGuildCache {
    private ClientGuildCache() {}

    private static boolean inGuild = false;
    private static @Nullable SyncGuildPacket.GuildSnapshot guild = null;
    private static boolean guildChatMode = false;
    private static List<SyncGuildPacket.PublicClaimEntry> publicClaims = List.of();

    public static void update(SyncGuildPacket pkt) {
        inGuild = pkt.inGuild();
        guild = pkt.guild();
        guildChatMode = pkt.guildChatMode();
        publicClaims = pkt.publicClaims();
    }

    public static void clear() {
        inGuild = false;
        guild = null;
        guildChatMode = false;
        publicClaims = List.of();
    }

    public static boolean inGuild() { return inGuild && guild != null; }
    public static @Nullable SyncGuildPacket.GuildSnapshot guild() { return guild; }
    public static boolean guildChatMode() { return guildChatMode; }
    public static List<SyncGuildPacket.PublicClaimEntry> publicClaims() { return publicClaims; }

    public static List<SyncGuildPacket.PublicClaimEntry> ownGuildClaims(ResourceLocation dimension) {
        return publicClaims.stream()
                .filter(c -> c.ownGuild() && c.dimension().equals(dimension))
                .toList();
    }

    public static @Nullable SyncGuildPacket.PublicClaimEntry claimNear(ResourceLocation dimension, BlockPos pos) {
        for (SyncGuildPacket.PublicClaimEntry c : publicClaims) {
            if (c.dimension().equals(dimension) && c.gatePos().distSqr(pos) <= 144.0) {
                return c;
            }
        }
        return null;
    }
}
