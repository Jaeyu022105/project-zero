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
import com.projectzero.guilds.NpcGuildDefinition;
import com.projectzero.guilds.NpcGuildRegistry;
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
 * Server -> client snapshot of the player's guild (or guild directory when unguilded),
 * pending applications, recruiting state, and active public gate claims (§23d, §26b).
 */
public record SyncGuildPacket(
        boolean inGuild,
        @Nullable GuildSnapshot guild,
        boolean guildChatMode,
        String pendingAppliedTag,
        long leaveCooldownTicks,
        List<DirectoryEntry> directory,
        List<PublicClaimEntry> publicClaims
) {
    public record MemberEntry(UUID id, String name, GuildRank rank) {}

    public record ApplicationEntry(UUID playerId, String playerName, String hunterRank, long ticksRemaining) {}

    public record DirectoryEntry(
            String tag,
            String name,
            String master,
            int level,
            int members,
            String highestGateRank,
            GuildData.RecruitingStatus recruiting,
            String minRank,
            String motto,
            boolean npcGuild
    ) {}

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
            boolean npcGuild,
            GuildData.RecruitingStatus recruiting,
            String minRank,
            String motto,
            List<MemberEntry> members,
            List<ApplicationEntry> applications,
            Map<GuildRank, EnumSet<GuildPermission>> permissions,
            List<PerkEntry> perks
    ) {}

    public static List<DirectoryEntry> buildDirectoryEntries(GuildSavedData data) {
        List<GuildData> sorted = data.sortedForDirectory();
        List<DirectoryEntry> out = new ArrayList<>(sorted.size());
        for (GuildData g : sorted) {
            out.add(new DirectoryEntry(
                    g.tag(),
                    g.name(),
                    g.masterDisplayName(),
                    g.level(),
                    g.displayMemberCount(),
                    g.highestGateRank() == null ? "-" : g.highestGateRank().name(),
                    g.recruiting(),
                    g.minRank().name(),
                    g.motto(),
                    g.isNpcGuild()
            ));
        }
        return List.copyOf(out);
    }

    public static SyncGuildPacket from(
            @Nullable GuildData guild,
            GuildSavedData savedData,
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
        GuildData appliedGuild = savedData.findPendingApplicationGuild(viewer.getUUID(), overworldTime);
        String pendingTag = appliedGuild != null ? appliedGuild.tag() : "";
        long cooldown = GuildService.remainingLeaveCooldownTicks(viewer);
        List<DirectoryEntry> dir = buildDirectoryEntries(savedData);

        if (guild == null) {
            return new SyncGuildPacket(false, null, false, pendingTag, cooldown, dir, List.copyOf(claimEntries));
        }

        GuildData.Member self = guild.member(viewer.getUUID());
        GuildRank myRank = self != null ? self.rank() : GuildRank.RECRUIT;
        List<MemberEntry> members = new ArrayList<>(guild.members().size() + 6);
        if (guild.isNpcGuild()) {
            // Include NPC master and roster members at the top of the member list.
            members.add(new MemberEntry(new UUID(0L, 1L), guild.masterDisplayName() + " (NPC)", GuildRank.GUILD_MASTER));
            NpcGuildDefinition def = NpcGuildRegistry.byId(guild.npcGuildId());
            if (def != null) {
                int idx = 2;
                for (String npcName : def.memberNames()) {
                    members.add(new MemberEntry(new UUID(0L, idx++), npcName + " (NPC)", GuildRank.MEMBER));
                }
            }
        }
        for (GuildData.Member m : guild.members().values()) {
            members.add(new MemberEntry(m.id(), m.name(), m.rank()));
        }

        List<ApplicationEntry> apps = new ArrayList<>();
        if (!guild.isNpcGuild() && guild.hasPermission(viewer.getUUID(), GuildPermission.INVITE)) {
            guild.pruneExpiredApplications(overworldTime);
            for (GuildData.Application a : guild.pendingApplications()) {
                apps.add(new ApplicationEntry(a.playerId(), a.playerName(), a.hunterRank().name(),
                        Math.max(0L, a.expiresAt() - overworldTime)));
            }
        }

        EnumMap<GuildRank, EnumSet<GuildPermission>> perms = new EnumMap<>(GuildRank.class);
        for (GuildRank r : GuildRank.values()) {
            if (guild.isNpcGuild()) {
                EnumSet<GuildPermission> npcPerms = EnumSet.noneOf(GuildPermission.class);
                if (r == GuildRank.MEMBER || r == GuildRank.OFFICER) npcPerms.add(GuildPermission.USE_BANK);
                if (r == GuildRank.OFFICER) npcPerms.add(GuildPermission.CLAIM_GATES);
                perms.put(r, npcPerms);
            } else {
                perms.put(r, guild.permissionsFor(r));
            }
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
                guild.isNpcGuild(),
                guild.recruiting(),
                guild.minRank().name(),
                guild.motto(),
                List.copyOf(members),
                List.copyOf(apps),
                perms,
                List.copyOf(perks)
        );
        return new SyncGuildPacket(true, snap, GuildService.isGuildChatMode(viewer),
                pendingTag, cooldown, dir, List.copyOf(claimEntries));
    }

    public static void encodeDirectoryEntry(DirectoryEntry e, FriendlyByteBuf buf) {
        buf.writeUtf(e.tag, 8);
        buf.writeUtf(e.name, 32);
        buf.writeUtf(e.master, 32);
        buf.writeVarInt(e.level);
        buf.writeVarInt(e.members);
        buf.writeUtf(e.highestGateRank, 8);
        buf.writeVarInt(e.recruiting.ordinal());
        buf.writeUtf(e.minRank, 8);
        buf.writeUtf(e.motto, GuildRules.MOTTO_MAX_LEN);
        buf.writeBoolean(e.npcGuild);
    }

    public static DirectoryEntry decodeDirectoryEntry(FriendlyByteBuf buf) {
        String tag = buf.readUtf(8);
        String name = buf.readUtf(32);
        String master = buf.readUtf(32);
        int level = buf.readVarInt();
        int members = buf.readVarInt();
        String highest = buf.readUtf(8);
        GuildData.RecruitingStatus[] statuses = GuildData.RecruitingStatus.values();
        int sOrd = buf.readVarInt();
        GuildData.RecruitingStatus rec = statuses[Math.max(0, Math.min(statuses.length - 1, sOrd))];
        String minRank = buf.readUtf(8);
        String motto = buf.readUtf(GuildRules.MOTTO_MAX_LEN);
        boolean npc = buf.readBoolean();
        return new DirectoryEntry(tag, name, master, level, members, highest, rec, minRank, motto, npc);
    }

    public static void encode(SyncGuildPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.inGuild);
        buf.writeBoolean(msg.guildChatMode);
        buf.writeUtf(msg.pendingAppliedTag, 8);
        buf.writeVarLong(msg.leaveCooldownTicks);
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
            buf.writeBoolean(g.npcGuild);
            buf.writeVarInt(g.recruiting.ordinal());
            buf.writeUtf(g.minRank, 8);
            buf.writeUtf(g.motto, GuildRules.MOTTO_MAX_LEN);
            buf.writeVarInt(g.members.size());
            for (MemberEntry m : g.members) {
                buf.writeUUID(m.id);
                buf.writeUtf(m.name, 40);
                buf.writeVarInt(m.rank.ordinal());
            }
            buf.writeVarInt(g.applications.size());
            for (ApplicationEntry a : g.applications) {
                buf.writeUUID(a.playerId);
                buf.writeUtf(a.playerName, 32);
                buf.writeUtf(a.hunterRank, 8);
                buf.writeVarLong(a.ticksRemaining);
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
        buf.writeVarInt(msg.directory.size());
        for (DirectoryEntry d : msg.directory) {
            encodeDirectoryEntry(d, buf);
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
        String pendingTag = buf.readUtf(8);
        long cooldown = buf.readVarLong();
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
            boolean npcGuild = buf.readBoolean();
            GuildData.RecruitingStatus[] statuses = GuildData.RecruitingStatus.values();
            int sOrd = buf.readVarInt();
            GuildData.RecruitingStatus recruiting = statuses[Math.max(0, Math.min(statuses.length - 1, sOrd))];
            String minRank = buf.readUtf(8);
            String motto = buf.readUtf(GuildRules.MOTTO_MAX_LEN);

            int mCount = Math.min(buf.readVarInt(), 256);
            List<MemberEntry> members = new ArrayList<>(mCount);
            for (int i = 0; i < mCount; i++) {
                UUID mid = buf.readUUID();
                String mname = buf.readUtf(40);
                int rOrd = buf.readVarInt();
                members.add(new MemberEntry(mid, mname, ranks[Math.max(0, Math.min(ranks.length - 1, rOrd))]));
            }

            int aCount = Math.min(buf.readVarInt(), 128);
            List<ApplicationEntry> apps = new ArrayList<>(aCount);
            for (int i = 0; i < aCount; i++) {
                apps.add(new ApplicationEntry(buf.readUUID(), buf.readUtf(32), buf.readUtf(8), buf.readVarLong()));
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
                    hasHall, hallPos, npcGuild, recruiting, minRank, motto,
                    List.copyOf(members), List.copyOf(apps), perms, List.copyOf(perks));
        }

        int dCount = Math.min(buf.readVarInt(), 256);
        List<DirectoryEntry> dir = new ArrayList<>(dCount);
        for (int i = 0; i < dCount; i++) {
            dir.add(decodeDirectoryEntry(buf));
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
        return new SyncGuildPacket(inGuild, snap, chatMode, pendingTag, cooldown, List.copyOf(dir), List.copyOf(claims));
    }

    public static void handle(SyncGuildPacket msg, CustomPayloadEvent.Context ctx) {
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientGuildCache.update(msg)));
        ctx.setPacketHandled(true);
    }
}
