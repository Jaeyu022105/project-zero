package com.projectzero.myth;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Operator diagnostics for myth encounter prerequisites. */
public final class MythCommands {
    private MythCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .then(Commands.literal("myth").requires(source -> source.hasPermission(2))
                        .then(Commands.literal("standing").executes(context -> standing(context.getSource())))));
    }

    private static int standing(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Must be run by a player."));
            return 0;
        }
        MythStanding.Check check = MythStanding.check(player);
        source.sendSuccess(() -> Component.literal("Myth standing: " + check.good() + " (" + check.reason() + ")"), false);
        return check.good() ? 1 : 0;
    }
}
