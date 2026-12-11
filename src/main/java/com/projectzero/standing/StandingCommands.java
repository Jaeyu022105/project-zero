package com.projectzero.standing;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Op commands for faction standing (DESIGN-DOCUMENT.md §22i):
 * {@code /pz standing <faction> get|set <value>|add <delta>}.
 */
public final class StandingCommands {
    private StandingCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .then(Commands.literal("standing")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("faction", StringArgumentType.word())
                                .then(Commands.literal("get")
                                        .executes(ctx -> getStanding(ctx.getSource(), StringArgumentType.getString(ctx, "faction"))))
                                .then(Commands.literal("set")
                                        .then(Commands.argument("value", IntegerArgumentType.integer(
                                                StandingRules.MIN_STANDING, StandingRules.MAX_STANDING))
                                                .executes(ctx -> setStanding(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "faction"),
                                                        IntegerArgumentType.getInteger(ctx, "value")))))
                                .then(Commands.literal("add")
                                        .then(Commands.argument("delta", IntegerArgumentType.integer(-1000, 1000))
                                                .executes(ctx -> addStanding(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "faction"),
                                                        IntegerArgumentType.getInteger(ctx, "delta"))))))));
    }

    private static int getStanding(CommandSourceStack src, String factionId) {
        if (!(src.getEntity() instanceof ServerPlayer player)) {
            src.sendFailure(Component.literal("Must be run by a player."));
            return 0;
        }
        FactionDefinition def = FactionRegistry.get(factionId);
        if (def == null) {
            src.sendFailure(Component.literal("Unknown faction: " + factionId));
            return 0;
        }
        int val = StandingService.standing(player, factionId);
        StandingBand band = StandingBand.forValue(val);
        src.sendSuccess(() -> Component.literal(def.displayName().getString() + ": " + val
                + " (" + band.displayName().getString() + ")"), false);
        return 1;
    }

    private static int setStanding(CommandSourceStack src, String factionId, int value) {
        if (!(src.getEntity() instanceof ServerPlayer player)) {
            src.sendFailure(Component.literal("Must be run by a player."));
            return 0;
        }
        FactionDefinition def = FactionRegistry.get(factionId);
        if (def == null) {
            src.sendFailure(Component.literal("Unknown faction: " + factionId));
            return 0;
        }
        StandingService.setStanding(player, factionId, value);
        int actual = StandingService.standing(player, factionId);
        StandingBand band = StandingBand.forValue(actual);
        src.sendSuccess(() -> Component.literal("Set " + def.displayName().getString() + " standing to " + actual
                + " (" + band.displayName().getString() + ")."), true);
        return 1;
    }

    private static int addStanding(CommandSourceStack src, String factionId, int delta) {
        if (!(src.getEntity() instanceof ServerPlayer player)) {
            src.sendFailure(Component.literal("Must be run by a player."));
            return 0;
        }
        FactionDefinition def = FactionRegistry.get(factionId);
        if (def == null) {
            src.sendFailure(Component.literal("Unknown faction: " + factionId));
            return 0;
        }
        StandingService.addStanding(player, factionId, delta);
        int actual = StandingService.standing(player, factionId);
        StandingBand band = StandingBand.forValue(actual);
        src.sendSuccess(() -> Component.literal(def.displayName().getString() + " standing is now " + actual
                + " (" + band.displayName().getString() + ")."), true);
        return 1;
    }
}
