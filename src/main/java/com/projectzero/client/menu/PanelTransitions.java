package com.projectzero.client.menu;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Opens and closes every System window with {@link PanelFx}, without the screens knowing. A screen draws as
 * usual; while its entrance runs, what it drew inside its window is lifted off the frame and drawn again as
 * a panel that unfolds. When a screen goes away, its last frame plays the exit on top of what comes next.
 * The window is whatever the screen drew with {@link com.projectzero.client.SystemUi#window}.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class PanelTransitions {
    private PanelTransitions() {}

    private static final float OPEN_SECONDS = .55F, CLOSE_SECONDS = .34F;

    private static RenderTarget behind, front, leaving;
    private static Screen shown;
    private static long openedAt;
    private static boolean collecting;
    private static boolean capturing;
    /** x0, y0, x1, y1 of the window drawn this frame, GUI pixels; null when there is none. */
    private static float[] rect, lastRect;
    private static float[] leavingRect;
    private static long leftAt;

    /** A System window was drawn; called by the drawing kit. */
    public static void note(GuiGraphics g, float x, float y, float w, float h) {
        if (!collecting) return;
        Vector3f a = g.pose().last().pose().transformPosition(x, y, 0F, new Vector3f());
        Vector3f b = g.pose().last().pose().transformPosition(x + w, y + h, 0F, new Vector3f());
        if (rect == null) {
            rect = new float[]{a.x, a.y, b.x, b.y};
        } else {
            rect[0] = Math.min(rect[0], a.x);
            rect[1] = Math.min(rect[1], a.y);
            rect[2] = Math.max(rect[2], b.x);
            rect[3] = Math.max(rect[3], b.y);
        }
    }

    private static boolean enabled() {
        return PanelFx.ready() && ClientConfig.PANEL_ANIMATIONS.get();
    }

    /** Screens that run their own window animation. */
    private static boolean handlesItself(Screen s) {
        return s instanceof SystemTitleScreen;
    }

    private static float openProgress() {
        return (net.minecraft.Util.getMillis() - openedAt) / 1000F / OPEN_SECONDS;
    }

    @SubscribeEvent
    public static void onClosing(ScreenEvent.Closing event) {
        Screen s = event.getScreen();
        if (s != shown || lastRect == null || handlesItself(s) || !enabled()) return;
        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.getMainRenderTarget();
        leaving = PanelFx.target(leaving, main.width, main.height, false);
        PanelFx.copy(main, leaving);
        leavingRect = lastRect;
        leftAt = net.minecraft.Util.getMillis();
        // The same screen opening again (a refresh from the server) must not blink; see onPre.
        lastRect = null;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPre(ScreenEvent.Render.Pre event) {
        Screen s = event.getScreen();
        Minecraft mc = Minecraft.getInstance();
        if (s != mc.screen) return;
        if (s != shown) {
            boolean refresh = shown != null && shown.getClass() == s.getClass() && net.minecraft.Util.getMillis() - leftAt < 400L;
            if (refresh) leavingRect = null;
            openedAt = refresh ? 0L : net.minecraft.Util.getMillis() + (leavingRect != null ? 120L : 0L);
            shown = s;
            if (s instanceof SystemMessageScreen) {
                // The game freezes behind these waits, so nothing may be caught half way through a move.
                openedAt = 0L;
                leavingRect = null;
            }
        }
        rect = null;
        collecting = true;
        capturing = enabled() && !handlesItself(s) && openProgress() < 1F;
        if (!capturing) return;
        event.getGuiGraphics().flush();
        if (mc.level == null) MenuBackdrop.draw(event.getGuiGraphics(), s.width, s.height);
        event.getGuiGraphics().flush();
        RenderTarget main = mc.getMainRenderTarget();
        behind = PanelFx.target(behind, main.width, main.height, false);
        PanelFx.copy(main, behind);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPost(ScreenEvent.Render.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getScreen() != mc.screen || !collecting) return;
        collecting = false;
        lastRect = rect;
        if (!capturing || rect == null) return;
        event.getGuiGraphics().flush();
        RenderTarget main = mc.getMainRenderTarget();
        front = PanelFx.target(front, main.width, main.height, false);
        PanelFx.copy(main, front);
        PanelFx.copy(behind, main);
        PanelFx.Pose p = pose(rect);
        p.open = Math.max(0F, openProgress());
        if (p.open > 0F) show(front, rect, p, event.getScreen().width, event.getScreen().height);
        RenderSystem.clear(256, Minecraft.ON_OSX);
    }

    @SubscribeEvent
    public static void onFrameEnd(TickEvent.RenderTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null) {
            shown = null;
            lastRect = null;
        }
        if (leavingRect == null) return;
        float k = (net.minecraft.Util.getMillis() - leftAt) / 1000F / CLOSE_SECONDS;
        RenderTarget main = mc.getMainRenderTarget();
        if (k >= 1F || leaving == null || leaving.width != main.width || leaving.height != main.height) {
            leavingRect = null;
            return;
        }
        main.bindWrite(true);
        PanelFx.Pose p = pose(leavingRect);
        p.close = Math.max(.001F, k);
        show(leaving, leavingRect, p, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
    }

    private static PanelFx.Pose pose(float[] r) {
        PanelFx.Pose p = new PanelFx.Pose();
        p.cx = (r[0] + r[2]) / 2F;
        p.cy = (r[1] + r[3]) / 2F;
        p.w = r[2] - r[0];
        p.h = r[3] - r[1];
        p.time = PanelFx.seconds();
        p.solid = true;
        return p;
    }

    private static void show(RenderTarget from, float[] r, PanelFx.Pose p, int w, int h) {
        PanelFx.begin3d(w, h);
        Matrix4f m = p.matrix();
        PanelFx.picture(from.getColorTextureId(), r[0] / w, 1F - r[3] / h, r[2] / w, 1F - r[1] / h, p, m,
                -p.w / 2F, -p.h / 2F, p.w, p.h, 0F, 1F, 0F);
        PanelFx.lights(p, m);
        PanelFx.end3d();
    }
}
