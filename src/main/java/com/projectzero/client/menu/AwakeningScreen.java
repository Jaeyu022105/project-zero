package com.projectzero.client.menu;

import com.mojang.blaze3d.platform.NativeImage;
import com.projectzero.ProjectZero;
import com.projectzero.client.SystemUi;
import com.projectzero.client.hud.HudShapes;
import com.projectzero.continent.ContinentRules;
import com.projectzero.network.ChooseStartPacket;
import com.projectzero.network.ModNetwork;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.function.IntConsumer;

/**
 * Where a new player awakens (DESIGN-DOCUMENT §20, §16k): a starry void in which the System speaks a few lines, a turning
 * globe with the four continents and a card about the chosen one. Opens before the settings of a new world, and on a
 * server for every new player it asks. The pictures come from tools/textures/awakening.py.
 */
public final class AwakeningScreen extends Screen {
    private static final ResourceLocation MAP = ProjectZero.id("textures/gui/awakening/globe.png"), BALL = ProjectZero.id("dynamic/awakening_globe");
    /** Pixels across the globe: few enough to stay visible as pixels. */
    private static final int N = 112, CONTINENTS = ContinentRules.values().length;
    private static final int LETTER_MS = 26, LINE_MS = 420, REGISTER_MS = 2300;
    private static final String[] LINES = {"detected", "registering", "choose"};

    private final IntConsumer done;
    private final @Nullable Runnable back;
    /** What needs this screen's size and Minecraft too, or null. */
    private final @Nullable Screen engine;
    private final long opened = Util.getMillis();
    private final int[] lineStart = new int[LINES.length + 1];
    private int picked, spoken = -1;
    private boolean skipped;
    private long registered;
    private float turn = -0.9F, light;
    private long lastFrame = opened;

    private int gx, gy, radius, cardX, cardY, cardW, cardH;

    private AwakeningScreen(int picked, boolean intro, @Nullable Screen engine, IntConsumer done, @Nullable Runnable back) {
        super(Component.translatable("screen.projectzero.awakening.title"));
        this.picked = Mth.clamp(picked, 1, CONTINENTS);
        this.skipped = !intro;
        this.engine = engine;
        this.done = done;
        this.back = back;
        int at = 500;
        for (int i = 0; i < LINES.length; i++) {
            lineStart[i] = at;
            at += line(i).length() * LETTER_MS + LINE_MS;
        }
        lineStart[LINES.length] = at;
    }

    /** In front of the settings of a new world. */
    static AwakeningScreen beforeWorld(int picked, boolean intro, Screen engine, IntConsumer done, Runnable back) {
        return new AwakeningScreen(picked, intro, engine, done, back);
    }

    /** The server asks this new player. */
    public static void openInWorld() {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new AwakeningScreen(1, true, null, n -> {
            ModNetwork.sendToServer(new ChooseStartPacket(n));
            mc.setScreen(null);
        }, null));
    }

    private static String line(int i) {
        return Component.translatable("screen.projectzero.awakening.line." + LINES[i]).getString();
    }

    private long age() { return Util.getMillis() - opened; }

    private boolean choosing() { return registered == 0 && (skipped || age() > lineStart[LINES.length]); }

    // ---------------------------------------------------------------- layout

    @Override
    protected void init() {
        if (engine != null) engine.init(minecraft, width, height);
        int foot = 52;
        cardW = Mth.clamp(width * 42 / 100, 150, 250);
        cardH = Math.min(286, height - 24);
        cardX = width - cardW - Math.max(10, (width - cardW) / 24);
        cardY = (height - cardH) / 2;
        int room = cardX - 16;
        radius = Math.max(40, Math.min(room / 2 - 18, (height - foot - 66) / 2));
        gx = 8 + room / 2;
        gy = 30 + (height - foot - 34) / 2;

        int bw = Math.min(118, (room - 6) / 2), bh = 18, bx = gx - bw - 2, by = height - foot + 2;
        for (int i = 0; i < CONTINENTS; i++) {
            int n = i + 1;
            addRenderableWidget(new Chooser(bx + i % 2 * (bw + 4), by + i / 2 * (bh + 4), bw, bh, ContinentRules.byNumber(n).theme(), SysButton.Look.CHOICE,
                    () -> picked == n, () -> pick(n)));
        }
        int in = cardX + 14, full = cardW - 28, y = cardY + cardH - 32;
        int main = back == null ? full : full * 2 / 3 - 3;
        addRenderableWidget(new Chooser(in, y, main, 20, Component.translatable("screen.projectzero.awakening.confirm"), SysButton.Look.PLAIN, () -> false, this::register));
        if (back != null) {
            addRenderableWidget(new Chooser(in + main + 6, y, full - main - 6, 20, Component.translatable("gui.back"), SysButton.Look.PLAIN, () -> false, back));
        }
    }

    /** Shows and works only while there is something to choose. */
    private final class Chooser extends SysButton {
        Chooser(int x, int y, int w, int h, Component text, Look look, java.util.function.BooleanSupplier on, Runnable press) {
            super(x, y, w, h, text, look, on, AwakeningScreen.this::choosing, press);
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            if (choosing()) super.renderWidget(g, mx, my, partial);
        }
    }

    private void pick(int n) {
        if (n == picked) return;
        picked = n;
        sound(SoundEvents.AMETHYST_CLUSTER_STEP, 1.2F);
    }

    private void register() {
        if (!choosing()) return;
        registered = Util.getMillis();
        sound(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8F);
    }

    private void sound(SoundEvent e, float pitch) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(e, pitch, 0.6F));
    }

    // ---------------------------------------------------------------- the globe

    private static @Nullable NativeImage sheet;
    private static @Nullable DynamicTexture ball;

    /** Reads the unrolled map once; without it there is only a blue ball. */
    private static void load(Minecraft mc) {
        if (ball == null) {
            ball = new DynamicTexture(N, N, true);
            mc.getTextureManager().register(BALL, ball);
        }
        if (sheet != null) return;
        try (InputStream in = mc.getResourceManager().open(MAP)) {
            sheet = NativeImage.read(in);
        } catch (IOException ex) {
            ProjectZero.LOGGER.warn("Awakening: no globe picture", ex);
            sheet = new NativeImage(256, 128, true);
            sheet.fillRect(0, 0, 256, 128, 0xFF603818);
        }
    }

    private static boolean land(int abgr) {
        int r = abgr & 0xFF, g = abgr >> 8 & 0xFF, b = abgr >> 16 & 0xFF;
        return b <= r + 30 || b <= g;
    }

    private static final float TILT = 0.30F;

    /** Where on the sheet the globe's pixel lies, or -1 beside the globe: column in the high bits, row in the low ones. */
    private int texel(double x, double y) {
        double rr = x * x + y * y;
        if (rr >= 1) return -1;
        double z = Math.sqrt(1 - rr);
        double up = -y * Math.cos(TILT) + z * Math.sin(TILT), front = z * Math.cos(TILT) + y * Math.sin(TILT);
        double lon = Math.atan2(x, front) / Mth.TWO_PI + turn;
        int u = (int) ((lon - Math.floor(lon)) * sheet.getWidth()) % sheet.getWidth();
        int v = Mth.clamp((int) ((0.5 - Math.asin(Mth.clamp(up, -1, 1)) / Math.PI) * sheet.getHeight()), 0, sheet.getHeight() - 1);
        return u << 16 | v;
    }

    private void paint() {
        load(minecraft);
        NativeImage out = ball.getPixels();
        int quarter = sheet.getWidth() / CONTINENTS;
        float pulse = 0.5F + 0.5F * Ease.sin(PanelFx.seconds() * 2.4F);
        for (int j = 0; j < N; j++) {
            for (int i = 0; i < N; i++) {
                double x = (i + 0.5) / N * 2 - 1, y = (j + 0.5) / N * 2 - 1;
                int at = texel(x, y);
                if (at < 0) {
                    out.setPixelRGBA(i, j, 0);
                    continue;
                }
                int u = at >> 16, v = at & 0xFFFF, c = sheet.getPixelRGBA(u, v);
                double z = Math.sqrt(1 - x * x - y * y);
                double lit = Mth.clamp(-0.55 * x - 0.45 * y + 0.72 * z, 0, 1);
                lit = 0.24 + 0.86 * Math.floor(lit * 9) / 9;
                float r = c & 0xFF, g = c >> 8 & 0xFF, b = c >> 16 & 0xFF;
                boolean land = land(c), mine = u / quarter == picked - 1;
                if (!land && (u % 16 == 0 || v % 16 == 0)) { r += 8; g += 26; b += 34; }
                if (mine && land && light > 0) {
                    boolean coast = !land(sheet.getPixelRGBA((u + 1) % sheet.getWidth(), v)) || !land(sheet.getPixelRGBA((u + sheet.getWidth() - 1) % sheet.getWidth(), v))
                            || !land(sheet.getPixelRGBA(u, Math.min(v + 1, sheet.getHeight() - 1))) || !land(sheet.getPixelRGBA(u, Math.max(v - 1, 0)));
                    float k = light * (coast ? 0.55F + 0.4F * pulse : 0.10F);
                    r = Ease.mix(r, 130, k);
                    g = Ease.mix(g, 240, k);
                    b = Ease.mix(b, 255, k);
                    lit = Math.max(lit, 0.55 + 0.45 * k);
                }
                float rim = (float) Math.pow(1 - z, 3) * 0.75F;
                out.setPixelRGBA(i, j, 0xFF000000 | channel(b * lit, 235, rim) << 16 | channel(g * lit, 190, rim) << 8 | channel(r * lit, 70, rim));
            }
        }
        ball.upload();
    }

    private static int channel(double v, int rim, float k) {
        return Mth.clamp((int) (v + (rim - v) * k), 0, 255);
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        long now = Util.getMillis();
        float dt = Math.min(0.1F, (now - lastFrame) / 1000F), t = PanelFx.seconds();
        lastFrame = now;
        boolean choosing = choosing();
        float aim = (picked - 0.5F) / CONTINENTS + Ease.sin(t * 0.32F) * 0.022F;
        if (choosing || registered != 0) {
            float off = aim - turn;
            off -= Math.round(off);
            turn += off * (1 - (float) Math.exp(-dt * 4.5F));
            light = Math.min(1, light + dt * 2);
        } else {
            turn += dt * 0.055F;
        }

        g.fill(0, 0, width, height, 0xFF02040A);
        g.fillGradient(0, 0, width, height, 0xFF050B1C, 0xFF02040A);
        stars(g, t);
        float rise = skipped ? 1 : Ease.smooth(Ease.seg(age(), lineStart[LINES.length] - 300, lineStart[LINES.length] + 500));
        float end = registered == 0 ? 0 : (now - registered) / (float) REGISTER_MS;
        if (rise > 0) globe(g, rise, end, t);
        if (choosing) {
            heading(g);
            card(g);
        } else if (registered == 0) {
            speak(g);
        } else {
            registration(g, end);
        }
    }

    private void stars(GuiGraphics g, float t) {
        for (int i = 0; i < 190; i++) {
            float depth = 0.3F + 0.7F * Ease.rnd(i * 3 + 2);
            float x = (Ease.rnd(i * 3) + t * 0.0012F * depth - turn * 0.10F * depth) % 1F;
            if (x < 0) x++;
            int sx = (int) (x * width), sy = (int) (Ease.rnd(i * 3 + 1) * height);
            float a = depth * (0.55F + 0.45F * Ease.sin(t * (0.6F + depth) + i));
            int color = PanelFx.argb(a, i % 7 == 0 ? 0x7FD8FF : i % 11 == 0 ? 0xFFE6B0 : 0xDCE8FF);
            g.fill(sx, sy, sx + 1, sy + 1, color);
            if (i % 23 == 0) {
                int faint = PanelFx.argb(a * 0.35F, 0x7FD8FF);
                g.fill(sx - 2, sy, sx + 3, sy + 1, faint);
                g.fill(sx, sy - 2, sx + 1, sy + 3, faint);
            }
        }
    }

    private void globe(GuiGraphics g, float rise, float end, float t) {
        paint();
        float zoom = Ease.mix(0.86F, 1F, rise) * (1 + Ease.smooth(Ease.seg(end, 0.55F, 1F)) * 5F);
        float cx = Ease.mix(gx, width / 2F, Ease.smooth(Ease.seg(end, 0, 0.35F))), cy = gy + (1 - rise) * 14, r = radius * zoom;
        for (int i = 5; i > 0; i--) HudShapes.disc(g, cx, cy, r + i * 3, PanelFx.argb(0.045F * rise, 0x3FD0FF));
        // Two System rings with marks that wander round the globe.
        for (int k = 0; k < 2; k++) {
            float rr = r + 9 + k * 6, spin = t * (k == 0 ? 0.25F : -0.16F);
            HudShapes.ring(g, cx, cy, rr, rr + 0.8F, PanelFx.argb((k == 0 ? 0.6F : 0.3F) * rise, 0x3FD0FF));
            for (int i = 0; i < 4 + k * 4; i++) {
                float a = spin + i * Mth.TWO_PI / (4 + k * 4);
                HudShapes.diamond(g, cx + Ease.cos(a) * (rr + 0.4F), cy + Ease.sin(a) * (rr + 0.4F), k == 0 ? 2F : 1.2F, PanelFx.argb(rise, 0xBFF2FF), PanelFx.argb(rise, 0x3FD0FF));
            }
        }
        g.flush();
        g.pose().pushPose();
        g.pose().translate(cx - r, cy - r, 0);
        g.pose().scale(2 * r / N, 2 * r / N, 1);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.setColor(1, 1, 1, rise);
        g.blit(BALL, 0, 0, 0, 0F, 0F, N, N, N, N);
        g.setColor(1, 1, 1, 1);
        g.pose().popPose();
    }

    /** The System's voice, one letter at a time. */
    private void speak(GuiGraphics g) {
        long age = age();
        for (int i = 0; i < LINES.length; i++) {
            long since = age - lineStart[i];
            if (since < 0) break;
            if (spoken < i) {
                spoken = i;
                sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F + 0.15F * i);
            }
            String s = line(i);
            String shown = s.substring(0, (int) Math.min(s.length(), since / LETTER_MS));
            boolean typing = shown.length() < s.length();
            int y = height / 2 - 24 + i * 18;
            float a = i == LINES.length - 1 ? 1 : 1 - 0.45F * Ease.seg(age, lineStart[i + 1], lineStart[i + 1] + 400);
            int x = width / 2 - font.width("[System] " + s) / 2;
            g.drawString(font, "[System]", x, y, PanelFx.argb(a, 0x3FD0FF), false);
            g.drawString(font, shown + (typing && age / 90 % 2 == 0 ? "_" : ""), x + font.width("[System] "), y, PanelFx.argb(a, 0xE8FAFF), false);
        }
        String skip = Component.translatable("screen.projectzero.awakening.skip").getString();
        g.drawString(font, skip, width - 10 - font.width(skip), height - 16, 0xFF4A6076, false);
    }

    private void heading(GuiGraphics g) {
        String s = line(LINES.length - 1);
        g.drawString(font, s, gx - font.width(s) / 2, 14, 0xFFE8FAFF, false);
        SystemUi.divider(g, gx - 80, 26, 160);
    }

    private void card(GuiGraphics g) {
        ContinentRules r = ContinentRules.byNumber(picked);
        SystemUi.systemFrame(g, font, cardX, cardY, cardW, cardH, r.title().getString());
        int x = cardX + 14, w = cardW - 28, y = cardY + 32, bottom = cardY + cardH - 38;
        // The view fills what the text leaves free, at least a strip of it.
        int ph = Mth.clamp(cardH - 178, 34, w * 9 / 16);
        picture(g, picked, x, y, w, ph);
        g.fillGradient(x + 1, y + ph - 22, x + w - 1, y + ph - 1, 0x00040A14, 0xE8040A14);
        g.drawString(font, r.theme().getString().toUpperCase(Locale.ROOT), x + 5, y + ph - 11, SystemUi.HIGHLIGHT, true);
        y += ph + 4;
        int cx = x + SystemUi.chip(g, font, x, y, levels(r).getString(), 0xFFFFD34D) + 4;
        SystemUi.chip(g, font, cx, y, Component.translatable("screen.projectzero.awakening." + (picked == 1 ? "gentle" : "harder")).getString(),
                picked == 1 ? 0xFF66E0A0 : 0xFFFF7A6A);
        y += 13;
        y = text(g, r.trait().text(), x, y, w, bottom, picked == 1 ? 0xFF66E0A0 : 0xFFFFB080);
        y = text(g, r.trait().description(), x, y, w, bottom, 0xFFD5DEE8) + 3;
        for (String part : new String[]{"lands", "people"}) {
            var line = Component.translatable("screen.projectzero.awakening." + part).withColor(SystemUi.LABEL & 0xFFFFFF).append(" ")
                    .append(Component.translatable("continent.projectzero." + picked + "." + part).withColor(0xD5DEE8));
            y = text(g, line, x, y, w, bottom, 0xFFD5DEE8) + 3;
        }
        SystemUi.divider(g, cardX + 12, cardY + cardH - 38, cardW - 24);
    }

    static Component levels(ContinentRules r) {
        return Component.translatable("screen.projectzero.awakening.levels", r.band());
    }

    private int text(GuiGraphics g, Component s, int x, int y, int w, int bottom, int color) {
        for (var l : font.split(s, w)) {
            if (y + 9 > bottom) return y;
            g.drawString(font, l, x, y, color, false);
            y += 10;
        }
        return y;
    }

    /** A view of the continent in a System frame, cropped to the space. Also on the world settings. */
    static void picture(GuiGraphics g, int continent, int x, int y, int w, int h) {
        int rows = Math.min(144, Math.round(256F * h / w));
        g.blit(ProjectZero.id("textures/gui/awakening/continent_" + continent + ".png"), x, y, w, h, 0F, (144 - rows) / 2F, 256, rows, 256, 144);
        g.renderOutline(x, y, w, h, SystemUi.BORDER_DIM);
    }

    private void registration(GuiGraphics g, float end) {
        float open = Ease.out(Ease.seg(end, 0.08F, 0.24F)), shut = Ease.smooth(Ease.seg(end, 0.72F, 0.84F));
        int half = Math.round(27 * open * (1 - shut)), mid = height / 2;
        if (half > 0) {
            g.fillGradient(0, mid - half, width, mid + half, 0xF00A1C30, 0xF0061020);
            g.fill(0, mid - half, width, mid - half + 1, 0xFF9BE8FF);
            g.fill(0, mid + half - 1, width, mid + half, 0xFF9BE8FF);
        }
        if (open > 0.9F && shut < 0.1F) {
            String a = Component.translatable("notice.projectzero.awakening.registered").getString();
            g.pose().pushPose();
            g.pose().translate(width / 2F, mid - 18, 0);
            g.pose().scale(2, 2, 1);
            g.drawString(font, a, -font.width(a) / 2, 0, 0xFFE8FAFF, false);
            g.pose().popPose();
            String b = Component.translatable("notice.projectzero.awakening.chosen", ContinentRules.byNumber(picked).title()).getString();
            g.drawString(font, b, width / 2 - font.width(b) / 2, mid + 6, 0xFF3FD0FF, false);
        }
        g.fill(0, 0, width, height, PanelFx.argb(Ease.smooth(Ease.seg(end, 0.8F, 1F)), 0xDDF6FF));
    }

    @Override
    public void tick() {
        if (registered != 0 && Util.getMillis() - registered > REGISTER_MS) {
            registered = Long.MAX_VALUE;
            done.accept(picked);
        }
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (registered != 0) return true;
        if (!choosing()) {
            skipped = true;
            return true;
        }
        if (super.mouseClicked(mx, my, button)) return true;
        int at = sheet == null ? -1 : texel((mx - gx) / radius, (my - gy) / radius);
        if (at < 0) return false;
        pick((at >> 16) * CONTINENTS / sheet.getWidth() + 1);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (registered != 0) return true;
        if (!choosing()) {
            if (key == GLFW.GLFW_KEY_ESCAPE && back != null) back.run();
            else skipped = true;
            return true;
        }
        if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) {
            pick(Math.floorMod(picked - 1 + (key == GLFW.GLFW_KEY_LEFT ? -1 : 1), CONTINENTS) + 1);
            return true;
        }
        if (super.keyPressed(key, scan, mods)) return true;
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            register();
            return true;
        }
        return false;
    }

    /** In a world Escape puts the choice off: the server asks again at the next login. */
    @Override
    public void onClose() {
        if (back != null) back.run();
        else super.onClose();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
