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
                                .then(Commands.literal("off").executes(ctx -> toggle(ctx.getSource(), false)))))
                .then(Commands.literal("combat")
                        .then(Commands.literal("dummy")
                                .executes(ctx -> spawnDummy(ctx.getSource()))
                                .then(Commands.literal("clear").executes(ctx -> clearDummies(ctx.getSource()))))));
    }

    private static int spawnDummy(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        var dummy = TrainingDummyService.spawn(player);
        if (dummy == null) {
            src.sendFailure(Component.literal("Could not spawn training dummy."));
            return 0;
        }
        src.sendSuccess(() -> Component.literal("Spawned training dummy (swings every "
                + TrainingDummyService.SWING_PERIOD_TICKS + "t). Use '/pz combat dummy clear' to remove."), false);
        return 1;
    }

    private static int clearDummies(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        int n = TrainingDummyService.clearNearby(player, 32.0);
        src.sendSuccess(() -> Component.literal("Removed " + n + " training dummy(s)."), false);
        return n;
    }

    private static int toggle(CommandSourceStack src, boolean on) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ParryService.setDebug(player, on);
        src.sendSuccess(() -> Component.literal("Parry debug " + (on ? "ON" : "OFF")
                + " (window=" + ParryRules.parryWindowTicks(player) + "t)."), false);
        return 1;
    }
}
