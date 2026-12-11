package com.projectzero.gates.red;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateSize;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Op debug commands for Red Gate Worlds (§9):
 * {@code /pz redgate spawn <rank> [world]}, {@code /pz redgate tp <world>}, {@code /pz redgate reset}.
 */
public final class RedGateCommands {
    private RedGateCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .then(Commands.literal("redgate")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.literal("spawn")
                                .then(Commands.argument("rank", StringArgumentType.word())
                                        .executes(ctx -> spawn(ctx.getSource(), StringArgumentType.getString(ctx, "rank"), null))
                                        .then(Commands.argument("world", StringArgumentType.word())
                                                .executes(ctx -> spawn(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "rank"),
                                                        StringArgumentType.getString(ctx, "world"))))))
                        .then(Commands.literal("tp")
                                .then(Commands.argument("world", StringArgumentType.word())
                                        .executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            String worldId = StringArgumentType.getString(ctx, "world");
                                            String err = RedGateService.debugTeleport(p, worldId);
                                            if (err != null) {
                                                ctx.getSource().sendFailure(Component.literal(err));
                                                return 0;
                                            }
                                            ctx.getSource().sendSuccess(() -> Component.literal("Teleported to red gate world: " + worldId)
                                                    .withStyle(ChatFormatting.AQUA), true);
                                            return 1;
                                        })))
                        .then(Commands.literal("reset")
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    String msg = RedGateService.debugReset(p);
                                    ctx.getSource().sendSuccess(() -> Component.literal(msg).withStyle(ChatFormatting.GOLD), true);
                                    return 1;
                                }))));
    }

    private static int spawn(CommandSourceStack src, String rankStr, String worldId)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        GateRank rank = GateRank.byName(rankStr);
        if (rank == null) {
            src.sendFailure(Component.literal("Unknown rank: " + rankStr));
            return 0;
        }
        BlockPos base = p.blockPosition().relative(p.getDirection(), 4);
        boolean alongX = p.getDirection().getAxis() == net.minecraft.core.Direction.Axis.Z;
        var rec = RedGateService.spawnRedGate(p.serverLevel(), base, rank, GateSize.MEDIUM, alongX, worldId, null, null);
        if (rec == null) {
            src.sendFailure(Component.literal("Failed to spawn red gate."));
            return 0;
        }
        src.sendSuccess(() -> Component.literal("Spawned " + rank.name() + "-Rank Red Gate (" + rec.worldId
                + ", slot " + rec.slot + ") at " + base.toShortString()).withStyle(ChatFormatting.RED), true);
        return 1;
    }
}
