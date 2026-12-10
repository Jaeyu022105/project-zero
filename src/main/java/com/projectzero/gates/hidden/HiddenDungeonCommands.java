package com.projectzero.gates.hidden;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.hidden.rules.HiddenRuleRoomRegistry;
import com.projectzero.registry.ModBlocks;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Operator test commands for Hidden Dungeons (§9):
 * <ul>
 *   <li>{@code /pz hidden place <rank>} — place an overworld ruin Hidden Seal</li>
 *   <li>{@code /pz hidden force} — guarantee the next built gate dungeon gets a physical hidden section</li>
 *   <li>{@code /pz hidden room <id>} — teleport to a rule room ({@code turned_faces}, {@code still_water}, {@code low_arch}, {@code trial}, {@code door}) in a test build</li>
 *   <li>{@code /pz hidden reset} — reset the active or test hidden section</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class HiddenDungeonCommands {
    private HiddenDungeonCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("hidden")
                        .then(Commands.literal("place")
                                .then(Commands.argument("rank", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                                Arrays.stream(GateRank.values()).map(Enum::name), b))
                                        .executes(ctx -> placeSeal(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "rank")))))
                        .then(Commands.literal("force")
                                .executes(ctx -> toggleForce(ctx.getSource())))
                        .then(Commands.literal("room")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .suggests((c, b) -> {
                                            List<String> ids = new ArrayList<>(HiddenRuleRoomRegistry.ids());
                                            ids.add("trial");
                                            ids.add("door");
                                            return SharedSuggestionProvider.suggest(ids, b);
                                        })
                                        .executes(ctx -> tpRoom(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "id")))))
                        .then(Commands.literal("reset")
                                .executes(ctx -> reset(ctx.getSource())))));
    }

    private static int placeSeal(CommandSourceStack source, String rawRank) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        GateRank rank;
        try {
            rank = GateRank.valueOf(rawRank.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            source.sendFailure(Component.literal("Unknown rank: " + rawRank));
            return 0;
        }
        BlockPos pos = player.blockPosition().relative(player.getDirection(), 3);
        level.setBlock(pos, ModBlocks.HIDDEN_SEAL.get().defaultBlockState(), Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof HiddenSealBlockEntity be) {
            be.configure(rank, HiddenDungeonRules.OVERWORLD_SEAL_SHARD_COST, false);
        }
        source.sendSuccess(() -> Component.literal("Placed " + rank.name()
                + "-Rank overworld Hidden Seal at " + pos.toShortString()
                + " (requires " + HiddenDungeonRules.OVERWORLD_SEAL_SHARD_COST + " Mana Crystal Shards to unseal)."), false);
        return 1;
    }

    private static int toggleForce(CommandSourceStack source) {
        boolean on = HiddenDungeonService.toggleForceNext();
        source.sendSuccess(() -> Component.literal(on
                ? "[Hidden] Next newly built gate dungeon is guaranteed to generate a physical Hidden Section."
                : "[Hidden] Forced Hidden Section cleared (back to normal rank roll chances)."), false);
        return 1;
    }

    private static int tpRoom(CommandSourceStack source, String roomId) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        boolean ok = HiddenDungeonService.teleportToTestRoom(player, roomId);
        if (!ok) {
            source.sendFailure(Component.literal("Unknown room id '" + roomId
                    + "'. Try: turned_faces, still_water, low_arch, trial, or door."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("[Hidden] Teleported to test room '" + roomId + "'."), false);
        return 1;
    }

    private static int reset(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        boolean ok = HiddenDungeonService.resetNearest(player);
        if (!ok) {
            source.sendFailure(Component.literal("No Hidden Section found for your current dungeon slot or test build."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("[Hidden] Reset Hidden Section rooms, statues, Warden, and trial state."), false);
        return 1;
    }
}
