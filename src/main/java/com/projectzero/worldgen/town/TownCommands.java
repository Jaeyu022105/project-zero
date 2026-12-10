package com.projectzero.worldgen.town;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

/**
 * Op commands for Frontier Towns (DESIGN-DOCUMENT.md §16a):
 * {@code /pz town build [name]}, {@code /pz town list}, {@code /pz town tp <name>}, {@code /pz town shed}.
 */
public final class TownCommands {
    private TownCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("town")
                        .then(Commands.literal("build")
                                .executes(ctx -> buildTown(ctx.getSource(), null))
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .executes(ctx -> buildTown(ctx.getSource(), StringArgumentType.getString(ctx, "name")))))
                        .then(Commands.literal("list")
                                .executes(ctx -> listTowns(ctx.getSource())))
                        .then(Commands.literal("tp")
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .suggests((ctx, b) -> {
                                            ServerLevel lvl = ctx.getSource().getLevel();
                                            return SharedSuggestionProvider.suggest(
                                                    TownSavedData.get(lvl).all().stream().map(TownSavedData.TownRecord::name), b);
                                        })
                                        .executes(ctx -> tpTown(ctx.getSource(), StringArgumentType.getString(ctx, "name")))))
                        .then(Commands.literal("shed")
                                .executes(ctx -> tpShed(ctx.getSource())))));
    }

    private static int buildTown(CommandSourceStack src, String customName)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        TownSavedData data = TownSavedData.get(level);
        long seed = level.getSeed() ^ player.blockPosition().asLong();
        String name = (customName == null || customName.isBlank())
                ? data.pickUniqueName(seed)
                : customName.trim();
        BlockPos center = player.blockPosition().below();
        boolean isFirst = data.spawnTown() == null;
        TownSavedData.TownRecord built = FrontierTownBuilder.buildLive(level, center, name, isFirst, seed);
        src.sendSuccess(() -> Component.literal("Built Frontier Town '" + built.name()
                + "' at " + built.center().toShortString() + ".").withStyle(ChatFormatting.AQUA), true);
        return 1;
    }

    private static int listTowns(CommandSourceStack src) {
        ServerLevel level = src.getLevel();
        Collection<TownSavedData.TownRecord> all = TownSavedData.get(level).all();
        if (all.isEmpty()) {
            src.sendSuccess(() -> Component.literal("No Frontier Towns recorded in this dimension.").withStyle(ChatFormatting.GRAY), false);
            return 0;
        }
        src.sendSuccess(() -> Component.literal("Frontier Towns (" + all.size() + "):").withStyle(ChatFormatting.AQUA), false);
        for (TownSavedData.TownRecord t : all) {
            String tag = t.spawnTown() ? " [Spawn]" : "";
            src.sendSuccess(() -> Component.literal(" - " + t.name() + tag + " at " + t.center().toShortString())
                    .withStyle(ChatFormatting.WHITE), false);
        }
        return all.size();
    }

    private static int tpTown(CommandSourceStack src, String name)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        TownSavedData.TownRecord town = TownSavedData.get(level).findByName(name);
        if (town == null) {
            src.sendFailure(Component.literal("No Frontier Town matching '" + name + "'."));
            return 0;
        }
        BlockPos dest = town.center().offset(0, 1, 6);
        player.teleportTo(level, dest.getX() + 0.5, dest.getY(), dest.getZ() + 0.5, 180.0F, 0.0F);
        src.sendSuccess(() -> Component.literal("Teleported to " + town.name() + ".").withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static int tpShed(CommandSourceStack src)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel overworld = player.server.overworld();
        TownSavedData data = TownSavedData.get(overworld);
        TownSavedData.ShedAssignment shed = data.shedFor(player.getUUID());
        if (shed == null) {
            TownSavedData.TownRecord town = data.spawnTown();
            if (town == null) town = data.findNearest(player.blockPosition());
            if (town == null) {
                src.sendFailure(Component.literal("No Frontier Town exists yet. Run /pz town build first."));
                return 0;
            }
            shed = data.assignShed(player.getUUID(), town);
        }
        if (shed == null) {
            src.sendFailure(Component.literal("Could not assign a shed."));
            return 0;
        }
        BlockPos p = shed.shedPos();
        player.teleportTo(overworld, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, -90.0F, 0.0F);
        src.sendSuccess(() -> Component.literal("Returned to your starter shed (" + p.toShortString() + ").")
                .withStyle(ChatFormatting.AQUA), false);
        return 1;
    }
}
