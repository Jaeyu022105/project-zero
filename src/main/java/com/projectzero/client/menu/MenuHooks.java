package com.projectzero.client.menu;

import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.server.level.progress.StoringChunkProgressListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.util.function.BooleanSupplier;

/**
 * Puts our opening screens in the place of the vanilla ones, and our backdrop behind every other menu outside
 * a world. Only the exact vanilla classes are replaced, so another mod's own title screen is left alone.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MenuHooks {
    private MenuHooks() {}

    /** The config file may not be read yet during the very first loading screen. */
    static boolean enabled() {
        return !ClientConfig.SPEC.isLoaded() || ClientConfig.CUSTOM_MENUS.get();
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onOpening(ScreenEvent.Opening event) {
        Screen s = event.getNewScreen();
        if (s == null || !enabled()) return;
        try {
            if (s.getClass() == TitleScreen.class && !Minecraft.getInstance().isDemo()) {
                event.setNewScreen(new SystemTitleScreen());
            } else if (s.getClass() == SelectWorldScreen.class) {
                event.setNewScreen(new SystemWorldsScreen((Screen) read(SelectWorldScreen.class, s, "lastScreen")));
            } else if (s.getClass() == CreateWorldScreen.class) {
                event.setNewScreen(SystemCreateWorldScreen.opening((CreateWorldScreen) s));
            } else if (s.getClass() == LevelLoadingScreen.class) {
                event.setNewScreen(new SystemLevelLoadingScreen((StoringChunkProgressListener) read(LevelLoadingScreen.class, s, "progressListener")));
            } else if (s.getClass() == ReceivingLevelScreen.class && read(ReceivingLevelScreen.class, s, "reason") == ReceivingLevelScreen.Reason.OTHER) {
                event.setNewScreen(new SystemReceivingLevelScreen((BooleanSupplier) read(ReceivingLevelScreen.class, s, "levelReceived")));
            } else if (s.getClass() == GenericMessageScreen.class) {
                event.setNewScreen(new SystemMessageScreen(s.getTitle()));
            }
        } catch (ReflectiveOperationException | RuntimeException ex) {
            ProjectZero.LOGGER.warn("Menus: showing the vanilla {} instead of ours", s.getClass().getSimpleName(), ex);
        }
    }

    private static Object read(Class<?> type, Object from, String name) throws ReflectiveOperationException {
        Field f = type.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(from);
    }

    @SubscribeEvent
    public static void onBackground(ScreenEvent.BackgroundRendered event) {
        if (Minecraft.getInstance().level != null || !enabled()) return;
        event.getGuiGraphics().flush();
        MenuBackdrop.framed(event.getGuiGraphics(), event.getScreen().width, event.getScreen().height);
    }

    @SubscribeEvent
    public static void onFrameStart(TickEvent.RenderTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (!enabled()) return;
        if (mc.getOverlay() != null) SystemLoadingOverlay.takeOver(mc);
        // At start-up the vanilla title opens a moment before Forge starts sending events, so onOpening misses it.
        if (mc.screen != null && mc.screen.getClass() == TitleScreen.class && !mc.isDemo()) mc.setScreen(new SystemTitleScreen());
    }

    /** The first loading screen: Forge's game events do not run yet, so it is swapped from the task queue. */
    @Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Startup {
        private Startup() {}

        @SubscribeEvent
        public static void onReloadListeners(RegisterClientReloadListenersEvent event) {
            Minecraft mc = Minecraft.getInstance();
            mc.tell(() -> {
                if (!enabled()) return;
                SystemLoadingOverlay.takeOver(mc);
                // Forge's own window comes up seconds before any mod runs; this vanilla option makes it black instead of red.
                if (!mc.options.darkMojangStudiosBackground().get()) {
                    mc.options.darkMojangStudiosBackground().set(true);
                    mc.options.save();
                }
            });
        }
    }
}
