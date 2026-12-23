package com.projectzero.client.menu;

import com.projectzero.client.SystemUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;

/** A real button (keyboard, narrator) with the System look: plain, one choice of a row, a tab, or a switch. */
class SysButton extends Button {
    enum Look { PLAIN, CHOICE, TAB, SWITCH }

    private final Look look;
    private final BooleanSupplier on, usable;

    SysButton(int x, int y, int w, int h, Component text, Look look, BooleanSupplier on, BooleanSupplier usable, Runnable press) {
        super(x, y, w, h, text, b -> press.run(), DEFAULT_NARRATION);
        this.look = look;
        this.on = on;
        this.usable = usable;
    }

    static SysButton plain(int x, int y, int w, int h, Component text, Runnable press) {
        return new SysButton(x, y, w, h, text, Look.PLAIN, () -> false, () -> true, press);
    }

    boolean on() {
        return on.getAsBoolean();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        active = usable.getAsBoolean();
        return super.mouseClicked(mx, my, button);
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
        active = usable.getAsBoolean();
        Font font = Minecraft.getInstance().font;
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        boolean hot = active && isHoveredOrFocused(), lit = on();
        switch (look) {
            case PLAIN -> {
                face(g, x, y, w, h, hot);
                if (hot) SystemUi.cornerTicks(g, x, y, w, h, 3, SystemUi.VALUE);
                label(g, font, x + w / 2, y + (h - 8) / 2, w - 6, !active ? SystemUi.LOCKED : hot ? SystemUi.HIGHLIGHT : SystemUi.VALUE);
            }
            case CHOICE -> {
                g.fill(x, y, x + w, y + h, lit || hot ? SystemUi.ROW_HOVER : SystemUi.ROW);
                g.renderOutline(x, y, w, h, lit || hot ? SystemUi.BORDER : SystemUi.BORDER_DIM);
                if (lit) g.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, SystemUi.BORDER);
                label(g, font, x + w / 2, y + (h - 8) / 2, w - 4, lit ? SystemUi.HIGHLIGHT : !active ? SystemUi.LOCKED : hot ? SystemUi.VALUE : SystemUi.MUTED);
            }
            case TAB -> SystemUi.tab(g, font, x, y, w, h, getMessage().getString(), lit, hot ? x + 1 : -1, y + 1);
            case SWITCH -> {
                g.fill(x, y, x + w, y + h, lit ? SystemUi.ROW_HOVER : SystemUi.PANEL_DEEP);
                g.renderOutline(x, y, w, h, lit || hot ? SystemUi.BORDER : SystemUi.BORDER_DIM);
                int kx = lit ? x + w - h : x + 2;
                g.fill(kx, y + 2, kx + h - 2, y + h - 2, !active ? SystemUi.LOCKED : lit ? SystemUi.LABEL : SystemUi.MUTED);
            }
        }
    }

    static void face(GuiGraphics g, int x, int y, int w, int h, boolean hot) {
        g.fill(x, y, x + w, y + h, hot ? SystemUi.ROW_HOVER : SystemUi.ROW);
        g.renderOutline(x, y, w, h, hot ? SystemUi.BORDER : SystemUi.BORDER_DIM);
        if (hot) g.fill(x + 1, y + 1, x + 3, y + h - 1, SystemUi.BORDER);
    }

    private void label(GuiGraphics g, Font font, int cx, int y, int room, int color) {
        String s = getMessage().getString();
        if (font.width(s) > room) s = font.plainSubstrByWidth(s, room - font.width("...")) + "...";
        g.drawString(font, s, cx - font.width(s) / 2, y, color, false);
    }
}
