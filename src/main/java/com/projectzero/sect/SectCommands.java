package com.projectzero.sect;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.projectzero.ProjectZero;
import com.projectzero.registry.ModBlocks;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;
import java.util.List;

/**
 * Operator commands for testing the Hanging Mist Sect:
 *   /pz sect camp
 *   /pz sect rank <player> <rank>
 *   /pz sect reset <player>
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SectCommands {
    private SectCommands() {}

    private static final List<String> RANK_IDS = Arrays.stream(SectRank.values()).map(SectRank::id).toList();

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("sect")
                        .then(Commands.literal("camp")
                                .executes(ctx -> buildTestCamp(ctx.getSource())))
                        .then(Commands.literal("rank")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("rank", StringArgumentType.word())
                                                .suggests((c, b) -> SharedSuggestionProvider.suggest(RANK_IDS, b))
                                                .executes(ctx -> setRank(ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "player"),
                                                        StringArgumentType.getString(ctx, "rank"))))))
                        .then(Commands.literal("reset")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> resetPlayer(ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "player")))))));
    }

    private static int setRank(CommandSourceStack source, ServerPlayer target, String rankRaw) {
        SectRank rank = SectRank.byName(rankRaw);
        if (rank == null) {
            source.sendFailure(Component.literal("Unknown sect rank: " + rankRaw));
            return 0;
        }
        SectService.setRankDirect(target, rank);
        source.sendSuccess(() -> Component.literal("Set " + target.getGameProfile().getName()
                + " Hanging Mist Sect rank to " + rank.id()), true);
        return 1;
    }

    private static int resetPlayer(CommandSourceStack source, ServerPlayer target) {
        SectService.reset(target);
        source.sendSuccess(() -> Component.literal("Reset Hanging Mist Sect rank and standing for "
                + target.getGameProfile().getName()), true);
        return 1;
    }

    /**
     * Lays out a bare stone-brick test pad with one {@link SectPostBlock} per NPC role,
     * a {@link SectRole#STILLNESS_SEAT} ledge marker, the daily-life place markers, and a {@link SectRole#STEPS_FOOT} marker
     * 44 blocks away for testing The Thousand Steps trial.
     */
    private static int buildTestCamp(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        BlockPos origin = player.blockPosition().below();

        // Bare 19x19 stone pad (no building — structures belong to Claude).
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -9; dz <= 9; dz++) {
                BlockPos floor = origin.offset(dx, 0, dz);
                level.setBlock(floor, Blocks.STONE_BRICKS.defaultBlockState(), 3);
                for (int dy = 1; dy <= 4; dy++) {
                    level.setBlock(floor.above(dy), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }

        placePost(level, origin.offset(0, 1, -8), SectRole.GATEKEEPER);
        placePost(level, origin.offset(0, 1, 7), SectRole.SECT_MASTER);
        placePost(level, origin.offset(-6, 1, 4), SectRole.ELDER_OF_STEPS);
        placePost(level, origin.offset(-6, 1, -2), SectRole.ELDER_OF_PALM);
        placePost(level, origin.offset(6, 1, 4), SectRole.ELDER_OF_STILLNESS);
        placePost(level, origin.offset(6, 1, -2), SectRole.ELDER_OF_STAFF);
        placePost(level, origin.offset(0, 1, 0), SectRole.SENIOR_DISCIPLE);
        placePost(level, origin.offset(-3, 1, -5), SectRole.OUTER_DISCIPLE);
        placePost(level, origin.offset(4, 1, -6), SectRole.HERBALIST);
        placePost(level, origin.offset(0, 1, 4), SectRole.SCRIPTURE_KEEPER);
        placePost(level, origin.offset(8, 1, 7), SectRole.STILLNESS_SEAT);

        // Daily-life places (§22i): quarters with three beds, the dining hall, the yard and a meditation spot.
        placePost(level, origin.offset(-8, 1, -8), SectRole.QUARTERS);
        for (int bx : new int[]{-7, -5, -3}) {
            BlockPos foot = origin.offset(bx, 1, -9);
            BlockState bed = Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH);
            level.setBlock(foot, bed.setValue(BedBlock.PART, BedPart.FOOT), 3);
            level.setBlock(foot.south(), bed.setValue(BedBlock.PART, BedPart.HEAD), 3);
        }
        placePost(level, origin.offset(8, 1, -8), SectRole.DINING_HALL);
        placePost(level, origin.offset(-3, 1, 1), SectRole.TRAINING_YARD);
        placePost(level, origin.offset(-8, 1, 8), SectRole.MEDITATION_SPOT);

        // Place Thousand Steps foot marker 44 blocks north of the Gatekeeper post.
        BlockPos footBase = origin.offset(0, 0, -52);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlock(footBase.offset(dx, 0, dz), Blocks.STONE_BRICKS.defaultBlockState(), 3);
                level.setBlock(footBase.offset(dx, 1, dz), Blocks.AIR.defaultBlockState(), 3);
                level.setBlock(footBase.offset(dx, 2, dz), Blocks.AIR.defaultBlockState(), 3);
            }
        }
        placePost(level, footBase.above(), SectRole.STEPS_FOOT);

        source.sendSuccess(() -> Component.literal("Hanging Mist Sect test camp placed (10 NPC posts, stillness_seat, quarters with beds, dining_hall, training_yard, meditation_spot, steps_foot 44 blocks north)."), false);
        return 1;
    }

    private static void placePost(ServerLevel level, BlockPos pos, SectRole role) {
        level.setBlock(pos, ModBlocks.SECT_POST.get().defaultBlockState(), 3);
        if (level.getBlockEntity(pos) instanceof SectPostBlockEntity be) {
            be.setRole(role);
        }
    }
}
