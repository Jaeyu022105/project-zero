package com.projectzero.combat;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** {@code /pz parry debug on|off} toggles per-hit parry timing output. */
public final class ParryCommands {
    private ParryCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("parry")
                        .then(Commands.literal("debug")
                                .then(Commands.literal("on").executes(ctx -> toggle(ctx.getSource(), true)))
                                .then(Commands.literal("off").executes(ctx -> toggle(ctx.getSource(), false))))));
    }

    private static int toggle(CommandSourceStack src, boolean on) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ParryService.setDebug(player, on);
        src.sendSuccess(() -> Component.literal("Parry debug " + (on ? "ON" : "OFF")
                + " (window=" + ParryRules.parryWindowTicks(player) + "t)."), false);
        return 1;
    }
}
