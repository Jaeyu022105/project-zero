package com.projectzero.client.menu;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.projectzero.ProjectZero;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ReloadInstance;
import org.joml.Matrix4f;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.Optional;
import java.util.function.Consumer;

import static com.projectzero.client.menu.Ease.*;

/**
 * The game's loading screen: a gate whose rim lights up as resources load, then opens over the title. It takes
 * the place of the vanilla/Forge overlay on its first frame and finishes the reload exactly as that one would.
 * Fonts and textures are not loaded yet here, so the logo comes straight from the mod file and the rest is shapes.
 */
final class SystemLoadingOverlay extends LoadingOverlay {
    private static final ResourceLocation LOGO = ProjectZero.id("dynamic/menu_logo");
    private static final float LEAVE = .9F;
    private static boolean logoReady, broken;

    private final Minecraft mc;
    private final ReloadInstance reload;
    private final Consumer<Optional<Throwable>> finish;
    private final Runnable closeOld;
    private final boolean overGame;
    private final long start = Util.getMillis();
    private float shown;
    private long done = -1L;

    private SystemLoadingOverlay(Minecraft mc, ReloadInstance reload, Consumer<Optional<Throwable>> finish, boolean fadeIn, Runnable closeOld) {
        super(mc, reload, finish, fadeIn);
        this.mc = mc;
        this.reload = reload;
        this.finish = finish;
        this.overGame = fadeIn;
        this.closeOld = closeOld;
    }

    /** Takes over from the overlay that is up, if it is one we know. */
    static void takeOver(Minecraft mc) {
        if (broken || !(mc.getOverlay() instanceof LoadingOverlay old) || old instanceof SystemLoadingOverlay) return;
        boolean forge = old.getClass().getName().equals("net.minecraftforge.client.loading.ForgeLoadingOverlay");
        if (!forge && old.getClass() != LoadingOverlay.class) return;
        try {
            loadLogo(mc);
            ReloadInstance reload = (ReloadInstance) read(LoadingOverlay.class, old, "reload");
            @SuppressWarnings("unchecked")
            Consumer<Optional<Throwable>> finish = (Consumer<Optional<Throwable>>) read(LoadingOverlay.class, old, "onFinish");
            boolean fadeIn = (boolean) read(LoadingOverlay.class, old, "fadeIn");
            Runnable close = () -> {};
            if (forge) {
                Object window = read(old.getClass(), old, "displayWindow"), bar = read(old.getClass(), old, "progress");
                var closeWindow = window.getClass().getMethod("close");
                var complete = bar.getClass().getMethod("complete");
                close = () -> {
                    try {
                        complete.invoke(bar);
                        closeWindow.invoke(window);
                    } catch (ReflectiveOperationException ex) {
                        ProjectZero.LOGGER.warn("Loading screen: could not close Forge's early window", ex);
                    }
                };
            }
            mc.setOverlay(new SystemLoadingOverlay(mc, reload, finish, fadeIn, close));
        } catch (ReflectiveOperationException | IOException | RuntimeException ex) {
            broken = true;
            ProjectZero.LOGGER.warn("Loading screen: keeping the standard one", ex);
        }
    }

    private static Object read(Class<?> type, Object from, String name) throws ReflectiveOperationException {
        Field f = type.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(from);
    }

    private static void loadLogo(Minecraft mc) throws IOException {
        if (logoReady) return;
        try (InputStream in = SystemLoadingOverlay.class.getResourceAsStream("/assets/projectzero/textures/gui/menu/logo.png")) {
            if (in == null) throw new IOException("logo.png is missing");
            DynamicTexture tex = new DynamicTexture(NativeImage.read(in));
            tex.setFilter(true, false);
            mc.getTextureManager().register(LOGO, tex);
        }
        logoReady = true;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        int w = g.guiWidth(), h = g.guiHeight();
        long now = Util.getMillis();
        float t = (now - start) / 1000F, leave = done < 0L ? 0F : (now - done) / 1000F / LEAVE;
        shown = Math.max(shown, shown + (reload.getActualProgress() - shown) * .08F);
        if (done >= 0L) shown = Math.min(1F, shown + .04F);
        float in = overGame ? Math.min(1F, t / .4F) : 1F, stay = in * (1F - smooth(seg(leave, .35F, 1F)));
        if ((leave > 0F || in < 1F) && mc.screen != null) {
            mc.screen.render(g, 0, 0, partial);
            g.flush();
            RenderSystem.clear(256, Minecraft.ON_OSX);
        }
        g.fill(RenderType.guiOverlay(), 0, 0, w, h, PanelFx.argb(stay, 0x050912));
        g.flush();

        float grow = 1F + 2.5F * leave * leave, r = h * .19F * grow, cx = w / 2F, cy = h * .4F;
        Matrix4f m = g.pose().last().pose();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        BufferBuilder b = PanelFx.quads();
        float breath = .8F + .2F * sin(t * 2.4F);
        MenuScene.ring(b, m, cx, cy, 0F, r, PanelFx.argb(stay, 0x02030A), PanelFx.argb(stay, 0x070B1C));
        MenuScene.ring(b, m, cx, cy, r * .985F, r * 1.02F, PanelFx.argb(stay * .5F, 0x1F5A78), PanelFx.argb(stay * .5F, 0x1F5A78));
        int n = 120, lit = Math.round(shown * n);
        for (int i = 0; i < lit; i++) {
            float a0 = i * 6.2831855F / n - 1.5707964F, a1 = a0 + 6.2831855F / n + .002F;
            float tip = 1F - seg(lit - i, 0F, 10F);
            int core = PanelFx.argb(stay, PanelFx.mixRgb(0xBFEFFF, 0xFFFFFF, tip)), near = PanelFx.argb(stay * .42F * breath, 0x4CA8FF), far = PanelFx.argb(0F, 0x4CA8FF);
            wedge(b, m, cx, cy, a0, a1, r * .97F, r * 1.03F, core, core);
            wedge(b, m, cx, cy, a0, a1, r * 1.03F, r * (1.34F + tip * .2F), near, far);
            wedge(b, m, cx, cy, a0, a1, r * .80F, r * .97F, far, near);
        }
        for (int i = 0; i < 34; i++) {
            float p = (t * (.25F + rnd(i) * .3F) + rnd(i + 70)) % 1F, a = rnd(i + 20) * 6.28F + p * 1.6F, d = mix(r * (1.8F + rnd(i + 5)), r * .3F, p * p);
            float s = mix(.6F, 1.8F, rnd(i + 9)) * h / 360F, x = cx + cos(a) * d, y = cy + sin(a) * d;
            PanelFx.quad(b, m, x, y, x + s, y + s, 0F, PanelFx.argb(sin(p * 3.14F) * .7F * stay, 0x78BEFF));
        }
        float bw = h * .28F, by = h * .9F;
        PanelFx.quad(b, m, cx - bw, by, cx + bw, by + 1F, 0F, PanelFx.argb(stay, 0x1A2A3A));
        PanelFx.quad(b, m, cx - bw, by, cx - bw + 2F * bw * shown, by + 1F, 0F, PanelFx.argb(stay, 0x3FD0FF));
        PanelFx.draw(b);

        float lw = h * .46F, lh = lw * 396F / 795F;
        g.pose().pushPose();
        g.pose().translate(cx - lw * .5F, h * .64F, 0F);
        g.pose().scale(lw / 256F, lh / 256F, 1F);
        RenderSystem.enableBlend();
        g.setColor(1F, 1F, 1F, stay * Math.min(1F, t * 2F + (overGame ? 0F : .3F)));
        g.blit(LOGO, 0, 0, 0, 0F, 0F, 256, 256, 256, 256);
        g.setColor(1F, 1F, 1F, 1F);
        g.pose().popPose();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();

        if (leave >= 1F) mc.setOverlay(null);
        if (done < 0L && reload.isDone() && (!overGame || t > .6F)) {
            done = Util.getMillis();
            closeOld.run();
            try {
                reload.checkExceptions();
                finish.accept(Optional.empty());
            } catch (Throwable ex) {
                finish.accept(Optional.of(ex));
            }
            if (mc.screen != null) mc.screen.init(mc, w, h);
        }
    }

    private static void wedge(BufferBuilder b, Matrix4f m, float cx, float cy, float a0, float a1, float r0, float r1, int in, int out) {
        b.addVertex(m, cx + cos(a0) * r0, cy + sin(a0) * r0, 0F).setColor(in);
        b.addVertex(m, cx + cos(a0) * r1, cy + sin(a0) * r1, 0F).setColor(out);
        b.addVertex(m, cx + cos(a1) * r1, cy + sin(a1) * r1, 0F).setColor(out);
        b.addVertex(m, cx + cos(a1) * r0, cy + sin(a1) * r0, 0F).setColor(in);
    }
}
