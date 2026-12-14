package com.projectzero.guilds;

import com.projectzero.ProjectZero;
import com.projectzero.association.AssociationService;
import com.projectzero.association.HunterRank;
import com.projectzero.economy.WalletService;
import com.projectzero.gates.GateBlock;
import com.projectzero.gates.GateBlockEntity;
import com.projectzero.gates.GateRank;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SyncGuildPacket;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModItems;
import com.projectzero.standing.StandingRequirement;
import com.projectzero.standing.StandingService;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.waypoints.PlayerWaypoints;
import com.projectzero.waypoints.WaypointSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative manager for player guilds (DESIGN-DOCUMENT.md §23d).
 */
public final class GuildService {
    private GuildService() {}

    public static final String GUILD_CHAT_MODE_KEY = ProjectZero.MOD_ID + ":guild_chat_mode";
    public static final String GUILD_LEFT_AT_KEY = ProjectZero.MOD_ID + ":guild_left_at";

    public record PendingInvite(UUID guildId, String guildName, String inviterName, long expiresAt) {}

    private static final Map<UUID, PendingInvite> PENDING_INVITES = new ConcurrentHashMap<>();

    public static void clearRuntimeState() {
        PENDING_INVITES.clear();
    }

    public static @Nullable GuildData guildOf(ServerPlayer player) {
        if (player == null || player.getServer() == null) return null;
        return GuildSavedData.get(player.getServer()).byPlayer(player.getUUID());
    }

    public static @Nullable GuildData guildOf(MinecraftServer server, UUID playerId) {
        if (server == null || playerId == null) return null;
        return GuildSavedData.get(server).byPlayer(playerId);
    }

    public static boolean isGuildChatMode(ServerPlayer player) {
        return player.getPersistentData().getBoolean(GUILD_CHAT_MODE_KEY);
    }

    public static boolean toggleGuildChatMode(ServerPlayer player) {
        if (guildOf(player) == null) {
            player.getPersistentData().putBoolean(GUILD_CHAT_MODE_KEY, false);
            return false;
        }
        boolean next = !isGuildChatMode(player);
        player.getPersistentData().putBoolean(GUILD_CHAT_MODE_KEY, next);
        sync(player);
        return next;
    }

    // ------------------------------------------------------------------ validation & founding

    public static @Nullable String validateFoundingPrerequisites(ServerPlayer player) {
        if (player.getServer() == null) return "Server unavailable.";
        if (guildOf(player) != null) return "You already belong to a guild.";
        HunterRank rank = AssociationService.rank(player);
        if (rank.ordinal() < GuildRules.MIN_FOUNDING_RANK.ordinal()) {
            return "Requires Hunter Rank " + GuildRules.MIN_FOUNDING_RANK.name() + " or higher (current: " + rank.name() + ").";
        }
        StandingRequirement req = new StandingRequirement(StandingService.FACTION_ASSOCIATION, GuildRules.MIN_FOUNDING_STANDING);
        if (!req.isMet(player)) {
            return "Requires " + GuildRules.MIN_FOUNDING_STANDING.displayName() + " standing with the Hunter's Association.";
        }
        if (WalletService.balance(player) < GuildRules.FOUNDING_FEE) {
            return "Requires " + GuildRules.FOUNDING_FEE + " Marks to register a guild.";
        }
        if (heldBanner(player).isEmpty()) {
            return "Hold a banner in your main hand or offhand to register as your guild emblem.";
        }
        return null;
    }

    public static ItemStack heldBanner(ServerPlayer player) {
        if (player.getMainHandItem().getItem() instanceof BannerItem) return player.getMainHandItem();
        if (player.getOffhandItem().getItem() instanceof BannerItem) return player.getOffhandItem();
        return ItemStack.EMPTY;
    }

    public static @Nullable String validateNameAndTag(MinecraftServer server, String rawName, String rawTag) {
        String name = rawName == null ? "" : rawName.trim();
        String tag = rawTag == null ? "" : rawTag.trim().toUpperCase(Locale.ROOT);
        if (name.length() < GuildRules.NAME_MIN_LEN || name.length() > GuildRules.NAME_MAX_LEN) {
            return "Guild name must be " + GuildRules.NAME_MIN_LEN + " to " + GuildRules.NAME_MAX_LEN + " characters.";
        }
        if (!name.matches("[A-Za-z0-9 '&-]+")) {
            return "Guild name may only use letters, numbers, spaces, hyphens, or apostrophes.";
        }
        if (tag.length() < GuildRules.TAG_MIN_LEN || tag.length() > GuildRules.TAG_MAX_LEN || !tag.matches("[A-Z]+")) {
            return "Guild tag must be " + GuildRules.TAG_MIN_LEN + " to " + GuildRules.TAG_MAX_LEN + " letters.";
        }
        GuildSavedData data = GuildSavedData.get(server);
        if (data.isNameTaken(name)) return "A guild named \"" + name + "\" already exists.";
        if (data.isTagTaken(tag)) return "The guild tag [" + tag + "] is already in use.";
        return null;
    }

    public static @Nullable String foundGuild(ServerPlayer founder, String rawName, String rawTag, boolean adminBypass) {
        MinecraftServer server = founder.getServer();
        if (server == null) return "Server unavailable.";
        if (guildOf(founder) != null) return "You already belong to a guild.";

        String nameErr = validateNameAndTag(server, rawName, rawTag);
        if (nameErr != null) return nameErr;

        ItemStack banner = heldBanner(founder);
        if (!adminBypass) {
            String prereq = validateFoundingPrerequisites(founder);
            if (prereq != null) return prereq;
            if (!WalletService.charge(founder, GuildRules.FOUNDING_FEE)) {
                return "Requires " + GuildRules.FOUNDING_FEE + " Marks to register a guild.";
            }
        }

        String name = rawName.trim();
        String tag = rawTag.trim().toUpperCase(Locale.ROOT);
        CompoundTag emblemTag = encodeBannerEmblem(founder, banner);

        GuildSavedData data = GuildSavedData.get(server);
        GuildData guild = new GuildData(UUID.randomUUID(), name, tag, emblemTag);
        long now = server.overworld().getGameTime();
        guild.members().put(founder.getUUID(),
                new GuildData.Member(founder.getUUID(), founder.getGameProfile().getName(), GuildRank.GUILD_MASTER, now));
        data.registerGuild(guild);

        founder.refreshDisplayName();
        founder.refreshTabListName();
        sync(founder);
        broadcastPublicClaims(server);

        SystemNotices.system(founder, NoticeType.QUEST, Component.literal("GUILD FOUNDED"),
                Component.literal("[" + tag + "] " + name + " has been registered with the Association.")
                        .withStyle(ChatFormatting.WHITE), null);
        founder.level().playSound(null, founder.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                SoundSource.PLAYERS, 0.9F, 1.1F);
        return null;
    }

    private static CompoundTag encodeBannerEmblem(ServerPlayer player, ItemStack banner) {
        CompoundTag out = new CompoundTag();
        if (banner.isEmpty() || !(banner.getItem() instanceof BannerItem bi)) return out;
        out.putInt("BaseColor", bi.getColor().getId());
        net.minecraft.nbt.Tag saved = banner.copyWithCount(1).save(player.registryAccess());
        if (saved instanceof CompoundTag ct) {
            out.put("BannerStack", ct);
        }
        return out;
    }

    public static long remainingLeaveCooldownTicks(ServerPlayer player) {
        if (player == null || player.getServer() == null) return 0L;
        if (!player.getPersistentData().contains(GUILD_LEFT_AT_KEY)) return 0L;
        long leftAt = player.getPersistentData().getLong(GUILD_LEFT_AT_KEY);
        long now = player.getServer().overworld().getGameTime();
        return Math.max(0L, GuildRules.LEAVE_COOLDOWN_TICKS - (now - leftAt));
    }

    public static String formatCooldown(long ticks) {
        long hours = Math.max(1L, (ticks + 999L) / 1000L);
        return hours + " in-game hour" + (hours == 1L ? "" : "s");
    }

    public static void copyPlayerData(net.minecraft.world.entity.player.Player from, net.minecraft.world.entity.player.Player to) {
        if (from.getPersistentData().contains(GUILD_CHAT_MODE_KEY)) {
            to.getPersistentData().putBoolean(GUILD_CHAT_MODE_KEY, from.getPersistentData().getBoolean(GUILD_CHAT_MODE_KEY));
        }
        if (from.getPersistentData().contains(GUILD_LEFT_AT_KEY)) {
            to.getPersistentData().putLong(GUILD_LEFT_AT_KEY, from.getPersistentData().getLong(GUILD_LEFT_AT_KEY));
        }
    }

    // ------------------------------------------------------------------ membership

    public static @Nullable String invite(ServerPlayer actor, ServerPlayer target) {
        MinecraftServer server = actor.getServer();
        if (server == null) return "Server unavailable.";
        GuildData guild = guildOf(actor);
        if (guild == null) return "You are not in a guild.";
        if (guild.isNpcGuild()) return "NPC guilds manage their own membership.";
        if (!guild.hasPermission(actor.getUUID(), GuildPermission.INVITE)) {
            return "You do not have permission to invite players.";
        }
        if (guildOf(target) != null) return target.getGameProfile().getName() + " is already in a guild.";

        long expiresAt = server.overworld().getGameTime() + GuildRules.INVITE_TIMEOUT_TICKS;
        PENDING_INVITES.put(target.getUUID(), new PendingInvite(guild.id(), guild.name(), actor.getGameProfile().getName(), expiresAt));
        SystemNotices.system(target, NoticeType.QUEST, Component.literal("GUILD INVITE"),
                Component.literal(actor.getGameProfile().getName() + " invited you to join [" + guild.tag() + "] "
                        + guild.name() + ". Use /pz guild accept or /pz guild decline.").withStyle(ChatFormatting.WHITE), null);
        return null;
    }

    public static @Nullable String acceptInvite(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return "Server unavailable.";
        if (guildOf(player) != null) {
            PENDING_INVITES.remove(player.getUUID());
            return "You are already in a guild.";
        }
        long cd = remainingLeaveCooldownTicks(player);
        if (cd > 0L) {
            return "You left a guild recently. Wait " + formatCooldown(cd) + " before joining another.";
        }
        PendingInvite inv = PENDING_INVITES.remove(player.getUUID());
        if (inv == null || inv.expiresAt() < server.overworld().getGameTime()) {
            return "You have no pending guild invite.";
        }
        GuildSavedData data = GuildSavedData.get(server);
        GuildData guild = data.byId(inv.guildId());
        if (guild == null) return "That guild no longer exists.";

        data.addMember(guild, new GuildData.Member(
                player.getUUID(), player.getGameProfile().getName(), GuildRank.RECRUIT, server.overworld().getGameTime()));
        player.refreshDisplayName();
        player.refreshTabListName();
        attuneMemberToHallWaypoint(server, guild, player);
        notifyGuild(server, guild, Component.literal(player.getGameProfile().getName() + " joined the guild.")
                .withStyle(ChatFormatting.AQUA));
        syncGuild(server, guild);
        return null;
    }

    public static @Nullable String declineInvite(ServerPlayer player) {
        PendingInvite inv = PENDING_INVITES.remove(player.getUUID());
        if (inv == null) return "You have no pending guild invite.";
        return null;
    }

    public static @Nullable String leave(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return "Server unavailable.";
        GuildSavedData data = GuildSavedData.get(server);
        GuildData guild = data.byPlayer(player.getUUID());
        if (guild == null) return "You are not in a guild.";
        GuildData.Member self = guild.member(player.getUUID());
        if (!guild.isNpcGuild() && self != null && self.rank() == GuildRank.GUILD_MASTER) {
            if (guild.members().size() > 1) {
                return "Pass mastership first (/pz guild promote <player> master) or /pz guild disband.";
            }
            String err = disband(player);
            if (err == null) {
                player.getPersistentData().putLong(GUILD_LEFT_AT_KEY, server.overworld().getGameTime());
            }
            return err;
        }
        data.removeMember(guild, player.getUUID());
        player.getPersistentData().putBoolean(GUILD_CHAT_MODE_KEY, false);
        player.getPersistentData().putLong(GUILD_LEFT_AT_KEY, server.overworld().getGameTime());
        player.refreshDisplayName();
        player.refreshTabListName();
        sync(player);
        notifyGuild(server, guild, Component.literal(player.getGameProfile().getName() + " left the guild.")
                .withStyle(ChatFormatting.GRAY));
        syncGuild(server, guild);
        return null;
    }

    public static @Nullable String kick(ServerPlayer actor, UUID targetId) {
        MinecraftServer server = actor.getServer();
        if (server == null) return "Server unavailable.";
        GuildSavedData data = GuildSavedData.get(server);
        GuildData guild = data.byPlayer(actor.getUUID());
        if (guild == null) return "You are not in a guild.";
        if (guild.isNpcGuild()) return "NPC guilds manage their own membership.";
        if (!guild.hasPermission(actor.getUUID(), GuildPermission.KICK)) {
            return "You do not have permission to kick members.";
        }
        GuildData.Member actorMem = guild.member(actor.getUUID());
        GuildData.Member targetMem = guild.member(targetId);
        if (actorMem == null || targetMem == null) return "That player is not in your guild.";
        if (actor.getUUID().equals(targetId)) return "Use /pz guild leave to leave the guild.";
        if (!actorMem.rank().outranks(targetMem.rank())) {
            return "You cannot kick a member of equal or higher rank.";
        }
        data.removeMember(guild, targetId);
        ServerPlayer onlineTarget = server.getPlayerList().getPlayer(targetId);
        if (onlineTarget != null) {
            onlineTarget.getPersistentData().putBoolean(GUILD_CHAT_MODE_KEY, false);
            onlineTarget.refreshDisplayName();
            onlineTarget.refreshTabListName();
            sync(onlineTarget);
            SystemNotices.system(onlineTarget, NoticeType.WARNING, Component.literal("GUILD"),
                    Component.literal("You were removed from [" + guild.tag() + "] " + guild.name() + ".")
                            .withStyle(ChatFormatting.WHITE), null);
        }
        notifyGuild(server, guild, Component.literal(targetMem.name() + " was removed from the guild.")
                .withStyle(ChatFormatting.GRAY));
        syncGuild(server, guild);
        return null;
    }

    public static @Nullable String setMemberRank(ServerPlayer actor, UUID targetId, GuildRank newRank) {
        MinecraftServer server = actor.getServer();
        if (server == null) return "Server unavailable.";
        GuildSavedData data = GuildSavedData.get(server);
        GuildData guild = data.byPlayer(actor.getUUID());
        if (guild == null) return "You are not in a guild.";
        if (guild.isNpcGuild()) return "Ranks in NPC guilds are earned by guild XP, not assigned by members.";
        GuildData.Member actorMem = guild.member(actor.getUUID());
        GuildData.Member targetMem = guild.member(targetId);
        if (actorMem == null || targetMem == null) return "That player is not in your guild.";
        if (actor.getUUID().equals(targetId)) return "You cannot change your own rank.";

        // Passing mastership.
        if (newRank == GuildRank.GUILD_MASTER) {
            if (actorMem.rank() != GuildRank.GUILD_MASTER) {
                return "Only the Guild Master can pass mastership.";
            }
            guild.members().put(actor.getUUID(), new GuildData.Member(actorMem.id(), actorMem.name(), GuildRank.VICE_MASTER, actorMem.joinedAt()));
            guild.members().put(targetId, new GuildData.Member(targetMem.id(), targetMem.name(), GuildRank.GUILD_MASTER, targetMem.joinedAt()));
            data.setDirty();
            notifyGuild(server, guild, Component.literal(targetMem.name() + " is now the Guild Master of " + guild.name() + ".")
                    .withStyle(ChatFormatting.GOLD));
            syncGuild(server, guild);
            return null;
        }

        if (!guild.hasPermission(actor.getUUID(), GuildPermission.PROMOTE)) {
            return "You do not have permission to change ranks.";
        }
        if (!actorMem.rank().outranks(targetMem.rank()) || !actorMem.rank().outranks(newRank)) {
            return "You can only assign ranks strictly below your own.";
        }
        guild.members().put(targetId, new GuildData.Member(targetMem.id(), targetMem.name(), newRank, targetMem.joinedAt()));
        data.setDirty();
        notifyGuild(server, guild, Component.literal(targetMem.name() + " is now " + newRank.displayName() + ".")
                .withStyle(ChatFormatting.AQUA));
        syncGuild(server, guild);
        return null;
    }

    public static @Nullable String setRankPermission(ServerPlayer actor, GuildRank rank, GuildPermission perm, boolean allowed) {
        MinecraftServer server = actor.getServer();
        if (server == null) return "Server unavailable.";
        GuildSavedData data = GuildSavedData.get(server);
        GuildData guild = data.byPlayer(actor.getUUID());
        if (guild == null) return "You are not in a guild.";
        if (guild.isNpcGuild()) return "NPC guild rank permissions cannot be edited.";
        GuildData.Member mem = guild.member(actor.getUUID());
        if (mem == null || mem.rank() != GuildRank.GUILD_MASTER) {
            return "Only the Guild Master can edit rank permissions.";
        }
        if (rank == GuildRank.GUILD_MASTER) return "Guild Master permissions cannot be changed.";
        guild.setPermission(rank, perm, allowed);
        data.setDirty();
        syncGuild(server, guild);
        return null;
    }

    public static @Nullable String disband(ServerPlayer actor) {
        MinecraftServer server = actor.getServer();
        if (server == null) return "Server unavailable.";
        GuildSavedData data = GuildSavedData.get(server);
        GuildData guild = data.byPlayer(actor.getUUID());
        if (guild == null) return "You are not in a guild.";
        if (guild.isNpcGuild()) return "You cannot disband an NPC guild.";
        GuildData.Member mem = guild.member(actor.getUUID());
        if (mem == null || mem.rank() != GuildRank.GUILD_MASTER) {
            return "Only the Guild Master can disband the guild.";
        }
        return disbandById(server, guild.id());
    }

    public static @Nullable String disbandById(MinecraftServer server, UUID guildId) {
        GuildSavedData data = GuildSavedData.get(server);
        GuildData guild = data.byId(guildId);
        if (guild == null) return "Guild not found.";
        List<UUID> memberIds = new ArrayList<>(guild.members().keySet());
        String label = "[" + guild.tag() + "] " + guild.name();
        data.disbandGuild(guildId);
        for (UUID mid : memberIds) {
            ServerPlayer p = server.getPlayerList().getPlayer(mid);
            if (p != null) {
                p.getPersistentData().putBoolean(GUILD_CHAT_MODE_KEY, false);
                p.refreshDisplayName();
                p.refreshTabListName();
                sync(p);
                SystemNotices.system(p, NoticeType.WARNING, Component.literal("GUILD DISBANDED"),
                        Component.literal(label + " has been disbanded.").withStyle(ChatFormatting.WHITE), null);
            }
        }
        broadcastPublicClaims(server);
        return null;
    }

    // ------------------------------------------------------------------ bank

    public static @Nullable String depositMarks(ServerPlayer player, long amount) {
        if (com.projectzero.gates.red.RedGateService.isTrapped(player)) {
            return "The sealed red gate cuts off guild bank access.";
        }
        if (amount <= 0L) return "Amount must be positive.";
        MinecraftServer server = player.getServer();
        if (server == null) return "Server unavailable.";
        GuildSavedData data = GuildSavedData.get(server);
        GuildData guild = data.byPlayer(player.getUUID());
        if (guild == null) return "You are not in a guild.";
        if (!guild.hasPermission(player.getUUID(), GuildPermission.USE_BANK)) {
            return "You do not have permission to use the guild bank.";
        }
        if (!WalletService.charge(player, amount)) {
            return "Not enough Marks (you have " + WalletService.balance(player) + ").";
        }
        guild.setBankMarks(guild.bankMarks() + amount);
        data.setDirty();
        notifyGuild(server, guild, Component.literal(player.getGameProfile().getName() + " deposited " + amount
                + " Marks (Bank: " + guild.bankMarks() + ").").withStyle(ChatFormatting.GOLD));
        syncGuild(server, guild);
        return null;
    }

    public static @Nullable String withdrawMarks(ServerPlayer player, long amount) {
        if (com.projectzero.gates.red.RedGateService.isTrapped(player)) {
            return "The sealed red gate cuts off guild bank access.";
        }
        if (amount <= 0L) return "Amount must be positive.";
        MinecraftServer server = player.getServer();
        if (server == null) return "Server unavailable.";
        GuildSavedData data = GuildSavedData.get(server);
        GuildData guild = data.byPlayer(player.getUUID());
        if (guild == null) return "You are not in a guild.";
        if (guild.isNpcGuild()) return "You cannot withdraw from an NPC guild's bank.";
        if (!guild.hasPermission(player.getUUID(), GuildPermission.WITHDRAW_BANK)) {
            return "You do not have permission to withdraw from the guild bank.";
        }
        if (guild.bankMarks() < amount) {
            return "Guild bank only holds " + guild.bankMarks() + " Marks.";
        }
        guild.setBankMarks(guild.bankMarks() - amount);
        data.setDirty();
        WalletService.pay(player, amount);
        notifyGuild(server, guild, Component.literal(player.getGameProfile().getName() + " withdrew " + amount
                + " Marks (Bank: " + guild.bankMarks() + ").").withStyle(ChatFormatting.YELLOW));
        syncGuild(server, guild);
        return null;
    }

    // ------------------------------------------------------------------ guild hall & waypoint perk

    public static @Nullable String charterGuildHall(ServerPlayer player, ServerLevel level, BlockPos clickedPos) {
        if (com.projectzero.gates.red.RedGateService.isTrapped(player)) {
            return "You cannot charter a guild hall inside a red gate.";
        }
        MinecraftServer server = player.getServer();
        if (server == null) return "Server unavailable.";
        GuildSavedData data = GuildSavedData.get(server);
        GuildData guild = data.byPlayer(player.getUUID());
        if (guild == null) return "You must belong to a guild to use a Guild Hall Charter.";
        if (guild.isNpcGuild()) return "NPC guilds already hold their own quarters.";
        GuildData.Member mem = guild.member(player.getUUID());
        if (mem == null || (mem.rank() != GuildRank.GUILD_MASTER && mem.rank() != GuildRank.VICE_MASTER)) {
            return "Only the Guild Master or Vice-Master may charter a guild hall.";
        }
        GuildHallClaims.ValidationResult res = GuildHallClaims.validateClaim(level, clickedPos, guild.id(), data);
        if (!res.ok()) return res.reason();

        ChunkPos cp = new ChunkPos(clickedPos);
        BlockPos origin = clickedPos.above().immutable();
        GuildHallClaims.HallClaim claim = new GuildHallClaims.HallClaim(
                level.dimension().location(), cp.x, cp.z, origin, null);
        guild.setHallClaim(claim);
        data.setDirty();

        // Give the founder a Guild Chest to place in their hall.
        ItemStack chest = new ItemStack(ModItems.GUILD_CHEST.get());
        if (!player.getInventory().add(chest)) {
            player.drop(chest, false);
        }

        // If the guild already unlocked the hall waypoint perk, place & attune it right away.
        if (GuildPerkRegistry.hasHallWaypoint(guild.level())) {
            ensureHallWaypoint(server, guild);
        }

        notifyGuild(server, guild, Component.literal("Guild hall chartered at "
                + origin.getX() + ", " + origin.getY() + ", " + origin.getZ() + " (chunk " + cp.x + ", " + cp.z + ").")
                .withStyle(ChatFormatting.AQUA));
        syncGuild(server, guild);
        return null;
    }

    public static void ensureHallWaypoint(MinecraftServer server, GuildData guild) {
        GuildHallClaims.HallClaim hc = guild.hallClaim();
        if (hc == null || !GuildPerkRegistry.hasHallWaypoint(guild.level())) return;
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, hc.dimension()));
        if (level == null) return;

        BlockPos wpPos = hc.waypointPos();
        if (wpPos == null || !level.getBlockState(wpPos).is(ModBlocks.WAYPOINT_STONE.get())) {
            BlockPos place = hc.originPos();
            if (!level.getBlockState(place).canBeReplaced()) {
                place = place.above();
            }
            level.setBlock(place, ModBlocks.WAYPOINT_STONE.get().defaultBlockState(), Block.UPDATE_ALL);
            UUID ownerId = guild.masterId() != null ? guild.masterId() : guild.id();
            WaypointSavedData wpData = WaypointSavedData.get(level);
            wpData.add(place, "[" + guild.tag() + "] Guild Hall", ownerId);
            guild.setHallClaim(hc.withWaypoint(place));
            GuildSavedData.get(server).setDirty();
            wpPos = place;
        }
        // Attune all online guild members to the hall waypoint.
        for (UUID mid : guild.members().keySet()) {
            ServerPlayer online = server.getPlayerList().getPlayer(mid);
            if (online != null) {
                attuneMemberToHallWaypoint(server, guild, online);
            }
        }
    }

    public static void attuneMemberToHallWaypoint(MinecraftServer server, GuildData guild, ServerPlayer player) {
        GuildHallClaims.HallClaim hc = guild.hallClaim();
        if (hc == null || hc.waypointPos() == null || !GuildPerkRegistry.hasHallWaypoint(guild.level())) return;
        if (!PlayerWaypoints.knows(player, hc.dimension(), hc.waypointPos().asLong())) {
            PlayerWaypoints.add(player, hc.dimension(), hc.waypointPos().asLong());
        }
    }

    // ------------------------------------------------------------------ gate claims

    public static @Nullable String claimNearbyGate(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return "Server unavailable.";
        GuildSavedData data = GuildSavedData.get(server);
        GuildData guild = data.byPlayer(player.getUUID());
        if (guild == null) return "You are not in a guild.";
        if (!guild.hasPermission(player.getUUID(), GuildPermission.CLAIM_GATES)) {
            return "You do not have permission to claim gates.";
        }
        ServerLevel level = player.serverLevel();
        BlockPos foundAnchor = null;
        GateRank foundRank = null;
        double bestDistSq = Double.MAX_VALUE;
        BlockPos origin = player.blockPosition();
        int r = GuildRules.GATE_CLAIM_SEARCH_RADIUS;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -8; dy <= 8; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos p = origin.offset(dx, dy, dz);
                    BlockState st = level.getBlockState(p);
                    if (!(st.getBlock() instanceof GateBlock) || st.getValue(GateBlock.EXIT)) continue;
                    BlockPos anchor = p;
                    GateRank rank = st.getValue(GateBlock.RANK);
                    if (level.getBlockEntity(p) instanceof GateBlockEntity be) {
                        anchor = be.anchorPos();
                        rank = be.rank();
                    }
                    double d = anchor.distSqr(origin);
                    if (d < bestDistSq) {
                        bestDistSq = d;
                        foundAnchor = anchor.immutable();
                        foundRank = rank;
                    }
                }
            }
        }
        if (foundAnchor == null || foundRank == null) {
            return "No open gate found within " + GuildRules.GATE_CLAIM_SEARCH_RADIUS + " blocks.";
        }
        return claimGateAt(player, level, foundAnchor, foundRank);
    }

    public static @Nullable String claimGateAt(ServerPlayer player, ServerLevel level, BlockPos anchorPos, GateRank rank) {
        MinecraftServer server = player.getServer();
        if (server == null) return "Server unavailable.";
        GuildSavedData data = GuildSavedData.get(server);
        GuildData guild = data.byPlayer(player.getUUID());
        if (guild == null) return "You are not in a guild.";
        if (!guild.hasPermission(player.getUUID(), GuildPermission.CLAIM_GATES)) {
            return "You do not have permission to claim gates.";
        }
        long now = server.overworld().getGameTime();
        ResourceLocation dim = level.dimension().location();

        // Replace existing claim at same pos for this guild (social claims do not hard-block others).
        guild.gateClaims().removeIf(c -> c.dimension().equals(dim) && c.gatePos().distSqr(anchorPos) <= 64.0);
        guild.gateClaims().add(new GuildData.GateClaim(
                dim, anchorPos, rank, now + GuildRules.GATE_CLAIM_DURATION_TICKS, player.getGameProfile().getName()));
        data.setDirty();

        notifyGuild(server, guild, Component.literal(player.getGameProfile().getName() + " claimed a " + rank.name()
                + "-Rank Gate at " + anchorPos.getX() + ", " + anchorPos.getZ() + " (2 in-game days).")
                .withStyle(ChatFormatting.GOLD));
        broadcastPublicClaims(server);
        return null;
    }

    // ------------------------------------------------------------------ directory, recruiting & applications (§26b)

    public static @Nullable String applyOrJoin(ServerPlayer player, String tagOrId) {
        MinecraftServer server = player.getServer();
        if (server == null) return "Server unavailable.";
        if (guildOf(player) != null) return "You already belong to a guild.";
        long cd = remainingLeaveCooldownTicks(player);
        if (cd > 0L) {
            return "You left a guild recently. Wait " + formatCooldown(cd) + " before joining another.";
        }
        GuildSavedData data = GuildSavedData.get(server);
        GuildData guild = data.byTag(tagOrId);
        if (guild == null) guild = data.byNpcId(tagOrId);
        if (guild == null) guild = data.byName(tagOrId);
        if (guild == null) return "No guild found matching \"" + tagOrId + "\".";

        if (guild.recruiting() == GuildData.RecruitingStatus.CLOSED) {
            return "[" + guild.tag() + "] " + guild.name() + " is invite-only.";
        }

        HunterRank playerRank = AssociationService.rank(player);
        if (playerRank.ordinal() < guild.minRank().ordinal()) {
            return "Requires Hunter Rank " + guild.minRank().name() + " or higher (current: " + playerRank.name() + ").";
        }

        if (guild.isNpcGuild()) {
            NpcGuildDefinition def = NpcGuildRegistry.byId(guild.npcGuildId());
            if (def != null && def.requiresNeutralStanding()) {
                var band = StandingService.band(player, def.id());
                if (band.ordinal() < com.projectzero.standing.StandingBand.NEUTRAL.ordinal()) {
                    return "Requires Neutral or better standing with " + guild.name() + ".";
                }
            }
        }

        long now = server.overworld().getGameTime();
        if (guild.recruiting() == GuildData.RecruitingStatus.OPEN && !guild.isNpcGuild()) {
            GuildData prevApp = data.findPendingApplicationGuild(player.getUUID(), now);
            if (prevApp != null) prevApp.removeApplication(player.getUUID());
            data.addMember(guild, new GuildData.Member(
                    player.getUUID(), player.getGameProfile().getName(), GuildRank.RECRUIT, now));
            player.refreshDisplayName();
            player.refreshTabListName();
            attuneMemberToHallWaypoint(server, guild, player);
            notifyGuild(server, guild, Component.literal(player.getGameProfile().getName() + " joined the guild.")
                    .withStyle(ChatFormatting.AQUA));
            syncGuild(server, guild);
            return null;
        }

        GuildData existingAppGuild = data.findPendingApplicationGuild(player.getUUID(), now);
        if (existingAppGuild != null) {
            return "You already have a pending application to [" + existingAppGuild.tag() + "] " + existingAppGuild.name() + ".";
        }
        guild.pendingApplications().add(new GuildData.Application(
                player.getUUID(),
                player.getGameProfile().getName(),
                playerRank,
                now,
                now + GuildRules.APPLICATION_EXPIRE_TICKS
        ));
        data.setDirty();
        if (guild.isNpcGuild()) {
            // TODO(claude-text): NPC guild application received notice.
            SystemNotices.system(player, NoticeType.QUEST, Component.literal("GUILD APPLICATION"),
                    Component.translatable("message.projectzero.guild.npc_app_sent",
                            guild.tag(), guild.name(), guild.masterDisplayName()).withStyle(ChatFormatting.WHITE), null);
        } else {
            for (GuildData.Member m : guild.members().values()) {
                if (!guild.hasPermission(m.id(), GuildPermission.INVITE)) continue;
                ServerPlayer officer = server.getPlayerList().getPlayer(m.id());
                if (officer != null) {
                    // TODO(claude-text): officer notification when a player applies to their guild.
                    officer.sendSystemMessage(Component.translatable("message.projectzero.guild.app_received",
                            player.getGameProfile().getName(), playerRank.name()).withStyle(ChatFormatting.AQUA));
                }
            }
            syncGuild(server, guild);
        }
        sync(player);
        return null;
    }

    public static @Nullable String acceptApplication(ServerPlayer actor, UUID applicantId) {
        MinecraftServer server = actor.getServer();
        if (server == null) return "Server unavailable.";
        GuildSavedData data = GuildSavedData.get(server);
        GuildData guild = data.byPlayer(actor.getUUID());
        if (guild == null) return "You are not in a guild.";
        if (guild.isNpcGuild()) return "NPC guild applications are handled by its master.";
        if (!guild.hasPermission(actor.getUUID(), GuildPermission.INVITE)) {
            return "You do not have permission to review applications.";
        }
        long now = server.overworld().getGameTime();
        guild.pruneExpiredApplications(now);
        GuildData.Application app = guild.applicationOf(applicantId);
        if (app == null) return "No pending application from that player.";
        if (data.byPlayer(applicantId) != null) {
            guild.removeApplication(applicantId);
            data.setDirty();
            syncGuild(server, guild);
            return app.playerName() + " has already joined another guild.";
        }
        ServerPlayer onlineApplicant = server.getPlayerList().getPlayer(applicantId);
        if (onlineApplicant != null) {
            long cd = remainingLeaveCooldownTicks(onlineApplicant);
            if (cd > 0L) {
                return app.playerName() + " must wait " + formatCooldown(cd) + " after leaving their previous guild.";
            }
        }

        guild.removeApplication(applicantId);
        data.addMember(guild, new GuildData.Member(app.playerId(), app.playerName(), GuildRank.RECRUIT, now));
        if (onlineApplicant != null) {
            onlineApplicant.refreshDisplayName();
            onlineApplicant.refreshTabListName();
            attuneMemberToHallWaypoint(server, guild, onlineApplicant);
            // TODO(claude-text): accepted into player guild notice.
            SystemNotices.system(onlineApplicant, NoticeType.QUEST, Component.literal("GUILD ACCEPTED"),
                    Component.translatable("message.projectzero.guild.app_accepted",
                            guild.tag(), guild.name()).withStyle(ChatFormatting.WHITE), null);
        }
        notifyGuild(server, guild, Component.literal(app.playerName() + " joined the guild.")
                .withStyle(ChatFormatting.AQUA));
        syncGuild(server, guild);
        return null;
    }

    public static @Nullable String refuseApplication(ServerPlayer actor, UUID applicantId) {
        MinecraftServer server = actor.getServer();
        if (server == null) return "Server unavailable.";
        GuildSavedData data = GuildSavedData.get(server);
        GuildData guild = data.byPlayer(actor.getUUID());
        if (guild == null) return "You are not in a guild.";
        if (guild.isNpcGuild()) return "NPC guild applications are handled by its master.";
        if (!guild.hasPermission(actor.getUUID(), GuildPermission.INVITE)) {
            return "You do not have permission to review applications.";
        }
        GuildData.Application app = guild.applicationOf(applicantId);
        if (app == null) return "No pending application from that player.";
        guild.removeApplication(applicantId);
        data.setDirty();
        ServerPlayer onlineApplicant = server.getPlayerList().getPlayer(applicantId);
        if (onlineApplicant != null) {
            // TODO(claude-text): refused guild application notice.
            SystemNotices.system(onlineApplicant, NoticeType.WARNING, Component.literal("GUILD APPLICATION"),
                    Component.translatable("message.projectzero.guild.app_refused",
                            guild.tag(), guild.name()).withStyle(ChatFormatting.WHITE), null);
            sync(onlineApplicant);
        }
        syncGuild(server, guild);
        return null;
    }

    public static @Nullable String setRecruiting(ServerPlayer actor, GuildData.RecruitingStatus status,
                                                 @Nullable HunterRank minRank) {
        MinecraftServer server = actor.getServer();
        if (server == null) return "Server unavailable.";
        GuildSavedData data = GuildSavedData.get(server);
        GuildData guild = data.byPlayer(actor.getUUID());
        if (guild == null) return "You are not in a guild.";
        if (guild.isNpcGuild()) return "You cannot edit an NPC guild's recruiting settings.";
        if (!guild.hasPermission(actor.getUUID(), GuildPermission.MANAGE_RECRUITING)) {
            return "You do not have permission to manage recruiting.";
        }
        guild.setRecruiting(status);
        if (minRank != null) {
            guild.setMinRank(minRank);
        }
        data.setDirty();
        syncGuild(server, guild);
        return null;
    }

    public static @Nullable String setMotto(ServerPlayer actor, String rawMotto) {
        MinecraftServer server = actor.getServer();
        if (server == null) return "Server unavailable.";
        GuildSavedData data = GuildSavedData.get(server);
        GuildData guild = data.byPlayer(actor.getUUID());
        if (guild == null) return "You are not in a guild.";
        if (guild.isNpcGuild()) return "You cannot edit an NPC guild's motto.";
        if (!guild.hasPermission(actor.getUUID(), GuildPermission.MANAGE_RECRUITING)) {
            return "Only the Guild Master or a rank with Manage Recruiting can set the motto.";
        }
        guild.setMotto(rawMotto);
        data.setDirty();
        syncGuild(server, guild);
        return null;
    }

    /** Processes NPC guild applications that have waited 1 in-game hour (called from server tick). */
    public static void tickPendingApplications(MinecraftServer server, long now) {
        GuildSavedData data = GuildSavedData.get(server);
        boolean dirty = false;
        for (GuildData g : data.allGuilds()) {
            if (g.pruneExpiredApplications(now)) dirty = true;
            if (!g.isNpcGuild() || g.pendingApplications().isEmpty()) continue;

            List<GuildData.Application> ready = new ArrayList<>();
            for (GuildData.Application app : g.pendingApplications()) {
                if (now - app.submittedAt() >= GuildRules.NPC_APPLICATION_REPLY_TICKS) {
                    ready.add(app);
                }
            }
            if (ready.isEmpty()) continue;
            NpcGuildDefinition def = NpcGuildRegistry.byId(g.npcGuildId());
            for (GuildData.Application app : ready) {
                g.removeApplication(app.playerId());
                dirty = true;
                if (data.byPlayer(app.playerId()) != null) continue;
                ServerPlayer player = server.getPlayerList().getPlayer(app.playerId());
                if (player == null) {
                    g.pendingApplications().add(app);
                    continue;
                }
                boolean rankOk = AssociationService.rank(player).ordinal() >= g.minRank().ordinal();
                boolean standingOk = def == null || !def.requiresNeutralStanding()
                        || StandingService.band(player, def.id()).ordinal() >= com.projectzero.standing.StandingBand.NEUTRAL.ordinal();
                boolean cdOk = remainingLeaveCooldownTicks(player) <= 0L;
                if (rankOk && standingOk && cdOk) {
                    data.addMember(g, new GuildData.Member(player.getUUID(), player.getGameProfile().getName(), GuildRank.RECRUIT, now));
                    player.refreshDisplayName();
                    player.refreshTabListName();
                    // TODO(claude-text): NPC guild master welcome notice.
                    SystemNotices.system(player, NoticeType.QUEST, Component.literal("GUILD ACCEPTED"),
                            Component.translatable("message.projectzero.guild.npc_app_accepted",
                                    g.masterDisplayName(), g.tag(), g.name()).withStyle(ChatFormatting.WHITE), null);
                    sync(player);
                } else {
                    // TODO(claude-text): NPC guild master refusal notice.
                    SystemNotices.system(player, NoticeType.WARNING, Component.literal("GUILD APPLICATION"),
                            Component.translatable("message.projectzero.guild.npc_app_refused",
                                    g.masterDisplayName(), g.tag(), g.name()).withStyle(ChatFormatting.WHITE), null);
                    sync(player);
                }
            }
        }
        if (dirty) data.setDirty();
    }

    public static void openDirectory(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        ModNetwork.sendToPlayer(player, com.projectzero.network.OpenGuildDirectoryPacket.from(server, player));
    }

    // ------------------------------------------------------------------ XP, perks & progression hooks

    public static void onGateCleared(ServerPlayer player, GateRank rank) {
        if (player == null || player.getServer() == null) return;
        GuildSavedData data = GuildSavedData.get(player.getServer());
        GuildData guild = data.byPlayer(player.getUUID());
        if (guild == null) return;
        guild.recordGateClear(rank);
        long xp = GuildRules.gateClearXp(rank);
        recordMemberContribution(player.getServer(), data, guild, player, xp);
        addGuildXpInternal(player.getServer(), data, guild, xp);
    }

    public static void onFloorBossCleared(ServerPlayer player) {
        if (player == null || player.getServer() == null) return;
        GuildSavedData data = GuildSavedData.get(player.getServer());
        GuildData guild = data.byPlayer(player.getUUID());
        if (guild == null) return;
        recordMemberContribution(player.getServer(), data, guild, player, GuildRules.FLOOR_BOSS_XP);
        addGuildXpInternal(player.getServer(), data, guild, GuildRules.FLOOR_BOSS_XP);
    }

    public static void onBountyCompleted(ServerPlayer player) {
        if (player == null || player.getServer() == null) return;
        GuildSavedData data = GuildSavedData.get(player.getServer());
        GuildData guild = data.byPlayer(player.getUUID());
        if (guild == null) return;
        recordMemberContribution(player.getServer(), data, guild, player, GuildRules.BOUNTY_XP);
        addGuildXpInternal(player.getServer(), data, guild, GuildRules.BOUNTY_XP);
    }

    private static void recordMemberContribution(MinecraftServer server, GuildSavedData data, GuildData guild,
                                                 ServerPlayer player, long xp) {
        GuildData.Member m = guild.member(player.getUUID());
        if (m == null || xp <= 0L) return;
        GuildData.Member updated = m.withXpAdded(xp);
        if (guild.isNpcGuild()) {
            GuildRank next = updated.rank();
            if (next == GuildRank.RECRUIT && updated.xpContributed() >= GuildRules.NPC_RANK_MEMBER_XP) {
                next = GuildRank.MEMBER;
            }
            if (next == GuildRank.MEMBER && updated.xpContributed() >= GuildRules.NPC_RANK_OFFICER_XP) {
                next = GuildRank.OFFICER;
            }
            if (next != updated.rank()) {
                updated = updated.withRank(next);
                // TODO(claude-text): NPC guild rank promotion notice.
                SystemNotices.system(player, NoticeType.QUEST, Component.literal("GUILD PROMOTION"),
                        Component.translatable("message.projectzero.guild.npc_promoted",
                                guild.name(), next.displayName()).withStyle(ChatFormatting.GOLD), null);
            }
        }
        guild.members().put(player.getUUID(), updated);
        data.setDirty();
    }

    public static void addGuildXp(MinecraftServer server, GuildData guild, long xp) {
        addGuildXpInternal(server, GuildSavedData.get(server), guild, xp);
    }

    private static void addGuildXpInternal(MinecraftServer server, GuildSavedData data, GuildData guild, long xp) {
        if (xp <= 0L) return;
        boolean leveled = guild.addXp(xp);
        data.setDirty();
        if (leveled) {
            notifyGuild(server, guild, Component.literal("Guild leveled up to Level " + guild.level() + "!")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            if (GuildPerkRegistry.hasHallWaypoint(guild.level())) {
                ensureHallWaypoint(server, guild);
            }
        }
        syncGuild(server, guild);
    }

    public static double xpBonusMultiplier(ServerPlayer player) {
        GuildData guild = guildOf(player);
        return guild == null ? 0.0 : GuildPerkRegistry.totalXpBonus(guild.level());
    }

    public static double bountyMarksMultiplier(ServerPlayer player) {
        GuildData guild = guildOf(player);
        return guild == null ? 0.0 : GuildPerkRegistry.totalBountyMarksBonus(guild.level());
    }

    // ------------------------------------------------------------------ guild chat

    public static boolean sendGuildChat(ServerPlayer sender, String message) {
        MinecraftServer server = sender.getServer();
        if (server == null) return false;
        GuildData guild = guildOf(sender);
        if (guild == null) {
            sender.sendSystemMessage(Component.literal("[Guild] You are not in a guild.").withStyle(ChatFormatting.RED));
            return false;
        }
        Component line = Component.literal("[GUILD] ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                .append(Component.literal("[" + guild.tag() + "] ").withStyle(ChatFormatting.GOLD))
                .append(Component.literal(sender.getGameProfile().getName() + ": ").withStyle(ChatFormatting.WHITE))
                .append(Component.literal(message).withStyle(ChatFormatting.GRAY));
        notifyGuild(server, guild, line);
        if (guild.isNpcGuild()) {
            NpcGuildDefinition def = NpcGuildRegistry.byId(guild.npcGuildId());
            String speaker = (def != null && !def.memberNames().isEmpty())
                    ? def.memberNames().get(Math.floorMod((int) server.overworld().getGameTime() + message.hashCode(), def.memberNames().size()))
                    : guild.masterDisplayName();
            int replyIdx = Math.floorMod(message.hashCode(), 3);
            // TODO(claude-text): canned NPC guild chat replies per guild temperament.
            String tempKey = def != null ? def.temperament().name().toLowerCase(Locale.ROOT) : "honest";
            Component reply = Component.literal("[GUILD] ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                    .append(Component.literal("[" + guild.tag() + "] ").withStyle(ChatFormatting.GOLD))
                    .append(Component.literal(speaker + ": ").withStyle(ChatFormatting.YELLOW))
                    .append(Component.translatable("dialogue.projectzero.npc_guild.chat." + tempKey + "_" + replyIdx)
                            .withStyle(ChatFormatting.GRAY));
            sender.sendSystemMessage(reply);
        }
        return true;
    }

    public static void notifyGuild(MinecraftServer server, GuildData guild, Component msg) {
        for (UUID mid : guild.members().keySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(mid);
            if (p != null) {
                p.sendSystemMessage(msg);
            }
        }
    }

    // ------------------------------------------------------------------ syncing

    public static void sync(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        GuildSavedData data = GuildSavedData.get(server);
        GuildData guild = data.byPlayer(player.getUUID());
        long now = server.overworld().getGameTime();
        List<GuildSavedData.PublicGateClaim> publicClaims = data.activeGateClaims(now);
        ModNetwork.sendToPlayer(player, SyncGuildPacket.from(guild, data, player, publicClaims, now));
    }

    public static void syncGuild(MinecraftServer server, GuildData guild) {
        for (UUID mid : guild.members().keySet()) {
            ServerPlayer p = server.getPlayerList().getPlayer(mid);
            if (p != null) sync(p);
        }
    }

    public static void broadcastPublicClaims(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            sync(p);
        }
    }
}
