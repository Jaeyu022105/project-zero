package com.projectzero.guilds;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.projectzero.association.HunterRank;
import com.projectzero.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/**
 * Player and op commands for Guilds (§23d):
 * {@code /pz guild create|invite|accept|decline|kick|promote|perm|bank|leave|disband|claim|chat|info},
 * {@code /pz guild admin ...}, and {@code /g <message>}.
 */
public final class GuildCommands {
    private GuildCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        // Quick guild chat command: /g <message>
        dispatcher.register(Commands.literal("g")
                .then(Commands.argument("message", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            String msg = StringArgumentType.getString(ctx, "message");
                            return GuildService.sendGuildChat(p, msg) ? 1 : 0;
                        })));

        dispatcher.register(Commands.literal("pz")
                .then(Commands.literal("guild")
                        .then(Commands.literal("create")
                                .then(Commands.argument("tag", StringArgumentType.word())
                                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                                .executes(ctx -> {
                                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                                    String tag = StringArgumentType.getString(ctx, "tag");
                                                    String name = StringArgumentType.getString(ctx, "name");
                                                    return reply(ctx.getSource(), GuildService.foundGuild(p, name, tag, false),
                                                            "Founded guild [" + tag.toUpperCase() + "] " + name + ".");
                                                }))))
                        .then(Commands.literal("invite")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> {
                                            ServerPlayer actor = ctx.getSource().getPlayerOrException();
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            return reply(ctx.getSource(), GuildService.invite(actor, target),
                                                    "Invited " + target.getGameProfile().getName() + " to the guild.");
                                        })))
                        .then(Commands.literal("accept")
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    return reply(ctx.getSource(), GuildService.acceptInvite(p), "Joined the guild.");
                                }))
                        .then(Commands.literal("decline")
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    return reply(ctx.getSource(), GuildService.declineInvite(p), "Declined the guild invite.");
                                }))
                        .then(Commands.literal("kick")
                                .then(Commands.argument("member", StringArgumentType.word())
                                        .executes(ctx -> {
                                            ServerPlayer actor = ctx.getSource().getPlayerOrException();
                                            String name = StringArgumentType.getString(ctx, "member");
                                            UUID targetId = resolveMemberId(actor, name);
                                            if (targetId == null) {
                                                ctx.getSource().sendFailure(Component.literal("No guild member named " + name + "."));
                                                return 0;
                                            }
                                            return reply(ctx.getSource(), GuildService.kick(actor, targetId), "Removed " + name + ".");
                                        })))
                        .then(Commands.literal("promote")
                                .then(Commands.argument("member", StringArgumentType.word())
                                        .then(Commands.argument("rank", StringArgumentType.word())
                                                .executes(ctx -> {
                                                    ServerPlayer actor = ctx.getSource().getPlayerOrException();
                                                    String name = StringArgumentType.getString(ctx, "member");
                                                    GuildRank rank = GuildRank.byName(StringArgumentType.getString(ctx, "rank"));
                                                    if (rank == null) {
                                                        ctx.getSource().sendFailure(Component.literal("Unknown rank. Use: master, vice_master, officer, member, recruit."));
                                                        return 0;
                                                    }
                                                    UUID targetId = resolveMemberId(actor, name);
                                                    if (targetId == null) {
                                                        ctx.getSource().sendFailure(Component.literal("No guild member named " + name + "."));
                                                        return 0;
                                                    }
                                                    return reply(ctx.getSource(), GuildService.setMemberRank(actor, targetId, rank),
                                                            "Updated " + name + " to " + rank.displayName() + ".");
                                                }))))
                        .then(Commands.literal("perm")
                                .then(Commands.argument("rank", StringArgumentType.word())
                                        .then(Commands.argument("permission", StringArgumentType.word())
                                                .then(Commands.argument("allowed", BoolArgumentType.bool())
                                                        .executes(ctx -> {
                                                            ServerPlayer actor = ctx.getSource().getPlayerOrException();
                                                            GuildRank rank = GuildRank.byName(StringArgumentType.getString(ctx, "rank"));
                                                            GuildPermission perm = GuildPermission.byName(StringArgumentType.getString(ctx, "permission"));
                                                            boolean allowed = BoolArgumentType.getBool(ctx, "allowed");
                                                            if (rank == null || perm == null) {
                                                                ctx.getSource().sendFailure(Component.literal("Invalid rank or permission."));
                                                                return 0;
                                                            }
                                                            return reply(ctx.getSource(),
                                                                    GuildService.setRankPermission(actor, rank, perm, allowed),
                                                                    rank.displayName() + " -> " + perm.name() + " = " + allowed);
                                                        })))))
                        .then(Commands.literal("bank")
                                .then(Commands.literal("deposit")
                                        .then(Commands.argument("amount", LongArgumentType.longArg(1))
                                                .executes(ctx -> {
                                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                                    long amt = LongArgumentType.getLong(ctx, "amount");
                                                    return reply(ctx.getSource(), GuildService.depositMarks(p, amt),
                                                            "Deposited " + amt + " Marks.");
                                                })))
                                .then(Commands.literal("withdraw")
                                        .then(Commands.argument("amount", LongArgumentType.longArg(1))
                                                .executes(ctx -> {
                                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                                    long amt = LongArgumentType.getLong(ctx, "amount");
                                                    return reply(ctx.getSource(), GuildService.withdrawMarks(p, amt),
                                                            "Withdrew " + amt + " Marks.");
                                                }))))
                        .then(Commands.literal("leave")
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    return reply(ctx.getSource(), GuildService.leave(p), "Left your guild.");
                                }))
                        .then(Commands.literal("disband")
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    return reply(ctx.getSource(), GuildService.disband(p), "Guild disbanded.");
                                }))
                        .then(Commands.literal("claim")
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    return reply(ctx.getSource(), GuildService.claimNearbyGate(p), "Gate claimed for your guild.");
                                }))
                        .then(Commands.literal("chat")
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    boolean on = GuildService.toggleGuildChatMode(p);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Guild chat prefix mode: " + (on ? "ON" : "OFF")
                                            + (on ? " (prefix with ! for global chat)" : "")).withStyle(ChatFormatting.AQUA), false);
                                    return 1;
                                }))
                        .then(Commands.literal("info")
                                .executes(ctx -> showInfo(ctx.getSource())))
                        .then(Commands.literal("list")
                                .executes(ctx -> listDirectory(ctx.getSource())))
                        .then(Commands.literal("apply")
                                .then(Commands.argument("tag", StringArgumentType.word())
                                        .executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            String tag = StringArgumentType.getString(ctx, "tag");
                                            return reply(ctx.getSource(), GuildService.applyOrJoin(p, tag),
                                                    "Submitted guild join/application for [" + tag.toUpperCase() + "].");
                                        })))
                        .then(Commands.literal("applications")
                                .executes(ctx -> listApplications(ctx.getSource())))
                        .then(Commands.literal("accept-app")
                                .then(Commands.argument("player", StringArgumentType.word())
                                        .executes(ctx -> {
                                            ServerPlayer actor = ctx.getSource().getPlayerOrException();
                                            String name = StringArgumentType.getString(ctx, "player");
                                            UUID appId = resolveApplicantId(actor, name);
                                            if (appId == null) {
                                                ctx.getSource().sendFailure(Component.literal("No pending application from " + name + "."));
                                                return 0;
                                            }
                                            return reply(ctx.getSource(), GuildService.acceptApplication(actor, appId),
                                                    "Accepted " + name + " into the guild.");
                                        })))
                        .then(Commands.literal("refuse-app")
                                .then(Commands.argument("player", StringArgumentType.word())
                                        .executes(ctx -> {
                                            ServerPlayer actor = ctx.getSource().getPlayerOrException();
                                            String name = StringArgumentType.getString(ctx, "player");
                                            UUID appId = resolveApplicantId(actor, name);
                                            if (appId == null) {
                                                ctx.getSource().sendFailure(Component.literal("No pending application from " + name + "."));
                                                return 0;
                                            }
                                            return reply(ctx.getSource(), GuildService.refuseApplication(actor, appId),
                                                    "Refused application from " + name + ".");
                                        })))
                        .then(Commands.literal("recruiting")
                                .then(Commands.argument("status", StringArgumentType.word())
                                        .executes(ctx -> setRecruitingCmd(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "status"), null))
                                        .then(Commands.argument("minRank", StringArgumentType.word())
                                                .executes(ctx -> setRecruitingCmd(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "status"),
                                                        StringArgumentType.getString(ctx, "minRank"))))))
                        .then(Commands.literal("motto")
                                .then(Commands.argument("text", StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            ServerPlayer actor = ctx.getSource().getPlayerOrException();
                                            String text = StringArgumentType.getString(ctx, "text");
                                            return reply(ctx.getSource(), GuildService.setMotto(actor, text),
                                                    "Updated guild motto.");
                                        })))
                        .then(Commands.literal("admin")
                                .requires(s -> s.hasPermission(2))
                                .then(Commands.literal("create")
                                        .then(Commands.argument("tag", StringArgumentType.word())
                                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                                        .executes(ctx -> {
                                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                                            String tag = StringArgumentType.getString(ctx, "tag");
                                                            String name = StringArgumentType.getString(ctx, "name");
                                                            return reply(ctx.getSource(), GuildService.foundGuild(p, name, tag, true),
                                                                    "[Admin] Founded [" + tag.toUpperCase() + "] " + name + ".");
                                                        }))))
                                .then(Commands.literal("addxp")
                                        .then(Commands.argument("tag", StringArgumentType.word())
                                                .then(Commands.argument("xp", LongArgumentType.longArg(1))
                                                        .executes(ctx -> {
                                                            String tag = StringArgumentType.getString(ctx, "tag");
                                                            long xp = LongArgumentType.getLong(ctx, "xp");
                                                            GuildData g = GuildSavedData.get(ctx.getSource().getServer()).byTag(tag);
                                                            if (g == null) {
                                                                ctx.getSource().sendFailure(Component.literal("No guild with tag " + tag));
                                                                return 0;
                                                            }
                                                            GuildService.addGuildXp(ctx.getSource().getServer(), g, xp);
                                                            ctx.getSource().sendSuccess(() -> Component.literal("Added " + xp
                                                                    + " XP to [" + g.tag() + "] (Lv " + g.level() + ")."), true);
                                                            return 1;
                                                        }))))
                                .then(Commands.literal("setlevel")
                                        .then(Commands.argument("tag", StringArgumentType.word())
                                                .then(Commands.argument("level", IntegerArgumentType.integer(1, GuildRules.MAX_LEVEL))
                                                        .executes(ctx -> {
                                                            String tag = StringArgumentType.getString(ctx, "tag");
                                                            int lv = IntegerArgumentType.getInteger(ctx, "level");
                                                            GuildSavedData data = GuildSavedData.get(ctx.getSource().getServer());
                                                            GuildData g = data.byTag(tag);
                                                            if (g == null) {
                                                                ctx.getSource().sendFailure(Component.literal("No guild with tag " + tag));
                                                                return 0;
                                                            }
                                                            g.setLevel(lv);
                                                            data.setDirty();
                                                            GuildService.ensureHallWaypoint(ctx.getSource().getServer(), g);
                                                            GuildService.syncGuild(ctx.getSource().getServer(), g);
                                                            ctx.getSource().sendSuccess(() -> Component.literal("Set [" + g.tag() + "] to Lv " + g.level()), true);
                                                            return 1;
                                                        }))))
                                .then(Commands.literal("disband")
                                        .then(Commands.argument("tag", StringArgumentType.word())
                                                .executes(ctx -> {
                                                    String tag = StringArgumentType.getString(ctx, "tag");
                                                    GuildData g = GuildSavedData.get(ctx.getSource().getServer()).byTag(tag);
                                                    if (g == null) {
                                                        ctx.getSource().sendFailure(Component.literal("No guild with tag " + tag));
                                                        return 0;
                                                    }
                                                    return reply(ctx.getSource(),
                                                            GuildService.disbandById(ctx.getSource().getServer(), g.id()),
                                                            "[Admin] Disbanded [" + tag.toUpperCase() + "].");
                                                })))
                                .then(Commands.literal("list")
                                        .executes(ctx -> {
                                            GuildSavedData data = GuildSavedData.get(ctx.getSource().getServer());
                                            ctx.getSource().sendSuccess(() -> Component.literal("Player Guilds (" + data.allGuilds().size() + "):").withStyle(ChatFormatting.AQUA), false);
                                            for (GuildData g : data.sortedForRanking()) {
                                                ctx.getSource().sendSuccess(() -> Component.literal("  [" + g.tag() + "] " + g.name()
                                                        + " · Lv " + g.level() + " · " + g.members().size() + " members · "
                                                        + g.gatesCleared() + " clears · Bank " + g.bankMarks() + " Marks"), false);
                                            }
                                            ctx.getSource().sendSuccess(() -> Component.literal("NPC Guilds (" + NpcGuildRegistry.all().size() + "):").withStyle(ChatFormatting.GOLD), false);
                                            for (NpcGuildDefinition npc : NpcGuildRegistry.all()) {
                                                ctx.getSource().sendSuccess(() -> Component.literal("  [" + npc.tag() + "] " + npc.name()
                                                        + " (" + npc.rank().name() + ", " + npc.temperament().name().toLowerCase() + ")"), false);
                                            }
                                            return 1;
                                        }))
                                .then(Commands.literal("spawnnpc")
                                        .then(Commands.argument("guild_id", StringArgumentType.word())
                                                .executes(ctx -> {
                                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                                    String gid = StringArgumentType.getString(ctx, "guild_id");
                                                    NpcGuildDefinition def = NpcGuildRegistry.byId(gid);
                                                    if (def == null) {
                                                        ctx.getSource().sendFailure(Component.literal("Unknown NPC guild id: " + gid));
                                                        return 0;
                                                    }
                                                    NpcGuildMemberEntity npc = ModEntities.NPC_GUILD_MEMBER.get().create(p.serverLevel());
                                                    if (npc != null) {
                                                        String mName = def.memberNames().isEmpty() ? def.masterNpc() : def.memberNames().get(0);
                                                        npc.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0.0F);
                                                        npc.configure(def.id(), mName, p.getRandom().nextInt(4), null);
                                                        p.serverLevel().addFreshEntity(npc);
                                                    }
                                                    ctx.getSource().sendSuccess(() -> Component.literal("Spawned " + def.name() + " hunter."), true);
                                                    return 1;
                                                }))))));
    }

    private static UUID resolveMemberId(ServerPlayer actor, String name) {
        GuildData g = GuildService.guildOf(actor);
        if (g == null) return null;
        for (GuildData.Member m : g.members().values()) {
            if (m.name().equalsIgnoreCase(name)) return m.id();
        }
        return null;
    }

    private static UUID resolveApplicantId(ServerPlayer actor, String name) {
        GuildData g = GuildService.guildOf(actor);
        if (g == null) return null;
        for (GuildData.Application a : g.pendingApplications()) {
            if (a.playerName().equalsIgnoreCase(name)) return a.playerId();
        }
        return null;
    }

    private static int listDirectory(CommandSourceStack src) {
        GuildSavedData data = GuildSavedData.get(src.getServer());
        var all = data.sortedForDirectory();
        src.sendSuccess(() -> Component.literal("Guild Directory (" + all.size() + "):").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), false);
        for (GuildData g : all) {
            String best = g.highestGateRank() == null ? "-" : g.highestGateRank().name();
            String kind = g.isNpcGuild() ? " [NPC]" : "";
            String motto = g.motto().isEmpty() ? "" : " — \"" + g.motto() + "\"";
            src.sendSuccess(() -> Component.literal("  [" + g.tag() + "] " + g.name() + kind
                    + " | Master: " + g.masterDisplayName()
                    + " | Lv " + g.level()
                    + " | " + g.displayMemberCount() + "m"
                    + " | Best " + best
                    + " | " + g.recruiting().displayName() + " (Min " + g.minRank().name() + ")"
                    + motto).withStyle(ChatFormatting.WHITE), false);
        }
        return all.size();
    }

    private static int listApplications(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer actor = src.getPlayerOrException();
        GuildData g = GuildService.guildOf(actor);
        if (g == null) {
            src.sendFailure(Component.literal("You are not in a guild."));
            return 0;
        }
        if (g.isNpcGuild() || !g.hasPermission(actor.getUUID(), GuildPermission.INVITE)) {
            src.sendFailure(Component.literal("You do not have permission to view applications."));
            return 0;
        }
        long now = src.getServer().overworld().getGameTime();
        g.pruneExpiredApplications(now);
        if (g.pendingApplications().isEmpty()) {
            src.sendSuccess(() -> Component.literal("No pending applications.").withStyle(ChatFormatting.GRAY), false);
            return 1;
        }
        src.sendSuccess(() -> Component.literal("Pending Applications (" + g.pendingApplications().size() + "):").withStyle(ChatFormatting.AQUA), false);
        for (GuildData.Application a : g.pendingApplications()) {
            long remHours = Math.max(1L, (a.expiresAt() - now + 999L) / 1000L);
            src.sendSuccess(() -> Component.literal("  " + a.playerName() + " (Rank " + a.hunterRank().name()
                    + ") — expires in ~" + remHours + "h").withStyle(ChatFormatting.WHITE), false);
        }
        return g.pendingApplications().size();
    }

    private static int setRecruitingCmd(CommandSourceStack src, String statusRaw, String minRankRaw)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer actor = src.getPlayerOrException();
        GuildData.RecruitingStatus st = GuildData.RecruitingStatus.byName(statusRaw);
        if (st == null) {
            src.sendFailure(Component.literal("Use open, apply, or closed."));
            return 0;
        }
        HunterRank minRank = null;
        if (minRankRaw != null && !minRankRaw.isBlank()) {
            try {
                minRank = HunterRank.valueOf(minRankRaw.trim().toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException e) {
                src.sendFailure(Component.literal("Unknown hunter rank: " + minRankRaw + " (use E, D, C, B, A, S)."));
                return 0;
            }
        }
        return reply(src, GuildService.setRecruiting(actor, st, minRank),
                "Recruiting set to " + st.displayName() + (minRank != null ? " (Min Rank " + minRank.name() + ")" : "") + ".");
    }

    private static int showInfo(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        GuildData g = GuildService.guildOf(p);
        if (g == null) {
            src.sendSuccess(() -> Component.literal("You are not in a guild. Speak to an Association Receptionist at C rank+ with Friendly standing to found one.")
                    .withStyle(ChatFormatting.GRAY), false);
            return 1;
        }
        src.sendSuccess(() -> Component.literal("[" + g.tag() + "] " + g.name() + " — Lv " + g.level()
                + " (" + g.xp() + " XP)").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), false);
        src.sendSuccess(() -> Component.literal("Members: " + g.members().size()
                + " · Bank: " + g.bankMarks() + " Marks"
                + " · Clears: " + g.gatesCleared()
                + " · Best Gate: " + (g.highestGateRank() == null ? "-" : g.highestGateRank().name())
                + " · Chest Rows: " + g.unlockedVaultRows()).withStyle(ChatFormatting.WHITE), false);
        if (g.hallClaim() != null) {
            var hc = g.hallClaim();
            src.sendSuccess(() -> Component.literal("Guild Hall: " + hc.originPos().getX() + ", "
                    + hc.originPos().getY() + ", " + hc.originPos().getZ() + " (" + hc.dimension() + ")")
                    .withStyle(ChatFormatting.GOLD), false);
        }
        return 1;
    }

    private static int reply(CommandSourceStack src, String err, String ok) {
        if (err != null) {
            src.sendFailure(Component.literal(err));
            return 0;
        }
        src.sendSuccess(() -> Component.literal(ok).withStyle(ChatFormatting.AQUA), false);
        return 1;
    }
}
