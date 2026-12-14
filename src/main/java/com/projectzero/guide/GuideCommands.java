package com.projectzero.guide;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * {@code /pz guide} commands (DESIGN-DOCUMENT.md §27):
 * <ul>
 *     <li>{@code /pz guide} (any player) — gives a fresh copy of The Hunter's Road if missing.</li>
 *     <li>{@code /pz guide reset <player>} (op) — clears guide progress &amp; claims.</li>
 *     <li>{@code /pz guide complete <player> <chapter> <entry>} (op) — marks an entry completed for testing.</li>
 * </ul>
 */
public final class GuideCommands {
    private GuideCommands() {}

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_CHAPTERS = (ctx, builder) ->
            SharedSuggestionProvider.suggest(GuideRegistry.all().stream().map(GuideChapter::id), builder);

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_ENTRIES = (ctx, builder) -> {
        String chId = StringArgumentType.getString(ctx, "chapter");
        GuideChapter ch = GuideRegistry.byId(chId);
        List<String> ids = ch == null ? List.of() : ch.entries().stream().map(GuideEntry::id).toList();
        return SharedSuggestionProvider.suggest(ids, builder);
    };

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .then(Commands.literal("guide")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            if (GuideService.giveBookIfMissing(player, true)) {
                                return 1;
                            }
                            ctx.getSource().sendSuccess(() -> Component.literal("You already have The Hunter's Road."), false);
                            return 1;
                        })
                        .then(Commands.literal("reset")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            GuideService.reset(target);
                                            ctx.getSource().sendSuccess(() -> Component.literal(
                                                    "Reset Hunter's Road progress for " + target.getGameProfile().getName() + "."), true);
                                            return 1;
                                        })))
                        .then(Commands.literal("complete")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("chapter", StringArgumentType.word())
                                                .suggests(SUGGEST_CHAPTERS)
                                                .then(Commands.argument("entry", StringArgumentType.word())
                                                        .suggests(SUGGEST_ENTRIES)
                                                        .executes(ctx -> {
                                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                                            String chapter = StringArgumentType.getString(ctx, "chapter");
                                                            String entry = StringArgumentType.getString(ctx, "entry");
                                                            if (GuideService.forceComplete(target, chapter, entry)) {
                                                                ctx.getSource().sendSuccess(() -> Component.literal(
                                                                        "Marked guide entry " + chapter + "/" + entry
                                                                                + " completed for " + target.getGameProfile().getName() + "."), true);
                                                                return 1;
                                                            }
                                                            ctx.getSource().sendFailure(Component.literal(
                                                                    "Unknown guide entry: " + chapter + "/" + entry));
                                                            return 0;
                                                        })))))));
    }
}
