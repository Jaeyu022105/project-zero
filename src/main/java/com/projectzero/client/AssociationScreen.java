package com.projectzero.client;

import com.projectzero.materials.MaterialRules;
import com.projectzero.network.AssociationActionPacket;
import com.projectzero.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/**
 * Hunter Association counter window: register, sell materials, take quests.
 * Drawn in the System look (see StatusScreen and the system-ui-style skill). Layout and click
 * regions are fixed in a 360x250 window; buttons are drawn and hit-tested here.
 */
public class AssociationScreen extends Screen {
    private static final int W = 360, H = 250;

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
    private static final int SLOT = 0xFF0E1C2C;
    private static final int SLOT_HOVER = 0xFF16324A;

    private static final String[] TABS = {"REGISTER", "SELL", "QUESTS"};
    private static final int[] TAB_X = {20, 112, 180};

    private static final int SELL_GRID_Y = 78, SELL_ROW = 33, SELL_SLOT_H = 29;

    private final BlockPos desk;
    private int tab;

    public AssociationScreen(BlockPos desk) {
        super(Component.literal("Hunter Association"));
        this.desk = desk;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        int x = (width - W) / 2, y = (height - H) / 2;
        g.fill(x - 3, y - 3, x + W + 3, y + H + 3, GLOW);
        g.fill(x - 1, y - 1, x + W + 1, y + H + 1, BORDER);
        g.fill(x, y, x + W, y + H, PANEL);
        g.fill(x, y, x + W, y + 26, PANEL_DEEP);
        g.fill(x + 12, y + 26, x + W - 12, y + 27, DIVIDER);
        g.fill(x + 12, y + 52, x + W - 12, y + 53, DIVIDER);
        g.fill(x + 12, y + H - 28, x + W - 12, y + H - 27, DIVIDER);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = (width - W) / 2, y = (height - H) / 2;
        g.drawCenteredString(font, "HUNTER ASSOCIATION", width / 2, y + 9, LABEL);

        for (int i = 0; i < TABS.length; i++) {
            int tx = x + TAB_X[i], tw = font.width(TABS[i]);
            boolean active = tab == i;
            boolean hover = my >= y + 28 && my < y + 50 && mx >= tx - 4 && mx < tx + tw + 4;
            g.drawString(font, TABS[i], tx, y + 36, active ? BORDER : hover ? VALUE : MUTED, false);
            if (active) g.fill(tx - 2, y + 48, tx + tw + 2, y + 50, BORDER);
        }

        if (tab == 0) renderRegister(g, x, y, mx, my);
        else if (tab == 1) renderSell(g, x, y, mx, my);
        else renderQuests(g, x, y, mx, my);

        g.drawString(font, "MARKS", x + 20, y + H - 18, LABEL, false);
        g.drawString(font, String.valueOf(ClientWalletCache.balance()), x + 20 + font.width("MARKS") + 6, y + H - 18, HIGHLIGHT, false);
    }

    private void renderRegister(GuiGraphics g, int x, int y, int mx, int my) {
        boolean registered = ClientAssociationCache.registered();
        g.drawString(font, "HUNTER RANK", x + 20, y + 68, LABEL, false);
        g.drawString(font, registered ? ClientAssociationCache.rank() : "Unregistered", x + 110, y + 68, registered ? VALUE : MUTED, false);
        g.drawString(font, "Your rank follows your level.", x + 20, y + 86, MUTED, false);
        String label = !registered ? "REGISTER  (FREE)" : ClientAssociationCache.hasLicense() ? "LICENSE ACTIVE" : "REISSUE  (250 MARKS)";
        button(g, x + 20, y + 112, 170, 25, label, mx, my, registered && ClientAssociationCache.hasLicense());
    }

    private void renderSell(GuiGraphics g, int x, int y, int mx, int my) {
        g.drawString(font, "Click an item to sell one. Shift-click sells the stack.", x + 20, y + 62, MUTED, false);
        // SELL ALL sits in the footer, right of MARKS, so the help line has the full width.
        button(g, x + W - 128, y + H - 23, 108, 18, "SELL ALL", mx, my, false);
        var p = minecraft.player;
        if (p == null) return;
        ItemStack hovered = ItemStack.EMPTY;
        for (int i = 0; i < Math.min(36, p.getInventory().getContainerSize()); i++) {
            ItemStack st = p.getInventory().getItem(i);
            int row = i / 9, col = i % 9;
            int sx = x + 18 + col * 36, sy = y + SELL_GRID_Y + row * SELL_ROW;
            boolean over = mx >= sx && mx < sx + 32 && my >= sy && my < sy + SELL_SLOT_H;
            int price = MaterialRules.sellValue(st.getItem());
            g.fill(sx, sy, sx + 32, sy + SELL_SLOT_H, over ? SLOT_HOVER : SLOT);
            g.renderOutline(sx, sy, 32, SELL_SLOT_H, price > 0 ? BORDER_DIM : 0xFF14283A);
            g.renderItem(st, sx + 8, sy + 2);
            g.renderItemDecorations(font, st, sx + 8, sy + 2);
            if (price > 0) {
                // Price under the icon, small, so it never collides with the stack count.
                String text = price + "M";
                g.pose().pushPose();
                g.pose().translate(sx + 16, sy + 20, 200);
                g.pose().scale(0.75F, 0.75F, 1F);
                g.drawString(font, text, -font.width(text) / 2, 0, HIGHLIGHT, true);
                g.pose().popPose();
            }
            if (over && !st.isEmpty()) hovered = st;
        }
        if (!hovered.isEmpty()) g.renderTooltip(font, hovered, mx, my);
    }

    private void renderQuests(GuiGraphics g, int x, int y, int mx, int my) {
        var p = minecraft.player;
        if (p != null) {
            var rank = com.projectzero.association.HunterRank.valueOf(ClientAssociationCache.rank());
            var eligible = com.projectzero.association.QuestTemplate.STARTERS.stream()
                    .filter(q -> q.minimumRank().ordinal() <= rank.ordinal()).toList();
            int day = (int) (p.level().getDayTime() / 24000L);
            int start = eligible.isEmpty() ? 0 : Math.floorMod(day * 3 + p.getUUID().hashCode(), eligible.size());
            for (int i = 0; i < Math.min(3, eligible.size()); i++) {
                var q = eligible.get((start + i) % eligible.size());
                int yy = y + 62 + i * 34;
                g.drawString(font, String.valueOf(q.type()).toUpperCase(Locale.ROOT), x + 20, yy - 4, LABEL, false);
                g.drawString(font, pretty(q.id()) + "  x" + q.count(), x + 20, yy + 7, VALUE, false);
                g.drawString(font, q.rewardMarks() + " Marks", x + 200, yy + 7, HIGHLIGHT, false);
                button(g, x + 278, yy - 5, 60, 20, "TAKE", mx, my, false);
            }
        }
        g.drawString(font, "One active quest. Offers refresh each day.", x + 20, y + 169, MUTED, false);
        button(g, x + 20, y + 184, 144, 22, "DELIVER ACTIVE", mx, my, false);
        button(g, x + 176, y + 184, 164, 22, "CLAIM COMPLETED", mx, my, false);
    }

    private static String pretty(String id) {
        String s = id.replace('_', ' ');
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, String label, int mx, int my, boolean disabled) {
        boolean hover = !disabled && mx >= x && mx < x + w && my >= y && my < y + h;
        g.fill(x, y, x + w, y + h, hover ? 0xFF16324A : 0xFF0E2234);
        g.renderOutline(x, y, w, h, disabled ? BORDER_DIM : BORDER);
        if (hover) g.fill(x + 1, y + 1, x + w - 1, y + 2, GLOW);
        g.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2, disabled ? MUTED : VALUE);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        int x = (width - W) / 2, y = (height - H) / 2;
        if (my >= y + 28 && my < y + 50) {
            if (mx < x + 105) tab = 0;
            else if (mx < x + 170) tab = 1;
            else tab = 2;
            return true;
        }
        if (tab == 0 && mx >= x + 20 && mx < x + 190 && my >= y + 112 && my < y + 137) {
            ModNetwork.sendToServer(new AssociationActionPacket(desk, 0, 0, 0));
            return true;
        }
        if (tab == 1 && mx >= x + W - 128 && mx < x + W - 20 && my >= y + H - 23 && my < y + H - 5) {
            ModNetwork.sendToServer(new AssociationActionPacket(desk, 2, 0, 64));
            return true;
        }
        if (tab == 1) {
            int col = (int) Math.floor((mx - (x + 18)) / 36), row = (int) Math.floor((my - (y + SELL_GRID_Y)) / SELL_ROW);
            boolean inSlot = (mx - (x + 18)) - col * 36 < 32 && (my - (y + SELL_GRID_Y)) - row * SELL_ROW < SELL_SLOT_H;
            if (col >= 0 && col < 9 && row >= 0 && row < 4 && inSlot) {
                int slot = row * 9 + col;
                ModNetwork.sendToServer(new AssociationActionPacket(desk, 1, slot, hasShiftDown() ? 64 : 1));
                return true;
            }
        }
        if (tab == 2 && my >= y + 57 && my < y + 160 && mx >= x + 278 && mx < x + 340) {
            int index = (int) ((my - (y + 57)) / 34);
            ModNetwork.sendToServer(new AssociationActionPacket(desk, 3, index, 0));
            return true;
        }
        if (tab == 2 && my >= y + 184 && my < y + 206) {
            ModNetwork.sendToServer(new AssociationActionPacket(desk, mx < x + 170 ? 4 : 5, 0, 0));
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
