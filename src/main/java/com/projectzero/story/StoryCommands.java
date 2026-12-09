package com.projectzero.story;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.projectzero.ProjectZero;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Op commands for testing and inspecting the main story framework (DESIGN-DOCUMENT.md §24f):
 * {@code /pz story status|start <act>|step <id>|flag <id> [on|off]|reset}.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class StoryCommands {
    private StoryCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var story = Commands.literal("story")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("status")
                        .executes(ctx -> status(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> status(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("start")
                        .then(Commands.argument("act", StringArgumentType.word())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                                        StoryRegistry.allActs().stream().map(StoryAct::id), b))
                                .executes(ctx -> startAct(ctx.getSource(), ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, "act")))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> startAct(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                                                StringArgumentType.getString(ctx, "act"))))))
                .then(Commands.literal("step")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests((ctx, b) -> {
                                    List<String> ids = new ArrayList<>();
                                    for (StoryAct act : StoryRegistry.allActs()) {
                                        for (StoryStep step : act.steps()) ids.add(step.id());
                                    }
                                    return SharedSuggestionProvider.suggest(ids, b);
                                })
                                .executes(ctx -> jumpStep(ctx.getSource(), ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, "id")))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> jumpStep(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                                                StringArgumentType.getString(ctx, "id"))))))
                .then(Commands.literal("flag")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .executes(ctx -> flag(ctx.getSource(), ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, "id"), null))
                                .then(Commands.argument("state", StringArgumentType.word())
                                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(List.of("on", "off"), b))
                                        .executes(ctx -> flag(ctx.getSource(), ctx.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(ctx, "id"),
                                                StringArgumentType.getString(ctx, "state")))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(ctx -> flag(ctx.getSource(), EntityArgument.getPlayer(ctx, "player"),
                                                        StringArgumentType.getString(ctx, "id"),
                                                        StringArgumentType.getString(ctx, "state")))))))
                .then(Commands.literal("reset")
                        .executes(ctx -> reset(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> reset(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))));

        dispatcher.register(Commands.literal("pz").then(story));
    }

    private static int status(CommandSourceStack src, ServerPlayer player) {
        boolean enabled = StoryService.isEnabled(player);
        PlayerStory state = PlayerStory.get(player);
        StoryAct act = StoryRegistry.act(state.currentAct());
        StoryStep step = act == null ? null : act.stepById(state.currentStep());

        src.sendSuccess(() -> Component.literal("[Story] ")
                .withStyle(ChatFormatting.AQUA)
                .append(Component.literal(player.getGameProfile().getName()
                        + " | mainStory=" + enabled
                        + " | act=" + (act != null ? act.id() : "none")
                        + " | step=" + (step != null ? step.id() + " (" + state.progress() + "/" + step.count() + ")" : "none")
                        + " | completedActs=" + state.completedActs()
                        + " | flags=" + state.flags()).withStyle(ChatFormatting.WHITE)), false);
        return 1;
    }

    private static int startAct(CommandSourceStack src, ServerPlayer player, String actId) {
        if (!StoryService.startAct(player, actId)) {
            src.sendFailure(Component.literal("Unknown or empty story act: " + actId));
            return 0;
        }
        src.sendSuccess(() -> Component.literal("Started story act '" + actId + "' for " + player.getGameProfile().getName() + "."), false);
        return 1;
    }

    private static int jumpStep(CommandSourceStack src, ServerPlayer player, String stepId) {
        if (!StoryService.jumpToStep(player, stepId)) {
            src.sendFailure(Component.literal("Unknown story step: " + stepId));
            return 0;
        }
        src.sendSuccess(() -> Component.literal("Set story step to '" + stepId + "' for " + player.getGameProfile().getName() + "."), false);
        return 1;
    }

    private static int flag(CommandSourceStack src, ServerPlayer player, String flagId, String stateRaw) {
        if (stateRaw == null) {
            boolean current = StoryService.hasFlag(player, flagId);
            src.sendSuccess(() -> Component.literal("Story flag '" + flagId + "' for "
                    + player.getGameProfile().getName() + " is " + (current ? "on" : "off") + "."), false);
            return 1;
        }
        boolean value;
        if ("on".equalsIgnoreCase(stateRaw) || "true".equalsIgnoreCase(stateRaw)) {
            value = true;
        } else if ("off".equalsIgnoreCase(stateRaw) || "false".equalsIgnoreCase(stateRaw)) {
            value = false;
        } else {
            src.sendFailure(Component.literal("Expected 'on' or 'off', got: " + stateRaw));
            return 0;
        }
        StoryService.setFlag(player, flagId, value);
        src.sendSuccess(() -> Component.literal("Set story flag '" + flagId + "' = "
                + (value ? "on" : "off") + " for " + player.getGameProfile().getName() + "."), false);
        return 1;
    }

    private static int reset(CommandSourceStack src, ServerPlayer player) {
        StoryService.reset(player);
        src.sendSuccess(() -> Component.literal("Reset all main story state and flags for "
                + player.getGameProfile().getName() + "."), false);
        return 1;
    }
}
