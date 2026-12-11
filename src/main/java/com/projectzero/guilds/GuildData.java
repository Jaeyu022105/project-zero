package com.projectzero.guilds;

import com.projectzero.gates.GateRank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Persistent state of a single player guild (§23d).
 */
public final class GuildData {
    public record Member(UUID id, String name, GuildRank rank, long joinedAt) {}

    public record GateClaim(
            ResourceLocation dimension,
            BlockPos gatePos,
            GateRank rank,
            long expiresAt,
            String claimedBy
    ) {
        public GateClaim {
            gatePos = gatePos.immutable();
        }
    }

    public static final int VAULT_CAPACITY = GuildRules.MAX_CHEST_ROWS * 9;

    private final UUID id;
    private final String name;
    private final String tag;
    private CompoundTag emblemBanner;
    private final Map<UUID, Member> members = new LinkedHashMap<>();
    private final EnumMap<GuildRank, EnumSet<GuildPermission>> rankPermissions = new EnumMap<>(GuildRank.class);
    private long bankMarks = 0L;
    private long xp = 0L;
    private int level = 1;
    private int gatesCleared = 0;
    private @Nullable GateRank highestGateRank = null;
    private @Nullable GuildHallClaims.HallClaim hallClaim = null;
    private final List<GateClaim> gateClaims = new ArrayList<>();
    private final NonNullList<ItemStack> vault = NonNullList.withSize(VAULT_CAPACITY, ItemStack.EMPTY);

    public GuildData(UUID id, String name, String tag, CompoundTag emblemBanner) {
        this.id = id;
        this.name = name;
        this.tag = tag;
        this.emblemBanner = emblemBanner == null ? new CompoundTag() : emblemBanner.copy();
        for (GuildRank r : GuildRank.values()) {
            rankPermissions.put(r, r.defaultPermissions());
        }
    }

    public UUID id() { return id; }
    public String name() { return name; }
    public String tag() { return tag; }
    public CompoundTag emblemBanner() { return emblemBanner; }
    public void setEmblemBanner(CompoundTag tag) { this.emblemBanner = tag == null ? new CompoundTag() : tag.copy(); }
    public Map<UUID, Member> members() { return members; }
    public long bankMarks() { return bankMarks; }
    public void setBankMarks(long marks) { this.bankMarks = Math.max(0L, marks); }
    public long xp() { return xp; }
    public int level() { return level; }
    public int gatesCleared() { return gatesCleared; }
    public @Nullable GateRank highestGateRank() { return highestGateRank; }
    public @Nullable GuildHallClaims.HallClaim hallClaim() { return hallClaim; }
    public void setHallClaim(@Nullable GuildHallClaims.HallClaim claim) { this.hallClaim = claim; }
    public List<GateClaim> gateClaims() { return gateClaims; }
    public NonNullList<ItemStack> vault() { return vault; }

    public int unlockedVaultRows() {
        return GuildPerkRegistry.totalChestRows(level);
    }

    public int unlockedVaultSlots() {
        return unlockedVaultRows() * 9;
    }

    public @Nullable Member member(UUID playerId) {
        return members.get(playerId);
    }

    public @Nullable UUID masterId() {
        for (Member m : members.values()) {
            if (m.rank() == GuildRank.GUILD_MASTER) return m.id();
        }
        return null;
    }

    public boolean hasPermission(UUID playerId, GuildPermission perm) {
        Member m = members.get(playerId);
        if (m == null) return false;
        if (m.rank() == GuildRank.GUILD_MASTER) return true;
        EnumSet<GuildPermission> set = rankPermissions.get(m.rank());
        return set != null && set.contains(perm);
    }

    public EnumSet<GuildPermission> permissionsFor(GuildRank rank) {
        if (rank == GuildRank.GUILD_MASTER) return EnumSet.allOf(GuildPermission.class);
        return EnumSet.copyOf(rankPermissions.getOrDefault(rank, EnumSet.noneOf(GuildPermission.class)));
    }

    public boolean setPermission(GuildRank rank, GuildPermission perm, boolean allowed) {
        if (rank == GuildRank.GUILD_MASTER) return false;
        EnumSet<GuildPermission> set = rankPermissions.computeIfAbsent(rank, r -> EnumSet.noneOf(GuildPermission.class));
        if (allowed) return set.add(perm);
        return set.remove(perm);
    }

    /** Adds guild XP and returns true if the guild leveled up. */
    public boolean addXp(long amount) {
        if (amount <= 0L) return false;
        this.xp += amount;
        int next = GuildRules.levelForXp(this.xp);
        if (next > this.level) {
            this.level = next;
            return true;
        }
        return false;
    }

    public void setLevel(int targetLevel) {
        int clamped = Math.max(1, Math.min(GuildRules.MAX_LEVEL, targetLevel));
        this.level = clamped;
        this.xp = Math.max(this.xp, GuildRules.xpForLevel(clamped));
    }

    public void recordGateClear(GateRank rank) {
        this.gatesCleared++;
        if (this.highestGateRank == null || rank.ordinal() > this.highestGateRank.ordinal()) {
            this.highestGateRank = rank;
        }
    }

    public boolean pruneExpiredClaims(long overworldTime) {
        return gateClaims.removeIf(c -> c.expiresAt() <= overworldTime);
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag out = new CompoundTag();
        out.putUUID("Id", id);
        out.putString("Name", name);
        out.putString("Tag", tag);
        if (!emblemBanner.isEmpty()) {
            out.put("Emblem", emblemBanner.copy());
        }
        out.putLong("BankMarks", bankMarks);
        out.putLong("Xp", xp);
        out.putInt("Level", level);
        out.putInt("GatesCleared", gatesCleared);
        if (highestGateRank != null) {
            out.putString("HighestGateRank", highestGateRank.name());
        }

        ListTag memberList = new ListTag();
        for (Member m : members.values()) {
            CompoundTag mt = new CompoundTag();
            mt.putUUID("Id", m.id());
            mt.putString("Name", m.name());
            mt.putString("Rank", m.rank().name());
            mt.putLong("JoinedAt", m.joinedAt());
            memberList.add(mt);
        }
        out.put("Members", memberList);

        CompoundTag permsTag = new CompoundTag();
        for (GuildRank r : GuildRank.values()) {
            ListTag pl = new ListTag();
            for (GuildPermission p : permissionsFor(r)) {
                pl.add(StringTag.valueOf(p.name()));
            }
            permsTag.put(r.name(), pl);
        }
        out.put("Permissions", permsTag);

        if (hallClaim != null) {
            CompoundTag ht = new CompoundTag();
            ht.putString("Dim", hallClaim.dimension().toString());
            ht.putInt("ChunkX", hallClaim.chunkX());
            ht.putInt("ChunkZ", hallClaim.chunkZ());
            ht.putLong("Origin", hallClaim.originPos().asLong());
            if (hallClaim.waypointPos() != null) {
                ht.putLong("Waypoint", hallClaim.waypointPos().asLong());
            }
            out.put("HallClaim", ht);
        }

        ListTag claimsList = new ListTag();
        for (GateClaim c : gateClaims) {
            CompoundTag ct = new CompoundTag();
            ct.putString("Dim", c.dimension().toString());
            ct.putLong("Pos", c.gatePos().asLong());
            ct.putString("Rank", c.rank().name());
            ct.putLong("ExpiresAt", c.expiresAt());
            ct.putString("ClaimedBy", c.claimedBy());
            claimsList.add(ct);
        }
        out.put("GateClaims", claimsList);

        CompoundTag vaultTag = new CompoundTag();
        ContainerHelper.saveAllItems(vaultTag, vault, registries);
        out.put("Vault", vaultTag);
        return out;
    }

    public static GuildData load(CompoundTag tag, HolderLookup.Provider registries) {
        UUID id = tag.getUUID("Id");
        String name = tag.getString("Name");
        String gTag = tag.getString("Tag");
        CompoundTag emblem = tag.contains("Emblem", Tag.TAG_COMPOUND) ? tag.getCompound("Emblem") : new CompoundTag();
        GuildData data = new GuildData(id, name, gTag, emblem);
        data.bankMarks = Math.max(0L, tag.getLong("BankMarks"));
        data.xp = Math.max(0L, tag.getLong("Xp"));
        data.level = Math.max(1, Math.min(GuildRules.MAX_LEVEL, tag.contains("Level") ? tag.getInt("Level") : 1));
        data.gatesCleared = Math.max(0, tag.getInt("GatesCleared"));
        if (tag.contains("HighestGateRank")) {
            data.highestGateRank = GateRank.byName(tag.getString("HighestGateRank"));
        }

        ListTag memberList = tag.getList("Members", Tag.TAG_COMPOUND);
        for (int i = 0; i < memberList.size(); i++) {
            CompoundTag mt = memberList.getCompound(i);
            if (!mt.hasUUID("Id")) continue;
            UUID mid = mt.getUUID("Id");
            String mname = mt.getString("Name");
            GuildRank rank = GuildRank.byName(mt.getString("Rank"));
            if (rank == null) rank = GuildRank.MEMBER;
            long joined = mt.getLong("JoinedAt");
            data.members.put(mid, new Member(mid, mname, rank, joined));
        }

        if (tag.contains("Permissions", Tag.TAG_COMPOUND)) {
            CompoundTag permsTag = tag.getCompound("Permissions");
            for (GuildRank r : GuildRank.values()) {
                if (r == GuildRank.GUILD_MASTER) continue;
                if (permsTag.contains(r.name(), Tag.TAG_LIST)) {
                    EnumSet<GuildPermission> set = EnumSet.noneOf(GuildPermission.class);
                    ListTag pl = permsTag.getList(r.name(), Tag.TAG_STRING);
                    for (int i = 0; i < pl.size(); i++) {
                        GuildPermission p = GuildPermission.byName(pl.getString(i));
                        if (p != null) set.add(p);
                    }
                    data.rankPermissions.put(r, set);
                }
            }
        }

        if (tag.contains("HallClaim", Tag.TAG_COMPOUND)) {
            CompoundTag ht = tag.getCompound("HallClaim");
            ResourceLocation dim = ResourceLocation.tryParse(ht.getString("Dim"));
            if (dim != null) {
                BlockPos origin = BlockPos.of(ht.getLong("Origin"));
                BlockPos wp = ht.contains("Waypoint") ? BlockPos.of(ht.getLong("Waypoint")) : null;
                data.hallClaim = new GuildHallClaims.HallClaim(dim, ht.getInt("ChunkX"), ht.getInt("ChunkZ"), origin, wp);
            }
        }

        ListTag claimsList = tag.getList("GateClaims", Tag.TAG_COMPOUND);
        for (int i = 0; i < claimsList.size(); i++) {
            CompoundTag ct = claimsList.getCompound(i);
            ResourceLocation dim = ResourceLocation.tryParse(ct.getString("Dim"));
            GateRank r = GateRank.byName(ct.getString("Rank"));
            if (dim != null && r != null) {
                data.gateClaims.add(new GateClaim(
                        dim,
                        BlockPos.of(ct.getLong("Pos")),
                        r,
                        ct.getLong("ExpiresAt"),
                        ct.getString("ClaimedBy")
                ));
            }
        }

        if (tag.contains("Vault", Tag.TAG_COMPOUND)) {
            ContainerHelper.loadAllItems(tag.getCompound("Vault"), data.vault, registries);
        }
        return data;
    }
}
