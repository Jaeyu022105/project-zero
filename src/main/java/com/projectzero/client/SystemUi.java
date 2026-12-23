package com.projectzero.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Shared drawing kit for System-style windows (see the system-ui-style skill). One palette and one
 * set of frame, tab, button, chip and scrollbar shapes so every screen reads as the same System.
 * {@link StatusScreen} is the visual reference; new or restyled screens should draw through here
 * instead of copying colors.
 */
public final class SystemUi {
    private SystemUi() {}

    // Palette (ARGB).
    public static final int PANEL = 0xE00A1220;
    public static final int PANEL_DEEP = 0xF0060C16;
    public static final int GLOW = 0x553FD0FF;
    public static final int GLOW_SOFT = 0x223FD0FF;
    public static final int BORDER = 0xFF3FD0FF;
    public static final int BORDER_DIM = 0xFF1F5A78;
    public static final int DIVIDER = 0x803FD0FF;
    public static final int LABEL = 0xFF7FE8FF;
    public static final int VALUE = 0xFFFFFFFF;
    public static final int MUTED = 0xFF8090A0;
    public static final int HIGHLIGHT = 0xFFFFD34D;
    public static final int LOCKED = 0xFF556270;
    public static final int DANGER = 0xFFE06060;
    public static final int GOOD = 0xFF66E0A0;
    public static final int ROW = 0xFF0E1C2C;
    public static final int ROW_HOVER = 0xFF16324A;
    public static final int ROW_DISABLED = 0xFF0A111A;
    public static final int BAR_BG = 0xFF1A2A3A;

    /** Full window: soft outer glow, panel, cyan border, white corner ticks. */
    public static void window(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x - 3, y - 3, x + w + 3, y + h + 3, GLOW_SOFT);
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, GLOW);
        g.fill(x, y, x + w, y + h, PANEL);
        g.renderOutline(x, y, w, h, BORDER);
        cornerTicks(g, x, y, w, h, 7, VALUE);
        com.projectzero.client.menu.PanelTransitions.note(g, x - 3, y - 3, w + 6, h + 6);
    }

    /**
     * The System pop-up of the opening screens: dark glass with fine scan lines, a double frame broken at the
     * bottom, square corner studs and a boxed title with a "!" seal. {@code title} may be null. The title box
     * takes the first 32 pixels.
     */
    public static void systemFrame(GuiGraphics g, Font font, int x, int y, int w, int h, String title) {
        g.fill(x - 3, y - 3, x + w + 3, y + h + 3, GLOW_SOFT);
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, GLOW_SOFT);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, GLOW);
        g.fillGradient(x, y, x + w, y + h, 0xE8123050, 0xF0060E1C);
        for (int yy = y + 1; yy < y + h; yy += 3) g.fill(x, yy, x + w, yy + 1, 0x0C3FD0FF);
        g.renderOutline(x, y, w, h, 0xFF9BE8FF);
        g.renderOutline(x + 4, y + 4, w - 8, h - 8, 0x703FD0FF);
        g.fill(x + w / 2 - 26, y + h - 5, x + w / 2 + 26, y + h - 4, 0xF0081424);
        for (int i = 0; i < 4; i++) {
            int sx = (i & 1) == 0 ? x + 4 : x + w - 10, sy = i < 2 ? y + 4 : y + h - 10;
            g.fill(sx, sy, sx + 6, sy + 6, 0xF0081424);
            g.renderOutline(sx + 1, sy + 1, 4, 4, BORDER);
        }
        if (title != null) {
            String caps = title.toUpperCase(java.util.Locale.ROOT);
            int bw = font.width(caps) + 34, bx = x + (w - bw) / 2, by = y + 9;
            g.fill(bx, by, bx + bw, by + 18, 0xFF0A1C30);
            g.renderOutline(bx, by, bw, 18, 0xFF9BE8FF);
            g.fill(bx + 4, by + 3, bx + 16, by + 15, BORDER);
            g.drawString(font, "!", bx + 9, by + 5, 0xFF06121E, false);
            g.drawString(font, caps, bx + 24, by + 5, 0xFFE8FAFF, false);
        }
        com.projectzero.client.menu.PanelTransitions.note(g, x - 3, y - 3, w + 6, h + 6);
    }

    /** Window plus a centered caps header with a divider under it. Returns the y below the divider. */
    public static int window(GuiGraphics g, Font font, int x, int y, int w, int h, String title) {
        window(g, x, y, w, h);
        header(g, font, x, y, w, title);
        return y + 25;
    }

    /** Centered caps header with small flanking accents and a divider at y + 24. */
    public static void header(GuiGraphics g, Font font, int x, int y, int w, String title) {
        String caps = title.toUpperCase();
        int tw = font.width(caps);
        int cx = x + w / 2;
        g.drawString(font, caps, cx - tw / 2, y + 9, LABEL, false);
        // Flanking accents: short lines with a dot, like a System readout bracket.
        int ay = y + 12;
        int gap = tw / 2 + 8;
        g.fill(cx - gap - 18, ay, cx - gap - 2, ay + 1, DIVIDER);
        g.fill(cx + gap + 2, ay, cx + gap + 18, ay + 1, DIVIDER);
        g.fill(cx - gap - 1, ay - 1, cx - gap + 1, ay + 2, BORDER);
        g.fill(cx + gap - 1, ay - 1, cx + gap + 1, ay + 2, BORDER);
        divider(g, x + 10, y + 24, w - 20);
    }

    /** A divider that fades out at both ends. */
    public static void divider(GuiGraphics g, int x, int y, int w) {
        int fade = Math.min(24, w / 4);
        g.fill(x + fade, y, x + w - fade, y + 1, DIVIDER);
        // fillGradient is vertical only, so fade the ends in 2px steps.
        for (int i = 0; i < fade; i += 2) {
            int a = (0x80 * (i + 1)) / fade;
            int c = (a << 24) | 0x3FD0FF;
            g.fill(x + i, y, x + i + 2, y + 1, c);
            g.fill(x + w - i - 2, y, x + w - i, y + 1, c);
        }
    }

    public static void cornerTicks(GuiGraphics g, int x, int y, int w, int h, int t, int color) {
        g.fill(x, y, x + t, y + 1, color);                 g.fill(x, y, x + 1, y + t, color);
        g.fill(x + w - t, y, x + w, y + 1, color);         g.fill(x + w - 1, y, x + w, y + t, color);
        g.fill(x, y + h - 1, x + t, y + h, color);         g.fill(x, y + h - t, x + 1, y + h, color);
        g.fill(x + w - t, y + h - 1, x + w, y + h, color); g.fill(x + w - 1, y + h - t, x + w, y + h, color);
    }

    /** Inset bay: deeper panel with a dim outline. */
    public static void inset(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, PANEL_DEEP);
        g.renderOutline(x, y, w, h, BORDER_DIM);
    }

    /** List row: hover lifts it and adds a cyan bar on the left edge. */
    public static void row(GuiGraphics g, int x, int y, int w, int h, boolean hover, boolean disabled) {
        g.fill(x, y, x + w, y + h, disabled ? ROW_DISABLED : (hover ? ROW_HOVER : ROW));
        g.renderOutline(x, y, w, h, disabled ? 0xFF14202C : (hover ? BORDER : BORDER_DIM));
        if (hover && !disabled) g.fill(x + 1, y + 1, x + 3, y + h - 1, BORDER);
    }

    public static boolean over(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Flat System button. Returns whether the mouse is over it. */
    public static boolean button(GuiGraphics g, Font font, int x, int y, int w, int h, String text,
                                 double mx, double my, boolean enabled) {
        boolean over = enabled && over(mx, my, x, y, w, h);
        g.fill(x, y, x + w, y + h, !enabled ? ROW_DISABLED : (over ? ROW_HOVER : ROW));
        g.renderOutline(x, y, w, h, !enabled ? 0xFF14202C : (over ? BORDER : BORDER_DIM));
        if (over) cornerTicks(g, x, y, w, h, 3, VALUE);
        g.drawCenteredString(font, text, x + w / 2, y + (h - 8) / 2, !enabled ? LOCKED : (over ? HIGHLIGHT : VALUE));
        return over;
    }

    /**
     * Tab in a tab strip. The active tab opens into the content below (no bottom edge) and gets a
     * bright top line; inactive tabs sit slightly lower and dimmer.
     */
    public static void tab(GuiGraphics g, Font font, int x, int y, int w, int h, String text,
                           boolean active, double mx, double my) {
        boolean over = over(mx, my, x, y, w, h);
        int top = active ? y : y + 2;
        g.fill(x, top, x + w, y + h, active ? PANEL : (over ? ROW_HOVER : ROW));
        int edge = active ? BORDER : (over ? BORDER : BORDER_DIM);
        g.fill(x, top, x + w, top + 1, edge);
        g.fill(x, top, x + 1, y + h, edge);
        g.fill(x + w - 1, top, x + w, y + h, edge);
        if (active) g.fill(x + 2, top + 1, x + w - 2, top + 2, GLOW);
        else g.fill(x, y + h - 1, x + w, y + h, BORDER_DIM);
        g.drawCenteredString(font, text, x + w / 2, top + (y + h - top - 8) / 2 + 1,
                active ? HIGHLIGHT : (over ? VALUE : MUTED));
    }

    /** Underline the full tab strip, leaving a gap under the active tab. */
    public static void tabBaseline(GuiGraphics g, int x, int y, int w, int activeX, int activeW) {
        g.fill(x, y, activeX, y + 1, BORDER);
        g.fill(activeX + activeW, y, x + w, y + 1, BORDER);
    }

    /** Small tag such as "WEAK: FROST". Returns its width so callers can flow chips in a line. */
    public static int chip(GuiGraphics g, Font font, int x, int y, String text, int color) {
        int w = font.width(text) + 6;
        g.fill(x, y, x + w, y + 10, (0x30 << 24) | (color & 0xFFFFFF));
        g.renderOutline(x, y, w, 10, (0x90 << 24) | (color & 0xFFFFFF));
        g.drawString(font, text, x + 3, y + 1, color, false);
        return w;
    }

    /** Thin vertical scrollbar. {@code first} and {@code visible} are in rows. */
    public static void scrollbar(GuiGraphics g, int x, int y, int h, int first, int visible, int total) {
        if (total <= visible) return;
        g.fill(x, y, x + 2, y + h, BAR_BG);
        int thumbH = Math.max(10, h * visible / total);
        int maxFirst = total - visible;
        int thumbY = y + (h - thumbH) * first / Math.max(1, maxFirst);
        g.fill(x, thumbY, x + 2, thumbY + thumbH, BORDER);
    }

    /** Scales the alpha channel of an ARGB color by {@code alpha} (0-255). */
    public static int alpha(int argb, int alpha) {
        int a = (argb >>> 24) & 0xFF;
        return ((a * alpha / 255) << 24) | (argb & 0x00FFFFFF);
    }
}
