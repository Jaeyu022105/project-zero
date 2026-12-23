package com.projectzero.client.menu;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * A System window that hangs in the air instead of filling the screen (owner, 2026-12-23: "stays in a positional
 * part where we can look away from but we can look at to interact"). Calling it puts it in front of you. It moves
 * with you but does not turn with you, so you can look away, walk and fight, then look back and click it: the
 * crosshair is the cursor. It draws over blocks, only for you.
 *
 * <p>It hosts an ordinary {@link Screen}: the screen is laid out on a virtual display just larger than its window,
 * drawn to a picture, and gets clicks and scrolls at the spot the crosshair hits. A hosted screen must skip its
 * background while {@link #painting()} is true.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class FloatingPanel {
    private FloatingPanel() {}

    /** Blocks from your eye to the window, and how much of the view's height it fills whatever the field of view is. */
    private static final float DISTANCE = 2.2F, SHARE = .62F;
    /** Room round the window for its glow and tooltips, in pixels. */
    private static final int MARGIN = 26;
    private static final float OPEN_SECONDS = .7F, CLOSE_SECONDS = .4F;

    private static Screen hosted;
    private static int windowW, windowH;
    private static float yaw, pitch;
    private static long openedAt, closedAt;
    private static boolean painting, swallowRelease, attached;
    private static int pressed;
    private static RenderTarget picture;
    /** Where the crosshair meets the virtual display; aimed is false when it points elsewhere. */
    private static float cursorX, cursorY;
    private static boolean aimed;
    private static float presence = 1F;
    private static long lastFrame;
    private static Matrix4f view, projection;
    private static PanelFx.Pose pose;

    /** True while a hosted screen draws into the floating picture. */
    public static boolean painting() {
        return painting;
    }

    public static boolean isOpen() {
        return hosted != null && closedAt == 0L;
    }

    /** True while the crosshair is on the window. */
    public static boolean isLookedAt() {
        return aimed;
    }

    /**
     * Calls the System: opens {@code screen} in front of the player, brings it back in front when it is open but
     * out of view, or sends it away when the player is looking at it. False if floating windows are off.
     */
    public static boolean call(Class<? extends Screen> type, java.util.function.Supplier<Screen> screen, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (!available(mc)) return false;
        if (isOpen() && hosted.getClass() == type) {
            if (aimed) dismiss();
            else place(mc);
            return true;
        }
        host(mc, screen.get(), w, h);
        return true;
    }

    private static boolean available(Minecraft mc) {
        return ClientConfig.FLOATING_PANELS.get() && PanelFx.ready() && mc.player != null;
    }

    /**
     * Shows {@code screen} as a floating window, in place of the one that is open, or as a normal screen when
     * floating windows are off. For windows opened by a click or by the server; keys use {@link #call}.
     */
    public static void show(Screen screen, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (!available(mc)) {
            mc.setScreen(screen);
            return;
        }
        if (mc.screen != null) mc.setScreen(null);
        host(mc, screen, w, h);
    }

    /** A window opened from the one being looked at takes its place in the air instead of jumping to the crosshair. */
    private static void host(Minecraft mc, Screen screen, int w, int h) {
        boolean stay = isOpen() && aimed;
        float oldYaw = yaw, oldPitch = pitch;
        if (hosted != null) hosted.removed();
        hosted = screen;
        windowW = w;
        windowH = h;
        hosted.init(mc, w + 2 * MARGIN, h + 2 * MARGIN);
        place(mc);
        if (stay) {
            yaw = oldYaw;
            pitch = oldPitch;
        }
        aimed = false;
    }

    /** True if {@code screen} is the floating window. */
    public static boolean hosts(Screen screen) {
        return screen != null && hosted == screen;
    }

    /** For a hosted screen's {@code onClose}: sends the window away. False if it is a normal screen. */
    public static boolean close(Screen screen) {
        if (!hosts(screen)) return false;
        dismiss();
        return true;
    }

    /** Forge 52 has no event before the HUD, so the window goes in as the HUD's first layer. */
    @SuppressWarnings("unchecked")
    private static void attach(Minecraft mc) {
        if (attached) return;
        attached = true;
        try {
            for (Field f : Gui.class.getDeclaredFields()) {
                if (f.getType() != LayeredDraw.class) continue;
                f.setAccessible(true);
                Field layers = LayeredDraw.class.getDeclaredField("layers");
                layers.setAccessible(true);
                ((List<LayeredDraw.Layer>) layers.get(f.get(mc.gui))).add(0, FloatingPanel::draw);
                return;
            }
        } catch (ReflectiveOperationException | RuntimeException ex) {
            ProjectZero.LOGGER.warn("Floating window: could not attach to the HUD", ex);
        }
    }

    private static void place(Minecraft mc) {
        attach(mc);
        yaw = mc.player.getViewYRot(1F);
        pitch = Mth.clamp(mc.player.getViewXRot(1F), -35F, 25F);
        openedAt = net.minecraft.Util.getMillis();
        closedAt = 0L;
        presence = 1F;
    }

    public static void dismiss() {
        if (hosted == null || closedAt != 0L) return;
        closedAt = net.minecraft.Util.getMillis();
        aimed = false;
    }

    private static void drop() {
        if (hosted != null) hosted.removed();
        hosted = null;
        closedAt = 0L;
        aimed = false;
    }

    private static int displayW() { return windowW + 2 * MARGIN; }

    private static int displayH() { return windowH + 2 * MARGIN; }

    // ---------------------------------------------------------------- drawing

    /** The hosted screen is drawn before the world, so its own 3D parts cannot disturb the world's state. */
    @SubscribeEvent
    public static void onFrameStart(TickEvent.RenderTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (hosted == null) return;
        if (mc.level == null || mc.player == null || !mc.player.isAlive()) {
            drop();
            return;
        }
        if (closedAt != 0L) {
            if (net.minecraft.Util.getMillis() - closedAt > CLOSE_SECONDS * 1000F) drop();
            return; // keep the last picture while it folds away
        }
        int k = Mth.clamp(Math.round(mc.getWindow().getHeight() / 270F), 2, 6);
        picture = PanelFx.target(picture, displayW() * k, displayH() * k, true);
        picture.clear(Minecraft.ON_OSX);
        picture.bindWrite(true);
        Matrix4f flat = new Matrix4f().setOrtho(0F, displayW(), displayH(), 0F, -11000F, 11000F);
        PanelFx.use(flat);
        RenderSystem.setProjectionMatrix(flat, VertexSorting.ORTHOGRAPHIC_Z);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(org.lwjgl.opengl.GL11.GL_LEQUAL);
        com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
        if (swallowRelease && aimed) hosted.mouseDragged(cursorX, cursorY, pressed, 0D, 0D); // turning the head drags
        painting = true;
        try {
            Display g = new Display(mc, k);
            hosted.render(g, aimed ? (int) cursorX : -999, aimed ? (int) cursorY : -999, mc.getTimer().getRealtimeDeltaTicks());
            if (aimed) {
                g.drawCenteredString(mc.font, Component.translatable("screen.projectzero.floating.close"), displayW() / 2, displayH() - 15, 0xFF8FB8C8);
                g.pose().translate(0F, 0F, 900F);
                int x = (int) cursorX, y = (int) cursorY;
                g.fill(x - 2, y - 2, x + 3, y + 3, 0x503FD0FF);
                g.fill(x - 1, y - 1, x + 2, y + 2, 0xFFFFFFFF);
            }
            g.flush();
        } finally {
            painting = false;
            RenderSystem.disableScissor();
            PanelFx.end3d();
            mc.getMainRenderTarget().bindWrite(true);
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (hosted == null || picture == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        Vec3 eye = mc.player.getEyePosition(partial), cam = event.getCamera().getPosition();
        Vec3 dir = Vec3.directionFromRotation(pitch, yaw);
        Vec3 at = eye.add(dir.scale(DISTANCE)).subtract(cam);

        long now = net.minecraft.Util.getMillis();
        float dt = Math.min(.1F, (now - lastFrame) / 1000F);
        lastFrame = now;
        PanelFx.Pose p = new PanelFx.Pose();
        p.w = windowW;
        p.h = windowH;
        p.time = PanelFx.seconds();
        boolean calm = !ClientConfig.PANEL_ANIMATIONS.get();
        p.open = calm ? 1F : Math.min(1F, (now - openedAt) / 1000F / OPEN_SECONDS);
        p.close = closedAt == 0L ? 0F : Math.min(1F, Math.max(.001F, (now - closedAt) / 1000F / CLOSE_SECONDS));
        if (calm && closedAt != 0L) return;

        // Never wider than most of the view either, on narrow displays.
        float tall = 2F * DISTANCE / event.getProjectionMatrix().m11(), wide = 2F * DISTANCE / event.getProjectionMatrix().m00();
        float pixel = Math.min(SHARE * tall / windowH, .8F * wide / windowW);
        // Window pixels (y down, z toward the player) to camera space.
        Matrix4f m = new Matrix4f().rotation(event.getCamera().rotation().conjugate(new org.joml.Quaternionf())).translate((float) at.x, (float) at.y, (float) at.z)
                .rotateY((float) Math.toRadians(180F - yaw)).rotateX((float) Math.toRadians(-pitch))
                .translate(0F, Ease.sin(p.time * 1.1F) * .008F, 0F)
                .scale(pixel, -pixel, pixel);
        aim(m, p);
        presence += ((aimed || p.open < 1F ? 1F : .62F) - presence) * Math.min(1F, dt * 7F);

        view = m;
        projection = new Matrix4f(event.getProjectionMatrix());
        pose = p;
    }

    /** Drawn after the hand and before the HUD, so neither the held item nor the hotbar gets lost in it. */
    private static void draw(GuiGraphics g, net.minecraft.client.DeltaTracker delta) {
        if (view == null) return;
        g.flush();
        Matrix4f m = view;
        PanelFx.Pose p = pose;
        view = null;
        PanelFx.use(projection);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        BufferBuilder b = PanelFx.quads();
        float sx = p.scaleX(), sy = p.scaleY();
        PanelFx.quad(b, m, -windowW / 2F * sx, -windowH / 2F * sy, windowW / 2F * sx, windowH / 2F * sy, -12F,
                PanelFx.argb(.2F * presence * (1F - p.close), 0x1A6C96));
        PanelFx.draw(b);
        PanelFx.picture(picture.getColorTextureId(), 0F, 0F, 1F, 1F, p, m, -displayW() / 2F, -displayH() / 2F, displayW(), displayH(), 0F, presence, 0F);
        PanelFx.lights(p, m);
        PanelFx.end3d();
    }

    /** Follows the middle of the view to the window. */
    private static void aim(Matrix4f m, PanelFx.Pose p) {
        aimed = false;
        if (closedAt != 0L || p.open < .5F || Minecraft.getInstance().screen != null) return;
        Matrix4f inv = new Matrix4f(m).invert();
        Vector3f from = inv.transformPosition(new Vector3f(0F, 0F, 0F)), to = inv.transformPosition(new Vector3f(0F, 0F, -1F));
        if (from.z <= 0F || to.z >= from.z) return; // behind it, or facing away
        Vector3f hit = new Vector3f(from).lerp(to, from.z / (from.z - to.z));
        if (Math.abs(hit.x) > windowW / 2F + 3F || Math.abs(hit.y) > windowH / 2F + 3F) return;
        cursorX = hit.x + displayW() / 2F;
        cursorY = hit.y + displayH() / 2F;
        aimed = true;
    }

    // ---------------------------------------------------------------- input

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMouse(InputEvent.MouseButton.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getAction() == GLFW.GLFW_RELEASE && swallowRelease) {
            swallowRelease = false;
            // let go beside the window counts as outside it, wherever it was last looked at
            if (hosted != null) hosted.mouseReleased(aimed ? cursorX : -999D, aimed ? cursorY : -999D, event.getButton());
            event.setCanceled(true);
            return;
        }
        if (!aimed || mc.screen != null || mc.getOverlay() != null || event.getAction() != GLFW.GLFW_PRESS || event.getButton() > 1) return;
        swallowRelease = true;
        pressed = event.getButton();
        event.setCanceled(true);
        hosted.mouseClicked(cursorX, cursorY, event.getButton());
        if (mc.screen != null) {
            swallowRelease = false;
            dismiss(); // the click opened another window
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        if (!aimed || Minecraft.getInstance().screen != null) return;
        if (hosted.mouseScrolled(cursorX, cursorY, event.getDeltaX(), event.getDeltaY())) event.setCanceled(true);
    }

    /** Escape while looking at the window sends the window away instead of pausing the game. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPause(ScreenEvent.Opening event) {
        Minecraft mc = Minecraft.getInstance();
        if (!(event.getNewScreen() instanceof PauseScreen) || !aimed || mc.screen != null || !mc.isWindowActive()) return;
        event.setCanceled(true);
        dismiss();
        mc.tell(() -> mc.getSoundManager().resume()); // vanilla has paused the sounds for the menu by now
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent.Post event) {
        if (isOpen() && !Minecraft.getInstance().isPaused()) hosted.tick();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        drop();
    }

    /** GUI drawing on the virtual display: its own size and its own scissor (the vanilla one is tied to the game window). */
    private static final class Display extends GuiGraphics {
        private final int k;
        private final Deque<int[]> clips = new ArrayDeque<>();

        Display(Minecraft mc, int k) {
            super(mc, mc.renderBuffers().bufferSource());
            this.k = k;
        }

        @Override
        public int guiWidth() { return displayW(); }

        @Override
        public int guiHeight() { return displayH(); }

        @Override
        public void enableScissor(int x0, int y0, int x1, int y1) {
            int[] top = clips.peek();
            if (top != null) {
                x0 = Math.max(x0, top[0]);
                y0 = Math.max(y0, top[1]);
                x1 = Math.min(x1, top[2]);
                y1 = Math.min(y1, top[3]);
            }
            clips.push(new int[]{x0, y0, Math.max(x0, x1), Math.max(y0, y1)});
            apply();
        }

        @Override
        public void disableScissor() {
            clips.pop();
            apply();
        }

        private void apply() {
            flush();
            int[] c = clips.peek();
            if (c == null) RenderSystem.disableScissor();
            else RenderSystem.enableScissor(c[0] * k, (displayH() - c[3]) * k, (c[2] - c[0]) * k, (c[3] - c[1]) * k);
        }
    }
}
