package com.projectzero.worldgen.continent;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.projectzero.ProjectZero;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.level.SleepFinishedTimeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Small rules that make every continent behave like the overworld, and the op command to visit one. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ContinentEvents {
    private ContinentEvents() {}

    /**
     * {@code /pz continent <number>}: puts an op down on that continent at the same x and z. For testing; players will
     * fly there (DESIGN-DOCUMENT §16i).
     */
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz").requires(src -> src.hasPermission(2))
                .then(Commands.literal("continent")
                        .then(Commands.argument("number", IntegerArgumentType.integer(1, Continent.values().length))
                                .executes(ctx -> visit(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "number"))))));
    }

    private static int visit(CommandSourceStack src, int number) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        Continent continent = Continent.byNumber(number);
        ServerLevel level = continent == null ? null : src.getServer().getLevel(continent.dimension());
        if (level == null) {
            src.sendFailure(Component.literal("Continent " + number + " is not in this world."));
            return 0;
        }
        int x = player.getBlockX(), z = player.getBlockZ();
        level.getChunk(x >> 4, z >> 4);
        int y = Math.max(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), level.getSeaLevel() + 1);
        player.teleportTo(level, x + 0.5, y, z + 0.5, player.getYRot(), player.getXRot());
        src.sendSuccess(() -> Component.translatable(continent.translationKey()), false);
        return 1;
    }

    /** All continents share the overworld's clock, so a night slept through elsewhere has to move that clock. */
    @SubscribeEvent
    public static void onSleepFinished(SleepFinishedTimeEvent event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() != Level.OVERWORLD && Continent.isContinent(level)) {
            level.getServer().overworld().setDayTime(event.getNewTime());
        }
    }
}
