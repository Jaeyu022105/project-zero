package com.projectzero.map;

import com.projectzero.ProjectZero;
import net.minecraft.commands.Commands;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Permission-gated map discovery tools for testing and server administration. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MapCommands {
    private MapCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        var map = Commands.literal("map").requires(source -> source.hasPermission(2))
                .then(Commands.literal("reveal").then(Commands.argument("radius", IntegerArgumentType.integer(0, 256))
                        .executes(ctx -> reveal(ctx.getSource().getPlayerOrException(),
                                IntegerArgumentType.getInteger(ctx, "radius"), false))))
                .then(Commands.literal("chart").then(Commands.argument("radius", IntegerArgumentType.integer(0, 256))
                        .executes(ctx -> reveal(ctx.getSource().getPlayerOrException(),
                                IntegerArgumentType.getInteger(ctx, "radius"), true))))
                .then(Commands.literal("reset").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    MapExplorationService.reset(player);
                    ctx.getSource().sendSuccess(() -> Component.translatable("command.projectzero.map.reset"), false);
                    return 1;
                }))
                .then(Commands.literal("stats").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    long discovered = MapExplorationService.discoveredCount(player);
                    long charted = MapExplorationService.chartedCount(player);
                    ctx.getSource().sendSuccess(() -> Component.translatable(
                            "command.projectzero.map.stats", discovered, charted), false);
                    return 1;
                }));
        event.getDispatcher().register(Commands.literal("pz").then(map));
    }

    private static int reveal(ServerPlayer player, int radius, boolean charted) {
        MapExplorationService.reveal(player, radius, charted);
        player.sendSystemMessage(Component.translatable("command.projectzero.map.revealed", radius,
                Component.translatable(charted ? "map.projectzero.charted" : "map.projectzero.discovered")));
        return 1;
    }
}
