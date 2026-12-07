package com.projectzero.client.mount;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.wyvern.YoungWyvernEntity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;

/**
 * Small "glide only" note under the crosshair while a young or juvenile {@link YoungWyvernEntity} glides.
 * An adult's flight stamina is drawn under the MP bar in {@code client/hud/PlayerFrameHud} (owner, 2026-12-07).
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
        int cx = sw / 2;
        int y = sh / 2 + 12;   // a slim bar just under the crosshair, out of the way of the hotbar

        if (!wyvern.canFly()) {
            // Young / juvenile: a small reminder only while gliding.
            if (wyvern.isAirborneFlying()) {
                Component label = Component.translatable("hud.projectzero.wyvern.glide_only");
                graphics.pose().pushPose();
                graphics.pose().scale(0.5F, 0.5F, 1.0F);
                graphics.drawString(mc.font, label, (cx * 2) - mc.font.width(label) / 2, y * 2, 0xB0B0C8D8, true);
                graphics.pose().popPose();
            }
            return;
        }

        // Adults: the stamina line lives in the player frame under the MP bar (PlayerFrameHud).
    }
}
