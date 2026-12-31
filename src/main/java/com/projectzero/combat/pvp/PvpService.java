package com.projectzero.combat.pvp;

import com.projectzero.combat.PoiseService;
import com.projectzero.combat.moves.MoveRunner;
import com.projectzero.config.ServerConfig;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.OpenDuelRequestPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative PvP rules and 1v1 non-lethal duels (DESIGN-DOCUMENT.md §26a, Task 6).
 *
 * <p>Respects {@link ServerConfig.PvpMode}: {@code OFF} blocks player-vs-player damage,
 * {@code DUELS} allows combat only between active duel partners, and {@code OPEN} allows open PvP.
 * Duels end the instant either player would drop to &lt;= 1 HP (nobody dies).
 */
public final class PvpService {
    private PvpService() {}

    public static final long REQUEST_TIMEOUT_TICKS = 20L * 30L; // 30 seconds
    public static final double MAX_DUEL_START_DIST = 64.0;
    public static final double MAX_DUEL_ACTIVE_DIST = 96.0;

    private record PendingRequest(UUID challengerId, String challengerName, long expiresAt) {}

    /** Keyed by target UUID -> pending challenger request. */
    private static final Map<UUID, PendingRequest> REQUESTS = new ConcurrentHashMap<>();
    /** Bidirectional active duel mapping: playerA -> playerB and playerB -> playerA. */
    private static final Map<UUID, UUID> ACTIVE_DUELS = new ConcurrentHashMap<>();

    /** Duels with a Monarch's authority at stake; these are fought whatever the server's PvP mode is, because both agreed (§24c). */
    private static final java.util.Set<UUID> FOR_A_CROWN = ConcurrentHashMap.newKeySet();

    /** Both said yes already. */
    public static boolean startCrownDuel(ServerPlayer a, ServerPlayer b) {
        if (a == b || inDuel(a) || inDuel(b) || a.level() != b.level()) return false;
        begin(a, b);
        FOR_A_CROWN.add(a.getUUID());
        FOR_A_CROWN.add(b.getUUID());
        return true;
    }

    public static boolean inDuel(ServerPlayer player) {
        return ACTIVE_DUELS.containsKey(player.getUUID());
    }

    public static boolean areDueling(UUID a, UUID b) {
        return b.equals(ACTIVE_DUELS.get(a));
    }

    public static boolean canAttackPlayer(ServerPlayer attacker, ServerPlayer victim) {
        if (attacker == victim) return false;
        if (areDueling(attacker.getUUID(), victim.getUUID()) && FOR_A_CROWN.contains(attacker.getUUID())) return true;
        ServerConfig.PvpMode mode = ServerConfig.pvpMode();
        return switch (mode) {
            case OFF -> false;
            case DUELS -> areDueling(attacker.getUUID(), victim.getUUID());
            case OPEN -> true;
        };
    }

    /** Sends a duel challenge from {@code challenger} to {@code target}, opening a System request window. */
    public static boolean requestDuel(ServerPlayer challenger, ServerPlayer target) {
        if (ServerConfig.pvpMode() == ServerConfig.PvpMode.OFF) {
            // TODO(claude-text): refine System duel messages.
            sendSystem(challenger, Component.translatable("duel.projectzero.pvp_off"));
            return false;
        }
        if (challenger == target) {
            sendSystem(challenger, Component.translatable("duel.projectzero.self"));
            return false;
        }
        if (inDuel(challenger) || inDuel(target)) {
            sendSystem(challenger, Component.translatable("duel.projectzero.busy"));
            return false;
        }
        if (challenger.level() != target.level()
                || challenger.distanceToSqr(target) > MAX_DUEL_START_DIST * MAX_DUEL_START_DIST) {
            sendSystem(challenger, Component.translatable("duel.projectzero.too_far"));
            return false;
        }

        long now = challenger.serverLevel().getGameTime();
        REQUESTS.put(target.getUUID(), new PendingRequest(
                challenger.getUUID(), challenger.getGameProfile().getName(), now + REQUEST_TIMEOUT_TICKS));

        sendSystem(challenger, Component.translatable("duel.projectzero.sent", target.getDisplayName()));
        ModNetwork.sendToPlayer(target, new OpenDuelRequestPacket(
                challenger.getUUID(), challenger.getGameProfile().getName()));
        return true;
    }

    public static void respondDuel(ServerPlayer target, UUID challengerId, boolean accept) {
        PendingRequest req = REQUESTS.remove(target.getUUID());
        if (req == null || (challengerId != null && !req.challengerId.equals(challengerId))) {
            sendSystem(target, Component.translatable("duel.projectzero.no_request"));
            return;
        }
        long now = target.serverLevel().getGameTime();
        MinecraftServer server = target.getServer();
        ServerPlayer challenger = server != null ? server.getPlayerList().getPlayer(req.challengerId) : null;
        if (now > req.expiresAt || challenger == null || !challenger.isAlive()) {
            sendSystem(target, Component.translatable("duel.projectzero.expired"));
            return;
        }
        if (!accept) {
            sendSystem(target, Component.translatable("duel.projectzero.declined_self", challenger.getDisplayName()));
            sendSystem(challenger, Component.translatable("duel.projectzero.declined_other", target.getDisplayName()));
            return;
        }
        if (ServerConfig.pvpMode() == ServerConfig.PvpMode.OFF) {
            sendSystem(target, Component.translatable("duel.projectzero.pvp_off"));
            return;
        }
        if (inDuel(challenger) || inDuel(target)) {
            sendSystem(target, Component.translatable("duel.projectzero.busy"));
            return;
        }
        if (challenger.level() != target.level()
                || challenger.distanceToSqr(target) > MAX_DUEL_START_DIST * MAX_DUEL_START_DIST) {
            sendSystem(target, Component.translatable("duel.projectzero.too_far"));
            return;
        }

        begin(challenger, target);
    }

    private static void begin(ServerPlayer challenger, ServerPlayer target) {
        FOR_A_CROWN.remove(challenger.getUUID());
        FOR_A_CROWN.remove(target.getUUID());
        ACTIVE_DUELS.put(challenger.getUUID(), target.getUUID());
        ACTIVE_DUELS.put(target.getUUID(), challenger.getUUID());

        Component started = Component.translatable("duel.projectzero.started",
                challenger.getDisplayName(), target.getDisplayName());
        sendSystem(challenger, started);
        sendSystem(target, started);
        challenger.serverLevel().playSound(null, challenger.getX(), challenger.getY(), challenger.getZ(),
                SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.45F, 1.3F);
        target.serverLevel().playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.45F, 1.3F);
    }

    /**
     * Checks whether {@code damage} would bring {@code victim} to &lt;= 1 HP during an active duel.
     * If so, clamps victim to 1.0 HP, ends the duel, announces the winner to both players, and returns true.
     */
    public static boolean checkDuelFinish(ServerPlayer victim, float incomingDamage) {
        UUID oppId = ACTIVE_DUELS.get(victim.getUUID());
        if (oppId == null) return false;
        if (victim.getHealth() - incomingDamage > 1.0F) return false;

        ACTIVE_DUELS.remove(victim.getUUID());
        ACTIVE_DUELS.remove(oppId);
        boolean crown = FOR_A_CROWN.remove(victim.getUUID()) & FOR_A_CROWN.remove(oppId);

        victim.setHealth(1.0F);
        victim.clearFire();
        PoiseService.endStagger(victim);
        MoveRunner.forceCancel(victim);

        MinecraftServer server = victim.getServer();
        ServerPlayer winner = server != null ? server.getPlayerList().getPlayer(oppId) : null;
        if (winner != null) {
            PoiseService.endStagger(winner);
            MoveRunner.forceCancel(winner);
            Component msg = Component.translatable("duel.projectzero.won",
                    winner.getDisplayName(), victim.getDisplayName());
            sendSystem(winner, msg);
            sendSystem(victim, msg);
            winner.serverLevel().playSound(null, winner.getX(), winner.getY(), winner.getZ(),
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.65F, 1.1F);
            victim.serverLevel().playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.55F, 0.85F);
            if (crown) com.projectzero.den.shade.CrownService.onDuelWon(winner, victim);
        }
        return true;
    }

    public static void cancelDuelFor(ServerPlayer player) {
        REQUESTS.remove(player.getUUID());
        UUID oppId = ACTIVE_DUELS.remove(player.getUUID());
        if (oppId != null) {
            ACTIVE_DUELS.remove(oppId);
            MinecraftServer server = player.getServer();
            ServerPlayer opp = server != null ? server.getPlayerList().getPlayer(oppId) : null;
            if (opp != null) {
                sendSystem(opp, Component.translatable("duel.projectzero.ended_forfeit", player.getDisplayName()));
            }
        }
    }

    public static void tickPlayer(ServerPlayer player) {
        UUID oppId = ACTIVE_DUELS.get(player.getUUID());
        if (oppId == null) return;
        if (player.tickCount % 20 != 0) return;
        MinecraftServer server = player.getServer();
        ServerPlayer opp = server != null ? server.getPlayerList().getPlayer(oppId) : null;
        if (opp == null || !opp.isAlive() || opp.level() != player.level()
                || player.distanceToSqr(opp) > MAX_DUEL_ACTIVE_DIST * MAX_DUEL_ACTIVE_DIST) {
            ACTIVE_DUELS.remove(player.getUUID());
            ACTIVE_DUELS.remove(oppId);
            sendSystem(player, Component.translatable("duel.projectzero.ended_distance"));
            if (opp != null) {
                sendSystem(opp, Component.translatable("duel.projectzero.ended_distance"));
            }
        }
    }

    public static void clearAll() {
        REQUESTS.clear();
        ACTIVE_DUELS.clear();
        FOR_A_CROWN.clear();
    }

    private static void sendSystem(ServerPlayer player, Component body) {
        player.sendSystemMessage(Component.literal("[System] ").withStyle(ChatFormatting.AQUA)
                .append(body.copy().withStyle(ChatFormatting.WHITE)));
    }
}
