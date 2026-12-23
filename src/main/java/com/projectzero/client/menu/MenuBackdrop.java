package com.projectzero.client.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import com.projectzero.ProjectZero;
import com.projectzero.client.SystemUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** The quiet backdrop behind every menu outside a world: the night gate, far out of focus, slowly drifting. */
public final class MenuBackdrop {
    private MenuBackdrop() {}

    private static final ResourceLocation SOFT = ProjectZero.id("textures/gui/menu/soft.png");
    private static long blackUntil;

    /** The next menu fades in from black (after the title's bite). */
    static void fadeFromBlack() {
        blackUntil = net.minecraft.Util.getMillis() + 700L;
    }

    public static void draw(GuiGraphics g, int w, int h) {
        float t = PanelFx.seconds();
        cover(g, SOFT, w, h, 1.12F, Ease.sin(t * .11F) * .04F, Ease.cos(t * .09F) * .03F, 1F);
        g.fill(0, 0, w, h, 0x50060C16);
        g.fillGradient(0, h / 2, w, h, 0x00060C16, 0xA0060C16);
        MenuScene.motes(g, w, h, t, 0x3FD0FF, .5F);
        long left = blackUntil - net.minecraft.Util.getMillis();
        if (left > 0) g.fill(0, 0, w, h, PanelFx.argb(left / 700F, 0));
    }

    /** Draws a 16:9 picture over the whole screen, cropped, never stretched. */
    static void cover(GuiGraphics g, ResourceLocation tex, int w, int h, float zoom, float dx, float dy, float light) {
        float k = Math.max(w / 16F, h / 9F) * zoom;
        float pw = 16F * k, ph = 9F * k;
        g.pose().pushPose();
        g.pose().translate((w - pw) / 2F + dx * w, (h - ph) / 2F + dy * h, 0F);
        g.pose().scale(pw / 256F, ph / 256F, 1F);
        RenderSystem.disableBlend();
        g.setColor(light, light, light, 1F);
        g.blit(tex, 0, 0, 0, 0F, 0F, 256, 256, 256, 256);
        g.setColor(1F, 1F, 1F, 1F);
        g.pose().popPose();
    }

    /** Backdrop plus a wide System frame, for vanilla menus that keep their own layout. */
    static void framed(GuiGraphics g, int w, int h) {
        draw(g, w, h);
        SystemUi.systemFrame(g, Minecraft.getInstance().font, 4, 4, w - 8, h - 8, null);
    }
}
