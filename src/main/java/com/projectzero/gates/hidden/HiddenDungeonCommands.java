package com.projectzero.gates.hidden;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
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

import java.util.Arrays;

/**
 * Operator test command: {@code /pz hidden place <E|D|C|B|A|S>} places a Hidden Seal in front of
 * the player so hidden ruin triggers and double dungeons can be tested immediately.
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
                                                StringArgumentType.getString(ctx, "rank")))))));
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
                + "-Rank Hidden Seal at " + pos.toShortString()
                + " (requires " + HiddenDungeonRules.OVERWORLD_SEAL_SHARD_COST + " Mana Crystal Shards to unseal)."), false);
        return 1;
    }
}
