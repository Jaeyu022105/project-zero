package com.projectzero.client;

import com.projectzero.jobs.Job;
import com.projectzero.network.CrownActionPacket;
import com.projectzero.network.CrownActionPacket.Action;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.OpenCrownPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** A Monarch's window: the authorities they hold, the people near them, who may inherit and who may be challenged. */
public final class CrownScreen extends Screen {
    private static final int W = 330, H = 196;
    private static final int PANEL = 0xE00C0A1C, DEEP = 0xF0070512, BORDER = 0xFFFFD34D, DIM = 0xFF6E5B2A, GLOW = 0x55FFD34D;
    private static final int LABEL = 0xFFFFE6A0, VALUE = 0xFFFFFFFF, MUTED = 0xFF9A93A8, BAD = 0xFFFF8A7A;
    private static final int LIST_Y = 62, ROW = 24, ROWS = 4;

    private final OpenCrownPacket data;
    private int left, top, crown, scroll;
    /** The row whose "pass down" was pressed once: giving a crown away takes two presses. */
    private int sure = -1;
    private boolean answered;

    private CrownScreen(OpenCrownPacket data) {
        super(Component.translatable("screen.projectzero.crown.title"));
        this.data = data;
    }

    public static void receive(OpenCrownPacket packet) { Minecraft.getInstance().setScreen(new CrownScreen(packet)); }

    private boolean question() { return !data.asker().isEmpty(); }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.renderBackground(g, mouseX, mouseY, partial);
        g.fill(left - 2, top - 2, left + W + 2, top + H + 2, GLOW);
        com.projectzero.client.menu.PanelTransitions.note(g, left - 3, top - 3, W + 6, H + 6);
        g.fill(left, top, left + W, top + H, PANEL);
        g.renderOutline(left, top, W, H, BORDER);
        g.fill(left + 10, top + 24, left + W - 10, top + 25, DIM);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        g.drawCenteredString(font, title, left + W / 2, top + 9, LABEL);
        if (question()) {
            Component name = Job.displayName(data.crowns().get(0));
            int y = top + 40;
            for (var line : font.split(Component.translatable(data.challenge() ? "screen.projectzero.crown.challenged" : "screen.projectzero.crown.offered", data.asker(), name), W - 40)) {
                g.drawCenteredString(font, line, left + W / 2, y, VALUE);
                y += 12;
            }
            for (var line : font.split(Component.translatable(data.challenge() ? "screen.projectzero.crown.challenged.rule" : "screen.projectzero.crown.offered.rule"), W - 40)) {
                g.drawCenteredString(font, line, left + W / 2, y + 10, MUTED);
                y += 12;
            }
            button(g, left + 40, top + H - 34, 110, Component.translatable("screen.projectzero.crown.accept"), true, mx, my);
            button(g, left + W - 150, top + H - 34, 110, Component.translatable("screen.projectzero.crown.decline"), true, mx, my);
            return;
        }
        for (int i = 0; i < data.crowns().size(); i++) {
            int x = left + 12 + i * 156;
            boolean on = i == crown;
            g.fill(x, top + 30, x + 150, top + 52, on ? 0x60806020 : DEEP);
            g.renderOutline(x, top + 30, 150, 22, on ? BORDER : DIM);
            g.drawString(font, Job.displayName(data.crowns().get(i)), x + 6, top + 33, on ? VALUE : LABEL, false);
            g.drawString(font, Component.translatable(i == 0 ? "screen.projectzero.crown.first" : "screen.projectzero.crown.second"), x + 6, top + 43, MUTED, false);
        }
        g.fill(left + 10, top + LIST_Y, left + W - 10, top + LIST_Y + ROWS * ROW + 4, DEEP);
        if (data.near().isEmpty()) {
            int y = top + LIST_Y + 30;
            for (var line : font.split(Component.translatable("screen.projectzero.crown.alone"), W - 60)) {
                g.drawCenteredString(font, line, left + W / 2, y, MUTED);
                y += 11;
            }
        }
        for (int i = 0; i < ROWS && i + scroll < data.near().size(); i++) {
            var n = data.near().get(i + scroll);
            int y = top + LIST_Y + 2 + i * ROW;
            String why = n.why().get(crown);
            g.drawString(font, font.plainSubstrByWidth(n.name(), 110) + "  Lv " + n.level(), left + 16, y + 3, n.monarch() ? LABEL : VALUE, false);
            g.drawString(font, font.plainSubstrByWidth(Component.translatable(why.isEmpty() ? "screen.projectzero.crown.worthy" : why).getString(), 176), left + 16, y + 13, why.isEmpty() ? MUTED : BAD, false);
            button(g, left + W - 128, y + 2, 112, Component.translatable(sure == i + scroll ? "screen.projectzero.crown.sure" : "screen.projectzero.crown.pass"), why.isEmpty(), mx, my);
        }
        boolean rival = data.near().stream().anyMatch(OpenCrownPacket.Near::monarch);
        button(g, left + 12, top + H - 28, 150, Component.translatable("screen.projectzero.crown.challenge"), rival, mx, my);
        button(g, left + W - 92, top + H - 28, 80, Component.translatable("gui.done"), true, mx, my);
    }

    private void button(GuiGraphics g, int x, int y, int w, Component text, boolean on, int mx, int my) {
        boolean over = on && in(mx, my, x, y, w);
        g.fill(x, y, x + w, y + 18, over ? 0xE0403418 : DEEP);
        g.renderOutline(x, y, w, 18, on ? over ? BORDER : DIM : 0xFF333040);
        g.drawCenteredString(font, text, x + w / 2, y + 5, on ? VALUE : MUTED);
    }

    private static boolean in(double mx, double my, int x, int y, int w) { return mx >= x && mx < x + w && my >= y && my < y + 18; }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        if (b != 0) return super.mouseClicked(mx, my, b);
        if (question()) {
            boolean yes = in(mx, my, left + 40, top + H - 34, 110);
            if (!yes && !in(mx, my, left + W - 150, top + H - 34, 110)) return super.mouseClicked(mx, my, b);
            click();
            answered = true;
            ModNetwork.sendToServer(CrownActionPacket.of(yes ? Action.ACCEPT : Action.DECLINE));
            onClose();
            return true;
        }
        for (int i = 0; i < data.crowns().size(); i++) if (mx >= left + 12 + i * 156 && mx < left + 162 + i * 156 && my >= top + 30 && my < top + 52) {
            click();
            crown = i;
            sure = -1;
            return true;
        }
        for (int i = 0; i < ROWS && i + scroll < data.near().size(); i++) {
            var n = data.near().get(i + scroll);
            if (!n.why().get(crown).isEmpty() || !in(mx, my, left + W - 128, top + LIST_Y + 4 + i * ROW, 112)) continue;
            click();
            if (sure != i + scroll) {
                sure = i + scroll;
                return true;
            }
            ModNetwork.sendToServer(new CrownActionPacket(Action.PASS, data.crowns().get(crown), n.id()));
            onClose();
            return true;
        }
        if (in(mx, my, left + 12, top + H - 28, 150)) for (var n : data.near()) if (n.monarch()) {
            click();
            ModNetwork.sendToServer(new CrownActionPacket(Action.CHALLENGE, data.crowns().get(0), n.id()));
            onClose();
            return true;
        }
        if (in(mx, my, left + W - 92, top + H - 28, 80)) {
            click();
            onClose();
            return true;
        }
        return super.mouseClicked(mx, my, b);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll = Math.max(0, Math.min(scroll - (int) Math.signum(dy), data.near().size() - ROWS));
        sure = -1;
        return true;
    }

    @Override
    public void onClose() {
        if (question() && !answered) {
            answered = true;
            ModNetwork.sendToServer(CrownActionPacket.of(Action.DECLINE));
        }
        super.onClose();
    }

    private static void click() { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1F)); }
}
