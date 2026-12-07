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
 * Slim flight-stamina bar under the crosshair while riding an adult {@link YoungWyvernEntity}; it fades
 * out when the wyvern rests with a full bar (owner, 2026-12-07: the old bar was too big). Young and
 * juvenile wyverns only show a small "glide only" note while gliding.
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

    /** Bar alpha, eased: shown while flying or not full, fades out when resting full. */
    private static float alpha = 0.0F;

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

        float ratio = wyvern.flightStaminaRatio();
        boolean show = wyvern.isAirborneFlying() || ratio < 0.999F;
        alpha = Mth.clamp(alpha + (show ? 0.15F : -0.04F), 0.0F, 1.0F);
        if (alpha <= 0.01F) return;
        int a = (int) (alpha * 255) << 24;

        int barW = 50;
        int x = cx - barW / 2;
        graphics.fill(x - 1, y - 1, x + barW + 1, y + 3, (int) (alpha * 0x99) << 24);
        int fillW = Math.round(barW * ratio);
        int rgb = ratio <= 0.15F ? 0xFF5252 : (wyvern.isFlapping() ? 0xFFD34D : 0x7FE8FF);
        if (fillW > 0) {
            graphics.fill(x, y, x + fillW, y + 2, a | rgb);
        }
    }
}
