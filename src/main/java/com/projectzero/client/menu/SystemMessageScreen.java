package com.projectzero.client.menu;

import com.projectzero.client.SystemUi;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.network.chat.Component;

/** Short waits such as "Preparing for world creation..." as a small System notice. */
final class SystemMessageScreen extends GenericMessageScreen {
    SystemMessageScreen(Component text) {
        super(text);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        MenuBackdrop.draw(g, width, height);
        String s = title.getString();
        int w = Math.min(width - 20, Math.max(180, font.width(s) + 44)), h = 74, x = (width - w) / 2, y = (height - h) / 2;
        SystemUi.systemFrame(g, font, x, y, w, h, Component.translatable("screen.projectzero.title.system").getString());
        g.drawString(font, s, (width - font.width(s)) / 2, y + 38, SystemUi.VALUE, false);
        float t = PanelFx.seconds();
        for (int i = 0; i < 5; i++) {
            int c = PanelFx.argb(.25F + .75F * Math.max(0F, Ease.sin(t * 5F - i * .7F)), 0x3FD0FF);
            g.fill(width / 2 - 18 + i * 8, y + 54, width / 2 - 14 + i * 8, y + 58, c);
        }
    }
}
