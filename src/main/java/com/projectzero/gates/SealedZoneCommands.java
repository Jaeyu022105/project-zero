package com.projectzero.gates;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** {@code /pz zone start <rank> | status | clear | abort | chance <0-100>}. */
public final class SealedZoneCommands {
    private SealedZoneCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("zone")
                        .then(Commands.literal("start")
                                .then(Commands.argument("rank", StringArgumentType.word())
                                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(List.of("b", "a", "s"), b))
                                        .executes(ctx -> start(ctx.getSource(), StringArgumentType.getString(ctx, "rank")))))
                        .then(Commands.literal("status").executes(ctx -> status(ctx.getSource())))
                        .then(Commands.literal("clear").executes(ctx -> clear(ctx.getSource())))
                        .then(Commands.literal("abort").executes(ctx -> abort(ctx.getSource())))
                        .then(Commands.literal("discardboss").executes(ctx -> discardBoss(ctx.getSource())))
                        .then(Commands.literal("chance")
                                .then(Commands.argument("percent", IntegerArgumentType.integer(-1, 100))
                                        .executes(ctx -> chance(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "percent")))))));
    }

    private static int start(CommandSourceStack src, String rankRaw) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        GateRank rank = GateRank.byName(rankRaw);
        if (rank == null) {
            src.sendFailure(Component.literal("Unknown rank: " + rankRaw));
            return 0;
        }
        ServerLevel level = player.serverLevel();
        int radius = SealedZoneRules.radiusFor(rank);
        String blocked = SealedZoneService.checkPlacementBlocked(level, player.blockPosition(), radius, true);
        if (blocked != null) {
            src.sendFailure(Component.literal("Cannot start Sealed Zone here: " + blocked));
            return 0;
        }
        var z = SealedZoneService.startZone(level, player.blockPosition(), rank, true);
        if (z == null) {
            src.sendFailure(Component.literal("Failed to start Sealed Zone."));
            return 0;
        }
        src.sendSuccess(() -> Component.literal("Started " + rank.name() + "-Rank Sealed Zone (radius " + z.radius
                + ", warning " + (SealedZoneRules.WARNING_TICKS / 20) + "s)."), false);
        return 1;
    }

    private static int status(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        var zones = SealedZoneSavedData.get(level).zones();
        if (zones.isEmpty()) {
            src.sendSuccess(() -> Component.literal("No active Sealed Zones in this dimension."), false);
            return 0;
        }
        long now = level.getGameTime();
        for (SealedZoneSavedData.SealedZone z : zones) {
            String extra = z.state == SealedZoneSavedData.State.WARNING
                    ? " sealsIn=" + Math.max(0, (z.stateStartTick + SealedZoneRules.WARNING_TICKS) - now) + "t"
                    : " wave=" + z.wave + "/" + SealedZoneRules.WAVES + " playersInside=" + z.playersInside.size();
            String line = z.rank.name() + "-Rank Zone at (" + z.center.getX() + "," + z.center.getY() + "," + z.center.getZ()
                    + ") r=" + z.radius + " [" + z.state + "]" + extra;
            src.sendSuccess(() -> Component.literal(line), false);
        }
        return zones.size();
    }

    private static int clear(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        var z = SealedZoneService.nearestZone(level, player.blockPosition());
        if (z == null) {
            src.sendFailure(Component.literal("No active Sealed Zone to clear."));
            return 0;
        }
        SealedZoneService.clearZone(level, z, player);
        src.sendSuccess(() -> Component.literal("Cleared " + z.rank.name() + "-Rank Sealed Zone."), false);
        return 1;
    }

    private static int abort(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        var z = SealedZoneService.nearestZone(level, player.blockPosition());
        if (z == null) {
            src.sendFailure(Component.literal("No active Sealed Zone to abort."));
            return 0;
        }
        SealedZoneService.abortZone(level, z);
        src.sendSuccess(() -> Component.literal("Aborted " + z.rank.name() + "-Rank Sealed Zone and restored land."), false);
        return 1;
    }

    private static int discardBoss(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        var z = SealedZoneService.nearestZone(level, player.blockPosition());
        if (z == null || z.bossId == null) {
            src.sendFailure(Component.literal("No active Sealed Zone boss to discard."));
            return 0;
        }
        var boss = level.getEntity(z.bossId);
        if (boss == null) {
            src.sendFailure(Component.literal("Boss entity is already missing from loaded chunks."));
            return 0;
        }
        boss.discard();
        src.sendSuccess(() -> Component.literal("Discarded Sealed Zone boss without killing it (will respawn on check)."), false);
        return 1;
    }

    private static int chance(CommandSourceStack src, int percent) {
        SealedZoneRules.setDebugChanceOverride(percent);
        String msg = percent < 0
                ? "Sealed Zone natural chance reset to per-rank defaults (B 15%, A 20%, S 25%)."
                : "Sealed Zone natural chance override set to " + percent + "% for B+ gates.";
        src.sendSuccess(() -> Component.literal(msg), false);
        return 1;
    }
}
