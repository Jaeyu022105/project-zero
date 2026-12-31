package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.client.menu.FloatingPanel;
import com.projectzero.gates.red.RedGateService;
import com.projectzero.network.SyncSuddenPacket;
import com.projectzero.sudden.SuddenKind;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;

/**
 * The Sudden Quest's small window: it slides in from the edge, counts down along its foot, flares when something counts and turns
 * gold or grey at the end. It hangs under the Daily Rite's window when that is up.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SuddenOverlay {
    private SuddenOverlay() {}

    private static final int BG = 0x0A1220, ORANGE = 0xFFA23C, RED = 0xFF4A4A, GOLD = 0xFFD34D, GREY = 0x8090A0, WHITE = 0xFFFFFF, TRACK = 0x2F4A70;
    private static final int W = 150, X = 8, H = 40;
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
                ((LayeredDraw) f.get(mc.gui)).add(SuddenOverlay::render);
                break;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            ProjectZero.LOGGER.warn("SuddenOverlay: could not attach to Gui LayeredDraw", e);
        }
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) { ClientSuddenCache.clear(); }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        SyncSuddenPacket q = ClientSuddenCache.get();
        SuddenKind kind = q == null ? null : SuddenKind.byOrdinal(q.kind());
        if (kind == null || mc.player == null || mc.options.hideGui || FloatingPanel.isLookedAt()) return;
        long t = Util.getMillis();
        boolean runs = q.state() == SyncSuddenPacket.RUNNING, won = q.state() == SyncSuddenPacket.DONE;
        float in = Mth.clamp((t - ClientSuddenCache.since) / 320F, 0, 1), out = runs ? 1 : Mth.clamp((ClientSuddenCache.STAYS - (t - ClientSuddenCache.heard)) / 400F, 0, 1);
        in = 1 - (1 - in) * (1 - in) * (1 - in);
        out = out * out * (3 - 2 * out);
        float left = runs ? Math.max(0, q.left() - (t - ClientSuddenCache.heard) / 1000F) : 0;
        boolean hurry = runs && left <= 30;
        int edge = won ? GOLD : !runs ? GREY : hurry && t % 1000 < 500 ? WHITE : hurry || kind == SuddenKind.BETRAYED ? RED : ORANGE;
        int y = mc.level != null && mc.level.dimension().equals(RedGateService.RED_GATE) ? 84 : 54;
        if (ClientRiteCache.get().active() && (ClientRiteCache.remaining() > 0 || ClientRiteCache.get().reckoning() > 0)) y += 58;
        g.pose().pushPose();
        g.pose().translate(-(W + X + 4) * (1 - in * out), 0, 0);
        float flare = Mth.clamp(1 - (t - ClientSuddenCache.counted) / 450F, 0, 1);
        g.fill(X - 1, y - 1, X + W + 1, y + H + 1, argb(edge, 0.3F + 0.5F * flare));
        g.fill(X, y, X + W, y + H, argb(BG, 0.9F));
        if (flare > 0) g.fill(X, y, X + W, y + H, argb(edge, 0.28F * flare));
        g.renderOutline(X, y, W, H, argb(edge, 1));
        SystemUi.cornerTicks(g, X, y, W, H, 5, 0xFFFFFFFF);
        g.fill(X + 5, y + 4, X + 14, y + 13, argb(edge, 1));
        g.drawString(mc.font, "!", X + 9, y + 5, 0xFF0A1220, false);
        g.drawString(mc.font, Component.translatable(won ? "sudden.projectzero.done" : runs ? "sudden.projectzero.title" : "sudden.projectzero.over"), X + 18, y + 5, argb(edge == WHITE ? RED : edge, 1), false);
        if (runs) {
            int s = Mth.ceil(left);
            String clock = s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
            g.drawString(mc.font, clock, X + W - 6 - mc.font.width(clock), y + 5, argb(hurry ? RED : WHITE, 1), false);
        }
        String n = kind.boss() ? "" : q.have() + "/" + q.goal();
        String line = Component.translatable("sudden.projectzero." + kind.id + ".goal").getString();
        g.drawString(mc.font, mc.font.plainSubstrByWidth(line, W - 16 - mc.font.width(n)), X + 6, y + 18, argb(runs || won ? WHITE : GREY, 1), false);
        g.drawString(mc.font, n, X + W - 6 - mc.font.width(n), y + 18, argb(edge == WHITE ? RED : edge, 1), false);
        int w = W - 12;
        if (!kind.boss()) bar(g, y + 29, w, q.have() / (float) Math.max(1, q.goal()), edge == WHITE ? RED : edge);
        bar(g, y + 34, w, runs ? left / Math.max(1, q.total()) : won ? 1 : 0, won ? GOLD : hurry ? RED : 0x3FD0FF);
        g.pose().popPose();
    }

    private static void bar(GuiGraphics g, int y, int w, float share, int rgb) {
        g.fill(X + 6, y, X + 6 + w, y + 2, argb(TRACK, 1));
        g.fill(X + 6, y, X + 6 + Math.round(w * Mth.clamp(share, 0, 1)), y + 2, argb(rgb, 1));
    }

    private static int argb(int rgb, float a) { return Mth.clamp(Math.round(a * 255), 4, 255) << 24 | rgb & 0xFFFFFF; }
}
