package com.projectzero.guilds;

import com.projectzero.gates.GateRank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Overworld {@link SavedData} storing all player guilds, memberships, unique name/tag indices,
 * hall claims, and active gate claims (§23d).
 */
public final class GuildSavedData extends SavedData {
    private static final String DATA_NAME = "projectzero_guilds";

    public record PublicGateClaim(
            ResourceLocation dimension,
            BlockPos gatePos,
            GateRank rank,
            String guildTag,
            String guildName,
            UUID guildId,
            long expiresAt
    ) {}

    private final Map<UUID, GuildData> guilds = new LinkedHashMap<>();
    private final Map<UUID, UUID> playerToGuild = new HashMap<>();
    private final Map<String, UUID> nameToGuild = new HashMap<>();
    private final Map<String, UUID> tagToGuild = new HashMap<>();

    public static GuildSavedData get(MinecraftServer server) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) return new GuildSavedData();
        GuildSavedData data = overworld.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(GuildSavedData::new, GuildSavedData::load, null),
                DATA_NAME);
        data.ensureNpcGuilds();
        return data;
    }

    /** Ensures every JSON-defined NPC guild exists as a live joinable entry in the guild registry (§26b). */
    public void ensureNpcGuilds() {
        for (NpcGuildDefinition def : NpcGuildRegistry.all()) {
            UUID npcUuid = npcGuildUuid(def.id());
            GuildData existing = guilds.get(npcUuid);
            if (existing == null) {
                // Skip only if a player guild already took this exact tag or name.
                if (isTagTaken(def.tag()) || isNameTaken(def.name())) continue;
                GuildData g = new GuildData(npcUuid, def.name(), def.tag(), new CompoundTag());
                g.configureNpcGuild(def);
                registerGuild(g);
            } else {
                existing.configureNpcGuild(def);
            }
        }
    }

    public static UUID npcGuildUuid(String npcGuildId) {
        return UUID.nameUUIDFromBytes(("projectzero:npc_guild:" + npcGuildId).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    public @Nullable GuildData byNpcId(String npcGuildId) {
        return guilds.get(npcGuildUuid(npcGuildId));
    }

    /** Finds which guild (if any) currently holds an active application from {@code playerId}. */
    public @Nullable GuildData findPendingApplicationGuild(UUID playerId, long overworldTime) {
        boolean changed = false;
        GuildData found = null;
        for (GuildData g : guilds.values()) {
            if (g.pruneExpiredApplications(overworldTime)) changed = true;
            if (found == null && g.applicationOf(playerId) != null) {
                found = g;
            }
        }
        if (changed) setDirty();
        return found;
    }

    /** Sorts every player &amp; NPC guild for the Guild Directory (§26b): level desc, then members desc, then name. */
    public List<GuildData> sortedForDirectory() {
        List<GuildData> list = new ArrayList<>(guilds.values());
        list.sort(Comparator.comparingInt(GuildData::level).reversed()
                .thenComparingInt(GuildData::displayMemberCount).reversed()
                .thenComparing(GuildData::name));
        return list;
    }

    public Collection<GuildData> allGuilds() {
        return guilds.values();
    }

    public @Nullable GuildData byId(UUID id) {
        return guilds.get(id);
    }

    public @Nullable GuildData byPlayer(UUID playerId) {
        UUID gid = playerToGuild.get(playerId);
        return gid == null ? null : guilds.get(gid);
    }

    public @Nullable GuildData byName(String name) {
        if (name == null) return null;
        UUID gid = nameToGuild.get(name.trim().toLowerCase(Locale.ROOT));
        return gid == null ? null : guilds.get(gid);
    }

    public @Nullable GuildData byTag(String tag) {
        if (tag == null) return null;
        UUID gid = tagToGuild.get(tag.trim().toUpperCase(Locale.ROOT));
        return gid == null ? null : guilds.get(gid);
    }

    public boolean isNameTaken(String name) {
        return nameToGuild.containsKey(name.trim().toLowerCase(Locale.ROOT));
    }

    public boolean isTagTaken(String tag) {
        return tagToGuild.containsKey(tag.trim().toUpperCase(Locale.ROOT));
    }

    public void registerGuild(GuildData guild) {
        guilds.put(guild.id(), guild);
        nameToGuild.put(guild.name().toLowerCase(Locale.ROOT), guild.id());
        tagToGuild.put(guild.tag().toUpperCase(Locale.ROOT), guild.id());
        for (UUID mid : guild.members().keySet()) {
            playerToGuild.put(mid, guild.id());
        }
        setDirty();
    }

    public void addMember(GuildData guild, GuildData.Member member) {
        guild.members().put(member.id(), member);
        playerToGuild.put(member.id(), guild.id());
        setDirty();
    }

    public void removeMember(GuildData guild, UUID playerId) {
        guild.members().remove(playerId);
        playerToGuild.remove(playerId);
        setDirty();
    }

    public void disbandGuild(UUID guildId) {
        GuildData removed = guilds.remove(guildId);
        if (removed == null) return;
        nameToGuild.remove(removed.name().toLowerCase(Locale.ROOT));
        tagToGuild.remove(removed.tag().toUpperCase(Locale.ROOT));
        for (UUID mid : removed.members().keySet()) {
            playerToGuild.remove(mid);
        }
        setDirty();
    }

    /**
     * Sorts guilds for the Ranking Board Guild tab (§23d):
     * top guilds by clears, then highest gate rank cleared, then guild level, then name.
     */
    public List<GuildData> sortedForRanking() {
        List<GuildData> list = new ArrayList<>(guilds.values());
        list.sort(Comparator.comparingInt(GuildData::gatesCleared).reversed()
                .thenComparingInt(g -> g.highestGateRank() == null ? -1 : g.highestGateRank().ordinal()).reversed()
                .thenComparingInt(GuildData::level).reversed()
                .thenComparing(GuildData::name));
        return list;
    }

    /** Collects all non-expired gate claims across all guilds, pruning expired ones. */
    public List<PublicGateClaim> activeGateClaims(long overworldTime) {
        boolean changed = false;
        List<PublicGateClaim> out = new ArrayList<>();
        for (GuildData g : guilds.values()) {
            if (g.pruneExpiredClaims(overworldTime)) {
                changed = true;
            }
            for (GuildData.GateClaim c : g.gateClaims()) {
                out.add(new PublicGateClaim(
                        c.dimension(), c.gatePos(), c.rank(), g.tag(), g.name(), g.id(), c.expiresAt()));
            }
        }
        if (changed) setDirty();
        return out;
    }

    public @Nullable PublicGateClaim findGateClaim(ResourceLocation dim, BlockPos gatePos, long overworldTime) {
        for (PublicGateClaim c : activeGateClaims(overworldTime)) {
            if (c.dimension().equals(dim) && c.gatePos().distSqr(gatePos) <= 100.0) {
                return c;
            }
        }
        return null;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (GuildData g : guilds.values()) {
            list.add(g.save(registries));
        }
        tag.put("Guilds", list);
        return tag;
    }

    public static GuildSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        GuildSavedData data = new GuildSavedData();
        ListTag list = tag.getList("Guilds", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            GuildData g = GuildData.load(list.getCompound(i), registries);
            data.guilds.put(g.id(), g);
            data.nameToGuild.put(g.name().toLowerCase(Locale.ROOT), g.id());
            data.tagToGuild.put(g.tag().toUpperCase(Locale.ROOT), g.id());
            for (UUID mid : g.members().keySet()) {
                data.playerToGuild.put(mid, g.id());
            }
        }
        return data;
    }
}
