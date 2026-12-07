package com.projectzero.client.mount;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.wyvern.YoungWyvernEntity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;

/**
 * Simple placeholder flight-stamina bar shown while riding a saddled {@link YoungWyvernEntity}.
 * Lives in {@code client/mount/} without touching {@code client/hud/*}.
 *
 * <p>TODO(claude-art): restyle with the System HUD / wing-stamina bar art.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class WyvernStaminaOverlay {
    private WyvernStaminaOverlay() {}

    private static boolean installed = false;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        if (installed) return;
        Minecraft mc = Minecraft.getInstance();
        Gui gui = mc.gui;
        if (gui == null) return;
        installed = true;
        try {
            for (Field f : Gui.class.getDeclaredFields()) {
                if (f.getType() == LayeredDraw.class) {
                    f.setAccessible(true);
                    ((LayeredDraw) f.get(gui)).add(WyvernStaminaOverlay::render);
                    return;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            ProjectZero.LOGGER.warn("Could not attach WyvernStaminaOverlay to Gui LayeredDraw", e);
        }
    }

    private static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null) return;
        if (!(mc.player.getVehicle() instanceof YoungWyvernEntity wyvern)) return;
        if (wyvern.getControllingPassenger() != mc.player) return;

        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        int barW = 124;
        int barH = 6;
        int x = (sw - barW) / 2;
        int y = sh - 52;

        // Outer frame
        graphics.fill(x - 2, y - 2, x + barW + 2, y + barH + 2, 0xCC0A1220);
        graphics.renderOutline(x - 2, y - 2, barW + 4, barH + 4, 0xFF3FD0FF);

        if (wyvern.canFly()) {
            float ratio = wyvern.flightStaminaRatio();
            int fillW = Math.round(barW * ratio);
            int color = ratio <= 0.15F ? 0xFFFF5252 : (wyvern.isFlapping() ? 0xFFFFD34D : 0xFF3FD0FF);
            graphics.fill(x, y, x + barW, y + barH, 0xFF142236);
            if (fillW > 0) {
                graphics.fill(x, y, x + fillW, y + barH, color);
            }
            Component label = Component.translatable("hud.projectzero.wyvern.flight_stamina");
            graphics.drawString(mc.font, label, x + (barW - mc.font.width(label)) / 2, y - 11, 0xFF7FE8FF, true);
        } else {
            // Young / juvenile: glide-only indicator
            graphics.fill(x, y, x + barW, y + barH, 0xFF1A2A3C);
            Component label = Component.translatable("hud.projectzero.wyvern.glide_only");
            graphics.drawString(mc.font, label, x + (barW - mc.font.width(label)) / 2, y - 11, 0xFFB0C8D8, true);
        }
    }
}
