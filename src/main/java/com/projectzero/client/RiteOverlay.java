package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.client.menu.FloatingPanel;
import com.projectzero.gates.red.RedGateService;
import com.projectzero.network.SyncRitePacket;
import com.projectzero.rite.RiteRules;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;

/**
 * The Daily Rite's small window under the player frame: three goals with a bar each. It comes up when something counts, at dawn
 * and near the end of an unfinished day, and folds away again. While a Reckoning runs it is a red clock instead.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class RiteOverlay {
    private RiteOverlay() {}

    private static final int BG = 0x0A1220, GLOW = 0x3FD0FF, RED = 0xFF4A4A, LABEL = 0x7FE8FF, WHITE = 0xFFFFFF, GOLD = 0xFFD34D, TRACK = 0x2F4A70;
    private static final int W = 132, X = 8, LAST_CALL = 2400;
    private static boolean installed;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (installed || mc.gui == null) return;
        installed = true;
        try {
            for (Field f : Gui.class.getDeclaredFields()) {
                if (f.getType() != LayeredDraw.class) continue;
                f.setAccessible(true);
                ((LayeredDraw) f.get(mc.gui)).add(RiteOverlay::render);
                break;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            ProjectZero.LOGGER.warn("RiteOverlay: could not attach to Gui LayeredDraw", e);
        }
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        SyncRitePacket r = ClientRiteCache.get();
        if (mc.player == null || mc.level == null || mc.options.hideGui || !r.active() || FloatingPanel.isLookedAt()) return;
        int y = mc.level.dimension().equals(RedGateService.RED_GATE) ? 84 : 54;
        if (r.reckoning() > 0) { reckoning(g, mc.font, r, y); return; }
        long left = RiteRules.DAY - Math.floorMod(mc.level.getDayTime(), (long) RiteRules.DAY);
        boolean lastCall = !r.done() && left <= LAST_CALL && mc.level.dimensionType().natural();
        float a = lastCall ? 1F : Mth.clamp(ClientRiteCache.remaining() / 600F, 0F, 1F);
        if (a < 0.05F) return;
        int h = r.done() ? 27 : 52;
        frame(g, y, h, lastCall ? RED : GLOW, a);
        Component head = r.done() ? Component.translatable("hud.projectzero.rite.done") : lastCall ? Component.translatable("hud.projectzero.rite.dawn_in", clock((int) (left / 20)))
                : Component.translatable("hud.projectzero.rite");
        g.drawString(mc.font, head, X + 6, y + 5, ink(lastCall ? RED : r.done() ? GOLD : LABEL, a), false);
        if (r.done()) {
            g.drawString(mc.font, Component.translatable("hud.projectzero.rite.streak", r.streak()), X + 6, y + 15, ink(WHITE, a), false);
            return;
        }
        row(g, mc.font, y + 16, "hud.projectzero.rite.fight", r.fought(), r.fights(), a);
        row(g, mc.font, y + 27, "hud.projectzero.rite.gather", r.gathered(), r.gathers(), a);
        row(g, mc.font, y + 38, "hud.projectzero.rite.walk", r.walked(), r.steps(), a);
    }

    private static void row(GuiGraphics g, Font font, int y, String key, int have, int need, float a) {
        g.drawString(font, Component.translatable(key), X + 6, y, ink(WHITE, a), false);
        String n = have + "/" + need;
        g.drawString(font, n, X + W - 6 - font.width(n), y, ink(LABEL, a), false);
        int w = W - 12, full = Math.round(w * Mth.clamp(have / (float) Math.max(1, need), 0F, 1F));
        g.fill(X + 6, y + 8, X + 6 + w, y + 9, ink(TRACK, a));
        g.fill(X + 6, y + 8, X + 6 + full, y + 9, ink(GLOW, a));
    }

    private static void reckoning(GuiGraphics g, Font font, SyncRitePacket r, int y) {
        boolean open = r.reckoning() == 2;
        frame(g, y, 38, RED, 1F);
        g.drawString(font, Component.translatable("hud.projectzero.reckoning"), X + 6, y + 5, ink(RED, 1F), false);
        String t = clock(r.clock());
        if (open || r.clock() > 0) g.drawString(font, t, X + W - 6 - font.width(t), y + 5, ink(WHITE, 1F), false);
        Component line = !open ? Component.translatable(r.clock() > 0 ? "hud.projectzero.reckoning.soon" : "hud.projectzero.reckoning.wait")
                : r.outside() > 0 ? Component.translatable("hud.projectzero.reckoning.outside", r.outside()) : Component.translatable("hud.projectzero.reckoning.foes", r.foes());
        g.drawString(font, line, X + 6, y + 17, ink(r.outside() > 0 ? GOLD : WHITE, 1F), false);
        int w = W - 12, full = Math.round(w * r.clock() / (float) (open ? RiteRules.RECKONING_SECONDS : RiteRules.WARNING_SECONDS));
        g.fill(X + 6, y + 30, X + 6 + w, y + 32, ink(TRACK, 1F));
        g.fill(X + 6, y + 30, X + 6 + full, y + 32, ink(RED, 1F));
    }

    private static void frame(GuiGraphics g, int y, int h, int edge, float a) {
        g.fill(X - 1, y - 1, X + W + 1, y + h + 1, argb(edge, 0.33F * a));
        g.fill(X, y, X + W, y + h, argb(BG, 0.88F * a));
        int line = ink(edge, a);
        g.fill(X, y, X + W, y + 1, line);
        g.fill(X, y + h - 1, X + W, y + h, line);
        g.fill(X, y, X + 1, y + h, line);
        g.fill(X + W - 1, y, X + W, y + h, line);
    }

    private static String clock(int seconds) { return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60; }
    private static int ink(int rgb, float a) { return argb(rgb, a); }
    private static int argb(int rgb, float a) { return Mth.clamp(Math.round(a * 255), 4, 255) << 24 | rgb; }
}
