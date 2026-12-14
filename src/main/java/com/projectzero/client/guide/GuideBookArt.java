package com.projectzero.client.guide;

import com.projectzero.ProjectZero;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * Sprite coordinates for The Hunter's Road book GUI (DESIGN-DOCUMENT.md §27).
 * Sheet: {@code textures/gui/guide/book.png} (512x256) and
 * {@code textures/gui/guide/chapter_icons.png} (168x24, 24x24 per icon in one row).
 */
public final class GuideBookArt {
    private GuideBookArt() {}

    public static final ResourceLocation BOOK_TEX = ProjectZero.id("textures/gui/guide/book.png");
    public static final int BOOK_W = 512;
    public static final int BOOK_H = 256;

    public static final ResourceLocation ICONS_TEX = ProjectZero.id("textures/gui/guide/chapter_icons.png");
    public static final int ICONS_W = 168;
    public static final int ICONS_H = 24;
    public static final int ICON_SIZE = 24;

    public record Sprite(int u, int v, int w, int h) {
        public void blit(GuiGraphics g, int x, int y) {
            g.blit(BOOK_TEX, x, y, u, v, w, h, BOOK_W, BOOK_H);
        }

        public void blitClipped(GuiGraphics g, int x, int y, int width, int height) {
            if (width <= 0 || height <= 0) return;
            g.blit(BOOK_TEX, x, y, u, v, Math.min(w, width), Math.min(h, height), BOOK_W, BOOK_H);
        }
    }

    public static final Sprite SPREAD         = new Sprite(0,   0,   300, 190);
    public static final Sprite TAB            = new Sprite(304, 0,   22,  20);
    public static final Sprite TAB_SELECTED   = new Sprite(328, 0,   26,  20);
    public static final Sprite TAB_SEALED     = new Sprite(356, 0,   22,  20);
    public static final Sprite STATE_LOCKED   = new Sprite(304, 24,  9,   9);
    public static final Sprite STATE_OPEN     = new Sprite(314, 24,  9,   9);
    public static final Sprite STATE_READY    = new Sprite(324, 24,  9,   9);
    public static final Sprite STATE_CLAIMED  = new Sprite(334, 24,  9,   9);
    public static final Sprite ROW_HOVER      = new Sprite(304, 36,  118, 12);
    public static final Sprite ROW_SELECTED   = new Sprite(304, 50,  118, 12);
    public static final Sprite CLAIM          = new Sprite(304, 64,  54,  18);
    public static final Sprite CLAIM_HOVER    = new Sprite(360, 64,  54,  18);
    public static final Sprite CLAIM_DISABLED = new Sprite(416, 64,  54,  18);
    public static final Sprite BAR_FRAME      = new Sprite(304, 86,  104, 7);
    public static final Sprite BAR_FILL       = new Sprite(304, 95,  100, 3);
    public static final Sprite ARROW_PREV     = new Sprite(412, 86,  14,  10);
    public static final Sprite ARROW_PREV_HOV = new Sprite(428, 86,  14,  10);
    public static final Sprite ARROW_NEXT     = new Sprite(444, 86,  14,  10);
    public static final Sprite ARROW_NEXT_HOV = new Sprite(460, 86,  14,  10);
    public static final Sprite STAMP_RECORDED = new Sprite(304, 102, 44,  44);
    public static final Sprite SEAL_WAX       = new Sprite(352, 102, 40,  44);
    public static final Sprite REWARD_SLOT    = new Sprite(396, 102, 20,  20);
    public static final Sprite DIVIDER        = new Sprite(304, 150, 120, 5);
    public static final Sprite GLINT          = new Sprite(420, 102, 16,  16);

    /** Draws one of the 4 glint animation frames (u += 16 per frame, looping every 3 ticks). */
    public static void blitGlint(GuiGraphics g, int x, int y, int tickCount) {
        int frame = (tickCount / 3) & 3;
        g.blit(BOOK_TEX, x, y, GLINT.u() + frame * 16, GLINT.v(), GLINT.w(), GLINT.h(), BOOK_W, BOOK_H);
    }

    /** Draws one 24x24 chapter icon from {@code chapter_icons.png}. */
    public static void blitChapterIcon(GuiGraphics g, int iconIndex, int x, int y) {
        int clamped = Math.max(0, Math.min(6, iconIndex));
        g.blit(ICONS_TEX, x, y, clamped * ICON_SIZE, 0, ICON_SIZE, ICON_SIZE, ICONS_W, ICONS_H);
    }
}
