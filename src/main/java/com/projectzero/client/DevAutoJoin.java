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
        if (world == null || done) return;
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.screen instanceof TitleScreen) || mc.getOverlay() != null) return;
        if (++titleTicks < 40) return;
        done = true;
        // Never open (or create) a world that is not there: the game would show "failed to load world".
        if (!mc.getLevelSource().levelExists(world)) {
            ProjectZero.LOGGER.warn("[AutoTest] world {} not found in saves; staying on the title screen", world);
            return;
        }
        ProjectZero.LOGGER.info("[AutoTest] opening world {}", world);
        mc.createWorldOpenFlows().openWorld(world, () -> ProjectZero.LOGGER.warn("[AutoTest] could not open {}", world));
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
