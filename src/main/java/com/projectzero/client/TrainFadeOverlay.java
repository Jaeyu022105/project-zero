package com.projectzero.client;

import com.projectzero.ProjectZero;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;

/**
 * Short ~3-second fade-to-black overlay shown during train travel skip, displaying destination name
 * and ride time (DESIGN-DOCUMENT.md §16f; TODO(train-ride), TODO(claude-art)).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class TrainFadeOverlay {
    private TrainFadeOverlay() {}

    private static boolean installed;
    private static String destName = "";
    private static String rideTime = "";
    private static int totalTicks = 0;
    private static int remainingTicks = 0;

    public static void start(String destination, String rideTimeLabel, int durationTicks) {
        destName = destination != null ? destination : "";
        rideTime = rideTimeLabel != null ? rideTimeLabel : "";
        totalTicks = Math.max(20, durationTicks);
        remainingTicks = totalTicks;
    }

    public static void reset() {
        remainingTicks = 0;
        totalTicks = 0;
    }

    /** A train passes through its tunnel walls with the passengers aboard: no stone texture over the screen. */
    @SubscribeEvent
    public static void onBlockOverlay(net.minecraftforge.client.event.RenderBlockScreenEffectEvent event) {
        if (event.getPlayer().getVehicle() instanceof com.projectzero.transport.TrainEntity) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!installed && mc.gui != null) {
            installed = true;
            try {
                for (Field f : Gui.class.getDeclaredFields()) {
                    if (f.getType() == LayeredDraw.class) {
                        f.setAccessible(true);
                        ((LayeredDraw) f.get(mc.gui)).add(TrainFadeOverlay::render);
                        break;
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                ProjectZero.LOGGER.warn("TrainFadeOverlay: could not attach to Gui LayeredDraw", e);
            }
        }
        if (remainingTicks > 0) {
            remainingTicks--;
        }
    }

    private static void render(GuiGraphics g, DeltaTracker deltaTracker) {
        if (remainingTicks <= 0 || totalTicks <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        int sw = g.guiWidth();
        int sh = g.guiHeight();

        int elapsed = totalTicks - remainingTicks;
        float fadeLen = Math.max(8.0F, totalTicks * 0.22F);
        float alpha;
        if (elapsed < fadeLen) {
            alpha = elapsed / fadeLen;
        } else if (remainingTicks < fadeLen) {
            alpha = remainingTicks / fadeLen;
        } else {
            alpha = 1.0F;
        }
        alpha = Math.max(0.0F, Math.min(1.0F, alpha));

        int bgAlpha = (int) (alpha * 245.0F) & 0xFF;
        g.fill(0, 0, sw, sh, (bgAlpha << 24) | 0x050912);

        if (alpha > 0.35F) {
            int textAlpha = (int) (Math.min(1.0F, (alpha - 0.35F) / 0.45F) * 255.0F) & 0xFF;
            if (textAlpha > 8) {
                int cy = sh / 2;
                int cyan = (textAlpha << 24) | 0x7FE8FF;
                int white = (textAlpha << 24) | 0xFFFFFF;
                int muted = (textAlpha << 24) | 0x9BB0C4;

                g.drawCenteredString(mc.font, "BOUND FOR", sw / 2, cy - 22, cyan);
                g.drawCenteredString(mc.font, destName.toUpperCase(), sw / 2, cy - 8, white);
                if (!rideTime.isEmpty()) {
                    g.drawCenteredString(mc.font, "Journey time: " + rideTime, sw / 2, cy + 10, muted);
                }
            }
        }
    }
}
