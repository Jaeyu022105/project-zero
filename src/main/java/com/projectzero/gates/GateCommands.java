package com.projectzero.gates;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.projectzero.registry.ModBlocks;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Operator commands merged into {@code /pz}:
 *   /pz gate spawn <rank> <size> [sea|ancient [stepped_dais|earth_mound|collapsed_terrace|pillar_court]]
 *   /pz gate age <days>
 *   /pz gate break
 *   /pz gate rates
 *   /pz gate leave
 */
public final class GateCommands {
    private GateCommands() {}

    private static final List<String> RANKS = Arrays.stream(GateRank.values())
            .map(r -> r.name().toLowerCase(Locale.ROOT)).toList();
    private static final List<String> SIZES = Arrays.stream(GateSize.values())
            .map(GateSize::key).toList();
    private static final List<String> LAYOUTS = Arrays.stream(AncientGatePlan.Layout.values())
            .map(l -> l.name().toLowerCase(Locale.ROOT)).toList();

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("gate")
                        .then(Commands.literal("leave")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    GateService.returnFromDungeon(player);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Returned from dungeon."), false);
                                    return 1;
                                }))
                        .then(Commands.literal("proving")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String err = com.projectzero.gates.proving.ProvingGateService.openProvingGate(player, true);
                                    if (err != null) {
                                        ctx.getSource().sendFailure(Component.literal(err));
                                        return 0;
                                    }
                                    ctx.getSource().sendSuccess(() -> Component.literal("Opened a solo Proving Gate in the nearest plaza."), false);
                                    return 1;
                                }))
                        .then(Commands.literal("age")
                                .then(Commands.argument("days", IntegerArgumentType.integer(1, 1000))
                                        .executes(ctx -> ageLookedAtGate(
                                                ctx.getSource(),
                                                IntegerArgumentType.getInteger(ctx, "days")))))
                        .then(Commands.literal("break")
                                .executes(ctx -> breakLookedAtGate(ctx.getSource())))
                        .then(Commands.literal("rates")
                                .executes(ctx -> showGateRates(ctx.getSource())))
                        .then(Commands.literal("corruption")
                                .then(Commands.literal("grow")
                                        .executes(ctx -> growCorruption(ctx.getSource())))
                                .then(Commands.literal("clear")
                                        .executes(ctx -> clearCorruption(ctx.getSource()))))
                        .then(Commands.literal("test")
                                .then(Commands.argument("theme", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                                List.of("bone_ossuary", "amber_nest", "pale_hollow", "serpent_mire", "orc_warhold",
                                                        "drafted_halls", "relic_tomb", "last_playhouse", "swallowed_deep",
                                                        "lost_line", "cold_foundry", "ledger_court", "watching_stage",
                                                        "hoarfrost_hold", "vacant_throne", "pyrehold"), b))
                                        .then(Commands.argument("rank", StringArgumentType.word())
                                                .suggests((c, b) -> SharedSuggestionProvider.suggest(RANKS, b))
                                                .executes(ctx -> spawnThemeTestGate(
                                                        ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "theme"),
                                                        StringArgumentType.getString(ctx, "rank"))))))
                        .then(Commands.literal("spawn")
                                .then(Commands.argument("rank", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(RANKS, b))
                                        .then(Commands.argument("size", StringArgumentType.word())
                                                .suggests((c, b) -> SharedSuggestionProvider.suggest(SIZES, b))
                                                .executes(ctx -> spawnGate(
                                                        ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "rank"),
                                                        StringArgumentType.getString(ctx, "size"), false))
                                                .then(Commands.literal("sea")
                                                        .executes(ctx -> spawnGate(
                                                                ctx.getSource(),
                                                                StringArgumentType.getString(ctx, "rank"),
                                                                StringArgumentType.getString(ctx, "size"), true)))
                                                .then(Commands.literal("ancient")
                                                        .executes(ctx -> spawnAncient(
                                                                ctx.getSource(),
                                                                StringArgumentType.getString(ctx, "rank"),
                                                                StringArgumentType.getString(ctx, "size"), null))
                                                        .then(Commands.argument("layout", StringArgumentType.word())
                                                                .suggests((c, b) -> SharedSuggestionProvider.suggest(LAYOUTS, b))
                                                                .executes(ctx -> spawnAncient(
                                                                        ctx.getSource(),
                                                                        StringArgumentType.getString(ctx, "rank"),
                                                                        StringArgumentType.getString(ctx, "size"),
                                                                        StringArgumentType.getString(ctx, "layout"))))))))));
    }

    private static int ageLookedAtGate(CommandSourceStack source, int days) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        GateBlockEntity anchorBe = findLookedAtAnchor(player, level);
        if (anchorBe == null) {
            source.sendFailure(Component.literal("Look at a Gate within 32 blocks."));
            return 0;
        }
        BlockPos anchorPos = anchorBe.anchorPos();
        if (!level.getGameRules().getBoolean(GateRules.RULE_GATE_AGING)) {
            source.sendFailure(Component.literal("Gamerule projectzero:gateAging is currently false."));
            return 0;
        }
        GateService.shiftPortalOpenTime(level, anchorPos, anchorBe, -days * 24000L);
        GateService.evaluateAging(level, anchorPos, level.getBlockState(anchorPos), anchorBe);
        if (!level.getBlockState(anchorPos).is(ModBlocks.GATE_PORTAL.get())) {
            source.sendSuccess(() -> Component.literal("Aged gate at " + anchorPos.toShortString() + " by " + days
                    + " day(s) -> unentered " + anchorBe.rank().name() + "-Rank gate closed quietly."), false);
            return 1;
        }
        source.sendSuccess(() -> Component.literal("Aged gate at " + anchorPos.toShortString() + " by " + days
                + " day(s) -> " + anchorBe.rank().name() + "-Rank, surges=" + anchorBe.surges()
                + (anchorBe.isBreaking() ? " [BREAKING]" : "") + "."), false);
        return 1;
    }

    private static int showGateRates(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        BlockPos pos = player.blockPosition();

        boolean enabled = level.getGameRules().getBoolean(GateRules.RULE_GATE_SPAWNING);
        int newChunks = GateTravelTracker.peekNewChunksThisMinute(player.getUUID());
        int chancePct = (int) Math.round(GateRules.spawnChanceForNewChunks(newChunks) * 100.0);
        int nearbyOpen = GateService.countOpenGatesWithin(level, pos, GateRules.SPAWN_PLAYER_CAP_RADIUS);
        boolean capped = nearbyOpen >= GateRules.SPAWN_PLAYER_CAP_COUNT;
        GateService.RankShiftInfo shiftInfo = GateService.computeRankShift(level, pos);
        int[] rankOdds = com.projectzero.continent.BandRanks.gateOdds(level, pos, shiftInfo.shift());

        String shiftLabel = (shiftInfo.shift() > 0 ? "+" : "") + shiftInfo.shift() + " (" + shiftInfo.reason() + ")";
        source.sendSuccess(() -> Component.literal("Gate Spawn Rates (projectzero:gateSpawning=" + enabled + "):"), false);
        source.sendSuccess(() -> Component.literal("  Chance this minute: " + chancePct + "% (new chunks this min: "
                + newChunks + ", base 10% +2% per 16, cap 30%)"), false);
        source.sendSuccess(() -> Component.literal("  Open gates within " + GateRules.SPAWN_PLAYER_CAP_RADIUS
                + " blocks: " + nearbyOpen + "/" + GateRules.SPAWN_PLAYER_CAP_COUNT
                + (capped ? " [CAPPED]" : "") + " (min spacing " + GateRules.SPAWN_MIN_GATE_SPACING + " blocks)"), false);
        source.sendSuccess(() -> Component.literal("  Rank shift here: " + shiftLabel), false);
        source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                "  Rank odds: E %d%% | D %d%% | C %d%% | B %d%% | A %d%% | S %d%%",
                rankOdds[0], rankOdds[1], rankOdds[2], rankOdds[3], rankOdds[4], rankOdds[5])), false);
        source.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                "  Size odds: Small %d%% | Medium %d%% | Large %d%%",
                GateRules.BASE_SIZE_WEIGHTS[0], GateRules.BASE_SIZE_WEIGHTS[1], GateRules.BASE_SIZE_WEIGHTS[2])), false);
        return 1;
    }

    private static int breakLookedAtGate(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        GateBlockEntity anchorBe = findLookedAtAnchor(player, level);
        if (anchorBe == null) {
            source.sendFailure(Component.literal("Look at a Gate within 32 blocks."));
            return 0;
        }
        BlockPos anchorPos = anchorBe.anchorPos();
        if (!GateService.startDungeonBreak(level, anchorPos, level.getBlockState(anchorPos), anchorBe)) {
            source.sendFailure(Component.literal("Gate is already breaking or cleared."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Started Dungeon Break at " + anchorPos.toShortString() + "."), false);
        return 1;
    }

    private static int growCorruption(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        GateBlockEntity anchorBe = findLookedAtAnchor(player, level);
        if (anchorBe == null) {
            source.sendFailure(Component.literal("Look at a Gate within 32 blocks."));
            return 0;
        }
        BlockPos anchorPos = anchorBe.anchorPos();
        BlockState st = level.getBlockState(anchorPos);
        boolean sea = st.getBlock() instanceof GateBlock && st.getValue(GateBlock.SEA);
        int slot = Math.max(0, anchorBe.dungeonSlot());
        int converted = CorruptionService.growNow(level, anchorPos, slot, anchorBe.rank(), sea);
        CorruptionSavedData.CorruptionZone zone = CorruptionSavedData.get(level).zone(anchorPos);
        int total = zone != null ? zone.originalBlocks.size() : converted;
        int rad = zone != null ? zone.targetRadius : 0;
        source.sendSuccess(() -> Component.literal("Grew corruption at " + anchorPos.toShortString()
                + " (radius " + rad + "): +" + converted + " blocks (" + total + " total)."), false);
        return 1;
    }

    private static int clearCorruption(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        GateBlockEntity anchorBe = findLookedAtAnchor(player, level);
        BlockPos targetAnchor = anchorBe != null ? anchorBe.anchorPos() : null;
        if (targetAnchor == null) {
            double best = 32.0 * 32.0;
            for (CorruptionSavedData.CorruptionZone z : CorruptionSavedData.get(level).zones()) {
                double d = z.anchor.distToCenterSqr(player.position());
                if (d <= best) {
                    best = d;
                    targetAnchor = z.anchor;
                }
            }
        }
        if (targetAnchor == null) {
            source.sendFailure(Component.literal("Look at a Gate or stand within 32 blocks of active corruption."));
            return 0;
        }
        final BlockPos anchorPos = targetAnchor;
        int restored = CorruptionService.clearImmediate(level, anchorPos);
        source.sendSuccess(() -> Component.literal("Cleared corruption at " + anchorPos.toShortString()
                + " (" + restored + " blocks restored)."), false);
        return 1;
    }

    public static @Nullable GateBlockEntity findLookedAtAnchor(ServerPlayer player, ServerLevel level) {
        Vec3 eye = player.getEyePosition();
        Vec3 dir = player.getLookAngle().normalize();
        BlockPos portalPos = null;

        // Step along the look ray so tall grass/vines in front of a free-floating rift never block targeting.
        for (double d = 0.5; d <= 32.0; d += 0.5) {
            BlockPos p = BlockPos.containing(eye.add(dir.scale(d)));
            BlockState st = level.getBlockState(p);
            if (st.is(ModBlocks.GATE_PORTAL.get())) {
                portalPos = p;
                break;
            }
            if (st.is(ModBlocks.ANCIENT_GATE_STONE.get())) {
                for (BlockPos q : BlockPos.betweenClosed(p.offset(-4, -4, -4), p.offset(4, 4, 4))) {
                    if (level.getBlockState(q).is(ModBlocks.GATE_PORTAL.get())) {
                        portalPos = q.immutable();
                        break;
                    }
                }
                if (portalPos != null) break;
            }
            if (st.isSolidRender(level, p)) break;
        }
        if (portalPos == null) return null;
        if (!(level.getBlockEntity(portalPos) instanceof GateBlockEntity be)) return null;
        BlockPos anchor = be.anchorPos();
        return level.getBlockEntity(anchor) instanceof GateBlockEntity abe ? abe : be;
    }

    /** {@code /pz gate spawn <rank> <size> ancient}: a stone-ringed gate on the ground ahead. */
    private static int spawnAncient(CommandSourceStack source, String rankRaw, String sizeRaw,
                                    @Nullable String layoutRaw) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        GateRank rank = GateRank.byName(rankRaw);
        GateSize size = GateSize.byName(sizeRaw);
        if (rank == null || size == null) {
            source.sendFailure(Component.literal("Unknown gate rank or size: " + rankRaw + " " + sizeRaw));
            return 0;
        }
        AncientGatePlan.Layout layout = layoutRaw == null ? null : AncientGatePlan.Layout.byName(layoutRaw);
        if (layoutRaw != null && layout == null) {
            source.sendFailure(Component.literal("Unknown ancient gate layout: " + layoutRaw));
            return 0;
        }
        Direction facing = player.getDirection();
        boolean alongX = facing.getAxis() == Direction.Axis.Z;
        // Far enough ahead that the plinth and its ruins don't land on the player.
        BlockPos col = player.blockPosition().relative(facing, 6 + 3 * size.ordinal() + 4);
        int top = player.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                col.getX(), col.getZ());
        BlockPos ground = new BlockPos(col.getX(), top - 1, col.getZ());
        var rec = GateService.spawnAncientGate(player.serverLevel(), ground, rank, size, alongX, layout);
        if (rec == null) {
            source.sendFailure(Component.literal("Failed to spawn gate (missing projectzero:dungeon dimension)."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Spawned ancient " + rank.name() + "-Rank (" + size.name()
                + ") Gate at " + rec.gateAnchor.toShortString() + " [slot " + rec.slot + "]."), false);
        return 1;
    }

    private static int spawnGate(CommandSourceStack source, String rankRaw, String sizeRaw, boolean sea)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        GateRank rank = GateRank.byName(rankRaw);
        if (rank == null) {
            source.sendFailure(Component.literal("Unknown gate rank: " + rankRaw));
            return 0;
        }
        GateSize size = GateSize.byName(sizeRaw);
        if (size == null) {
            source.sendFailure(Component.literal("Unknown gate size: " + sizeRaw));
            return 0;
        }

        Direction facing = player.getDirection();
        boolean alongX = (facing.getAxis() == Direction.Axis.Z);
        // Centred in front of the player, far enough that a big rift doesn't swallow them.
        BlockPos base = player.blockPosition().relative(facing, 3 + size.portalWidth() / 4)
                .relative(alongX ? Direction.WEST : Direction.NORTH, size.portalWidth() / 2);

        ServerLevel level = player.serverLevel();
        if (!sea && rank.ordinal() >= GateRank.B.ordinal()
                && level.getGameRules().getBoolean(com.projectzero.gates.red.RedGateRules.RULE_RED_GATES)
                && com.projectzero.gates.red.RedGateRules.rollRedGate(rank, level.getRandom())) {
            var redRec = com.projectzero.gates.red.RedGateService.spawnRedGate(level, base, rank, size, alongX, null, null, null);
            if (redRec != null) {
                source.sendSuccess(() -> Component.literal("Spawned " + rank.name() + "-Rank (" + size.name()
                        + ") Gate at " + base.toShortString() + " [red slot " + redRec.slot + "]."), false);
                return 1;
            }
        }

        var rec = GateService.spawnGate(level, base, rank, size, alongX, sea);
        if (rec == null) {
            source.sendFailure(Component.literal("Failed to spawn gate (missing projectzero:dungeon dimension)."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Spawned " + rank.name() + "-Rank (" + size.name()
                + ") " + (sea ? "Sea Gate" : "Gate") + " at " + base.toShortString() + " [slot " + rec.slot + "]."), false);
        return 1;
    }

    /** {@code /pz gate test <theme> <rank>}: spawns a gate that rolls the wanted world. */
    private static int spawnThemeTestGate(CommandSourceStack source, String themeRaw, String rankRaw)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        GateRank rank = GateRank.byName(rankRaw);
        if (rank == null) {
            source.sendFailure(Component.literal("Unknown gate rank: " + rankRaw));
            return 0;
        }
        int wantedWorld = switch (themeRaw.toLowerCase(Locale.ROOT)) {
            case "bone_ossuary" -> 5;
            case "ember_depths" -> 4;
            case "frozen_tomb" -> 3;
            case "sculk_abyss" -> 6;
            default -> {
                var den = com.projectzero.den.Den.byId(themeRaw.toLowerCase(Locale.ROOT));
                yield den == null ? -1 : den.world;
            }
        };
        if (wantedWorld < 0) {
            source.sendFailure(Component.literal("Unknown theme: " + themeRaw));
            return 0;
        }
        ServerLevel level = player.serverLevel();
        Direction facing = player.getDirection();
        boolean alongX = (facing.getAxis() == Direction.Axis.Z);
        BlockPos base = player.blockPosition().relative(facing, 5)
                .relative(alongX ? Direction.WEST : Direction.NORTH, 2);

        // Allocate slots until one matches wantedWorld (bounded to avoid runaway).
        DungeonSavedData.DungeonRecord rec = null;
        for (int attempt = 0; attempt < 64; attempt++) {
            var candidate = GateService.spawnGate(level, base, rank, GateSize.MEDIUM, alongX, false);
            if (candidate == null) {
                source.sendFailure(Component.literal("Failed to spawn gate (missing projectzero:dungeon dimension)."));
                return 0;
            }
            if (GateDungeonArena.worldIndexFor(candidate.slot, rank, false) == wantedWorld) {
                rec = candidate;
                break;
            }
        }
        if (rec == null) {
            source.sendFailure(Component.literal("Could not roll theme " + themeRaw + " for rank " + rank.name() + " within 64 slots."));
            return 0;
        }
        var finalRec = rec;
        source.sendSuccess(() -> Component.literal("Spawned " + themeRaw + " " + rank.name()
                + "-Rank Gate at " + finalRec.gateAnchor.toShortString() + " [slot " + finalRec.slot + "]."), false);
        return 1;
    }
}
