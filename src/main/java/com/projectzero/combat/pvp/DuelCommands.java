package com.projectzero.combat.pvp;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;

/**
 * Player command {@code /pz duel <player>} (plus {@code accept}/{@code decline} fallbacks)
 * (DESIGN-DOCUMENT.md §26a, Task 6).
 */
public final class DuelCommands {
    private DuelCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .then(Commands.literal("duel")
                        .then(Commands.literal("accept").executes(ctx -> {
                            ServerPlayer self = ctx.getSource().getPlayerOrException();
                            PvpService.respondDuel(self, null, true);
                            return 1;
                        }))
                        .then(Commands.literal("decline").executes(ctx -> {
                            ServerPlayer self = ctx.getSource().getPlayerOrException();
                            PvpService.respondDuel(self, null, false);
                            return 1;
                        }))
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer self = ctx.getSource().getPlayerOrException();
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                    return PvpService.requestDuel(self, target) ? 1 : 0;
                                }))));
    }
}
