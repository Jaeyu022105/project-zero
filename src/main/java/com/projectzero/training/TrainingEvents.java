package com.projectzero.training;

import com.mojang.brigadier.CommandDispatcher;
import com.projectzero.ProjectZero;
import com.projectzero.worldgen.town.TownSavedData;
import com.projectzero.worldgen.town.TownService;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Puts a training yard beside the spawn town's starter sheds (when the town is built, or on the next login for
 * worlds made before the yard existed), keeps its Yard Master in place, and adds the debug commands
 * {@code /pz training yard} (build one in front of you) and {@code /pz training dummy [sparring]}.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TrainingEvents {
    private TrainingEvents() {}

    static {
        TownService.registerOnTownBuilt((level, town) -> {
            if (town.spawnTown() && com.projectzero.worldgen.continent.Continent.isContinent(level)) {
                TrainingYardBuilder.buildForTown(level, town);
            }
        });
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ServerLevel overworld = com.projectzero.continent.StartContinent.homeLevel(player);
        TownSavedData.TownRecord town = TownSavedData.get(overworld).spawnTown();
        if (town != null && !TrainingYardData.get(overworld).attempted(town.id())) {
            TrainingYardBuilder.buildForTown(overworld, town);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level instanceof ServerLevel level) || !com.projectzero.worldgen.continent.Continent.isContinent(level)) return;
        if (level.getGameTime() % 200 != 37) return;
        for (TrainingYardData.Yard yard : TrainingYardData.get(level).yards()) {
            if (level.getNearestPlayer(yard.center().getX(), yard.center().getY(), yard.center().getZ(), 48, false) != null) {
                TrainingYardBuilder.ensureMaster(level, yard);
            }
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pz")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("training")
                        .then(Commands.literal("yard").executes(ctx -> buildYard(ctx.getSource())))
                        .then(Commands.literal("dummy")
                                .executes(ctx -> dummy(ctx.getSource(), false))
                                .then(Commands.literal("sparring").executes(ctx -> dummy(ctx.getSource(), true))))));
    }

    private static int buildYard(CommandSourceStack src) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        Direction dir = player.getDirection();
        BlockPos at = player.blockPosition().relative(dir, TrainingRules.YARD_HALF + 3);
        int floor = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                at.getX(), at.getZ());
        TrainingYardBuilder.Site site = new TrainingYardBuilder.Site(new BlockPos(at.getX(), floor, at.getZ()), dir.getOpposite());
        TrainingYardBuilder.build(level, site, "manual_" + at.asLong());
        src.sendSuccess(() -> Component.literal("Training yard built at " + site.center().toShortString()), true);
        return 1;
    }

    private static int dummy(CommandSourceStack src, boolean sparring) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        Direction dir = player.getDirection();
        BlockPos at = player.blockPosition().relative(dir, 3);
        TrainingYardBuilder.spawnDummy(player.serverLevel(), at, dir.getOpposite().toYRot(), sparring);
        src.sendSuccess(() -> Component.literal(sparring ? "Sparring post placed." : "Straw dummy placed."), false);
        return 1;
    }
}
