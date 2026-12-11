package com.projectzero.network;

import com.projectzero.client.ClientGuildCache;
import com.projectzero.gates.GateRank;
import com.projectzero.guilds.GuildData;
import com.projectzero.guilds.GuildHallClaims;
import com.projectzero.guilds.GuildPerk;
import com.projectzero.guilds.GuildPerkRegistry;
import com.projectzero.guilds.GuildPermission;
import com.projectzero.guilds.GuildRank;
import com.projectzero.guilds.GuildRules;
import com.projectzero.guilds.GuildSavedData;
import com.projectzero.guilds.GuildService;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Server -> client snapshot of the player's guild (or none) plus active public gate claims (§23d).
 */
public record SyncGuildPacket(
        boolean inGuild,
        @Nullable GuildSnapshot guild,
        boolean guildChatMode,
        List<PublicClaimEntry> publicClaims
) {
    public record MemberEntry(UUID id, String name, GuildRank rank) {}

    public record PerkEntry(String id, int level, String name, String description, boolean unlocked) {}

    public record PublicClaimEntry(
            ResourceLocation dimension,
            BlockPos gatePos,
            GateRank rank,
            String guildTag,
            String guildName,
            boolean ownGuild,
            long ticksRemaining
    ) {}

    public record GuildSnapshot(
            UUID id,
            String name,
            String tag,
            CompoundTag emblemBanner,
            GuildRank myRank,
            long bankMarks,
            long xp,
            long nextLevelXp,
            int level,
            int gatesCleared,
            String highestGateRank,
            boolean hasHall,
            @Nullable BlockPos hallPos,
            List<MemberEntry> members,
            Map<GuildRank, EnumSet<GuildPermission>> permissions,
            List<PerkEntry> perks
    ) {}

    public static SyncGuildPacket from(
            @Nullable GuildData guild,
            ServerPlayer viewer,
            List<GuildSavedData.PublicGateClaim> publicClaims,
            long overworldTime
    ) {
        UUID myGuildId = guild == null ? null : guild.id();
        List<PublicClaimEntry> claimEntries = new ArrayList<>(publicClaims.size());
        for (GuildSavedData.PublicGateClaim c : publicClaims) {
            long rem = Math.max(0L, c.expiresAt() - overworldTime);
            claimEntries.add(new PublicClaimEntry(
                    c.dimension(), c.gatePos(), c.rank(), c.guildTag(), c.guildName(),
                    myGuildId != null && myGuildId.equals(c.guildId()), rem));
        }
        if (guild == null) {
            return new SyncGuildPacket(false, null, false, List.copyOf(claimEntries));
        }

        GuildData.Member self = guild.member(viewer.getUUID());
        GuildRank myRank = self != null ? self.rank() : GuildRank.RECRUIT;
        List<MemberEntry> members = new ArrayList<>(guild.members().size());
        for (GuildData.Member m : guild.members().values()) {
            members.add(new MemberEntry(m.id(), m.name(), m.rank()));
        }
        EnumMap<GuildRank, EnumSet<GuildPermission>> perms = new EnumMap<>(GuildRank.class);
        for (GuildRank r : GuildRank.values()) {
            perms.put(r, guild.permissionsFor(r));
        }
        List<PerkEntry> perks = new ArrayList<>();
        for (GuildPerk p : GuildPerkRegistry.all()) {
            perks.add(new PerkEntry(p.id(), p.level(), p.name(), p.description(), guild.level() >= p.level()));
        }
        GuildHallClaims.HallClaim hc = guild.hallClaim();
        long nextXp = guild.level() >= GuildRules.MAX_LEVEL
                ? GuildRules.xpForLevel(GuildRules.MAX_LEVEL)
                : GuildRules.xpForLevel(guild.level() + 1);
        GuildSnapshot snap = new GuildSnapshot(
                guild.id(),
                guild.name(),
                guild.tag(),
                guild.emblemBanner().copy(),
                myRank,
                guild.bankMarks(),
                guild.xp(),
                nextXp,
                guild.level(),
                guild.gatesCleared(),
                guild.highestGateRank() == null ? "-" : guild.highestGateRank().name(),
                hc != null,
                hc != null ? hc.originPos() : null,
                List.copyOf(members),
                perms,
                List.copyOf(perks)
        );
        return new SyncGuildPacket(true, snap, GuildService.isGuildChatMode(viewer), List.copyOf(claimEntries));
    }

    public static void encode(SyncGuildPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.inGuild);
        buf.writeBoolean(msg.guildChatMode);
        if (msg.inGuild && msg.guild != null) {
            GuildSnapshot g = msg.guild;
            buf.writeUUID(g.id);
            buf.writeUtf(g.name, 32);
            buf.writeUtf(g.tag, 8);
            buf.writeNbt(g.emblemBanner);
            buf.writeVarInt(g.myRank.ordinal());
            buf.writeVarLong(g.bankMarks);
            buf.writeVarLong(g.xp);
            buf.writeVarLong(g.nextLevelXp);
            buf.writeVarInt(g.level);
            buf.writeVarInt(g.gatesCleared);
            buf.writeUtf(g.highestGateRank, 8);
            buf.writeBoolean(g.hasHall);
            if (g.hasHall && g.hallPos != null) {
                buf.writeBlockPos(g.hallPos);
            }
            buf.writeVarInt(g.members.size());
            for (MemberEntry m : g.members) {
                buf.writeUUID(m.id);
                buf.writeUtf(m.name, 32);
                buf.writeVarInt(m.rank.ordinal());
            }
            for (GuildRank r : GuildRank.values()) {
                int mask = 0;
                EnumSet<GuildPermission> set = g.permissions.get(r);
                if (set != null) {
                    for (GuildPermission p : set) mask |= (1 << p.ordinal());
                }
                buf.writeVarInt(mask);
            }
            buf.writeVarInt(g.perks.size());
            for (PerkEntry p : g.perks) {
                buf.writeUtf(p.id, 48);
                buf.writeVarInt(p.level);
                buf.writeUtf(p.name, 48);
                buf.writeUtf(p.description, 128);
                buf.writeBoolean(p.unlocked);
            }
        }
        buf.writeVarInt(msg.publicClaims.size());
        for (PublicClaimEntry c : msg.publicClaims) {
            buf.writeResourceLocation(c.dimension);
            buf.writeBlockPos(c.gatePos);
            buf.writeVarInt(c.rank.ordinal());
            buf.writeUtf(c.guildTag, 8);
            buf.writeUtf(c.guildName, 32);
            buf.writeBoolean(c.ownGuild);
            buf.writeVarLong(c.ticksRemaining);
        }
    }

    public static SyncGuildPacket decode(FriendlyByteBuf buf) {
        boolean inGuild = buf.readBoolean();
        boolean chatMode = buf.readBoolean();
        GuildSnapshot snap = null;
        if (inGuild) {
            UUID id = buf.readUUID();
            String name = buf.readUtf(32);
            String tag = buf.readUtf(8);
            CompoundTag emblem = buf.readNbt();
            if (emblem == null) emblem = new CompoundTag();
            GuildRank[] ranks = GuildRank.values();
            GuildRank myRank = ranks[Math.max(0, Math.min(ranks.length - 1, buf.readVarInt()))];
            long bankMarks = buf.readVarLong();
            long xp = buf.readVarLong();
            long nextXp = buf.readVarLong();
            int level = buf.readVarInt();
            int clears = buf.readVarInt();
            String highest = buf.readUtf(8);
            boolean hasHall = buf.readBoolean();
            BlockPos hallPos = hasHall ? buf.readBlockPos() : null;

            int mCount = Math.min(buf.readVarInt(), 256);
            List<MemberEntry> members = new ArrayList<>(mCount);
            for (int i = 0; i < mCount; i++) {
                UUID mid = buf.readUUID();
                String mname = buf.readUtf(32);
                int rOrd = buf.readVarInt();
                members.add(new MemberEntry(mid, mname, ranks[Math.max(0, Math.min(ranks.length - 1, rOrd))]));
            }

            EnumMap<GuildRank, EnumSet<GuildPermission>> perms = new EnumMap<>(GuildRank.class);
            GuildPermission[] allPerms = GuildPermission.values();
            for (GuildRank r : ranks) {
                int mask = buf.readVarInt();
                EnumSet<GuildPermission> set = EnumSet.noneOf(GuildPermission.class);
                for (GuildPermission p : allPerms) {
                    if ((mask & (1 << p.ordinal())) != 0) set.add(p);
                }
                perms.put(r, set);
            }

            int pCount = Math.min(buf.readVarInt(), 64);
            List<PerkEntry> perks = new ArrayList<>(pCount);
            for (int i = 0; i < pCount; i++) {
                perks.add(new PerkEntry(buf.readUtf(48), buf.readVarInt(), buf.readUtf(48), buf.readUtf(128), buf.readBoolean()));
            }
            snap = new GuildSnapshot(id, name, tag, emblem, myRank, bankMarks, xp, nextXp, level, clears, highest,
                    hasHall, hallPos, List.copyOf(members), perms, List.copyOf(perks));
        }

        int cCount = Math.min(buf.readVarInt(), 256);
        List<PublicClaimEntry> claims = new ArrayList<>(cCount);
        GateRank[] gateRanks = GateRank.values();
        for (int i = 0; i < cCount; i++) {
            ResourceLocation dim = buf.readResourceLocation();
            BlockPos pos = buf.readBlockPos();
            int grOrd = buf.readVarInt();
            GateRank gr = gateRanks[Math.max(0, Math.min(gateRanks.length - 1, grOrd))];
            claims.add(new PublicClaimEntry(dim, pos, gr, buf.readUtf(8), buf.readUtf(32), buf.readBoolean(), buf.readVarLong()));
        }
        return new SyncGuildPacket(inGuild, snap, chatMode, List.copyOf(claims));
    }

    public static void handle(SyncGuildPacket msg, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientGuildCache.update(msg)));
        ctx.setPacketHandled(true);
    }
}
