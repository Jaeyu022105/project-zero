package com.projectzero.transport;

import com.mojang.brigadier.CommandDispatcher;
import com.projectzero.association.HunterRank;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

/**
 * Operator commands for trains: {@code /pz train info} and {@code /pz train ticket [up|down]} (DESIGN-DOCUMENT.md §16f).
 * Prints the nearest station's town, tier, destinations (name, town center, station pos, prices,
 * required license ranks), and next departure time.
 */
public final class TrainCommands {
    private TrainCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("train")
                        .then(Commands.literal("info").executes(ctx -> info(ctx.getSource())))
                        .then(Commands.literal("works").executes(ctx -> works(ctx.getSource())))
                        .then(Commands.literal("survey")
                                .then(Commands.argument("reach", com.mojang.brigadier.arguments.IntegerArgumentType.integer(100, 20000))
                                        .executes(ctx -> survey(ctx.getSource(),
                                                com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "reach")))))
                        .then(Commands.literal("linetest").executes(ctx -> lineTest(ctx.getSource(), 0))
                                .then(Commands.argument("view", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 12))
                                        .executes(ctx -> lineTest(ctx.getSource(),
                                                com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "view")))))
                        .then(Commands.literal("ticket")
                                .executes(ctx -> ticket(ctx.getSource(), "up"))
                                .then(Commands.literal("up").executes(ctx -> ticket(ctx.getSource(), "up")))
                                .then(Commands.literal("down").executes(ctx -> ticket(ctx.getSource(), "down"))))));
    }

    /** {@code /pz train ticket [up|down]}: a free ticket from the nearest station, for testing. */
    private static int ticket(CommandSourceStack src, String direction) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        String err = TrainService.giveFreeTicket(src.getPlayerOrException(), direction);
        if (err != null) {
            src.sendFailure(Component.literal(err));
            return 0;
        }
        src.sendSuccess(() -> Component.literal("Gave you a " + direction + " ticket from the nearest station."), false);
        return 1;
    }

    /** {@code /pz train survey <reach>}: checks every line hereabouts, into the log; the totals also to whoever asked. */
    private static int survey(CommandSourceStack src, int reach) {
        ServerLevel level = src.getLevel();
        BlockPos here = BlockPos.containing(src.getPosition());
        src.sendSuccess(() -> Component.literal("Checking the lines within " + reach + " blocks, see the log."), false);
        java.util.concurrent.CompletableFuture.supplyAsync(() -> com.projectzero.worldgen.rail.RailNetwork.survey(level,
                here.getX(), here.getZ(), reach), com.projectzero.worldgen.rail.RailNetwork.planner()).whenComplete((rows, err) ->
                level.getServer().execute(() -> {
                    if (err != null) {
                        com.projectzero.ProjectZero.LOGGER.warn("Rail survey failed", err);
                        return;
                    }
                    for (String row : rows) com.projectzero.ProjectZero.LOGGER.info("Rail survey: {}", row);
                    src.sendSuccess(() -> Component.literal(rows.get(rows.size() - 1)), false);
                }));
        return 1;
    }

    /** {@code /pz train works}: every bridge and tunnel on the nearest station's up line; click one to go and see it. */
    private static int works(CommandSourceStack src) {
        ServerLevel level = src.getLevel();
        TrainSavedData.StationRecord st = TrainNetwork.findNearestStation(level, BlockPos.containing(src.getPosition()), -1);
        BlockPos here = BlockPos.containing(src.getPosition());
        var line = com.projectzero.worldgen.rail.RailNetwork.lineOut(level, here.getX(), here.getZ()).orElse(null);
        if (line == null && st != null) line = com.projectzero.worldgen.rail.RailNetwork.lineOut(level, st.townCenter().getX(),
                st.townCenter().getZ()).orElse(null);
        if (line == null) {
            src.sendFailure(Component.literal("No line out of the nearest station."));
            return 0;
        }
        var out = line;
        src.sendSuccess(() -> Component.literal("Line to the Tier " + out.to.tier() + " town at " + out.to.x() + ", " + out.to.z()
                + ": " + out.length() + " blocks" + (out.joins != null ? ", then along that town's own line" : "")), false);
        int count = 0;
        for (var w : line.works(level)) {
            if (w.kind().equals("open line")) continue;
            count++;
            String at = w.x() + " " + (w.y() + 12) + " " + w.z();
            src.sendSuccess(() -> Component.literal(w.kind() + ", " + w.length() + " long, " + w.drop() + " high, at "
                    + w.x() + " " + w.y() + " " + w.z()).withStyle(s -> s.withClickEvent(new net.minecraft.network.chat.ClickEvent(
                    net.minecraft.network.chat.ClickEvent.Action.SUGGEST_COMMAND, "/tp @s " + at))), false);
        }
        for (var h : line.halts(level)) {
            count++;
            BlockPos p = h.at(0, 5, h.y() + 2);
            String at = p.getX() + " " + p.getY() + " " + p.getZ();
            src.sendSuccess(() -> Component.literal("stopover " + h.name() + " at " + at).withStyle(s -> s.withClickEvent(
                    new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.SUGGEST_COMMAND, "/tp @s " + at))), false);
        }
        return count;
    }

    /** {@code /pz train linetest}: an empty train runs the nearest station's up line, logging its progress. */
    private static int lineTest(CommandSourceStack src, int view) {
        LineTrainEntity.debugView = view;
        ServerLevel level = src.getLevel();
        TrainSavedData.StationRecord st = TrainNetwork.findNearestStation(level, BlockPos.containing(src.getPosition()), -1);
        if (st == null || (st = TrainNetwork.ensureResolved(level, st)).upLink() == null) {
            src.sendFailure(Component.literal("No station with an up line nearby."));
            return 0;
        }
        LineTrainEntity.debug = true;
        BlockPos dc = st.upLink().destTownCenter();
        var route = com.projectzero.worldgen.rail.RailNetwork.route(level, st.townCenter().getX(), st.townCenter().getZ(), dc.getX(), dc.getZ());
        boolean ok = LineRide.start(level, LineRide.consistFor(st.lot(), "up"), route, st.upLink(), java.util.List.of(), false);
        TrainSavedData.TrainLink l = st.upLink();
        src.sendSuccess(() -> Component.literal(ok ? "Line train running to " + l.destTownName() : "No line between these towns"), false);
        return ok ? 1 : 0;
    }

    private static int info(CommandSourceStack src) {
        ServerLevel level = src.getLevel();
        BlockPos pos = BlockPos.containing(src.getPosition());
        TrainSavedData.StationRecord station = TrainNetwork.findNearestStation(level, pos, -1);
        if (station == null) {
            src.sendFailure(Component.literal("No registered towns or train stations found in this dimension."));
            return 0;
        }
        station = TrainNetwork.ensureResolved(level, station);
        long dayTime = level.getDayTime();
        long nextDep = TrainRules.nextScheduledDepartureDayTime(dayTime);
        String openStr = TrainRules.isStationOpen(dayTime) ? "OPEN" : "CLOSED (night)";

        src.sendSuccess(() -> Component.literal("=== Nearest Train Station ===").withStyle(ChatFormatting.AQUA), false);
        String kind = !station.hasStation() ? "NO HALT / STATION"
                : (station.lot() != null && station.lot().fullStation() ? "Train Station (16 seats)" : "Train Halt (8 seats)");
        String lotPos = station.lot() != null
                ? station.lot().centerX() + ", " + station.lot().floorY() + ", " + station.lot().centerZ()
                : "none";
        TrainSavedData.StationRecord finalStation = station;
        src.sendSuccess(() -> Component.literal("Town: " + finalStation.townName() + " (Tier " + finalStation.tier() + ") · " + kind)
                .withStyle(ChatFormatting.WHITE), false);
        src.sendSuccess(() -> Component.literal("Station Pos: " + lotPos + " · Status: " + openStr
                + " · Next Departure: " + TrainRules.formatGameClock(nextDep))
                .withStyle(ChatFormatting.GRAY), false);

        if (!station.hasStation()) {
            src.sendSuccess(() -> Component.literal("This town skipped its halt; no tickets are sold here.")
                    .withStyle(ChatFormatting.YELLOW), false);
            return 1;
        }

        printLink(src, "UP", station.tier(), station.upLink());
        printLink(src, "DOWN", station.tier(), station.downLink());
        return 1;
    }

    private static void printLink(CommandSourceStack src, String label, int fromTier, TrainSavedData.TrainLink link) {
        if (link == null) {
            src.sendSuccess(() -> Component.literal("  [" + label + "] None").withStyle(ChatFormatting.DARK_GRAY), false);
            return;
        }
        HunterRank req = TrainRules.requiredRank(fromTier, link.destTier());
        long baseFareE = TrainRules.fare(fromTier, link.destTier(), link.distanceBlocks(), HunterRank.E);
        long fareS = TrainRules.fare(fromTier, link.destTier(), link.distanceBlocks(), HunterRank.S);
        TrainStationLayout.LotGeom g = link.destLot();
        src.sendSuccess(() -> Component.literal(String.format(
                "  [%s] %s (T%d) | Town: %s | Station: %d, %d, %d | Dist: %d blk | Rank: %s+ | Fare: %d–%d Marks",
                label, link.destTownName(), link.destTier(),
                link.destTownCenter().toShortString(),
                g.centerX(), g.floorY(), g.centerZ(),
                link.distanceBlocks(), req.name(), fareS, baseFareE
        )).withStyle(ChatFormatting.GREEN), false);
    }
}
