package com.projectzero.network;

import com.projectzero.association.HunterRank;
import com.projectzero.guilds.GuildData;
import com.projectzero.guilds.GuildPermission;
import com.projectzero.guilds.GuildRank;
import com.projectzero.guilds.GuildService;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.UUID;

/**
 * Client -> server guild management actions (all server-validated, §23d).
 */
public record GuildActionPacket(Action action, String arg1, String arg2, long amount, UUID targetId) {
    public enum Action {
        FOUND_GUILD,
        DEPOSIT_MARKS,
        WITHDRAW_MARKS,
        TOGGLE_PERMISSION,
        PROMOTE_MEMBER,
        KICK_MEMBER,
        LEAVE_GUILD,
        TOGGLE_CHAT,
        CLAIM_GATE,
        APPLY_OR_JOIN,
        ACCEPT_APP,
        REFUSE_APP,
        SET_RECRUITING,
        SET_MOTTO,
        OPEN_DIRECTORY
    }

    private static final UUID ZERO = new UUID(0L, 0L);

    public static GuildActionPacket foundGuild(String name, String tag) {
        return new GuildActionPacket(Action.FOUND_GUILD, name, tag, 0L, ZERO);
    }

    public static GuildActionPacket deposit(long amount) {
        return new GuildActionPacket(Action.DEPOSIT_MARKS, "", "", amount, ZERO);
    }

    public static GuildActionPacket withdraw(long amount) {
        return new GuildActionPacket(Action.WITHDRAW_MARKS, "", "", amount, ZERO);
    }

    public static GuildActionPacket togglePerm(GuildRank rank, GuildPermission perm, boolean allowed) {
        return new GuildActionPacket(Action.TOGGLE_PERMISSION, rank.name(), perm.name(), allowed ? 1L : 0L, ZERO);
    }

    public static GuildActionPacket promote(UUID target, GuildRank nextRank) {
        return new GuildActionPacket(Action.PROMOTE_MEMBER, nextRank.name(), "", 0L, target);
    }

    public static GuildActionPacket kick(UUID target) {
        return new GuildActionPacket(Action.KICK_MEMBER, "", "", 0L, target);
    }

    public static GuildActionPacket leave() {
        return new GuildActionPacket(Action.LEAVE_GUILD, "", "", 0L, ZERO);
    }

    public static GuildActionPacket toggleChat() {
        return new GuildActionPacket(Action.TOGGLE_CHAT, "", "", 0L, ZERO);
    }

    public static GuildActionPacket claimGate() {
        return new GuildActionPacket(Action.CLAIM_GATE, "", "", 0L, ZERO);
    }

    public static GuildActionPacket applyOrJoin(String tag) {
        return new GuildActionPacket(Action.APPLY_OR_JOIN, tag == null ? "" : tag, "", 0L, ZERO);
    }

    public static GuildActionPacket acceptApp(UUID applicantId) {
        return new GuildActionPacket(Action.ACCEPT_APP, "", "", 0L, applicantId);
    }

    public static GuildActionPacket refuseApp(UUID applicantId) {
        return new GuildActionPacket(Action.REFUSE_APP, "", "", 0L, applicantId);
    }

    public static GuildActionPacket setRecruiting(GuildData.RecruitingStatus status, @org.jetbrains.annotations.Nullable HunterRank minRank) {
        return new GuildActionPacket(Action.SET_RECRUITING, status.name(), minRank != null ? minRank.name() : "", 0L, ZERO);
    }

    public static GuildActionPacket setMotto(String motto) {
        return new GuildActionPacket(Action.SET_MOTTO, motto == null ? "" : motto, "", 0L, ZERO);
    }

    public static GuildActionPacket openDirectory() {
        return new GuildActionPacket(Action.OPEN_DIRECTORY, "", "", 0L, ZERO);
    }

    public static void encode(GuildActionPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.action.ordinal());
        buf.writeUtf(msg.arg1, 64);
        buf.writeUtf(msg.arg2, 48);
        buf.writeVarLong(msg.amount);
        buf.writeUUID(msg.targetId == null ? ZERO : msg.targetId);
    }

    public static GuildActionPacket decode(FriendlyByteBuf buf) {
        Action[] vals = Action.values();
        int ord = buf.readVarInt();
        Action action = vals[Math.max(0, Math.min(vals.length - 1, ord))];
        return new GuildActionPacket(action, buf.readUtf(64), buf.readUtf(48), buf.readVarLong(), buf.readUUID());
    }

    public static void handle(GuildActionPacket msg, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player == null) {
            ctx.setPacketHandled(true);
            return;
        }
        ctx.enqueueWork(() -> {
            String err = switch (msg.action) {
                case FOUND_GUILD -> GuildService.foundGuild(player, msg.arg1, msg.arg2, false);
                case DEPOSIT_MARKS -> GuildService.depositMarks(player, msg.amount);
                case WITHDRAW_MARKS -> GuildService.withdrawMarks(player, msg.amount);
                case TOGGLE_PERMISSION -> {
                    GuildRank r = GuildRank.byName(msg.arg1);
                    GuildPermission p = GuildPermission.byName(msg.arg2);
                    if (r == null || p == null) yield "Invalid rank or permission.";
                    yield GuildService.setRankPermission(player, r, p, msg.amount != 0L);
                }
                case PROMOTE_MEMBER -> {
                    GuildRank r = GuildRank.byName(msg.arg1);
                    if (r == null || ZERO.equals(msg.targetId)) yield "Invalid rank or member.";
                    yield GuildService.setMemberRank(player, msg.targetId, r);
                }
                case KICK_MEMBER -> ZERO.equals(msg.targetId) ? "Invalid member." : GuildService.kick(player, msg.targetId);
                case LEAVE_GUILD -> GuildService.leave(player);
                case TOGGLE_CHAT -> {
                    boolean on = GuildService.toggleGuildChatMode(player);
                    player.sendSystemMessage(Component.literal("[Guild] Guild chat mode " + (on ? "ON" : "OFF") + ".")
                            .withStyle(ChatFormatting.AQUA));
                    yield null;
                }
                case CLAIM_GATE -> GuildService.claimNearbyGate(player);
                case APPLY_OR_JOIN -> GuildService.applyOrJoin(player, msg.arg1);
                case ACCEPT_APP -> ZERO.equals(msg.targetId) ? "Invalid applicant." : GuildService.acceptApplication(player, msg.targetId);
                case REFUSE_APP -> ZERO.equals(msg.targetId) ? "Invalid applicant." : GuildService.refuseApplication(player, msg.targetId);
                case SET_RECRUITING -> {
                    GuildData.RecruitingStatus st = GuildData.RecruitingStatus.byName(msg.arg1);
                    if (st == null) yield "Invalid recruiting status.";
                    HunterRank mr = null;
                    if (!msg.arg2.isEmpty()) {
                        try { mr = HunterRank.valueOf(msg.arg2); } catch (IllegalArgumentException ignored) {}
                    }
                    yield GuildService.setRecruiting(player, st, mr);
                }
                case SET_MOTTO -> GuildService.setMotto(player, msg.arg1);
                case OPEN_DIRECTORY -> {
                    GuildService.openDirectory(player);
                    yield null;
                }
            };
            if (err != null) {
                SystemNotices.system(player, NoticeType.WARNING, Component.literal("GUILD"),
                        Component.literal(err).withStyle(ChatFormatting.WHITE), null);
            }
        });
        ctx.setPacketHandled(true);
    }
}
