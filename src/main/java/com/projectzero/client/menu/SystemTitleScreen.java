package com.projectzero.client.menu;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.projectzero.ProjectZero;
import com.projectzero.client.SystemUi;
import com.projectzero.config.ClientConfig;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.CreditsAndAttributionScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.client.gui.ModListScreen;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import static com.projectzero.client.menu.Ease.*;

/**
 * The title screen: our logo and the System's pop-up over scenes that change through the gate. The first
 * Singleplayer press after starting the game breaks the window into the gate; Varghast walks out if it has not
 * yet, roars, and bites the viewer;
 * after that, and with {@code menus.titleBite} off, buttons act at once. Any key or click skips the bite.
 *
 * <p>Extends the vanilla title so code that asks "are we on the title screen?" keeps working. The pop-up is
 * drawn to a picture first ({@link #atlas}) and that picture stands in 3D; buttons live in window pixels and
 * the mouse is projected onto the tilted window.
 */
public final class SystemTitleScreen extends TitleScreen {
    private static final ResourceLocation LOGO = ProjectZero.id("textures/gui/menu/logo.png");
    private static final int PW = 200, PH = 200, PAD = 12, ROW_W = 176, ROW_H = 28;
    private static final int ATLAS_W = PW + 2 * PAD, ATLAS_H = PH + 2 * PAD + 5 * ROW_H;
    /** Seconds the new scene takes to grow over the old one, and into the last roar when Varghast leaps. */
    private static final float WIPE = .8F, LEAP = 1.75F;

    private static MenuScene scene;
    private static MenuScene.Kind kind = MenuScene.Kind.SUNSET, from;
    private static float kindAge;
    private static boolean bitten;
    private static RenderTarget atlas, wipe;

    private final List<SysButton> rows = new ArrayList<>();
    private float time, clock = PanelFx.seconds();
    private long last;
    /** Seconds since the Singleplayer press that starts the bite, or -1. */
    private float bite = -1F;
    /** Seconds Varghast has walked, and seconds into its roar (-1: silent). Kept over screens like the scene. */
    private static float walk, roar = -1F;
    private static boolean roaredOnce, heardGlasswing, heardRainmane;
    /** Monster sounds that may still be playing, so the corner button can cut them short. */
    private static final List<SimpleSoundInstance> VOICES = new ArrayList<>();
    /** The roar that ends in the bite has begun; {@link #jump} is the time since it ended. */
    private boolean lastRoar, snapped;
    private float thud = 1F;
    private int steps = -1;
    private float s = 1F, rattle;

    public SystemTitleScreen() {
        super(false);
    }

    @Override
    protected void init() {
        rows.clear();
        s = Math.min(height / 360F, width / 480F);
        row("menu.singleplayer", () -> true, this::singleplayer);
        row("menu.multiplayer", () -> minecraft.allowsMultiplayer() && !minecraft.isNameBanned() && minecraft.multiplayerBan() == null,
                () -> minecraft.setScreen(minecraft.options.skipMultiplayerWarning ? new JoinMultiplayerScreen(this) : new SafetyScreen(this)));
        row("fml.menu.mods", () -> true, () -> minecraft.setScreen(new ModListScreen(this)));
        row("menu.options", () -> true, () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
        row("menu.quit", () -> true, minecraft::stop);
        Component credits = Component.translatable("title.credits");
        int w = font.width(credits);
        addRenderableWidget(new SoundButton(width - 26, 6));
        addRenderableWidget(new PlainTextButton(width - w - 3, height - 11, w, 10, credits, b -> minecraft.setScreen(new CreditsAndAttributionScreen(this)), font));
    }

    /** Buttons sit in window pixels with the origin in the window's middle. */
    private void row(String key, BooleanSupplier usable, Runnable press) {
        int i = rows.size();
        rows.add(addWidget(new SysButton(-ROW_W / 2 + 2, -46 + i * 28 + 3, ROW_W - 4, 22, Component.translatable(key), SysButton.Look.PLAIN, () -> false, usable, press)));
    }

    @Override
    public void tick() {}

    @Override
    public void added() {}

    @Override
    public void removed() {}

    private void singleplayer() {
        if (bitten || !ClientConfig.TITLE_BITE.get() || !PanelFx.ready()) {
            openWorlds();
            return;
        }
        bitten = true;
        bite = 0F;
        if (kind != MenuScene.Kind.SUNSET) {
            change(MenuScene.Kind.SUNSET);
            walk = 1.5F; // nose already at the gate
        }
    }

    private void openWorlds() {
        minecraft.setScreen(new SystemWorldsScreen(this));
    }

    private static void change(MenuScene.Kind to) {
        from = kind;
        kind = to;
        kindAge = 0F;
        if (to == MenuScene.Kind.SUNSET) {
            walk = 0F;
            roar = -1F;
        }
    }

    /** Seconds since the roar before the bite ran out: the leap, the teeth, then black. */
    private float jump() {
        return bite >= 0F && lastRoar ? roar - LEAP : -1F;
    }

    /** Varghast's part: the steps, the roar once it stands, and after Singleplayer a roar that ends in the leap. */
    private void varghast(float dt) {
        boolean was = roar >= MenuScene.VOICE;
        thud += dt;
        if (roar >= 0F) roar += dt;
        if (kind != MenuScene.Kind.SUNSET) return;
        float before = walk;
        walk += dt * (bite >= 0F ? 1.2F : 1F);
        int now = MenuScene.footfalls(walk);
        if (steps >= 0 && now > steps) {
            thud = 0F;
            play(SoundEvents.RAVAGER_STEP, .55F, .9F);
            play(SoundEvents.DEEPSLATE_TILES_PLACE, .6F, .5F);
        }
        steps = now;
        if (bite >= 0F && !lastRoar && walk >= MenuScene.WALK) {
            lastRoar = true;
            roar = 0F;
        } else if (bite < 0F && before < MenuScene.WALK + .5F && walk >= MenuScene.WALK + .5F) roar = 0F;
        if (!was && roar >= MenuScene.VOICE) {
            // Loud the first time and before the bite; quieter when the scene comes round again.
            float loud = bite >= 0F || !roaredOnce ? 1F : .35F;
            roaredOnce = true;
            play(SoundEvents.RAVAGER_ROAR, .55F, loud);
            play(SoundEvents.ENDER_DRAGON_GROWL, .7F, loud * .7F);
            play(SoundEvents.WOLF_GROWL, .5F, loud);
        }
        if (!lastRoar && roar > MenuScene.ROAR) roar = -1F;
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        long now = Util.getMillis();
        float dt = last == 0L ? 0F : Math.min(.1F, (now - last) / 1000F);
        last = now;
        time += dt;
        clock += dt;
        if (scene == null) scene = new MenuScene(minecraft);
        varghast(dt);
        if (bite >= 0F) {
            bite += dt;
            if (!snapped && jump() > 1.25F) {
                snapped = true;
                play(SoundEvents.EVOKER_FANGS_ATTACK, .6F, .6F);
                play(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, .5F, .6F);
            }
            if (jump() > 1.6F) {
                MenuBackdrop.fadeFromBlack();
                bite = -1F;
                openWorlds();
                return;
            }
        }
        float jump = jump(), lunge = jump < 0F ? 0F : seg(jump, 0F, 1.3F);
        flyers(kindAge, kindAge + dt);
        kindAge += dt;
        float stay = kind == MenuScene.Kind.DAY ? scene.rainmaneSeconds() : kind.seconds;
        if (bite < 0F && kindAge > stay) change(kind.next());

        float shake = seg(time, .55F, .56F) * (1F - seg(time, .55F, .85F)) * 4F;
        if (jump >= 0F) shake += 2F * seg(jump, .5F, 1.3F) + (jump > 1.24F ? 9F : 0F);
        if (thud < .3F) shake += 2.2F * (1F - thud / .3F);
        if (roar > MenuScene.VOICE && jump < 0F) shake += 5F * (1F - seg(roar, MenuScene.VOICE + .3F, MenuScene.ROAR));
        if (!ClientConfig.PANEL_ANIMATIONS.get()) shake = 0F;
        rattle = shake;
        g.pose().pushPose();
        g.pose().translate(sin(time * 91F) * shake, cos(time * 77F) * shake, 0F);
        scenes(g, lunge);
        g.fillGradient(0, height - 60, width, height, 0x00060C16, 0xA0060C16);
        shade(g, bite < 0F ? 1F : 1F - seg(bite, .4F, 1.2F));
        logo(g);
        g.pose().popPose();
        g.flush();
        window(g, mouseX, mouseY);
        if (jump > 1.12F) teeth(g, seg(jump, 1.12F, 1.3F), jump);
        else footer(g, mouseX, mouseY, partial);
        g.flush();
    }

    /** The monsters' sounds; the corner button silences them, music and button clicks go on. */
    private void play(SoundEvent sound, float pitch, float volume) {
        if (!ClientConfig.TITLE_SOUNDS.get()) return;
        SimpleSoundInstance s = SimpleSoundInstance.forUI(sound, pitch, volume);
        VOICES.removeIf(v -> !minecraft.getSoundManager().isActive(v));
        VOICES.add(s);
        minecraft.getSoundManager().play(s);
    }

    /** Glasswing beats its wings and cries, Rainmane roars like thunder; both when their picture does it. */
    private void flyers(float before, float now) {
        if (bite >= 0F || now <= before) return;
        if (kind == MenuScene.Kind.NIGHT) {
            float loud = heardGlasswing ? .5F : 1F;
            if (MenuScene.wingBeats(now) > MenuScene.wingBeats(before)) {
                play(SoundEvents.ENDER_DRAGON_FLAP, .75F, .5F * loud);
                play(SoundEvents.AMETHYST_CLUSTER_STEP, .7F, .5F * loud);
            }
            if (MenuScene.glasswingCries(now) > MenuScene.glasswingCries(before)) {
                play(SoundEvents.ENDER_DRAGON_GROWL, 1.15F, .7F * loud);
                play(SoundEvents.AMETHYST_BLOCK_RESONATE, .5F, loud);
                heardGlasswing = true;
            }
        } else if (kind == MenuScene.Kind.DAY) {
            float loud = heardRainmane ? .5F : 1F;
            if (before == 0F) play(SoundEvents.ENDER_DRAGON_AMBIENT, .6F, .6F * loud);
            if (MenuScene.rainmaneRoars(now) > MenuScene.rainmaneRoars(before) && now < scene.rainmaneSeconds() - 2F) {
                play(SoundEvents.ENDER_DRAGON_GROWL, .6F, .9F * loud);
                play(SoundEvents.LIGHTNING_BOLT_THUNDER, .7F, .35F * loud);
                heardRainmane = true;
            }
        }
    }

    /** A speaker in the top right corner. */
    private static final class SoundButton extends Button {
        SoundButton(int x, int y) {
            super(x, y, 20, 20, text(), b -> {
                boolean on = !ClientConfig.TITLE_SOUNDS.get();
                ClientConfig.TITLE_SOUNDS.set(on);
                ClientConfig.TITLE_SOUNDS.save();
                if (!on) {
                    VOICES.forEach(Minecraft.getInstance().getSoundManager()::stop);
                    VOICES.clear();
                }
                b.setMessage(text());
                b.setTooltip(Tooltip.create(text()));
            }, DEFAULT_NARRATION);
            setTooltip(Tooltip.create(text()));
        }

        private static Component text() {
            return Component.translatable(ClientConfig.TITLE_SOUNDS.get() ? "screen.projectzero.title.sounds_on" : "screen.projectzero.title.sounds_off");
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            int x = getX(), y = getY();
            boolean on = ClientConfig.TITLE_SOUNDS.get(), hot = isHoveredOrFocused();
            SysButton.face(g, x, y, 20, 20, hot);
            int c = hot ? SystemUi.VALUE : on ? SystemUi.LABEL : SystemUi.MUTED;
            g.fill(x + 4, y + 8, x + 7, y + 12, c);
            for (int i = 0; i < 4; i++) g.fill(x + 7 + i, y + 7 - i, x + 8 + i, y + 13 + i, c);
            if (on) {
                g.fill(x + 12, y + 8, x + 13, y + 12, c);
                g.fill(x + 14, y + 6, x + 15, y + 14, c);
                g.fill(x + 16, y + 4, x + 17, y + 16, c);
            } else {
                for (int i = 0; i < 5; i++) {
                    g.fill(x + 12 + i, y + 7 + i, x + 13 + i, y + 8 + i, SystemUi.DANGER);
                    g.fill(x + 12 + i, y + 11 - i, x + 13 + i, y + 12 - i, SystemUi.DANGER);
                }
            }
        }
    }

    private void scenes(GuiGraphics g, float lunge) {
        MenuScene.Wolf wolf = new MenuScene.Wolf(walk, roar, lunge);
        if (from == null || kindAge >= WIPE) {
            from = null;
            scene.draw(g, width, height, kind, clock, kindAge, wolf);
            return;
        }
        // The new scene grows out of the gate.
        g.flush();
        RenderTarget main = minecraft.getMainRenderTarget();
        wipe = PanelFx.target(wipe, main.width, main.height, true);
        wipe.bindWrite(true);
        scene.draw(g, width, height, kind, clock, kindAge, wolf);
        g.flush();
        main.bindWrite(true);
        scene.draw(g, width, height, from, clock, 60F, new MenuScene.Wolf(60F, -1F, 0F));
        g.flush();
        float k = kindAge / WIPE, cx = MenuScene.gateX(width, height), cy = MenuScene.gateY(width, height);
        float r = (float) Math.pow(k, 1.8) * (float) Math.hypot(width, height);
        RenderSystem.disableDepthTest();
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, wipe.getColorTextureId());
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_TEX);
        b.addVertex(cx, cy, 0F).setUv(cx / width, 1F - cy / height);
        for (int i = 0; i <= 96; i++) {
            float a = i * 6.2831855F / 96F, x = cx + cos(a) * r, y = cy + sin(a) * r;
            b.addVertex(x, y, 0F).setUv(x / width, 1F - y / height);
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
        BufferBuilder q = PanelFx.quads();
        Matrix4f m = new Matrix4f();
        for (float[] band : new float[][]{{12F, .18F}, {5F, .4F}, {1.5F, 1F}}) {
            int c = PanelFx.argb(band[1] * (1F - k * .6F), 0x82D7FF);
            MenuScene.ring(q, m, cx, cy, Math.max(0F, r - band[0]), r + band[0], c, c);
        }
        PanelFx.draw(q);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
    }

    /** Darkens the left side behind the logo and the window. */
    private void shade(GuiGraphics g, float strength) {
        if (strength <= 0F) return;
        g.flush();
        float w = 280F * s;
        int dark = PanelFx.argb(.72F * strength, 0x060C16);
        BufferBuilder b = PanelFx.quads();
        b.addVertex(0F, 0F, 0F).setColor(dark);
        b.addVertex(0F, height, 0F).setColor(dark);
        b.addVertex(w, height, 0F).setColor(0x060C16);
        b.addVertex(w, 0F, 0F).setColor(0x060C16);
        RenderSystem.disableDepthTest();
        PanelFx.draw(b);
        RenderSystem.enableDepthTest();
    }

    private void logo(GuiGraphics g) {
        float k = seg(time, .25F, .55F), gone = bite < 0F ? 0F : seg(bite, .9F, 1.2F);
        if (k <= 0F || gone >= 1F) return;
        float w = 265F * s, h = 132F * s, cx = 18F * s + w / 2F, cy = h / 2F + s;
        float grow = mix(3.2F, 1F, k * k * k);
        for (int i = k < 1F ? 4 : 0; i >= 0; i--) {
            float z = grow * (1F + i * .06F * (1F - k)), a = Math.min(1F, k * 1.4F) * (1F - gone) * (i > 0 ? .25F : 1F);
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0F);
            g.pose().scale(w * z / 256F, h * z / 256F, 1F);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            g.setColor(1F, 1F, 1F, a);
            g.blit(LOGO, -128, -128, 0, 0F, 0F, 256, 256, 256, 256);
            g.setColor(1F, 1F, 1F, 1F);
            g.pose().popPose();
        }
        float f = seg(time, .55F, .95F);
        if (f > 0F && f < 1F) {
            g.flush();
            BufferBuilder b = PanelFx.quads();
            float rx = w * .4F + f * 210F * s, t = (3F * (1F - f) + .5F) * s;
            Matrix4f m = new Matrix4f(g.pose().last().pose()).translate(cx, cy, 0F).scale(1F, .5F, 1F);
            int c = PanelFx.argb(1F - f, 0x78DCFF);
            MenuScene.ring(b, m, 0F, 0F, rx - t, rx + t, c, c);
            RenderSystem.disableCull();
            PanelFx.draw(b);
            RenderSystem.enableCull();
        }
    }

    // ---------------------------------------------------------------- the pop-up

    private PanelFx.Pose pose() {
        PanelFx.Pose p = new PanelFx.Pose();
        p.cx = 130F * s + sin(time * 83F) * rattle * .8F;
        p.cy = height / 2F + 52F * s + cos(time * 71F) * rattle * .8F;
        p.w = PW;
        p.h = PH;
        p.time = clock;
        p.tilt = .17F;
        p.lean = -.03F + sin(clock * .9F) * .018F;
        p.exit = PanelFx.Exit.SHARDS;
        boolean calm = !ClientConfig.PANEL_ANIMATIONS.get();
        p.open = calm ? 1F : seg(time, .9F, 1.9F);
        p.close = bite < 0F ? 0F : Math.max(.001F, seg(bite, .05F, 1F));
        return p;
    }

    private Matrix4f matrix(PanelFx.Pose p) {
        return p.matrix().scale(s, s, s);
    }

    /** Screen pixels to window pixels, through the tilt. */
    private Vector3f onWindow(double mx, double my) {
        PanelFx.Pose p = pose();
        Matrix4f inv = matrix(p).invert();
        Vector3f eye = inv.transformPosition(new Vector3f(width / 2F, height / 2F, PanelFx.eyeDistance(height)));
        Vector3f at = inv.transformPosition(new Vector3f((float) mx, (float) my, 0F));
        float k = eye.z / (eye.z - at.z);
        return new Vector3f(eye).lerp(at, k);
    }

    private void window(GuiGraphics g, int mouseX, int mouseY) {
        PanelFx.Pose p = pose();
        if (p.open <= 0F || p.close >= 1F) return;
        Vector3f mouse = onWindow(mouseX, mouseY);
        if (!PanelFx.ready()) {
            g.pose().pushPose();
            g.pose().translate(p.cx, p.cy, 0F);
            g.pose().scale(s, s, 1F);
            face(g, -PW / 2, -PH / 2);
            for (SysButton b : rows) b.render(g, (int) Math.floor(mouse.x), (int) Math.floor(mouse.y), 0F);
            g.pose().popPose();
            return;
        }
        paintAtlas(mouse);
        int tex = atlas.getColorTextureId();
        PanelFx.begin3d(width, height);
        Matrix4f m = matrix(p);
        // A dim plate a little behind the window gives it thickness.
        BufferBuilder b = PanelFx.quads();
        float sx = p.scaleX(), sy = p.scaleY();
        PanelFx.quad(b, m, -PW / 2F * sx, -PH / 2F * sy, PW / 2F * sx, PH / 2F * sy, -14F, PanelFx.argb(.22F * (1F - seg(p.close, 0F, .3F)), 0x1A6C96));
        PanelFx.draw(b);
        part(tex, p, m, 0, ATLAS_W, PH + 2 * PAD, -ATLAS_W / 2F, -PH / 2F - PAD, 0F, 1F, 0F);
        PanelFx.lights(p, m);
        for (int i = 0; i < rows.size(); i++) {
            float k = out(seg(p.open, .5F + i * .06F, .74F + i * .06F));
            if (k <= 0F) continue;
            boolean hot = rows.get(i).isHoveredOrFocused() && bite < 0F;
            float flash = i == 0 && bite >= 0F ? .8F * (1F - seg(bite, 0F, .15F)) : 0F;
            part(tex, p, m, PH + 2 * PAD + i * ROW_H, ROW_W, ROW_H, -ROW_W / 2F - (1F - k) * 46F, -46F + i * 28F, (hot ? 18F : 9F) + (1F - k) * 60F, k, flash);
        }
        PanelFx.shards(screenPose(p), MenuScene.gateX(width, height), MenuScene.gateY(width, height));
        PanelFx.end3d();
    }

    private PanelFx.Pose screenPose(PanelFx.Pose p) {
        PanelFx.Pose q = pose();
        q.w = p.w * s;
        q.h = p.h * s;
        return q;
    }

    private static void part(int tex, PanelFx.Pose p, Matrix4f m, int top, int w, int h, float x, float y, float z, float alpha, float flash) {
        PanelFx.picture(tex, 0F, 1F - (top + h) / (float) ATLAS_H, w / (float) ATLAS_W, 1F - top / (float) ATLAS_H, p, m, x, y, w, h, z, alpha, flash);
    }

    private void face(GuiGraphics g, int x, int y) {
        SystemUi.systemFrame(g, font, x, y, PW, PH, Component.translatable("screen.projectzero.title.system").getString());
        String line = Component.translatable("screen.projectzero.title.line").getString();
        g.drawString(font, line, x + (PW - font.width(line)) / 2, y + 36, 0xFFBFEFFF, false);
    }

    /** Draws the window face and its buttons flat, at twice the size they show, so the tilt stays sharp. */
    private void paintAtlas(Vector3f mouse) {
        int k = Math.max(2, (int) Math.ceil(minecraft.getWindow().getGuiScale() * s * 2F));
        k = Math.min(k, 10);
        atlas = PanelFx.target(atlas, ATLAS_W * k, ATLAS_H * k, true);
        atlas.clear(Minecraft.ON_OSX);
        atlas.bindWrite(true);
        PanelFx.use(new Matrix4f().setOrtho(0F, ATLAS_W, ATLAS_H, 0F, -1000F, 1000F));
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0F, ATLAS_W, ATLAS_H, 0F, -1000F, 1000F), VertexSorting.ORTHOGRAPHIC_Z);
        GuiGraphics g = new GuiGraphics(minecraft, minecraft.renderBuffers().bufferSource());
        face(g, PAD, PAD);
        for (int i = 0; i < rows.size(); i++) {
            SysButton b = rows.get(i);
            g.pose().pushPose();
            g.pose().translate(ROW_W / 2F, PH + 2 * PAD + i * ROW_H - (b.getY() - 3), 0F);
            b.render(g, bite >= 0F ? -9999 : (int) Math.floor(mouse.x), (int) Math.floor(mouse.y), 0F);
            g.pose().popPose();
        }
        g.flush();
        PanelFx.end3d();
        minecraft.getMainRenderTarget().bindWrite(true);
    }

    // ---------------------------------------------------------------- the bite

    /** Rows of blocky teeth closing over the screen, then black. */
    private void teeth(GuiGraphics g, float k, float jump) {
        int n = 9;
        float w = width / (float) n, unit = height / 360F, e = k * k;
        // Gums first, so the two rows of teeth end up in front of both.
        for (int up = 1; up >= 0; up--) {
            float edge = edge(up, unit, e);
            rect(g, 0F, up == 1 ? -40F : edge, width, up == 1 ? edge : height + 40F, 0xFF14060A);
            rect(g, 0F, up == 1 ? edge - 17F * unit : edge, width, up == 1 ? edge : edge + 17F * unit, 0xFF5C1A24);
        }
        for (int up = 1; up >= 0; up--) {
            float edge = edge(up, unit, e);
            for (int i = -1; i <= n; i++) {
                float cx = (i + (up == 1 ? 0F : .5F)) * w + w / 2F, tall = (35F + rnd(i + (up == 1 ? 1 : 41)) * 15F) * (i % 4 == 1 ? 1.5F : 1F) * unit;
                for (int j = 0; j < 10; j++) {
                    float half = w * .39F * (1F - j / 10F), y = up == 1 ? edge + j * tall / 10F : edge - (j + 1) * tall / 10F;
                    int c = j < 2 ? 0xFFB8A888 : j > 7 ? 0xFFFFFAF0 : 0xFFE6DCC4;
                    rect(g, cx - half, y, cx + half, y + tall / 10F + .5F, c);
                    rect(g, cx + half * .6F, y, cx + half, y + tall / 10F + .5F, 0x593C1E1E);
                }
            }
        }
        float black = smooth(seg(jump, 1.38F, 1.55F));
        g.fill(0, 0, width, height, PanelFx.argb(black, 0));
        float flash = 1F - seg(jump, 1.3F, 1.39F);
        if (k >= 1F && flash > 0F && ClientConfig.PANEL_ANIMATIONS.get()) g.fill(0, 0, width, height, PanelFx.argb(flash * .6F, 0xFFF0EB));
    }

    private float edge(int up, float unit, float e) {
        return up == 1 ? mix(-100F * unit, height / 2F - 16F * unit, e) : mix(height + 100F * unit, height / 2F + 16F * unit, e);
    }

    private static void rect(GuiGraphics g, float x0, float y0, float x1, float y1, int c) {
        g.fill(Math.round(x0), Math.round(y0), Math.round(x1), Math.round(y1), c);
    }

    private void footer(GuiGraphics g, int mouseX, int mouseY, float partial) {
        String v = "Project Zero " + net.minecraftforge.fml.ModList.get().getModFileById(ProjectZero.MOD_ID).versionString()
                + "   Minecraft " + SharedConstants.getCurrentVersion().getName();
        g.drawString(font, v, 3, height - 11, SystemUi.MUTED);
        for (var r : renderables) r.render(g, mouseX, mouseY, partial);
    }

    // ---------------------------------------------------------------- input

    private boolean skip() {
        if (bite < 0F) return false;
        if (jump() < 1.12F) {
            lastRoar = true;
            roar = LEAP + 1.12F;
            walk = Math.max(walk, MenuScene.WALK);
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (skip()) return true;
        Vector3f at = onWindow(mx, my);
        for (SysButton b : rows) if (b.mouseClicked(at.x, at.y, button)) return true;
        for (var c : children()) if (!(c instanceof SysButton) && c.mouseClicked(mx, my, button)) return true;
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        return skip() || super.keyPressed(key, scan, mods);
    }

    @Override
    public void onClose() {}

    /** The world list goes back to the title. */
    static Screen orTitle(Screen parent) {
        return parent != null ? parent : new SystemTitleScreen();
    }
}
