package com.projectzero.client.mount;

import com.projectzero.mobs.wyvern.YoungWyvernEntity;
import com.projectzero.mobs.wyvern.WyvernInventoryMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * Plain placeholder wyvern inventory screen showing the saddle slot and a locked future armor slot.
 *
 * <p>TODO(claude-art): restyle with SystemUi / wyvern crest art, saddle icon hint, and armor slot styling.
 */
public final class WyvernInventoryScreen extends AbstractContainerScreen<WyvernInventoryMenu> {
    private static final int PANEL = 0xE60A1220;
    private static final int BORDER = 0xFF3FD0FF;
    private static final int SLOT_BG = 0xFF142236;
    private static final int SLOT_BORDER = 0x883FD0FF;
    private static final int LOCKED_TINT = 0x66404858;

    public WyvernInventoryScreen(WyvernInventoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 154;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 58;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, PANEL);
        graphics.renderOutline(leftPos, topPos, imageWidth, imageHeight, BORDER);
        graphics.fill(leftPos + 8, topPos + 19, leftPos + imageWidth - 8, topPos + 20, 0x803FD0FF);
        graphics.fill(leftPos + 8, topPos + 54, leftPos + imageWidth - 8, topPos + 55, 0x803FD0FF);

        // Saddle slot (index 0) and locked future armor slot (index 1).
        drawSlotBox(graphics, leftPos + 43, topPos + 27, false);
        drawSlotBox(graphics, leftPos + 115, topPos + 27, true);

        // Labels under the two mount slots (slots sit 72 px apart so the labels never overlap).
        Component saddleLabel = Component.translatable("screen.projectzero.wyvern.saddle");
        Component armorLabel = Component.translatable("screen.projectzero.wyvern.armor_todo");
        graphics.drawString(font, saddleLabel,
                leftPos + 52 - font.width(saddleLabel) / 2, topPos + 46, 0xFF7FE8FF, false);
        graphics.drawString(font, armorLabel,
                leftPos + 124 - font.width(armorLabel) / 2, topPos + 46, 0xFF708090, false);

        // Player inventory + hotbar slot cells.
        for (int i = 0; i < 36; i++) {
            int x = leftPos + 7 + (i % 9) * 18;
            int y = i < 27 ? topPos + 71 + (i / 9) * 18 : topPos + 129;
            drawSlotBox(graphics, x, y, false);
        }

        YoungWyvernEntity wyvern = menu.wyvern();
        if (wyvern != null) {
            Component stageText = Component.translatable("wyvern.projectzero.stage." + wyvern.growthStage().id());
            graphics.drawString(font, stageText,
                    leftPos + imageWidth - 8 - font.width(stageText), topPos + 6, 0xFF7FE8FF, false);
        }
    }

    private static void drawSlotBox(GuiGraphics graphics, int x, int y, boolean locked) {
        graphics.fill(x, y, x + 18, y + 18, SLOT_BG);
        graphics.renderOutline(x, y, 18, 18, SLOT_BORDER);
        if (locked) {
            graphics.fill(x + 1, y + 1, x + 17, y + 17, LOCKED_TINT);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, 0xFF7FE8FF, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFF8090A0, false);
    }

    @Override
    protected void renderSlot(GuiGraphics graphics, Slot slot) {
        super.renderSlot(graphics, slot);
        if (slot == hoveredSlot && slot.index != WyvernInventoryMenu.ARMOR_SLOT_TODO) {
            graphics.fill(leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, 0x553FD0FF);
        }
    }
}
