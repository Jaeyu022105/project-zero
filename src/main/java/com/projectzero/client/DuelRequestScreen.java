package com.projectzero.client;

import com.projectzero.network.DuelResponsePacket;
import com.projectzero.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.UUID;

/**
 * System-styled duel challenge window (DESIGN-DOCUMENT.md §26a, Task 6; follows {@code system-ui-style}).
 * Non-pausing, cyan border + glow over dark navy panel, custom-styled Accept / Decline buttons.
 */
public final class DuelRequestScreen extends Screen {
    private static final int PANEL = 0xE00A1220;
    private static final int GLOW = 0x553FD0FF;
    private static final int BORDER = 0xFF3FD0FF;
    private static final int DIVIDER = 0x803FD0FF;
    private static final int LABEL = 0xFF7FE8FF;
    private static final int VALUE = 0xFFFFFFFF;
    private static final int MUTED = 0xFF8090A0;
    private static final int BTN_BG = 0xCC102036;
    private static final int BTN_HOVER = 0xE01A3452;

    private static final int W = 240;
    private static final int H = 112;
    private static final int BTN_W = 92;
    private static final int BTN_H = 22;

    private final UUID challengerId;
    private final String challengerName;
    private boolean responded;

    public DuelRequestScreen(UUID challengerId, String challengerName) {
        // TODO(claude-text): refine System duel request window title and body copy.
        super(Component.translatable("screen.projectzero.duel.title"));
        this.challengerId = challengerId;
        this.challengerName = challengerName;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }

    private int acceptX() { return left() + 20; }
    private int declineX() { return left() + W - 20 - BTN_W; }
    private int btnY() { return top() + H - 32; }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        int x = left();
        int y = top();

        // Outer cyan glow (2px) + 1px cyan border + dark navy translucent panel.
        g.fill(x - 2, y - 2, x + W + 2, y + H + 2, GLOW);
        com.projectzero.client.menu.PanelTransitions.note(g, x - 3, y - 3, W + 6, H + 6);
        g.fill(x - 1, y - 1, x + W + 1, y + H + 1, BORDER);
        g.fill(x, y, x + W, y + H, PANEL);
        g.fill(x + 12, y + 24, x + W - 12, y + 25, DIVIDER);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x = left();
        int y = top();

        g.drawCenteredString(font, Component.translatable("screen.projectzero.duel.header"), x + W / 2, y + 10, LABEL);
        g.drawCenteredString(font, Component.translatable("screen.projectzero.duel.body", challengerName),
                x + W / 2, y + 36, VALUE);
        g.drawCenteredString(font, Component.translatable("screen.projectzero.duel.rule"),
                x + W / 2, y + 52, MUTED);

        int by = btnY();
        drawSystemButton(g, acceptX(), by, BTN_W, BTN_H,
                Component.translatable("screen.projectzero.duel.accept"),
                inBox(mouseX, mouseY, acceptX(), by, BTN_W, BTN_H), BORDER);
        drawSystemButton(g, declineX(), by, BTN_W, BTN_H,
                Component.translatable("screen.projectzero.duel.decline"),
                inBox(mouseX, mouseY, declineX(), by, BTN_W, BTN_H), DIVIDER);
    }

    private void drawSystemButton(GuiGraphics g, int bx, int by, int bw, int bh,
                                  Component label, boolean hovered, int borderColor) {
        g.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, hovered ? BORDER : borderColor);
        g.fill(bx, by, bx + bw, by + bh, hovered ? BTN_HOVER : BTN_BG);
        g.drawCenteredString(font, label, bx + bw / 2, by + (bh - 8) / 2, hovered ? LABEL : VALUE);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int by = btnY();
            if (inBox(mouseX, mouseY, acceptX(), by, BTN_W, BTN_H)) {
                sendResponse(true);
                return true;
            }
            if (inBox(mouseX, mouseY, declineX(), by, BTN_W, BTN_H)) {
                sendResponse(false);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        if (!responded) {
            responded = true;
            ModNetwork.sendToServer(new DuelResponsePacket(challengerId, false));
        }
        super.onClose();
    }

    private void sendResponse(boolean accept) {
        if (responded) return;
        responded = true;
        ModNetwork.sendToServer(new DuelResponsePacket(challengerId, accept));
        super.onClose();
    }

    private static boolean inBox(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
