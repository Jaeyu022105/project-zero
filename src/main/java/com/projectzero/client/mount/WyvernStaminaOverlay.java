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
        speedLines(graphics, wyvern, sw, sh, deltaTracker.getGameTimeDeltaPartialTick(false));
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

    // Speed lines: thin streaks rushing out from the middle of the screen in fast flight.
    private static final int STREAKS = 48;
    private static final float[] ANGLE = new float[STREAKS];
    private static final float[] DIST = new float[STREAKS];
    private static final float[] LEN = new float[STREAKS];
    private static final java.util.Random RNG = new java.util.Random();
    private static long lastNanos = 0L;

    private static void speedLines(GuiGraphics g, YoungWyvernEntity wyvern, int sw, int sh, float partial) {
        float speed = wyvern.isAirborneFlying() ? wyvern.airspeed(partial) : 0.0F;
        float amount = Mth.clamp((speed - 0.9F) / 1.1F, 0.0F, 1.0F);
        long now = System.nanoTime();
        float dt = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;
        if (amount <= 0.0F) return;
        float cx = sw / 2.0F, cy = sh / 2.0F;
        float reach = (float) Math.hypot(cx, cy);
        int count = (int) (STREAKS * amount);
        for (int i = 0; i < count; i++) {
            if (DIST[i] <= 0.0F || DIST[i] > reach) {
                ANGLE[i] = RNG.nextFloat() * Mth.TWO_PI;
                DIST[i] = reach * (0.25F + 0.3F * RNG.nextFloat());
                LEN[i] = 10.0F + 30.0F * RNG.nextFloat();
            }
            DIST[i] += dt * reach * (1.2F + 1.8F * amount);
            float ca = Mth.cos(ANGLE[i]), sa = Mth.sin(ANGLE[i]);
            int alpha = (int) (110 * amount * Mth.clamp((DIST[i] / reach - 0.25F) * 3.0F, 0.0F, 1.0F));
            int color = (alpha << 24) | 0xF0F4FF;
            for (float d = 0; d < LEN[i] * amount + 4.0F; d += 1.5F) {
                int x = (int) (cx + ca * (DIST[i] + d));
                int y = (int) (cy + sa * (DIST[i] + d));
                g.fill(x, y, x + 1, y + 1, color);
            }
        }
    }
}
