package com.projectzero.client.land;

import com.projectzero.board.Board;
import com.projectzero.client.SystemUi;
import com.projectzero.client.ClientWalletCache;
import com.projectzero.network.BoardPackets;
import com.projectzero.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.locale.Language;
import net.minecraft.sounds.SoundEvents;

import java.util.List;

/** The one window of every town desk ({@link Board}): realtor, builder, building site, auction, arena and the rest. */
public final class BoardScreen extends Screen {
    private static final int W = 356, ROW_H = 34;

    private Board board;
    private Component said;
    private int scroll;
    private String picked = "";
    private EditBox amount;
    private int left, top, h, listY, visible;

    private BoardScreen(Board board, Component said) {
        super(board.title());
        this.board = board;
        this.said = said;
    }

    public static void show(Board board, Component said) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof BoardScreen open) {
            boolean sameTab = open.board.tab().equals(board.tab());
            open.board = board;
            open.said = said;
            if (!sameTab) {
                open.scroll = 0;
                open.picked = "";
            }
            open.refresh();
        } else {
            mc.setScreen(new BoardScreen(board, said));
        }
    }

    public static void shut() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof BoardScreen) mc.setScreen(null);
    }

    @Override
    protected void init() {
        h = Math.min(height - 16, 260);
        left = (width - W) / 2;
        top = (height - h) / 2;
        String kept = amount == null ? "" : amount.getValue();
        amount = new EditBox(font, left + W - 104, top + h - 25, 88, 14, Component.translatable("screen.projectzero.board.amount"));
        amount.setMaxLength(9);
        amount.setFilter(s -> s.chars().allMatch(Character::isDigit));
        amount.setValue(kept);
        addRenderableWidget(amount);
        refresh();
    }

    private void refresh() {
        listY = top + (board.tabs().size() > 1 ? 66 : 46);
        visible = Math.max(1, (top + h - 32 - listY) / ROW_H);
        scroll = Math.max(0, Math.min(scroll, board.rows().size() - visible));
        amount.visible = board.rows().stream().anyMatch(r -> r.suggested() >= 0);
        Board.Row row = row(picked);
        if (row == null) row = board.rows().stream().filter(r -> r.suggested() >= 0).findFirst().orElse(null);
        if (row != null && row.suggested() >= 0) {
            // a new lowest bid must not leave the old number in the box
            if (!row.id().equals(picked) || typed() < row.suggested()) amount.setValue(Long.toString(row.suggested()));
            picked = row.id();
        }
    }

    private long typed() {
        try {
            return Long.parseLong(amount.getValue());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private Board.Row row(String id) {
        for (Board.Row r : board.rows()) if (r.id().equals(id)) return r;
        return null;
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        super.renderBackground(g, mx, my, partial);
        SystemUi.systemFrame(g, font, left, top, W, h, board.title().getString());
    }

    private void clipped(GuiGraphics g, Component text, int x, int y, int room, int color) {
        FormattedText cut = font.width(text) <= room ? text
                : FormattedText.composite(font.substrByWidth(text, room - font.width("...")), FormattedText.of("..."));
        g.drawString(font, Language.getInstance().getVisualOrder(cut), x, y, color, false);
    }

    private int buttonWidth(Board.Button b) { return Math.max(38, font.width(b.label()) + 10); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        String marks = ClientWalletCache.balance() + " " + Component.translatable("currency.projectzero.name").getString();
        g.drawString(font, marks, left + W - 14 - font.width(marks), top + 32, SystemUi.HIGHLIGHT, false);
        clipped(g, board.subtitle(), left + 14, top + 32, W - 40 - font.width(marks), SystemUi.LABEL);
        if (board.tabs().size() > 1) {
            int n = board.tabs().size(), tw = (W - 24) / n;
            for (int i = 0; i < n; i++) {
                Board.Tab t = board.tabs().get(i);
                SystemUi.tab(g, font, left + 12 + i * tw, top + 46, tw - 2, 16, t.label().getString(), t.id().equals(board.tab()), mx, my);
            }
        }
        List<Board.Row> rows = board.rows();
        ItemHover hover = null;
        for (int i = 0; i < visible && scroll + i < rows.size(); i++) {
            Board.Row r = rows.get(scroll + i);
            int x = left + 12, y = listY + i * ROW_H, w = W - 28;
            boolean over = SystemUi.over(mx, my, x, y, w, ROW_H - 2);
            SystemUi.row(g, x, y, w, ROW_H - 2, over || r.id().equals(picked) && r.suggested() >= 0, false);
            int text = x + 8;
            if (!r.icon().isEmpty()) {
                g.renderItem(r.icon(), x + 7, y + 8);
                g.renderItemDecorations(font, r.icon(), x + 7, y + 8);
                if (SystemUi.over(mx, my, x + 5, y + 6, 20, 20)) hover = new ItemHover(r.icon());
                text = x + 30;
            }
            int bx = x + w - 4;
            for (int b = r.buttons().size() - 1; b >= 0; b--) {
                Board.Button button = r.buttons().get(b);
                int bw = buttonWidth(button);
                bx -= bw + 2;
                SystemUi.button(g, font, bx, y + 8, bw, 16, button.label().getString(), mx, my, button.enabled());
            }
            clipped(g, r.title(), text, y + 6, bx - text - 4, SystemUi.VALUE);
            clipped(g, r.detail(), text, y + 18, bx - text - 4, SystemUi.MUTED);
        }
        if (rows.isEmpty()) g.drawCenteredString(font, Component.translatable("screen.projectzero.board.empty"), width / 2, listY + 30, SystemUi.MUTED);
        SystemUi.scrollbar(g, left + W - 13, listY, visible * ROW_H - 2, scroll, visible, rows.size());
        Component foot = said.getString().isEmpty() ? board.footer() : said;
        int room = amount.visible ? W - 132 : W - 28;
        var lines = font.split(foot, room);
        int fy = top + h - (lines.size() > 1 ? 27 : 22);
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            g.drawString(font, lines.get(i), left + 14, fy + i * 10, said.getString().isEmpty() ? SystemUi.MUTED : SystemUi.GOOD, false);
        }
        if (hover != null) g.renderTooltip(font, hover.stack, mx, my);
    }

    private record ItemHover(net.minecraft.world.item.ItemStack stack) {}

    private void send(String tab, String row, String button, long amount) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        ModNetwork.sendToServer(new BoardPackets.Action(tab, row, button, amount));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (button != 0) return false;
        setFocused(null);
        if (board.tabs().size() > 1) {
            int n = board.tabs().size(), tw = (W - 24) / n;
            for (int i = 0; i < n; i++) {
                if (SystemUi.over(mx, my, left + 12 + i * tw, top + 46, tw - 2, 16)) {
                    send(board.tabs().get(i).id(), "", "", 0);
                    return true;
                }
            }
        }
        for (int i = 0; i < visible && scroll + i < board.rows().size(); i++) {
            Board.Row r = board.rows().get(scroll + i);
            int x = left + 12, y = listY + i * ROW_H, w = W - 28;
            if (!SystemUi.over(mx, my, x, y, w, ROW_H - 2)) continue;
            int bx = x + w - 4;
            for (int b = r.buttons().size() - 1; b >= 0; b--) {
                Board.Button btn = r.buttons().get(b);
                int bw = buttonWidth(btn);
                bx -= bw + 2;
                if (btn.enabled() && SystemUi.over(mx, my, bx, y + 8, bw, 16)) {
                    send(board.tab(), r.id(), btn.id(), r.suggested() < 0 ? 0 : r.id().equals(picked) ? typed() : r.suggested());
                    return true;
                }
            }
            if (r.suggested() >= 0) {
                picked = r.id();
                amount.setValue(Long.toString(r.suggested()));
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.max(0, Math.min(Math.max(0, board.rows().size() - visible), scroll - (int) Math.signum(sy)));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (super.keyPressed(key, scan, mods)) return true;
        if (minecraft != null && minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return false;
    }
}
