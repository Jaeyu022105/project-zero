package com.projectzero.land;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.projectzero.land.build.Blueprint;
import com.projectzero.land.build.Blueprints;
import com.projectzero.land.build.BuildSiteService;
import com.projectzero.worldgen.civ.building.BuildingType;
import com.projectzero.worldgen.town.TownSavedData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;

/**
 * Op commands for land and builders: {@code /pz land list}, {@code restart <town>} (survey it again), {@code own <plot>} (yours, free),
 * {@code show <plot>}, {@code schematic <house> [style]}, {@code place <x y z> <turns>} {@code supply} (fills the crates
 * of all sites) and {@code finish} (and hurries their crews).
 */
public final class LandCommands {
    private LandCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz").requires(s -> s.hasPermission(2)).then(Commands.literal("land")
                .then(Commands.literal("list").executes(c -> list(c.getSource())))
                .then(Commands.literal("restart").then(Commands.argument("town", StringArgumentType.greedyString()).executes(c -> {
                    LandData data = LandData.get(c.getSource().getLevel());
                    for (TownSavedData.TownRecord t : TownSavedData.get(c.getSource().getLevel()).all()) {
                        if (!t.name().equalsIgnoreCase(StringArgumentType.getString(c, "town"))) continue;
                        data.restart(t.id());
                        return 1;
                    }
                    return 0;
                })))
                .then(Commands.literal("own").then(Commands.argument("plot", IntegerArgumentType.integer(1)).executes(c -> own(c.getSource(), IntegerArgumentType.getInteger(c, "plot")))))
                .then(Commands.literal("show").then(Commands.argument("plot", IntegerArgumentType.integer(1)).executes(c -> {
                    Plot p = LandData.get(c.getSource().getLevel()).plot(IntegerArgumentType.getInteger(c, "plot"));
                    if (p != null) LandService.show(c.getSource().getPlayerOrException(), p);
                    return p == null ? 0 : 1;
                })))
                .then(Commands.literal("schematic").then(Commands.argument("house", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Blueprints.offered(4).stream().map(BuildingType::id), b))
                        .executes(c -> schematic(c.getSource(), StringArgumentType.getString(c, "house"), "plains_meadow"))
                        .then(Commands.argument("style", StringArgumentType.word()).executes(c ->
                                schematic(c.getSource(), StringArgumentType.getString(c, "house"), StringArgumentType.getString(c, "style"))))))
                .then(Commands.literal("place").then(Commands.argument("at", net.minecraft.commands.arguments.coordinates.BlockPosArgument.blockPos())
                        .then(Commands.argument("turns", IntegerArgumentType.integer(0, 3)).executes(c -> {
                            BuildSiteService.place(c.getSource().getPlayerOrException(), net.minecraft.commands.arguments.coordinates.BlockPosArgument.getBlockPos(c, "at"),
                                    IntegerArgumentType.getInteger(c, "turns"));
                            return 1;
                        }))))
                .then(Commands.literal("supply").executes(c -> BuildSiteService.supply(c.getSource().getLevel(), false)))
                .then(Commands.literal("finish").executes(c -> {
                    int n = BuildSiteService.supply(c.getSource().getLevel(), true);
                    c.getSource().sendSuccess(() -> Component.literal(n + " sites supplied"), true);
                    return n;
                }))));
    }

    private static int list(CommandSourceStack src) {
        ServerLevel level = src.getLevel();
        LandData data = LandData.get(level);
        for (TownSavedData.TownRecord t : TownSavedData.get(level).all()) {
            TownLand l = data.town(t.id());
            var here = data.in(t.id());
            BlockPos c = t.center();
            src.sendSuccess(() -> Component.literal(t.name() + " (tier " + t.tier() + ") at " + c.toShortString() + ": surveyed " + l.surveyed + ", staffed " + l.staffed
                    + ", stalls " + Arrays.stream(l.stalls).mapToObj(s -> s == 0 ? "-" : BlockPos.of(s).toShortString()).toList() + ", spots tried " + l.stallTries
                    + ", auctions " + l.auctions.stream().map(BlockPos::toShortString).toList() + ", arenas " + l.arenas.stream().map(a -> a.center().toShortString() + " master " + a.master().toShortString()).toList()), false);
            for (Plot p : here) src.sendSuccess(() -> Component.literal("  #" + p.id + " " + p.kind + " " + p.width() + "x" + p.depth() + " at " + p.box.minX() + " " + p.groundY + " " + p.box.minZ()
                    + ", " + p.price + " Marks" + (p.owner == null ? "" : ", owned by " + p.ownerName)), false);
        }
        return 1;
    }

    private static int own(CommandSourceStack src, int id) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        Plot plot = LandData.get(src.getLevel()).plot(id);
        if (plot == null) return 0;
        com.projectzero.economy.WalletService.pay(p, plot.price);
        src.sendSuccess(() -> LandService.buy(p, plot), true);
        return 1;
    }

    private static int schematic(CommandSourceStack src, String house, String style) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        BuildingType t = Blueprints.type(house);
        if (t == null || !Blueprints.offered(4).contains(t)) return 0;
        ServerPlayer p = src.getPlayerOrException();
        p.getInventory().add(Blueprints.item(new Blueprint.Key(t.id(), style, p.getRandom().nextLong(), 0)));
        return 1;
    }
}
