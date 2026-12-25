package com.projectzero.client.menu;

import com.projectzero.ProjectZero;
import com.projectzero.client.SystemUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** The picture while a world opens: the night gate, the world's name, how far along it is and a tip. */
final class LoadingArt {
    private LoadingArt() {}

    private static final ResourceLocation NIGHT = ProjectZero.id("textures/gui/menu/night.png");
    private static final int TIPS = 10;
    private static float shown;
    private static long lastDrawn;

    /** @param progress 0 to 1, or below 0 when there is nothing to measure */
    static void draw(GuiGraphics g, int w, int h, float progress, Component what) {
        Font font = Minecraft.getInstance().font;
        long now = net.minecraft.Util.getMillis();
        if (now - lastDrawn > 3000L) shown = 0F;
        lastDrawn = now;
        float t = PanelFx.seconds();
        float drift = Ease.sin(t * .2F) * .008F;
        MenuBackdrop.cover(g, NIGHT, w, h, 1.03F, drift, 0F, .85F);
        MenuScene.gateGlow(w, h, t, 0x78BEFF, 1.03F, drift);
        g.fillGradient(0, h * 37 / 50, w, h, 0x00060C16, 0xF0060C16); // starts below the gate, so its ring stays one even light
        int left = Math.max(12, w / 16), right = w - left, base = h - Math.max(44, h / 7);

        IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        String name = server != null ? server.getWorldData().getLevelName() : "";
        if (!name.isEmpty()) big(g, font, font.plainSubstrByWidth(name, (right - left) / 2 - 24), left, base - 32, 0xFFFFFFFF);
        g.drawString(font, what, left, base - 11, SystemUi.LABEL, false);
        g.fill(left, base, right, base + 2, SystemUi.BAR_BG);
        if (progress >= 0F) {
            shown = Math.max(shown, shown + (progress - shown) * .15F);
            int x = left + Math.round((right - left) * Math.min(1F, shown));
            g.fill(left, base, x, base + 2, SystemUi.BORDER);
            g.fill(x - 1, base - 2, x + 1, base + 4, SystemUi.VALUE);
            String pct = Math.round(shown * 100F) + "%";
            big(g, font, pct, right - font.width(pct) * 2, base - 24, 0xFFFFFFFF);
        } else {
            int span = (right - left) / 5, x = left + (int) ((Ease.sin(t * 2.2F) * .5F + .5F) * (right - left - span));
            g.fill(x, base, x + span, base + 2, SystemUi.BORDER);
        }
        int tip = (int) (now / 7000L % TIPS);
        int ty = base + 10;
        for (var line : font.split(Component.translatable("screen.projectzero.tip." + tip), right - left)) {
            g.drawString(font, line, left, ty, SystemUi.MUTED, false);
            ty += 10;
        }
    }

    private static void big(GuiGraphics g, Font font, String s, int x, int y, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0F);
        g.pose().scale(2F, 2F, 1F);
        g.drawString(font, s, 0, 0, color, true);
        g.pose().popPose();
    }

    static Component stage(int percent) {
        return Component.translatable("screen.projectzero.loading." + (percent < 5 ? "opening" : percent < 60 ? "terrain" : percent < 95 ? "monsters" : "ready"));
    }
}
