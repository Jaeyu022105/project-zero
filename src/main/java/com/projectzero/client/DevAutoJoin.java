package com.projectzero.client;

import com.projectzero.ProjectZero;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Developer playtests: with the JVM property {@code projectzero.autotest.world} set to a save's folder name,
 * the client opens that world from the title screen (once), so an unattended test script
 * ({@code projectzero.autotest.script}) can run; the script can take screenshots and quit the game.
 * Does nothing in normal play.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class DevAutoJoin {
    private DevAutoJoin() {}

    private static boolean done;
    private static int titleTicks;

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent.Post event) {
        String world = System.getProperty("projectzero.autotest.world");
        String sandbox = System.getProperty("projectzero.sandbox.world");
        if (world == null && sandbox == null || done) return;
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.screen instanceof TitleScreen) || mc.getOverlay() != null) return;
        if (++titleTicks < 40) return;
        done = true;
        if (world == null) {
            openOrCreateSandbox(mc, sandbox);
            return;
        }
        // Never open (or create) a world that is not there: the game would show "failed to load world".
        if (!mc.getLevelSource().levelExists(world)) {
            ProjectZero.LOGGER.warn("[AutoTest] world {} not found in saves; staying on the title screen", world);
            return;
        }
        ProjectZero.LOGGER.info("[AutoTest] opening world {}", world);
        mc.createWorldOpenFlows().openWorld(world, () -> ProjectZero.LOGGER.warn("[AutoTest] could not open {}", world));
    }

    /**
     * Test sandbox ({@code projectzero.sandbox.world}): opens that save, or creates it first as a new Creative
     * world with cheats on (default world type, random seed; underscores in the folder name show as spaces). Never touches any other save. The server side
     * ({@link com.projectzero.magic.MagicSandbox#firstJoin}) then moves spawn to plains and turns the sandbox on.
     */
    private static void openOrCreateSandbox(Minecraft mc, String name) {
        if (mc.getLevelSource().levelExists(name)) {
            ProjectZero.LOGGER.info("[Sandbox] opening world {}", name);
            mc.createWorldOpenFlows().openWorld(name, () -> ProjectZero.LOGGER.warn("[Sandbox] could not open {}", name));
            return;
        }
        ProjectZero.LOGGER.info("[Sandbox] creating world {}", name);
        net.minecraft.world.level.GameRules rules = new net.minecraft.world.level.GameRules();
        rules.getRule(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY).set(true, null);
        net.minecraft.world.level.LevelSettings settings = new net.minecraft.world.level.LevelSettings(name.replace('_', ' '),
                net.minecraft.world.level.GameType.CREATIVE, false, net.minecraft.world.Difficulty.NORMAL, true, rules,
                net.minecraft.world.level.WorldDataConfiguration.DEFAULT);
        net.minecraft.world.level.levelgen.WorldOptions options = new net.minecraft.world.level.levelgen.WorldOptions(
                net.minecraft.world.level.levelgen.WorldOptions.randomSeed(), true, false);
        mc.createWorldOpenFlows().createFreshLevel(name, settings, options,
                reg -> reg.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET)
                        .getHolderOrThrow(net.minecraft.world.level.levelgen.presets.WorldPresets.NORMAL).value()
                        .createWorldDimensions(),
                mc.screen);
    }

    /** Saves a screenshot named {@code name} (test scripts: a line {@code <delay> !shot <name>}). */
    public static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> net.minecraft.client.Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
                msg -> ProjectZero.LOGGER.info("[AutoTest] screenshot {}", name)));
    }

    /** Closes the game (test scripts: {@code <delay> !quit}). */
    public static void quit() {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(mc::stop);
    }
}
