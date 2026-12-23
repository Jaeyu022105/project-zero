package com.projectzero.client;

import com.projectzero.guilds.GuildChestMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * System-styled container screen for the dynamic 3-to-6 row Guild Chest (§23d).
 * TODO(claude-art): dedicated Guild Vault container trim texture if desired.
 */
public class GuildChestScreen extends AbstractContainerScreen<GuildChestMenu> {
    private static final int PANEL = 0xE80A1220;
    private static final int BORDER = 0xFF3FD0FF;
    private static final int GLOW = 0x503FD0FF;
    private static final int SLOT_BG = 0xFF102030;
    private static final int SLOT_EDGE = 0xFF1F5A78;
    private static final int LABEL = 0xFF7FE8FF;

    public GuildChestScreen(GuildChestMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 114 + menu.rows() * 18;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 18 + menu.rows() * 18 + 3;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.fill(x - 2, y - 2, x + imageWidth + 2, y + imageHeight + 2, GLOW);
        com.projectzero.client.menu.PanelTransitions.note(g, x - 3, y - 3, imageWidth + 6, imageHeight + 6);
        g.fill(x - 1, y - 1, x + imageWidth + 1, y + imageHeight + 1, BORDER);
        g.fill(x, y, x + imageWidth, y + imageHeight, PANEL);

        for (int row = 0; row < menu.rows(); row++) {
            for (int col = 0; col < 9; col++) {
                drawSlot(g, x + 7 + col * 18, y + 17 + row * 18);
            }
        }
        int invTop = y + 17 + menu.rows() * 18 + 14;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlot(g, x + 7 + col * 18, invTop + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlot(g, x + 7 + col * 18, invTop + 58);
        }
    }

    private static void drawSlot(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, SLOT_BG);
        g.renderOutline(x, y, 18, 18, SLOT_EDGE);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, titleLabelX, titleLabelY, LABEL, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFF8090A0, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }
}
