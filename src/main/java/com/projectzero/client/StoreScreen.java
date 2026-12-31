package com.projectzero.client;

import com.projectzero.client.menu.FloatingPanel;
import com.projectzero.materials.MaterialRules;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.StoreActionPacket;
import com.projectzero.network.SyncStorePacket;
import com.projectzero.store.StoreRules;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** The System store: today's eight wares as cards to buy, and the pack to sell from (DESIGN-DOCUMENT.md §51c). */
public class StoreScreen extends Screen {
    private static final int W = 372, H = 224;
    private static final int CARD_W = 84, CARD_H = 72, CARD_X = 12, CARD_Y = 52, GAP = 4;
    private static final int SLOT = 32, SLOT_X = 24, SLOT_Y = 56;

    private SyncStorePacket data;
    private boolean selling;
    private int left, top;
    private final long opened = Util.getMillis();
    /** The last one opened: it may float in the air instead of being the game's screen. */
    private static StoreScreen shown;
    private int bought = -1;
    private long boughtAt;

    public StoreScreen(SyncStorePacket data) {
        super(Component.translatable("screen.projectzero.store"));
        this.data = data;
    }

    public static void receive(SyncStorePacket m) {
        Minecraft mc = Minecraft.getInstance();
        StoreScreen s = shown;
        if (s != null && (mc.screen == s || FloatingPanel.hosts(s))) {
            // whichever line went down is the one that was sold: its card flashes
            for (int i = 0; i < Math.min(m.left().length, s.data.left().length); i++) if (m.left()[i] < s.data.left()[i]) { s.bought = i; s.boughtAt = Util.getMillis(); }
            s.data = m;
        } else if (m.show()) FloatingPanel.show(shown = new StoreScreen(m), W, H);
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        if (!FloatingPanel.painting()) super.renderBackground(g, mx, my, pt);
        SystemUi.window(g, left, top, W, H);
        g.fill(left + 1, top + 1, left + W - 1, top + 24, SystemUi.PANEL_DEEP);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        SystemUi.header(g, font, left, top, W, getTitle().getString());
        SystemUi.button(g, font, left + 10, top + 6, 44, 14, Component.translatable("screen.projectzero.store.back").getString(), mx, my, true);
        int tab = left + 12;
        SystemUi.tab(g, font, tab, top + 29, 70, 16, Component.translatable("screen.projectzero.store.buy").getString(), !selling, mx, my);
        SystemUi.tab(g, font, tab + 74, top + 29, 70, 16, Component.translatable("screen.projectzero.store.sell").getString(), selling, mx, my);
        SystemUi.tabBaseline(g, left + 10, top + 45, W - 20, selling ? tab + 74 : tab, 70);
        String purse = ClientWalletCache.balance() + " M";
        g.drawString(font, purse, left + W - 14 - font.width(purse), top + 33, SystemUi.HIGHLIGHT, false);
        ItemStack over = selling ? pack(g, mx, my) : cards(g, mx, my);
        if (!over.isEmpty()) g.renderTooltip(font, over, mx, my);
    }

    private int cardX(int i) { return left + CARD_X + i % 4 * (CARD_W + GAP); }
    private int cardY(int i) { return top + CARD_Y + i / 4 * (CARD_H + GAP); }

    private ItemStack cards(GuiGraphics g, int mx, int my) {
        ItemStack over = ItemStack.EMPTY;
        long now = Util.getMillis();
        for (int i = 0; i < Math.min(8, data.offers().size()); i++) {
            var o = data.offers().get(i);
            // the cards are dealt one after another
            float in = Mth.clamp((now - opened - i * 45) / 220F, 0, 1);
            if (in <= 0) continue;
            int x = cardX(i), y = cardY(i) + Math.round((1 - in) * (1 - in) * 14);
            boolean gone = data.left()[i] <= 0, rich = ClientWalletCache.balance() >= o.price(), hover = SystemUi.over(mx, my, x, y, CARD_W, CARD_H);
            SystemUi.row(g, x, y, CARD_W, CARD_H, hover, gone);
            if (i == 3) SystemUi.chip(g, font, x + 4, y + 4, Component.translatable("screen.projectzero.store.today").getString(), SystemUi.HIGHLIGHT);
            float bob = hover && !gone ? Mth.sin(now / 180F) * 1.5F : 0;
            g.pose().pushPose();
            g.pose().translate(x + CARD_W / 2F, y + 24 + bob, 0);
            float big = hover && !gone ? 1.85F : 1.6F;
            g.pose().scale(big, big, 1);
            g.renderItem(o.stack(), -8, -8);
            g.renderItemDecorations(font, o.stack(), -8, -8);
            g.pose().popPose();
            // long names are written smaller before anything is cut off
            String name = o.stack().getHoverName().getString();
            float small = Mth.clamp((CARD_W - 8F) / Math.max(1, font.width(name)), 0.7F, 1);
            name = font.plainSubstrByWidth(name, (int) ((CARD_W - 8) / small));
            g.pose().pushPose();
            g.pose().translate(0, 0, 160);
            g.pose().pushPose();
            g.pose().translate(x + CARD_W / 2F, y + 48, 0);
            g.pose().scale(small, small, 1);
            g.drawCenteredString(font, name, 0, -4, gone ? SystemUi.LOCKED : SystemUi.VALUE);
            g.pose().popPose();
            if (!gone) g.drawString(font, o.price() + " M", x + 5, y + 58, rich ? SystemUi.HIGHLIGHT : SystemUi.DANGER, false);
            String n = gone ? Component.translatable("screen.projectzero.store.gone").getString() : data.left()[i] + "/" + o.daily();
            g.drawString(font, n, x + CARD_W - 5 - font.width(n), y + 58, gone ? SystemUi.LOCKED : SystemUi.LABEL, false);
            float flash = bought == i ? 1 - (now - boughtAt) / 500F : 0;
            if (flash > 0) g.fill(x, y, x + CARD_W, y + CARD_H, SystemUi.alpha(0xB0FFD34D, (int) (255 * flash)));
            g.pose().popPose();
            if (hover) over = o.stack();
        }
        g.drawCenteredString(font, Component.translatable("screen.projectzero.store.hint_buy"), left + W / 2, top + H - 14, SystemUi.MUTED);
        return over;
    }

    private ItemStack pack(GuiGraphics g, int mx, int my) {
        ItemStack over = ItemStack.EMPTY;
        if (minecraft == null || minecraft.player == null) return over;
        for (int i = 0; i < 36; i++) {
            ItemStack s = minecraft.player.getInventory().getItem(i);
            int x = slotX(i), y = slotY(i);
            long price = StoreRules.sell(MaterialRules.sellValue(s.getItem()));
            boolean hover = SystemUi.over(mx, my, x, y, SLOT, SLOT);
            g.fill(x, y, x + SLOT, y + SLOT, price <= 0 ? SystemUi.ROW_DISABLED : hover ? SystemUi.ROW_HOVER : SystemUi.ROW);
            g.renderOutline(x, y, SLOT, SLOT, price <= 0 ? 0xFF14202C : hover ? SystemUi.BORDER : SystemUi.BORDER_DIM);
            g.renderItem(s, x + 8, y + 3);
            g.renderItemDecorations(font, s, x + 8, y + 3);
            if (price > 0) {
                String t = price + "M";
                g.pose().pushPose();
                g.pose().translate(x + SLOT / 2F, y + 23, 200);
                g.pose().scale(0.75F, 0.75F, 1);
                g.drawString(font, t, -font.width(t) / 2, 0, SystemUi.HIGHLIGHT, true);
                g.pose().popPose();
            }
            if (hover && !s.isEmpty()) over = s;
        }
        g.drawString(font, Component.translatable("screen.projectzero.store.hint_sell"), left + 14, top + H - 14, SystemUi.MUTED, false);
        SystemUi.button(g, font, left + W - 84, top + H - 19, 72, 14, Component.translatable("screen.projectzero.store.sell_all").getString(), mx, my, true);
        return over;
    }

    /** The bar at the foot, the pack above it, as in the inventory. */
    private int slotX(int i) { return left + SLOT_X + i % 9 * (SLOT + 4); }
    private int slotY(int i) { return top + SLOT_Y + (i < 9 ? 3 : i / 9 - 1) * (SLOT + 3) + (i < 9 ? 4 : 0); }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        if (SystemUi.over(mx, my, left + 10, top + 6, 44, 14)) { click(); StatusScreen.open(); return true; }
        if (SystemUi.over(mx, my, left + 12, top + 29, 70, 16)) { click(); selling = false; return true; }
        if (SystemUi.over(mx, my, left + 86, top + 29, 70, 16)) { click(); selling = true; return true; }
        if (selling) {
            if (SystemUi.over(mx, my, left + W - 84, top + H - 19, 72, 14)) return send(StoreActionPacket.SELL_ALL, 0, 0);
            for (int i = 0; i < 36; i++) {
                if (!SystemUi.over(mx, my, slotX(i), slotY(i), SLOT, SLOT) || minecraft == null || minecraft.player == null) continue;
                ItemStack s = minecraft.player.getInventory().getItem(i);
                if (MaterialRules.sellValue(s.getItem()) > 0) return send(StoreActionPacket.SELL, i, hasShiftDown() ? s.getCount() : 1);
            }
        } else for (int i = 0; i < Math.min(8, data.offers().size()); i++) {
            if (SystemUi.over(mx, my, cardX(i), cardY(i), CARD_W, CARD_H) && data.left()[i] > 0 && ClientWalletCache.balance() >= data.offers().get(i).price()) return send(StoreActionPacket.BUY, i, 1);
        }
        return super.mouseClicked(mx, my, button);
    }

    private boolean send(int action, int index, int count) {
        click();
        ModNetwork.sendToServer(new StoreActionPacket(action, index, count));
        return true;
    }

    private void click() { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1)); }

    @Override
    public boolean isPauseScreen() { return false; }
}
