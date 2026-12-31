package com.projectzero.client.map;

import com.mojang.blaze3d.platform.NativeImage;
import com.projectzero.ProjectZero;
import com.projectzero.client.hud.HudShapes;
import com.projectzero.continent.ContinentChart;
import com.projectzero.continent.ContinentRules;
import com.projectzero.continent.HostileTrait;
import com.projectzero.network.ContinentChartPacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.RequestChartPacket;
import com.projectzero.network.SyncContinentsPacket;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.InflaterInputStream;

/**
 * The world chart: the last zoom step of the map (DESIGN-DOCUMENT §16k, roadmap 29). Four continents on one sea, the
 * plane's routes between them, the recommended level and the seal of each. A place not reached yet is only a dark shape.
 */
public final class WorldChart {
    private WorldChart() {}

    private static final int N = ContinentChart.SIDE;
    /** Where each continent's middle lies on the chart, as shares of its width and height. */
    private static final float[][] AT = {{0.17F, 0.66F}, {0.40F, 0.27F}, {0.63F, 0.66F}, {0.86F, 0.27F}};
    /** By {@link ContinentChart}'s kinds of land. */
    private static final int[] COLORS = {0x0E2F4E, 0x1E5A7C, 0xD9C88E, 0x7FB24C, 0x4B8A3A, 0x35684A, 0x2E8A34, 0x55703F, 0xE3CF93, 0xC2703C,
            0xB9A94E, 0xEEF4F8, 0x8C8E92, 0x57484A, 0xE8A6C0, 0xCF8A34, 0x8E7AD0, 0xA13C3C, 0x3F86B4, 0x1A2B40};

    private static final ResourceLocation[] TEXTURES = new ResourceLocation[4];
    private static final Set<Integer> ASKED = new HashSet<>();
    private static final boolean[] KNOWN = new boolean[4];
    private static long askedAt;

    /** Leaving a world: nothing of it is right for the next one. */
    public static void clear() {
        for (int i = 0; i < 4; i++) if (TEXTURES[i] != null) {
            Minecraft.getInstance().getTextureManager().release(TEXTURES[i]);
            TEXTURES[i] = null;
        }
        ASKED.clear();
        ClientContinents.set(null);
    }

    /** Asks for what is missing, one continent at a time and the player's own first; the server draws them once. */
    private static void ask(int first) {
        long now = System.currentTimeMillis();
        if (now - askedAt < 250) return;
        for (int k = 0; k < 4; k++) {
            int c = (first - 1 + k) % 4;
            SyncContinentsPacket.Entry e = ClientContinents.of(c + 1);
            boolean stale = TEXTURES[c] != null && e != null && e.reached() && !KNOWN[c];
            if (TEXTURES[c] != null && !stale || !ASKED.add(c + 1) && !stale) continue;
            askedAt = now;
            ModNetwork.sendToServer(new RequestChartPacket(c + 1));
            return;
        }
    }

    public static void receive(ContinentChartPacket m) {
        int c = m.continent() - 1;
        if (c < 0 || c >= 4) return;
        byte[] raw;
        try (InflaterInputStream in = new InflaterInputStream(new ByteArrayInputStream(m.data()))) {
            raw = in.readNBytes(N * N * 2);
        } catch (IOException ex) {
            ProjectZero.LOGGER.warn("World chart: a broken chart arrived", ex);
            return;
        }
        if (raw.length < N * N * 2) return;
        NativeImage img = new NativeImage(N, N, true);
        for (int j = 0; j < N; j++) {
            for (int i = 0; i < N; i++) img.setPixelRGBA(i, j, pixel(raw, i, j, m.known(), c));
        }
        ResourceLocation id = ProjectZero.id("world_chart/" + m.continent());
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(img));
        TEXTURES[c] = id;
        KNOWN[c] = m.known();
    }

    private static int kind(byte[] raw, int i, int j) { return raw[Mth.clamp(j, 0, N - 1) * N + Mth.clamp(i, 0, N - 1)]; }
    private static int height(byte[] raw, int i, int j) { return raw[N * N + Mth.clamp(j, 0, N - 1) * N + Mth.clamp(i, 0, N - 1)] & 255; }
    private static boolean wet(int kind) { return kind == ContinentChart.DEEP || kind == ContinentChart.SEA; }

    /** Land lit from the northwest in steps, with a drawn coast; the chart ends in a ragged edge that runs out into the sea. */
    private static int pixel(byte[] raw, int i, int j, boolean known, int c) {
        double dx = (i + 0.5) / N * 2 - 1, dz = (j + 0.5) / N * 2 - 1;
        double a = Math.atan2(dz, dx), edge = 0.86 + 0.07 * Math.sin(a * 3 + c * 1.7) + 0.045 * Math.sin(a * 7 + c * 2.9) + 0.03 * Math.sin(a * 13 + c);
        double r = Math.sqrt(dx * dx + dz * dz);
        if (r > edge) return 0;
        int kind = kind(raw, i, j);
        boolean rim = r > edge - 0.035;
        if (wet(kind)) {
            if (rim) return 0;
            boolean coast = !wet(kind(raw, i - 1, j)) || !wet(kind(raw, i + 1, j)) || !wet(kind(raw, i, j - 1)) || !wet(kind(raw, i, j + 1));
            return abgr(coast ? 0x3C86A8 : COLORS[kind], coast ? 255 : 190);
        }
        if (rim) return abgr(known ? 0xD9C88E : 0x2C4560, 255);
        int rgb = COLORS[Mth.clamp(kind, 0, COLORS.length - 1)];
        if (!known) return abgr(((i + j) & 3) == 0 ? 0x22374F : rgb, 255);
        int slope = height(raw, i, j) - height(raw, i - 1, j - 1);
        float light = slope > 12 ? 1.28F : slope > 3 ? 1.12F : slope < -12 ? 0.66F : slope < -3 ? 0.84F : 1F;
        if (kind != ContinentChart.SNOW && height(raw, i, j) > 118) rgb = mix(rgb, 0xDDE3E8, 0.45F);
        return abgr(mul(rgb, light), 255);
    }

    private static int mul(int rgb, float f) {
        return Math.min(255, (int) ((rgb >> 16 & 255) * f)) << 16 | Math.min(255, (int) ((rgb >> 8 & 255) * f)) << 8 | Math.min(255, (int) ((rgb & 255) * f));
    }

    private static int mix(int a, int b, float t) {
        return (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255) << 16 | (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255) << 8 | (int) Mth.lerp(t, a & 255, b & 255);
    }

    private static int abgr(int rgb, int alpha) { return alpha << 24 | (rgb & 255) << 16 | rgb & 0xFF00 | rgb >> 16 & 255; }

    // ------------------------------------------------------------------ drawing

    /** Draws the chart in the map's box; returns what to say about the continent under the mouse, or null. */
    static List<Component> draw(GuiGraphics g, Font font, int x, int y, int w, int h, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        Continent here = mc.level == null ? null : Continent.of(mc.level);
        ask(here == null ? 1 : here.number());
        sea(g, x, y, w, h);
        int size = Math.min((int) (w * 0.30F), (int) (h * 0.50F));
        for (int c = 0; c < 3; c++) route(g, x, y, w, h, c, size);
        List<Component> tip = null;
        for (int c = 0; c < 4; c++) {
            int cx = x + Math.round(AT[c][0] * w), cy = y + Math.round(AT[c][1] * h) - 6;
            ContinentRules r = ContinentRules.byNumber(c + 1);
            SyncContinentsPacket.Entry e = ClientContinents.of(c + 1);
            boolean reached = e != null && e.reached();
            boolean over = Math.abs(mouseX - cx) < size / 2 && Math.abs(mouseY - cy) < size / 2 + 12;
            if (TEXTURES[c] != null) {
                g.blit(TEXTURES[c], cx - size / 2, cy - size / 2, size, size, 0, 0, N, N, N, N);
            } else {
                HudShapes.disc(g, cx, cy, size * 0.36F, 0xFF14283C);
                String dots = ".".repeat(1 + (int) (System.currentTimeMillis() / 400 % 3));
                g.drawCenteredString(font, dots, cx, cy - 4, 0xFF7FE8FF);
            }
            if (over) HudShapes.ring(g, cx, cy, size * 0.5F, size * 0.5F + 1, 0x803FD0FF);
            if (here != null && here.number() == c + 1 && mc.player != null) {
                float px = cx + Mth.clamp((float) mc.player.getX() / (N * ContinentChart.STEP), -0.46F, 0.46F) * size;
                float py = cy + Mth.clamp((float) mc.player.getZ() / (N * ContinentChart.STEP), -0.46F, 0.46F) * size;
                HudShapes.arrow(g, px, py, (float) Math.toRadians(mc.player.getYRot() - 180F), 4.5F, 0xFF3FD0FF, 0xFFFFFFFF, 0x90000000);
            }
            if (over) tip = tell(r, e);
        }
        for (int c = 0; c < 4; c++) { // the names last, so that no land covers them
            ContinentRules r = ContinentRules.byNumber(c + 1);
            SyncContinentsPacket.Entry e = ClientContinents.of(c + 1);
            boolean reached = e != null && e.reached();
            String name = (reached ? r.theme() : r.title()).getString().toUpperCase(Locale.ROOT);
            int half = font.width(name) / 2 + 5, cx = Mth.clamp(x + Math.round(AT[c][0] * w), x + half, x + w - half);
            int ty = y + Math.round(AT[c][1] * h) - 6 + size / 2 + 2;
            plate(g, font, name, cx, ty, reached ? 0xFFEAF7FF : 0xFF8FA6BC);
            String lv = Component.translatable("screen.projectzero.world_map.chart.level", r.band()).getString();
            plate(g, font, lv, cx, ty + 11, bandColor(r));
            if (e != null && e.seal()) seal(g, cx - font.width(lv) / 2F - 9, ty + 15);
        }
        return tip;
    }

    private static void plate(GuiGraphics g, Font font, String s, int cx, int y, int color) {
        int w = font.width(s);
        g.fill(cx - w / 2 - 3, y - 1, cx + w / 2 + 3, y + 10, 0xA0071321);
        g.drawString(font, s, cx - w / 2, y + 1, color, false);
    }

    /** Green while the player outlevels the land, then gold, then red. */
    private static int bandColor(ContinentRules r) {
        Minecraft mc = Minecraft.getInstance();
        int level = mc.player == null ? 1 : com.projectzero.client.ClientStatsCache.get().level();
        return level >= r.maxLevel() ? 0xFF66E0A0 : level >= r.minLevel() ? 0xFFFFD34D : 0xFFE06060;
    }

    /** The seal as the license carries it: a gold disc with a notched rim. */
    public static void seal(GuiGraphics g, float x, float y) {
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            HudShapes.disc(g, x + (float) Math.cos(a) * 3.6F, y + (float) Math.sin(a) * 3.6F, 1.3F, 0xFFB8862A);
        }
        HudShapes.disc(g, x, y, 3.8F, 0xFFFFD34D);
        HudShapes.diamond(g, x, y, 1.9F, 0xFF8A5E14, 0xFF8A5E14);
    }

    private static void sea(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFF0A2239);
        long t = System.currentTimeMillis() / 260;
        for (int j = 0; j < h; j += 14) {
            for (int i = (j * 37) % 53; i < w; i += 53) {
                int s = (int) ((i * 7L + j * 13L + t) % 40);
                if (s < 12) g.fill(x + i + s / 3, y + j + 5, x + i + s / 3 + 7, y + j + 6, 0x305FB4D8);
            }
        }
        for (int i = 1; i < 6; i++) g.fill(x + i * w / 6, y, x + i * w / 6 + 1, y + h, 0x143FD0FF);
        for (int j = 1; j < 4; j++) g.fill(x, y + j * h / 4, x + w, y + j * h / 4 + 1, 0x143FD0FF);
    }

    /** The plane's way from one continent to the next: bright once it is open to this player, with the plane on it. */
    private static void route(GuiGraphics g, int x, int y, int w, int h, int c, int size) {
        SyncContinentsPacket.Entry next = ClientContinents.of(c + 2);
        boolean open = next != null && next.open();
        double x0 = x + AT[c][0] * w, y0 = y + AT[c][1] * h - 6, x1 = x + AT[c + 1][0] * w, y1 = y + AT[c + 1][1] * h - 6;
        double len = Math.hypot(x1 - x0, y1 - y0), from = size * 0.30 / len, to = 1 - from, bow = (c % 2 == 0 ? -1 : 1) * len * 0.10;
        int steps = Math.max(8, (int) (len * (to - from) / 7));
        double[] a = null;
        for (int i = 0; i <= steps; i++) {
            double[] b = on(x0, y0, x1, y1, bow, from + (to - from) * i / steps);
            if (a != null && i % 2 == 1) HudShapes.line(g, (float) a[0], (float) a[1], (float) b[0], (float) b[1], 1.4F, open ? 0xE07FE8FF : 0x70607A90);
            a = b;
        }
        if (open) {
            double u = from + (to - from) * (System.currentTimeMillis() % 9000 / 9000D);
            double[] p = on(x0, y0, x1, y1, bow, u), q = on(x0, y0, x1, y1, bow, u + 0.02);
            HudShapes.arrow(g, (float) p[0], (float) p[1], (float) (Math.atan2(q[1] - p[1], q[0] - p[0]) + Math.PI / 2), 4F, 0xFFFFFFFF, 0xFF1B4C66, 0);
        } else {
            double[] p = on(x0, y0, x1, y1, bow, 0.5);
            float lx = (float) p[0], ly = (float) p[1];
            HudShapes.ring(g, lx, ly - 2.5F, 1.8F, 3.2F, 0xFF9FB4C8);
            g.fill((int) lx - 4, (int) ly - 2, (int) lx + 4, (int) ly + 5, 0xFF9FB4C8);
            g.fill((int) lx - 1, (int) ly, (int) lx + 1, (int) ly + 3, 0xFF14283C);
        }
    }

    private static double[] on(double x0, double y0, double x1, double y1, double bow, double t) {
        double len = Math.hypot(x1 - x0, y1 - y0), lift = 4 * t * (1 - t) * bow;
        return new double[]{x0 + (x1 - x0) * t - (y1 - y0) / len * lift, y0 + (y1 - y0) * t + (x1 - x0) / len * lift};
    }

    private static List<Component> tell(ContinentRules r, SyncContinentsPacket.Entry e) {
        List<Component> l = new ArrayList<>();
        l.add(r.title().copy().withStyle(ChatFormatting.AQUA));
        if (e == null || !e.reached()) l.add(Component.translatable("screen.projectzero.world_map.chart.unseen").withStyle(ChatFormatting.DARK_GRAY));
        else l.add(r.theme().copy().withStyle(ChatFormatting.WHITE));
        l.add(Component.translatable("screen.projectzero.world_map.chart.level", r.band()).withStyle(ChatFormatting.GOLD));
        if (r.trait() != HostileTrait.NONE) {
            l.add(Component.translatable("screen.projectzero.world_map.chart.trait", r.trait().text()).withStyle(ChatFormatting.RED));
            for (String s : wrap(r.trait().description().getString())) l.add(Component.literal(s).withStyle(ChatFormatting.GRAY));
            for (String s : wrap(r.trait().counter().getString())) l.add(Component.literal(s).withStyle(ChatFormatting.DARK_AQUA));
        }
        if (r.resists() != null && r.fears() != null) {
            l.add(Component.translatable("screen.projectzero.world_map.chart.leaning", tag(r.resists()), tag(r.fears())).withStyle(ChatFormatting.GRAY));
        }
        if (e == null) return l;
        if (e.seal()) l.add(Component.translatable("screen.projectzero.world_map.chart.sealed").withStyle(ChatFormatting.GOLD));
        else l.add(Component.translatable(e.bosses() ? "screen.projectzero.world_map.chart.seal_bosses" : "screen.projectzero.world_map.chart.seal_gates",
                e.done(), e.needed()).withStyle(ChatFormatting.YELLOW));
        for (EntityType<?> b : r.bossTypes()) {
            boolean beaten = e.beaten().contains(EntityType.getKey(b).toString());
            l.add(Component.literal(beaten ? "  + " : "  - ").append(beaten ? b.getDescription() : Component.literal("???"))
                    .withStyle(beaten ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        }
        if (!e.open()) l.add(Component.translatable("screen.projectzero.world_map.chart.closed", ContinentRules.byNumber(r.number() - 1).title()).withStyle(ChatFormatting.RED));
        return l;
    }

    private static Component tag(com.projectzero.affinity.DamageTag t) {
        return Component.literal(t.name().charAt(0) + t.name().substring(1).toLowerCase(Locale.ROOT));
    }

    private static List<String> wrap(String s) {
        List<String> out = new ArrayList<>();
        StringBuilder b = new StringBuilder();
        for (String word : s.split(" ")) {
            if (b.length() + word.length() > 42) {
                out.add(b.toString());
                b.setLength(0);
            }
            if (!b.isEmpty()) b.append(' ');
            b.append(word);
        }
        if (!b.isEmpty()) out.add(b.toString());
        return out;
    }
}
