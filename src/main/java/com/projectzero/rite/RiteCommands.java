package com.projectzero.rite;

import com.mojang.brigadier.CommandDispatcher;
import com.projectzero.den.shade.MonarchAuthority;
import com.projectzero.leveling.LevelingService;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Consumer;

/**
 * Testing the Daily Rite (operators only). You must be the Umbral Monarch below level 50, and not in creative.
 *   /pz rite new      hand out a fresh rite now
 *   /pz rite finish   finish today's
 *   /pz rite reckon   owe a Reckoning: it warns you, then opens
 *   /pz rite info     where yours stands
 */
final class RiteCommands {
    private RiteCommands() {}

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz").requires(s -> s.hasPermission(2)).then(Commands.literal("rite")
                .then(Commands.literal("new").executes(ctx -> run(ctx.getSource(), RiteService::testNewDay)))
                .then(Commands.literal("finish").executes(ctx -> run(ctx.getSource(), RiteService::testFinish)))
                .then(Commands.literal("reckon").executes(ctx -> run(ctx.getSource(), RiteService::testReckon)))
                .then(Commands.literal("info").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    ctx.getSource().sendSuccess(() -> Component.literal(RiteService.describe(p)), false);
                    return 1;
                }))));
    }

    private static int run(CommandSourceStack source, Consumer<ServerPlayer> what) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = source.getPlayerOrException();
        if (!RiteService.bound(p) || p.isCreative() || p.isSpectator()) {
            source.sendFailure(Component.literal("The Daily Rite is for the Umbral Monarch below level " + RiteRules.LAST_LEVEL + " in survival. You: monarch "
                    + MonarchAuthority.isMonarch(p) + ", level " + LevelingService.get(p).level() + ". Try /pz monarch take and /pz level set 20."));
            return 0;
        }
        what.accept(p);
        return 1;
    }
}
