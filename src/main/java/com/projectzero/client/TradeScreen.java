package com.projectzero.client;

import com.projectzero.association.AssociationRules;
import com.projectzero.association.HunterRank;
import com.projectzero.association.hall.MaterialExchange;
import com.projectzero.association.shop.ShopOffer;
import com.projectzero.materials.MaterialRules;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.TradeActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * System-styled buy/sell trade screen for the Association Appraiser (DESIGN-DOCUMENT.md §16c):
 * tab strip, offer rows with price and stock badges, and a sell grid priced at the player's rank.
 */
public class TradeScreen extends Screen {
    private static final int W = 380, H = 264;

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
    private static final int LOCKED = 0xFF556270;
    private static final int SLOT = 0xFF0E1C2C;
    private static final int SLOT_HOVER = 0xFF16324A;
    private static final int SLOT_DISABLED = 0xFF0A111A;

    private static final int TAB_Y = 30, TAB_H = 18, TAB_W = 86;
    private static final int SELL_GRID_Y = 76, SELL_ROW = 34, SELL_SLOT_H = 30;
    private static final int BUY_LIST_Y = 66, BUY_ROW_H = 21, BUY_VISIBLE = 8;

    private final int entityId;
    private final String shopId;
    private List<ShopOffer> offers;
    private int[] stock;
    private boolean sellTab = false;
    private int scrollOffset = 0;

    public TradeScreen(int entityId, String shopId, List<ShopOffer> offers, int[] stock) {
        super(Component.translatable("screen.projectzero.trade.title"));
        this.entityId = entityId;
        this.shopId = shopId;
        this.offers = offers;
        this.stock = stock;
    }

    public int entityId() {
        return entityId;
    }

    public void updateOffers(List<ShopOffer> offers, int[] stock) {
        this.offers = offers;
        this.stock = stock;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        int x = (width - W) / 2, y = (height - H) / 2;
        SystemUi.window(g, x, y, W, H);
        g.fill(x + 1, y + 1, x + W - 1, y + 24, PANEL_DEEP);
        SystemUi.divider(g, x + 12, y + H - 28, W - 24);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = (width - W) / 2, y = (height - H) / 2;
        SystemUi.header(g, font, x, y, W, Component.translatable("screen.projectzero.trade.shop." + shopId).getString());

        // Tab strip: BUY | SELL, with the active tab opening into the content.
        int buyX = x + 18, sellX = x + 18 + TAB_W + 4;
        SystemUi.tab(g, font, buyX, y + TAB_Y, TAB_W, TAB_H, "BUY", !sellTab, mx, my);
        if (buysMaterials()) SystemUi.tab(g, font, sellX, y + TAB_Y, TAB_W, TAB_H, "SELL", sellTab, mx, my);
        int activeX = sellTab ? sellX : buyX;
        SystemUi.tabBaseline(g, x + 12, y + TAB_Y + TAB_H, W - 24, activeX, TAB_W);

        HunterRank rank = currentRank();
        int badgeW = 16;
        int badgeX = x + W - 20 - badgeW;
        g.drawString(font, "RANK", badgeX - font.width("RANK") - 5, y + TAB_Y + 5, LABEL, false);
        g.fill(badgeX, y + TAB_Y + 1, badgeX + badgeW, y + TAB_Y + TAB_H - 3, PANEL_DEEP);
        g.renderOutline(badgeX, y + TAB_Y + 1, badgeW, TAB_H - 4, HIGHLIGHT);
        g.drawCenteredString(font, rank.name(), badgeX + badgeW / 2, y + TAB_Y + 5, HIGHLIGHT);

        if (sellTab) {
            renderSellTab(g, x, y, mx, my, rank);
        } else {
            renderBuyTab(g, x, y, mx, my, rank);
        }

        // Wallet footer
        g.drawString(font, "MARKS", x + 20, y + H - 18, LABEL, false);
        g.drawString(font, String.valueOf(ClientWalletCache.balance()),
                x + 20 + font.width("MARKS") + 6, y + H - 18, HIGHLIGHT, false);
    }

    private void renderBuyTab(GuiGraphics g, int x, int y, int mx, int my, HunterRank rank) {
        g.drawString(font, "Click to buy 1. Shift-click to buy 5.", x + 18, y + 53, MUTED, false);

        ItemStack hovered = ItemStack.EMPTY;
        int listX = x + 18;
        int listW = W - 36;
        int maxScroll = Math.max(0, offers.size() - BUY_VISIBLE);
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));

        long wallet = ClientWalletCache.balance();

        for (int row = 0; row < BUY_VISIBLE && (row + scrollOffset) < offers.size(); row++) {
            int idx = row + scrollOffset;
            ShopOffer offer = offers.get(idx);
            int left = idx < stock.length ? stock[idx] : 0;
            boolean rankLocked = rank.ordinal() < offer.minimumRank().ordinal();
            boolean standingLocked = offer.minStanding() != null
                    && !ClientStandingCache.band(offer.minStanding().factionId()).atLeast(offer.minStanding().minBand());
            boolean locked = rankLocked || standingLocked;
            boolean outOfStock = left <= 0;
            boolean canAfford = wallet >= offer.price();
            boolean enabled = !locked && !outOfStock && canAfford;

            int ry = y + BUY_LIST_Y + row * BUY_ROW_H;
            boolean over = mx >= listX && mx < listX + listW - 6 && my >= ry && my < ry + BUY_ROW_H - 2;

            SystemUi.row(g, listX, ry, listW - 6, BUY_ROW_H - 2, over, locked || outOfStock);

            ItemStack stack = offer.createStack();
            g.renderItem(stack, listX + 4, ry + 1);
            g.renderItemDecorations(font, stack, listX + 4, ry + 1);

            String name = stack.getHoverName().getString();
            if (offer.count() > 1) {
                name = name + " x" + offer.count();
            }
            g.drawString(font, name, listX + 26, ry + 6, locked ? LOCKED : (outOfStock ? MUTED : VALUE), false);

            int rowRight = listX + listW - 6;
            if (rankLocked) {
                String req = offer.minimumRank().name() + "-RANK";
                int cw = font.width(req) + 6;
                SystemUi.chip(g, font, rowRight - cw - 6, ry + 4, req, LOCKED);
            } else if (standingLocked) {
                String req = offer.minStanding().minBand().displayName().getString().toUpperCase();
                int cw = font.width(req) + 6;
                SystemUi.chip(g, font, rowRight - cw - 6, ry + 4, req, LOCKED);
            } else {
                // Stock badge: a chip that dims as the day's stock runs out.
                String stockStr = outOfStock ? "SOLD OUT" : left + "/" + offer.stockPerDay();
                int stockColor = outOfStock ? MUTED : (left * 3 <= offer.stockPerDay() ? HIGHLIGHT : LABEL);
                int cw = font.width(stockStr) + 6;
                SystemUi.chip(g, font, rowRight - cw - 6, ry + 4, stockStr, stockColor);

                String priceStr = offer.price() + " M";
                int priceColor = canAfford && !outOfStock ? HIGHLIGHT : SystemUi.DANGER;
                g.drawString(font, priceStr, rowRight - 70 - font.width(priceStr), ry + 6, priceColor, false);
            }

            if (over && !stack.isEmpty()) {
                hovered = stack;
            }
        }

        SystemUi.scrollbar(g, listX + listW - 3, y + BUY_LIST_Y, BUY_VISIBLE * BUY_ROW_H - 2,
                scrollOffset, BUY_VISIBLE, offers.size());

        if (!hovered.isEmpty()) {
            g.renderTooltip(font, hovered, mx, my);
        }
    }

    private void renderSellTab(GuiGraphics g, int x, int y, int mx, int my, HunterRank rank) {
        g.drawString(font, "Click to sell 1. Shift-click sells the stack.", x + 18, y + 53, MUTED, false);
        renderDemand(g, x, y);
        button(g, x + W - 128, y + H - 23, 108, 18, "SELL ALL", mx, my);

        var p = minecraft == null ? null : minecraft.player;
        if (p == null) return;

        ItemStack hovered = ItemStack.EMPTY;
        for (int i = 0; i < Math.min(36, p.getInventory().getContainerSize()); i++) {
            ItemStack st = p.getInventory().getItem(i);
            int row = i / 9, col = i % 9;
            int sx = x + 26 + col * 36, sy = y + SELL_GRID_Y + row * SELL_ROW;
            boolean over = mx >= sx && mx < sx + 32 && my >= sy && my < sy + SELL_SLOT_H;
            int base = MaterialRules.sellValue(st.getItem());
            var assocBand = ClientStandingCache.band(com.projectzero.standing.StandingService.FACTION_ASSOCIATION);
            int price = base > 0
                    ? com.projectzero.standing.StandingRules.sellPrice(MaterialExchange.price(shopId, st.getItem(), rank, p.level()), assocBand)
                    : 0;

            boolean sellable = price > 0;
            g.fill(sx, sy, sx + 32, sy + SELL_SLOT_H, !sellable ? SLOT_DISABLED : (over ? SLOT_HOVER : SLOT));
            g.renderOutline(sx, sy, 32, SELL_SLOT_H, !sellable ? 0xFF14283A : (over ? BORDER : BORDER_DIM));
            if (over && sellable) SystemUi.cornerTicks(g, sx, sy, 32, SELL_SLOT_H, 3, VALUE);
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

    private boolean buysMaterials() {
        return MaterialExchange.buysMaterials(shopId);
    }

    /** The exchange's wants of the day: small icons under the sell grid. */
    private void renderDemand(GuiGraphics g, int x, int y) {
        if (!MaterialExchange.is(shopId) || minecraft == null || minecraft.level == null) return;
        Component label = Component.translatable("screen.projectzero.trade.demand");
        int dx = x + 26, dy = y + SELL_GRID_Y + 4 * SELL_ROW + 2;
        g.drawString(font, label, dx, dy + 4, HIGHLIGHT, false);
        dx += font.width(label) + 6;
        for (var item : MaterialExchange.demand(MaterialExchange.hallTier(shopId), minecraft.level)) {
            g.renderItem(new ItemStack(item), dx, dy);
            dx += 20;
        }
    }

    private void button(GuiGraphics g, int bx, int by, int bw, int bh, String text, int mx, int my) {
        SystemUi.button(g, font, bx, by, bw, bh, text, mx, my, true);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (!sellTab && offers.size() > BUY_VISIBLE) {
            int maxScroll = offers.size() - BUY_VISIBLE;
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset - (int) Math.signum(scrollY)));
            return true;
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
        if (btn != 0) return super.mouseClicked(mx, my, btn);
        int x = (width - W) / 2, y = (height - H) / 2;

        // Tab clicks
        if (my >= y + TAB_Y && my < y + TAB_Y + TAB_H) {
            if (mx >= x + 18 && mx < x + 18 + TAB_W) {
                sellTab = false;
                return true;
            }
            if (buysMaterials() && mx >= x + 18 + TAB_W + 4 && mx < x + 18 + TAB_W * 2 + 4) {
                sellTab = true;
                return true;
            }
        }

        if (sellTab) {
            if (mx >= x + W - 128 && mx < x + W - 20 && my >= y + H - 23 && my < y + H - 5) {
                ModNetwork.sendToServer(new TradeActionPacket(entityId, TradeActionPacket.ACTION_SELL_ALL, 0, 0));
                return true;
            }
            var p = minecraft == null ? null : minecraft.player;
            if (p != null) {
                for (int i = 0; i < Math.min(36, p.getInventory().getContainerSize()); i++) {
                    int row = i / 9, col = i % 9;
                    int sx = x + 26 + col * 36, sy = y + SELL_GRID_Y + row * SELL_ROW;
                    if (mx >= sx && mx < sx + 32 && my >= sy && my < sy + SELL_SLOT_H) {
                        ItemStack st = p.getInventory().getItem(i);
                        if (MaterialRules.sellValue(st.getItem()) > 0) {
                            ModNetwork.sendToServer(new TradeActionPacket(
                                    entityId, TradeActionPacket.ACTION_SELL_SLOT, i, hasShiftDown() ? st.getCount() : 1));
                            return true;
                        }
                    }
                }
            }
        } else {
            int listX = x + 18;
            int listW = W - 36;
            HunterRank rank = currentRank();
            for (int row = 0; row < BUY_VISIBLE && (row + scrollOffset) < offers.size(); row++) {
                int idx = row + scrollOffset;
                int ry = y + BUY_LIST_Y + row * BUY_ROW_H;
                if (mx >= listX && mx < listX + listW - 6 && my >= ry && my < ry + BUY_ROW_H - 2) {
                    ShopOffer offer = offers.get(idx);
                    int left = idx < stock.length ? stock[idx] : 0;
                    boolean standingOk = offer.minStanding() == null
                            || ClientStandingCache.band(offer.minStanding().factionId()).atLeast(offer.minStanding().minBand());
                    if (rank.ordinal() >= offer.minimumRank().ordinal() && standingOk && left > 0) {
                        int qty = hasShiftDown() ? AssociationRules.BUY_SHIFT_COUNT : 1;
                        ModNetwork.sendToServer(new TradeActionPacket(entityId, TradeActionPacket.ACTION_BUY, idx, qty));
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    private static HunterRank currentRank() {
        try {
            return HunterRank.valueOf(ClientAssociationCache.rank());
        } catch (IllegalArgumentException ignored) {
            return HunterRank.E;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
