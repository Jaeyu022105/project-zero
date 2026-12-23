package com.projectzero.client.menu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;

import java.util.function.BooleanSupplier;

/** "Loading terrain" when joining, in the same picture as the world loading screen. */
final class SystemReceivingLevelScreen extends ReceivingLevelScreen {
    SystemReceivingLevelScreen(BooleanSupplier received) {
        super(received, Reason.OTHER);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        LoadingArt.draw(g, width, height, 1F, LoadingArt.stage(100));
    }
}
