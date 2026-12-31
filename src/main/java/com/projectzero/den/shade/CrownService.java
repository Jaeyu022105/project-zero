package com.projectzero.den.shade;

import com.projectzero.combat.pvp.PvpService;
import com.projectzero.jobs.Job;
import com.projectzero.leveling.LevelingService;
import com.projectzero.network.CrownActionPacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.OpenCrownPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The System window of a Monarch: naming an heir, and challenging another Monarch with both authorities at stake (§24c). */
public final class CrownService {
    private CrownService() {}

    /** What somebody was asked and has not answered; one question at a time, the newest counts. */
    private record Asked(UUID by, ResourceLocation crown, boolean challenge, long until) {}

    private static final Map<UUID, Asked> ASKED = new HashMap<>();

    public static void open(ServerPlayer player) {
        MonarchAuthority a = MonarchAuthority.get(player.server);
        List<ResourceLocation> mine = a.heldBy(player.getUUID());
        if (mine.isEmpty()) {
            tell(player, Component.translatable("screen.projectzero.crown.none"));
            return;
        }
        List<OpenCrownPacket.Near> near = new ArrayList<>();
        for (ServerPlayer p : player.serverLevel().players()) {
            if (p == player || p.isSpectator() || p.distanceToSqr(player) > ShadeRules.HEIR_RANGE * ShadeRules.HEIR_RANGE || near.size() >= OpenCrownPacket.MOST) continue;
            List<String> why = new ArrayList<>();
            for (ResourceLocation c : mine) {
                String no = MonarchAuthority.refusal(player, p, c);
                why.add(no == null ? "" : no);
            }
            near.add(new OpenCrownPacket.Near(p.getUUID(), p.getGameProfile().getName(), LevelingService.get(p).level(), MonarchAuthority.isMonarch(p), why));
        }
        ModNetwork.sendToPlayer(player, OpenCrownPacket.window(mine, near));
    }

    public static void onAction(ServerPlayer player, CrownActionPacket msg) {
        if (!player.isAlive() || player.isSpectator()) return;
        switch (msg.action()) {
            case OPEN -> open(player);
            case PASS -> {
                ServerPlayer heir = near(player, msg.player());
                String no = heir == null ? "screen.projectzero.crown.no.far" : MonarchAuthority.refusal(player, heir, msg.crown());
                if (no != null) tell(player, Component.translatable(no));
                else ask(player, heir, msg.crown(), false);
            }
            case CHALLENGE -> {
                ServerPlayer rival = near(player, msg.player());
                if (rival == null) tell(player, Component.translatable("screen.projectzero.crown.no.far"));
                else if (!MonarchAuthority.isMonarch(player) || !MonarchAuthority.isMonarch(rival)) tell(player, Component.translatable("screen.projectzero.crown.no.rival"));
                else ask(player, rival, MonarchAuthority.get(player.server).heldBy(player.getUUID()).get(0), true);
            }
            case ACCEPT, DECLINE -> answer(player, msg.action() == CrownActionPacket.Action.ACCEPT);
        }
    }

    private static @Nullable ServerPlayer near(ServerPlayer player, UUID id) {
        ServerPlayer p = player.server.getPlayerList().getPlayer(id);
        return p != null && p != player && p.level() == player.level() && p.isAlive() && p.distanceToSqr(player) <= ShadeRules.HEIR_RANGE * ShadeRules.HEIR_RANGE ? p : null;
    }

    private static void ask(ServerPlayer from, ServerPlayer to, ResourceLocation crown, boolean challenge) {
        ASKED.put(to.getUUID(), new Asked(from.getUUID(), crown, challenge, from.server.overworld().getGameTime() + ShadeRules.ASK_TICKS));
        ModNetwork.sendToPlayer(to, OpenCrownPacket.question(crown, from.getGameProfile().getName(), challenge));
        tell(from, Component.translatable("screen.projectzero.crown.asked", to.getDisplayName()));
    }

    private static void answer(ServerPlayer player, boolean yes) {
        Asked q = ASKED.remove(player.getUUID());
        ServerPlayer from = q == null ? null : near(player, q.by);
        if (from == null || player.server.overworld().getGameTime() > q.until) {
            tell(player, Component.translatable("screen.projectzero.crown.late"));
            return;
        }
        if (!yes) {
            tell(from, Component.translatable("screen.projectzero.crown.declined", player.getDisplayName()));
            return;
        }
        if (q.challenge) {
            if (!MonarchAuthority.isMonarch(from) || !MonarchAuthority.isMonarch(player) || !PvpService.startCrownDuel(from, player)) tell(player, Component.translatable("duel.projectzero.busy"));
        } else if (!MonarchAuthority.passDown(from, player, q.crown)) {
            tell(player, Component.translatable("screen.projectzero.crown.late"));
        }
    }

    /** A duel with authorities at stake is over. */
    public static void onDuelWon(ServerPlayer winner, ServerPlayer loser) { MonarchAuthority.takenByForce(winner, loser); }

    static void clear() { ASKED.clear(); }

    private static void tell(ServerPlayer p, Component line) {
        p.sendSystemMessage(Component.literal("[System] ").withStyle(ChatFormatting.AQUA).append(line.copy().withStyle(ChatFormatting.WHITE)));
    }

    /** For the debug command: "Umbral Monarch: Jaime (second)". */
    static List<Component> describe(net.minecraft.server.MinecraftServer server) {
        MonarchAuthority a = MonarchAuthority.get(server);
        List<Component> out = new ArrayList<>();
        for (Job j : com.projectzero.jobs.JobRegistry.all()) {
            if (!j.monarch()) continue;
            String who = a.holder(j.id()) == null ? "nobody" : a.holderName(j.id()) + (a.isSecond(j.id()) ? " (second authority)" : "");
            out.add(j.displayName().copy().append(": " + who));
        }
        return out;
    }
}
