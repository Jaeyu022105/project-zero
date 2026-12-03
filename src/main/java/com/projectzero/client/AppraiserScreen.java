package com.projectzero.client;

import com.projectzero.association.AssociationRules;
import com.projectzero.association.HunterRank;
import com.projectzero.materials.MaterialRules;
import com.projectzero.network.AppraiseActionPacket;
import com.projectzero.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * System-styled material appraisal window opened by talking to an Association Appraiser NPC
 * (DESIGN-DOCUMENT.md §16c). Click to sell one, shift-click to sell the stack, or SELL ALL.
 */
public class AppraiserScreen extends Screen {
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

    private static final int SELL_GRID_Y = 66, SELL_ROW = 33, SELL_SLOT_H = 29;

    private final int entityId;

    public AppraiserScreen(int entityId) {
        super(Component.literal("Material Appraisal"));
        this.entityId = entityId;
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
        g.fill(x + 12, y + H - 28, x + W - 12, y + H - 27, DIVIDER);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = (width - W) / 2, y = (height - H) / 2;
        g.drawCenteredString(font, "MATERIAL APPRAISAL", width / 2, y + 9, LABEL);
        g.drawString(font, "Click an item to sell one. Shift-click sells the stack.", x + 20, y + 38, MUTED, false);

        HunterRank rank = HunterRank.E;
        try {
            rank = HunterRank.valueOf(ClientAssociationCache.rank());
        } catch (IllegalArgumentException ignored) {}
        g.drawString(font, "RANK RATE: " + rank.name(), x + 20, y + 51, LABEL, false);

        button(g, x + W - 128, y + H - 23, 108, 18, "SELL ALL", mx, my);

        var p = minecraft.player;
        if (p != null) {
            ItemStack hovered = ItemStack.EMPTY;
            for (int i = 0; i < Math.min(36, p.getInventory().getContainerSize()); i++) {
                ItemStack st = p.getInventory().getItem(i);
                int row = i / 9, col = i % 9;
                int sx = x + 18 + col * 36, sy = y + SELL_GRID_Y + row * SELL_ROW;
                boolean over = mx >= sx && mx < sx + 32 && my >= sy && my < sy + SELL_SLOT_H;
                int base = MaterialRules.sellValue(st.getItem());
                int price = base > 0 ? AssociationRules.sellPrice(base, rank) : 0;
                g.fill(sx, sy, sx + 32, sy + SELL_SLOT_H, over ? SLOT_HOVER : SLOT);
                g.renderOutline(sx, sy, 32, SELL_SLOT_H, price > 0 ? BORDER_DIM : 0xFF14283A);
                g.renderItem(st, sx + 8, sy + 2);
                g.renderItemDecorations(font, st, sx + 8, sy + 2);
                if (price > 0) {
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

        g.drawString(font, "MARKS", x + 20, y + H - 18, LABEL, false);
        g.drawString(font, String.valueOf(ClientWalletCache.balance()), x + 20 + font.width("MARKS") + 6, y + H - 18, HIGHLIGHT, false);
    }

    private void button(GuiGraphics g, int bx, int by, int bw, int bh, String text, int mx, int my) {
        boolean over = mx >= bx && mx < bx + bw && my >= by && my < by + bh;
        g.fill(bx, by, bx + bw, by + bh, over ? SLOT_HOVER : SLOT);
        g.renderOutline(bx, by, bw, bh, over ? BORDER : BORDER_DIM);
        g.drawCenteredString(font, text, bx + bw / 2, by + (bh - 8) / 2, over ? HIGHLIGHT : VALUE);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn != 0) return super.mouseClicked(mx, my, btn);
        int x = (width - W) / 2, y = (height - H) / 2;
        if (mx >= x + W - 128 && mx < x + W - 20 && my >= y + H - 23 && my < y + H - 5) {
            ModNetwork.sendToServer(new AppraiseActionPacket(entityId, AppraiseActionPacket.ACTION_SELL_ALL, 0, 0));
            return true;
        }
        var p = minecraft.player;
        if (p != null) {
            for (int i = 0; i < Math.min(36, p.getInventory().getContainerSize()); i++) {
                int row = i / 9, col = i % 9;
                int sx = x + 18 + col * 36, sy = y + SELL_GRID_Y + row * SELL_ROW;
                if (mx >= sx && mx < sx + 32 && my >= sy && my < sy + SELL_SLOT_H) {
                    ItemStack st = p.getInventory().getItem(i);
                    if (MaterialRules.sellValue(st.getItem()) > 0) {
                        ModNetwork.sendToServer(new AppraiseActionPacket(
                                entityId, AppraiseActionPacket.ACTION_SELL_SLOT, i, hasShiftDown() ? st.getCount() : 1));
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
