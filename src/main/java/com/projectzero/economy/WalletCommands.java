package com.projectzero.economy;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Operator wallet commands for testing and administration. */
public final class WalletCommands {
    private WalletCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var money = Commands.literal("money")
                .then(Commands.literal("get").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    ctx.getSource().sendSuccess(() -> Component.literal(WalletService.balance(player) + " Marks"), false);
                    return 1;
                }))
                .then(Commands.literal("give").then(Commands.argument("amount", LongArgumentType.longArg(0)).executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    long n = LongArgumentType.getLong(ctx, "amount");
                    WalletService.pay(player, n);
                    ctx.getSource().sendSuccess(() -> Component.literal("Gave " + n + " Marks."), false);
                    return 1;
                })))
                .then(Commands.literal("take").then(Commands.argument("amount", LongArgumentType.longArg(0)).executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    long n = LongArgumentType.getLong(ctx, "amount");
                    boolean ok = WalletService.charge(player, n);
                    if (!ok) ctx.getSource().sendFailure(Component.literal("Not enough Marks."));
                    else ctx.getSource().sendSuccess(() -> Component.literal("Took " + n + " Marks."), false);
                    return ok ? 1 : 0;
                })))
                .then(Commands.literal("set").then(Commands.argument("amount", LongArgumentType.longArg(0)).executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    long n = LongArgumentType.getLong(ctx, "amount");
                    WalletService.set(player, n);
                    ctx.getSource().sendSuccess(() -> Component.literal("Set balance to " + n + " Marks."), false);
                    return 1;
                })));
        dispatcher.register(Commands.literal("pz").requires(s -> s.hasPermission(2)).then(money));
    }
}
