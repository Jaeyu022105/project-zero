package com.projectzero.client;

import com.projectzero.network.AssociationActionPacket;
import com.projectzero.network.ModNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * Hunter Association reception counter window: registration and license reissue only.
 * Bounties live on the bounty board / quest clerk; material selling lives at the appraiser.
 * Drawn in the System look (see StatusScreen and the system-ui-style skill).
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

    private final BlockPos desk;

    public AssociationScreen(BlockPos desk) {
        super(Component.literal("Hunter Association"));
        this.desk = desk;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        int x = (width - W) / 2, y = (height - H) / 2;
        g.fill(x - 3, y - 3, x + W + 3, y + H + 3, GLOW);
        com.projectzero.client.menu.PanelTransitions.note(g, x - 3, y - 3, W + 6, H + 6);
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

        int tx = x + 20, tw = font.width("REGISTER");
        g.drawString(font, "REGISTER", tx, y + 36, BORDER, false);
        g.fill(tx - 2, y + 48, tx + tw + 2, y + 50, BORDER);

        renderRegister(g, x, y, mx, my);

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
        g.drawString(font, "Bounties are on the board. The appraiser buys materials.", x + 20, y + 150, MUTED, false);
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
        if (mx >= x + 20 && mx < x + 190 && my >= y + 112 && my < y + 137) {
            ModNetwork.sendToServer(new AssociationActionPacket(desk, 0, 0, 0));
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
