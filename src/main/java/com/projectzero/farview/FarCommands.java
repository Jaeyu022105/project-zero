package com.projectzero.farview;

import com.projectzero.ProjectZero;
import com.projectzero.worldgen.GroundHeights;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

/** {@code /pz farview}: how the far view is doing; {@code /pz farview check}: how close its ground is to the real one;
 *  {@code /pz farview time}: what a tile of each level costs here; {@code /pz farview compare}: whether what stands on the
 *  land round you was where the far view showed it. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FarCommands {
    private FarCommands() {}

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pz").requires(s -> s.hasPermission(2)).then(Commands.literal("farview")
                .executes(c -> {
                    FarService.report(c.getSource().getLevel()).forEach(l -> say(c.getSource(), l));
                    return 1;
                })
                .then(Commands.literal("time").executes(c -> {
                    var at = c.getSource().getPosition();
                    FarService.time(c.getSource().getLevel(), (int) at.x, (int) at.z).forEach(l -> say(c.getSource(), l));
                    return 1;
                }))
                .then(Commands.literal("compare").executes(c -> {
                    var at = c.getSource().getPosition();
                    FarService.compare(c.getSource().getLevel(), (int) Math.floor(at.x), (int) Math.floor(at.z)).forEach(l -> say(c.getSource(), l));
                    return 1;
                }))
                .then(Commands.literal("landmarks").executes(c -> {
                    var at = c.getSource().getPosition();
                    say(c.getSource(), "looking, the list goes to the log");
                    FarService.landmarks(c.getSource().getLevel(), (int) at.x, (int) at.z, l -> ProjectZero.LOGGER.info("[pz farview] {}", l));
                    return 1;
                }))
                .then(Commands.literal("check").executes(c -> check(c.getSource())))));
    }

    private static void say(CommandSourceStack s, String line) {
        ProjectZero.LOGGER.info("[pz farview] {}", line);
        s.sendSuccess(() -> Component.literal(line), false);
    }

    private static int check(CommandSourceStack src) {
        ServerLevel level = src.getLevel();
        FarGround land = new FarGround(level);
        var gen = level.getChunkSource().getGenerator();
        var rs = level.getChunkSource().randomState();
        Random r = new Random(5);
        int n = 4000, same = 0, near = 0, worst = 0;
        long heights = 0, rest = 0, exact = 0;
        for (int i = 0; i < n; i++) {
            int x = (r.nextInt(16000) - 8000) * 4, z = (r.nextInt(16000) - 8000) * 4;
            long a = System.nanoTime();
            int h = land.height(x, z);
            long b = System.nanoTime();
            land.surface(x, h - 1, z, land.biome(x, h, z), 0, 0);
            long c = System.nanoTime();
            int real = GroundHeights.base(gen, x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, rs);
            exact += System.nanoTime() - c;
            heights += b - a;
            rest += c - b;
            int off = Math.abs(h - real);
            if (off == 0) same++;
            if (off <= 2) near++;
            worst = Math.max(worst, off);
        }
        say(src, String.format("%d places: %.1f%% the very height, %.1f%% within 2 blocks, worst %d. Microseconds a column: height %.1f, biome and block %.1f, exact height %.1f",
                n, same * 100.0 / n, near * 100.0 / n, worst, heights / 1e3 / n, rest / 1e3 / n, exact / 1e3 / n));
        return 1;
    }
}
