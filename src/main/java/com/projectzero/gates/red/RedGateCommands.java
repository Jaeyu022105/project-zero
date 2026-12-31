package com.projectzero.gates.red;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateSize;
import com.projectzero.gates.red.world.DrownedColonnadePlan;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Op debug commands for Red Gate Worlds (§9):
 * {@code /pz redgate spawn <rank> [world]}, {@code /pz redgate tp <world> [district]},
 * {@code /pz redgate plan}, {@code /pz redgate clock <days>}, {@code /pz redgate seal},
 * {@code /pz redgate break}, {@code /pz redgate reset}.
 */
public final class RedGateCommands {
    private RedGateCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .then(Commands.literal("redgate")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.literal("plan")
                                .executes(ctx -> printPlan(ctx.getSource())))
                        .then(Commands.literal("clock")
                                .then(Commands.argument("days", DoubleArgumentType.doubleArg(0.0, 100.0))
                                        .executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            double days = DoubleArgumentType.getDouble(ctx, "days");
                                            String msg = RedGateService.debugAdvanceClock(p, days);
                                            ctx.getSource().sendSuccess(() -> Component.literal(msg).withStyle(ChatFormatting.AQUA), true);
                                            return 1;
                                        })))
                        .then(Commands.literal("seal")
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    String msg = RedGateService.debugForceSeal(p);
                                    ctx.getSource().sendSuccess(() -> Component.literal(msg).withStyle(ChatFormatting.RED), true);
                                    return 1;
                                }))
                        .then(Commands.literal("break")
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    String msg = RedGateService.debugForceBreak(p);
                                    ctx.getSource().sendSuccess(() -> Component.literal(msg).withStyle(ChatFormatting.RED), true);
                                    return 1;
                                }))
                        .then(Commands.literal("spawn")
                                .then(Commands.argument("rank", StringArgumentType.word())
                                        .executes(ctx -> spawn(ctx.getSource(), StringArgumentType.getString(ctx, "rank"), null))
                                        .then(Commands.argument("world", StringArgumentType.word())
                                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(RedWorlds.all().stream().map(RedWorld::id), b))
                                                .executes(ctx -> spawn(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "rank"),
                                                        StringArgumentType.getString(ctx, "world"))))))
                        .then(Commands.literal("tp")
                                .then(Commands.argument("world", StringArgumentType.word())
                                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(RedWorlds.all().stream().map(RedWorld::id), b))
                                        .executes(ctx -> tp(ctx.getSource(), StringArgumentType.getString(ctx, "world"), null))
                                        .then(Commands.argument("district", StringArgumentType.word())
                                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                                                        RedWorlds.byId(StringArgumentType.getString(ctx, "world")).districts(), b))
                                                .executes(ctx -> tp(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "world"),
                                                        StringArgumentType.getString(ctx, "district"))))))
                        .then(Commands.literal("reset")
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    String msg = RedGateService.debugReset(p);
                                    ctx.getSource().sendSuccess(() -> Component.literal(msg).withStyle(ChatFormatting.GOLD), true);
                                    return 1;
                                }))));
    }

    private static int printPlan(CommandSourceStack src) {
        RedWorldDefinition def = RedWorldRegistry.byId(RedWorldRegistry.DROWNED_COLONNADE);
        int radius = def != null ? def.radius() : RedGateRules.DEFAULT_WORLD_RADIUS;
        DrownedColonnadePlan plan = DrownedColonnadePlan.getOrCreate(0, new BlockPos(0, RedGateRules.LAGOON_WATER_Y, 0), radius);
        String ascii = plan.renderAsciiMap();

        Path logFile = Path.of("logs", "pz_redgate_plan.txt");
        try {
            Files.createDirectories(logFile.getParent());
            Files.writeString(logFile, ascii, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            ProjectZero.LOGGER.warn("Could not write redgate plan ASCII file {}", logFile, ex);
        }

        for (String line : ascii.split("\n")) {
            src.sendSuccess(() -> Component.literal(line).withStyle(ChatFormatting.GRAY), false);
        }
        src.sendSuccess(() -> Component.literal("Saved Drowned Colonnade v2 plan to " + logFile + " (planned in " + plan.planTimeMs + "ms).")
                .withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static int tp(CommandSourceStack src, String worldId, String districtId)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        String err = RedGateService.debugTeleport(p, worldId, districtId);
        if (err != null) {
            src.sendFailure(Component.literal(err));
            return 0;
        }
        String suffix = (districtId == null || districtId.isBlank()) ? "" : " [" + districtId + "]";
        src.sendSuccess(() -> Component.literal("Teleported to red gate world: " + worldId + suffix)
                .withStyle(ChatFormatting.AQUA), true);
        return 1;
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
                + ", slot " + rec.slot + ", looks ordinary until entered) at " + base.toShortString()).withStyle(ChatFormatting.RED), true);
        return 1;
    }
}
