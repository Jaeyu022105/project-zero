package com.projectzero.client;

import com.projectzero.gates.GateRank;
import com.projectzero.leveling.LevelingRules;
import com.projectzero.network.OpenRankingPacket.GuildRow;
import com.projectzero.network.OpenRankingPacket.Row;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.List;

/**
 * Hunter Association Ranking window, opened from the ranking board in the Association hall.
 * Supports two tabs: HUNTERS (top hunters by level, §16c) and GUILDS (top guilds by clears,
 * highest gate rank cleared, and level, §23d).
 */
public class RankingScreen extends Screen {
    static final int W = 312, H = 262;
    private static final int ROW_TOP = 76, ROW_H = 14;

    private static final int PANEL = 0xE00A1220;
    private static final int PANEL_DEEP = 0xF0060C16;
    private static final int GLOW = 0x553FD0FF;
    private static final int BORDER = 0xFF3FD0FF;
    private static final int BORDER_DIM = 0xFF1F5A78;
    private static final int DIVIDER = 0x803FD0FF;
    private static final int LABEL = 0xFF7FE8FF;
    private static final int VALUE = 0xFFFFFFFF;
    private static final int MUTED = 0xFF8090A0;
    private static final int HIGHLIGHT = 0xFFFFD34D;
    private static final int BAR_BG = 0xFF1A2A3A;
    private static final int ROW_ALT = 0x200F2A40;
    private static final int ROW_SELF = 0x4018A0D0;
    private static final int[] PODIUM = {0xFFFFD34D, 0xFFC8D6E0, 0xFFD08A4C};

    private final List<Row> top;
    private final Row self;
    private final int total;
    private final List<GuildRow> topGuilds;
    private final int totalGuilds;
    private boolean guildsTab = false;
    private long openedAt = System.currentTimeMillis();

    public RankingScreen(List<Row> top, Row self, int total, List<GuildRow> topGuilds, int totalGuilds) {
        super(Component.literal("Hunter Rankings"));
        this.top = top;
        this.self = self;
        this.total = total;
        this.topGuilds = topGuilds;
        this.totalGuilds = totalGuilds;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        if (!com.projectzero.client.menu.FloatingPanel.painting()) super.renderBackground(g, mx, my, pt);
        int x = (width - W) / 2, y = (height - H) / 2;
        g.fill(x - 3, y - 3, x + W + 3, y + H + 3, GLOW);
        com.projectzero.client.menu.PanelTransitions.note(g, x - 3, y - 3, W + 6, H + 6);
        g.fill(x - 1, y - 1, x + W + 1, y + H + 1, BORDER);
        g.fill(x, y, x + W, y + H, PANEL);
        g.fill(x, y, x + W, y + 26, PANEL_DEEP);
        corner(g, x - 1, y - 1, 1, 1);
        corner(g, x + W, y - 1, -1, 1);
        corner(g, x - 1, y + H, 1, -1);
        corner(g, x + W, y + H, -1, -1);
        g.fill(x + 12, y + 26, x + W - 12, y + 27, DIVIDER);
        g.fill(x + 12, y + ROW_TOP - 4, x + W - 12, y + ROW_TOP - 3, DIVIDER);
        g.fill(x + 12, y + H - 20, x + W - 12, y + H - 19, DIVIDER);
    }

    private static void corner(GuiGraphics g, int x, int y, int dx, int dy) {
        int x0 = dx > 0 ? x : x - 7, y0 = dy > 0 ? y : y - 7;
        g.fill(x0, dy > 0 ? y : y - 1, x0 + 8, (dy > 0 ? y : y - 1) + 2, 0xFFBFF4FF);
        g.fill(dx > 0 ? x : x - 1, y0, (dx > 0 ? x : x - 1) + 2, y0 + 8, 0xFFBFF4FF);
    }

    private void drawTab(GuiGraphics g, int x, int y, int w, int h, String label, boolean active, boolean hover) {
        g.fill(x, y, x + w, y + h, active ? 0x553FD0FF : (hover ? 0x303FD0FF : PANEL_DEEP));
        g.renderOutline(x, y, w, h, active ? BORDER : BORDER_DIM);
        g.drawCenteredString(font, label, x + w / 2, y + 3, active ? VALUE : (hover ? LABEL : MUTED));
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = (width - W) / 2, y = (height - H) / 2;
        g.drawCenteredString(font, guildsTab ? "GUILD RANKINGS" : "HUNTER RANKINGS", width / 2, y + 9, LABEL);

        // Tabs: HUNTERS | GUILDS
        int tabY = y + 31, tabW = 76, tabH = 14;
        int t1x = x + W / 2 - tabW - 4;
        int t2x = x + W / 2 + 4;
        drawTab(g, t1x, tabY, tabW, tabH, "HUNTERS", !guildsTab, in(mx, my, t1x, tabY, tabW, tabH));
        drawTab(g, t2x, tabY, tabW, tabH, "GUILDS", guildsTab, in(mx, my, t2x, tabY, tabW, tabH));

        String sub = guildsTab
                ? "ASSOCIATION REGISTRY  ·  " + totalGuilds + (totalGuilds == 1 ? " GUILD" : " GUILDS")
                : "ASSOCIATION REGISTRY  ·  " + total + (total == 1 ? " HUNTER" : " HUNTERS");
        g.drawCenteredString(font, sub, width / 2, y + 49, MUTED);

        float age = (System.currentTimeMillis() - openedAt) / 50F;
        int hy = y + 61;

        if (!guildsTab) {
            g.drawString(font, "#", x + 18, hy, LABEL, false);
            g.drawString(font, "HUNTER", x + 44, hy, LABEL, false);
            g.drawString(font, "RANK", x + 182, hy, LABEL, false);
            g.drawString(font, "LV", x + W - 18 - font.width("LV"), hy, LABEL, false);

            if (top.isEmpty()) {
                g.drawCenteredString(font, "No hunters on record.", width / 2, y + ROW_TOP + 30, MUTED);
            }
            int topLevel = 1;
            for (Row r : top) topLevel = Math.max(topLevel, r.level());
            for (int i = 0; i < top.size(); i++) {
                renderHunterRow(g, x, y + ROW_TOP + i * ROW_H, top.get(i), i, age, topLevel);
            }
            if (self != null) {
                int sy = y + ROW_TOP + top.size() * ROW_H + 2;
                g.drawCenteredString(font, "· · ·", width / 2, sy, BORDER_DIM);
                renderHunterRow(g, x, sy + 10, self, top.size() + 1, age, topLevel);
            }
            g.drawString(font, "Rank follows level. Climb by clearing gates.", x + 14, y + H - 13, MUTED, false);
        } else {
            g.drawString(font, "#", x + 18, hy, LABEL, false);
            g.drawString(font, "GUILD", x + 44, hy, LABEL, false);
            g.drawString(font, "CLEARS", x + 182, hy, LABEL, false);
            g.drawString(font, "BEST", x + 234, hy, LABEL, false);
            g.drawString(font, "LV", x + W - 18 - font.width("LV"), hy, LABEL, false);

            if (topGuilds.isEmpty()) {
                g.drawCenteredString(font, "No registered guilds yet.", width / 2, y + ROW_TOP + 30, MUTED);
            }
            for (int i = 0; i < topGuilds.size(); i++) {
                renderGuildRow(g, x, y + ROW_TOP + i * ROW_H, topGuilds.get(i), i, age);
            }
            g.drawString(font, "Sorted by gate clears, highest gate cleared, and level.", x + 14, y + H - 13, MUTED, false);
        }
    }

    private void renderHunterRow(GuiGraphics g, int x, int y, Row r, int index, float age, int topLevel) {
        float t = Mth.clamp((age - index * 1.2F) / 6F, 0F, 1F);
        if (t <= 0F) return;
        float ease = 1F - (1F - t) * (1F - t) * (1F - t);
        int slide = Math.round((1F - ease) * -24F);
        if (Math.round(ease * 255F) < 8) return;
        g.pose().pushPose();
        g.pose().translate(slide, 0, 0);

        int left = x + 12, right = x + W - 12;
        if (r.you()) {
            g.fill(left, y - 3, right, y + ROW_H - 4, fade(ROW_SELF, ease));
            g.fill(left, y - 3, left + 2, y + ROW_H - 4, fade(BORDER, ease));
        } else if (index % 2 == 1) {
            g.fill(left, y - 3, right, y + ROW_H - 4, fade(ROW_ALT, ease));
        }

        drawPlace(g, x, y, r.place(), ease);

        String name = font.plainSubstrByWidth(r.name(), 124);
        g.drawString(font, name, x + 44, y, fade(r.you() ? HIGHLIGHT : VALUE, ease), false);
        if (r.you()) {
            int cx = x + 48 + font.width(name);
            g.fill(cx, y - 1, cx + font.width("YOU") + 4, y + 9, fade(0x803FD0FF, ease));
            g.drawString(font, "YOU", cx + 2, y, fade(PANEL_DEEP | 0xFF000000, ease), false);
        }

        int rankColor = rankColor(r.rank());
        int bx = x + 188;
        g.fill(bx, y - 2, bx + 13, y + 10, fade(0xFF0E2234, ease));
        g.renderOutline(bx, y - 2, 13, 12, fade(rankColor, ease));
        g.drawCenteredString(font, r.rank(), bx + 7, y, fade(rankColor, ease));

        String lv = String.valueOf(r.level());
        g.drawString(font, lv, right - 6 - font.width(lv), y, fade(VALUE, ease), false);
        int barX = x + 212, barW = 48;
        float fill = Mth.clamp(r.level() / (float) Math.max(topLevel, LevelingRules.MAX_LEVEL / 4), 0F, 1F);
        g.fill(barX, y + 3, barX + barW, y + 5, fade(BAR_BG, ease));
        g.fill(barX, y + 3, barX + Math.max(1, Math.round(barW * fill)), y + 5, fade(rankColor, ease));

        g.pose().popPose();
    }

    private void renderGuildRow(GuiGraphics g, int x, int y, GuildRow r, int index, float age) {
        float t = Mth.clamp((age - index * 1.2F) / 6F, 0F, 1F);
        if (t <= 0F) return;
        float ease = 1F - (1F - t) * (1F - t) * (1F - t);
        int slide = Math.round((1F - ease) * -24F);
        if (Math.round(ease * 255F) < 8) return;
        g.pose().pushPose();
        g.pose().translate(slide, 0, 0);

        int left = x + 12, right = x + W - 12;
        if (r.yours()) {
            g.fill(left, y - 3, right, y + ROW_H - 4, fade(ROW_SELF, ease));
            g.fill(left, y - 3, left + 2, y + ROW_H - 4, fade(BORDER, ease));
        } else if (index % 2 == 1) {
            g.fill(left, y - 3, right, y + ROW_H - 4, fade(ROW_ALT, ease));
        }

        drawPlace(g, x, y, r.place(), ease);

        String label = "[" + r.tag() + "] " + r.name();
        String trimmed = font.plainSubstrByWidth(label, 134);
        g.drawString(font, trimmed, x + 44, y, fade(r.yours() ? HIGHLIGHT : VALUE, ease), false);

        g.drawString(font, String.valueOf(r.clears()), x + 190, y, fade(VALUE, ease), false);

        int bestColor = rankColor(r.bestGate());
        int bx = x + 238;
        g.fill(bx, y - 2, bx + 13, y + 10, fade(0xFF0E2234, ease));
        g.renderOutline(bx, y - 2, 13, 12, fade(bestColor, ease));
        g.drawCenteredString(font, r.bestGate(), bx + 7, y, fade(bestColor, ease));

        String lv = String.valueOf(r.level());
        g.drawString(font, lv, right - 6 - font.width(lv), y, fade(LABEL, ease), false);
        g.pose().popPose();
    }

    private void drawPlace(GuiGraphics g, int x, int y, int placeNum, float ease) {
        String place = String.valueOf(placeNum);
        if (placeNum <= 3) {
            int c = PODIUM[placeNum - 1];
            slantedBadge(g, x + 14, y - 2, 20, 11, fade(c & 0x60FFFFFF, ease), fade(c, ease));
            g.drawCenteredString(font, place, x + 24, y, fade(c, ease));
        } else {
            g.drawCenteredString(font, place, x + 24, y, fade(MUTED, ease));
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            int x = (width - W) / 2, y = (height - H) / 2;
            int tabY = y + 31, tabW = 76, tabH = 14;
            int t1x = x + W / 2 - tabW - 4;
            int t2x = x + W / 2 + 4;
            if (in(mx, my, t1x, tabY, tabW, tabH) && guildsTab) {
                guildsTab = false;
                openedAt = System.currentTimeMillis();
                return true;
            }
            if (in(mx, my, t2x, tabY, tabW, tabH) && !guildsTab) {
                guildsTab = true;
                openedAt = System.currentTimeMillis();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static void slantedBadge(GuiGraphics g, int x, int y, int w, int h, int fill, int edge) {
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
        g.fill(x, y, x + w - 3, y + 1, edge);
        g.fill(x, y + h - 1, x + w, y + h, edge);
        g.fill(x, y, x + 1, y + h, edge);
        g.fill(x + w - 1, y + 3, x + w, y + h, edge);
        g.fill(x + w - 3, y + 1, x + w - 2, y + 2, edge);
        g.fill(x + w - 2, y + 2, x + w - 1, y + 3, edge);
    }

    private static int rankColor(String rank) {
        GateRank r = GateRank.byName(rank);
        return r != null ? r.argb() : MUTED;
    }

    private static int fade(int argb, float k) {
        int a = Math.round(((argb >>> 24) & 0xFF) * k);
        return (Math.max(a, 4) << 24) | (argb & 0xFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
