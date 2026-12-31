package com.projectzero.worldgen.town;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.projectzero.ProjectZero;
import com.projectzero.worldgen.civ.CivilizationTier;
import com.projectzero.worldgen.civ.CivilizationTierRegistry;
import com.projectzero.worldgen.civ.SettlementBuilder;
import com.projectzero.worldgen.civ.SettlementPlan;
import com.projectzero.worldgen.civ.SettlementPlanner;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;

/**
 * Op commands for Settlements &amp; Frontier Towns (DESIGN-DOCUMENT.md §16a):
 * <ul>
 *   <li>{@code /pz town plan [tier]} — samples terrain, runs {@link SettlementPlanner}, prints ASCII map to chat and {@code logs/}.</li>
 *   <li>{@code /pz town build [tier] [name]} — builds a v2 settlement at your position.</li>
 *   <li>{@code /pz town list}, {@code /pz town tp <name>}, {@code /pz town shed}.</li>
 * </ul>
 */
public final class TownCommands {
    private TownCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("town")
                        .then(Commands.literal("plan")
                                .executes(ctx -> planTown(ctx.getSource(), 1))
                                .then(Commands.argument("tier", IntegerArgumentType.integer(1, 4))
                                        .executes(ctx -> planTown(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "tier")))))
                        .then(Commands.literal("build")
                                .executes(ctx -> buildTown(ctx.getSource(), 1, null))
                                .then(Commands.argument("tier", IntegerArgumentType.integer(1, 4))
                                        .executes(ctx -> buildTown(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "tier"), null))
                                        .then(Commands.argument("name", StringArgumentType.greedyString())
                                                .executes(ctx -> buildTown(ctx.getSource(),
                                                        IntegerArgumentType.getInteger(ctx, "tier"),
                                                        StringArgumentType.getString(ctx, "name")))))
                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                        .executes(ctx -> buildTown(ctx.getSource(), 1, StringArgumentType.getString(ctx, "name")))))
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
                                .executes(ctx -> tpShed(ctx.getSource())))
                        .then(Commands.literal("audit")
                                .executes(ctx -> auditBuildings(ctx.getSource())))
                        .then(Commands.literal("sites")
                                .then(Commands.argument("tier", IntegerArgumentType.integer(1, 4))
                                        .executes(ctx -> scanSites(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "tier"), 3))
                                        .then(Commands.argument("cells", IntegerArgumentType.integer(1, 12))
                                                .executes(ctx -> scanSites(ctx.getSource(),
                                                        IntegerArgumentType.getInteger(ctx, "tier"),
                                                        IntegerArgumentType.getInteger(ctx, "cells"))))))));
    }

    /** Which placement cells near the origin hold a town of this tier, and why the rest do not (logs/pz_site_scan_t*.txt). */
    private static int scanSites(CommandSourceStack src, int tierNum, int cells) {
        long t0 = System.currentTimeMillis();
        com.projectzero.worldgen.civ.CivSiteScan.Result r = com.projectzero.worldgen.civ.CivSiteScan.run(src.getLevel(), tierNum, cells);
        Path file = Path.of("logs", "pz_site_scan_t" + tierNum + ".txt");
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, r.lines(), StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            ProjectZero.LOGGER.warn("Could not write {}", file, e);
        }
        long ms = System.currentTimeMillis() - t0;
        src.sendSuccess(() -> Component.literal("Tier " + tierNum + ": " + r.towns() + " towns in " + r.cells()
                + " cells (" + ms + " ms), see " + file), false);
        return r.towns();
    }

    private static int planTown(CommandSourceStack src, int tierNum) {
        ServerLevel level = src.getLevel();
        CivilizationTier tier = CivilizationTierRegistry.tier(com.projectzero.worldgen.continent.Continent.orFirst(level), tierNum);
        BlockPos anchor = BlockPos.containing(src.getPosition());
        long seed = level.getSeed() ^ anchor.asLong();

        SettlementPlanner.TerrainSampler sampler = SettlementPlanner.fromGenerator(
                level.getChunkSource().getGenerator(), level, level.getChunkSource().randomState());
        SettlementPlan plan = SettlementPlanner.plan(sampler, anchor.getX(), anchor.getZ(), seed, tier);

        String asciiFull = plan.renderAsciiMap(4);
        String asciiChat = plan.renderAsciiMap(6);

        // Save full-resolution map to logs/
        Path logFile = Path.of("logs", "pz_town_plan_t" + tier.tier() + "_" + Long.toUnsignedString(seed, 16) + ".txt");
        try {
            Files.createDirectories(logFile.getParent());
            Files.writeString(logFile, asciiFull, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            ProjectZero.LOGGER.warn("Could not write town plan ASCII file {}", logFile, ex);
        }

        for (String line : asciiChat.split("\n")) {
            src.sendSuccess(() -> Component.literal(line).withStyle(ChatFormatting.GRAY), false);
        }
        src.sendSuccess(() -> Component.literal("Saved full map to " + logFile + " (planned in " + plan.planTimeMs + "ms).")
                .withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static int buildTown(CommandSourceStack src, int tierNum, String customName) {
        ServerLevel level = src.getLevel();
        CivilizationTier tier = CivilizationTierRegistry.tier(com.projectzero.worldgen.continent.Continent.orFirst(level), tierNum);
        TownSavedData data = TownSavedData.get(level);
        BlockPos pos = BlockPos.containing(src.getPosition());
        long seed = level.getSeed() ^ pos.asLong();
        String name = (customName == null || customName.isBlank())
                ? data.pickUniqueName(seed, com.projectzero.worldgen.continent.Continent.orFirst(level))
                : customName.trim();
        BlockPos center = pos.below();
        boolean isFirst = data.spawnTown() == null;

        if (!tier.implemented()) {
            src.sendSuccess(() -> Component.literal("Note: Tier " + tier.tier() + " (" + tier.name()
                    + ") is marked experimental in data/projectzero/civilizations/.")
                    .withStyle(ChatFormatting.YELLOW), false);
        }

        SettlementBuilder.BuildTiming timing = SettlementBuilder.buildLive(level, center, tier.tier(), name, isFirst, seed);
        TownSavedData.TownRecord built = timing.record();
        src.sendSuccess(() -> Component.literal("Built Tier " + built.tier() + " " + tier.name() + " '" + built.name()
                + "' at " + built.center().toShortString()
                + " (" + timing.plan().lots.size() + " buildings, r=" + built.radius()
                + ", plan=" + timing.plan().planTimeMs + "ms, total=" + timing.totalMs() + "ms).")
                .withStyle(ChatFormatting.AQUA), true);
        return 1;
    }

    private static int listTowns(CommandSourceStack src) {
        ServerLevel level = src.getLevel();
        Collection<TownSavedData.TownRecord> all = TownSavedData.get(level).all();
        if (all.isEmpty()) {
            src.sendSuccess(() -> Component.literal("No Frontier Towns recorded in this dimension.").withStyle(ChatFormatting.GRAY), false);
            return 0;
        }
        src.sendSuccess(() -> Component.literal("Settlements (" + all.size() + "):").withStyle(ChatFormatting.AQUA), false);
        for (TownSavedData.TownRecord t : all) {
            String tag = (t.spawnTown() ? " [Spawn]" : "") + (t.v2() ? " [v2 T" + t.tier() + "]" : " [v1]");
            src.sendSuccess(() -> Component.literal(" - " + t.name() + tag + " at " + t.center().toShortString()
                    + " (r=" + t.radius() + ")").withStyle(ChatFormatting.WHITE), false);
        }
        return all.size();
    }

    private static int tpTown(CommandSourceStack src, String name)
            throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        TownSavedData.TownRecord town = TownSavedData.get(level).findByName(name);
        if (town == null) {
            src.sendFailure(Component.literal("No Settlement matching '" + name + "'."));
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
        ServerLevel overworld = com.projectzero.continent.StartContinent.homeLevel(player);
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

    /** Builds every building type on a test pad in the sky above you and writes what looks wrong to logs/. */
    private static int auditBuildings(CommandSourceStack src) {
        String report = runAudit(src.getLevel(), BlockPos.containing(src.getPosition()));
        String first = report.lines().findFirst().orElse("");
        src.sendSuccess(() -> Component.literal(first + " (logs/building_audit.txt)").withStyle(ChatFormatting.GOLD), true);
        return 1;
    }

    public static String runAudit(ServerLevel level, BlockPos at) {
        long t0 = System.currentTimeMillis();
        var findings = com.projectzero.worldgen.civ.building.BuildingAudit.run(level, at, 2);
        String report = com.projectzero.worldgen.civ.building.BuildingAudit.report(findings);
        try {
            Path logFile = Path.of("logs", "building_audit.txt");
            Files.createDirectories(logFile.getParent());
            Files.writeString(logFile, report, StandardCharsets.UTF_8);
        } catch (Exception e) {
            ProjectZero.LOGGER.warn("Could not write building audit", e);
        }
        ProjectZero.LOGGER.info("Building audit done in {} ms: {}", System.currentTimeMillis() - t0, report.lines().findFirst().orElse(""));
        return report;
    }
}
