package com.projectzero.grandmaster;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.projectzero.titles.TitleService;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Op commands for Grandmaster Paths (DESIGN-DOCUMENT.md §22i):
 *   {@code /pz grandmaster status}
 *   {@code /pz grandmaster start <path>}
 *   {@code /pz grandmaster step <n>}
 *   {@code /pz grandmaster stat <value>}
 */
public final class GrandmasterCommands {
    private GrandmasterCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("grandmaster")
                        .then(Commands.literal("status")
                                .executes(ctx -> status(ctx.getSource())))
                        .then(Commands.literal("start")
                                .then(Commands.argument("path", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                                GrandmasterPathRegistry.all().stream().map(GrandmasterPath::id), b))
                                        .executes(ctx -> start(ctx.getSource(), StringArgumentType.getString(ctx, "path")))))
                        .then(Commands.literal("step")
                                .then(Commands.argument("n", IntegerArgumentType.integer(1, 5))
                                        .executes(ctx -> step(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "n")))))
                        .then(Commands.literal("stat")
                                .then(Commands.argument("value", IntegerArgumentType.integer(0, GrandmasterRules.STAT_MAX))
                                        .executes(ctx -> stat(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "value")))))));
    }

    private static int status(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer sp = src.getPlayerOrException();
        PlayerGrandmaster d = GrandmasterService.get(sp);
        long cdDays = GrandmasterService.cooldownDaysRemaining(sp, d);
        src.sendSuccess(() -> Component.literal("[Grandmaster Status]").withStyle(ChatFormatting.GOLD), false);
        src.sendSuccess(() -> Component.literal("  Active Path: " + (d.hasActivePath() ? d.activePathId() : "(none)")
                + " | Step: " + d.currentStep()
                + " | Mornings: " + d.morningsDone() + "/" + GrandmasterRules.MORNINGS_REQUIRED
                + " | Step Cooldown: " + cdDays + "d").withStyle(ChatFormatting.WHITE), false);
        src.sendSuccess(() -> Component.literal("  Mastered Path: " + (d.hasMasteredPath() ? d.masteredPathId() : "(none)")
                + " | " + GrandmasterRules.statOf(d.masteredPathId()) + ": " + d.specialStatValue()
                + " (XP " + d.statXp() + "/" + GrandmasterRules.xpNeededForNextPoint(Math.max(1, d.specialStatValue()))
                + ", daily " + d.dailyXpEarned() + "/" + GrandmasterRules.DAILY_GROWTH_XP_CAP + ")")
                .withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static int start(CommandSourceStack src, String pathId)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer sp = src.getPlayerOrException();
        String err = GrandmasterService.startPath(sp, pathId, true);
        if (err != null) {
            src.sendFailure(Component.literal(err));
            return 0;
        }
        src.sendSuccess(() -> Component.literal("Started Grandmaster Path '" + pathId + "' at Step 1."), false);
        return 1;
    }

    private static int step(CommandSourceStack src, int n)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer sp = src.getPlayerOrException();
        PlayerGrandmaster d = GrandmasterService.get(sp);
        if (!d.hasActivePath() && n <= 4) {
            d.setActivePathId(GrandmasterRules.PATH_HANGING_MIST);
        }
        d.setStepCooldownUntil(0L);
        if (n >= 5) {
            String pathId = d.hasActivePath() ? d.activePathId() : GrandmasterRules.PATH_HANGING_MIST;
            d.setActivePathId("");
            d.setCurrentStep(5);
            d.setMasteredPathId(pathId);
            d.setSpecialStatValue(Math.max(GrandmasterRules.STAT_START, d.specialStatValue()));
            GrandmasterService.set(sp, d);
            GrandmasterPath path = GrandmasterPathRegistry.get(pathId);
            if (path != null) TitleService.unlockDirect(sp, path.titleId());
            src.sendSuccess(() -> Component.literal("Completed Grandmaster Path '" + pathId
                    + "'. " + GrandmasterRules.statOf(pathId) + " = " + d.specialStatValue()), false);
        } else {
            d.setCurrentStep(n);
            GrandmasterService.set(sp, d);
            src.sendSuccess(() -> Component.literal("Set Grandmaster Path '" + d.activePathId()
                    + "' to Step " + n + " (cooldown cleared)."), false);
        }
        return 1;
    }

    private static int stat(CommandSourceStack src, int value)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer sp = src.getPlayerOrException();
        PlayerGrandmaster d = GrandmasterService.get(sp);
        if (value <= 0) {
            d.setMasteredPathId("");
            d.setSpecialStatValue(0);
            d.setStatXp(0);
        } else {
            if (d.masteredPathId().isEmpty()) {
                d.setMasteredPathId(GrandmasterRules.PATH_HANGING_MIST);
            }
            d.setSpecialStatValue(value);
        }
        GrandmasterService.set(sp, d);
        src.sendSuccess(() -> Component.literal("Set Grandmaster sixth stat (" + d.masteredPathId()
                + ") to " + d.specialStatValue() + "."), false);
        return 1;
    }
}
