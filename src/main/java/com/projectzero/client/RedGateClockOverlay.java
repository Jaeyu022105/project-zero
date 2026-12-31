package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.gates.red.RedGateService;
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
 * Compact System-styled corner HUD clock while inside a Red Gate (§9 Red gate rules v2).
 * Displays e.g. {@code Inside: Day 2, 06:40 · Outside: +1h 02m}.
 *
 * <p>TODO(claude-art): polish Red Gate HUD clock frame and night-hazard icon.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class RedGateClockOverlay {
    private RedGateClockOverlay() {}

    private static final int PANEL_BG = 0xE00A1220;
    private static final int OUTER_GLOW = 0x553FD0FF;
    private static final int BORDER_CYAN = 0xFF3FD0FF;
    private static final int BORDER_CHILL = 0xFF7AD8FF;
    private static final int BORDER_WARN = 0xFFFF6A4A;
    private static final int LABEL_COLOR = 0xFF7FE8FF;
    private static final int VALUE_COLOR = 0xFFFFFFFF;

    private static boolean installed;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!installed && mc.gui != null) {
            installed = true;
            try {
                for (Field f : Gui.class.getDeclaredFields()) {
                    if (f.getType() == LayeredDraw.class) {
                        f.setAccessible(true);
                        ((LayeredDraw) f.get(mc.gui)).add(RedGateClockOverlay::render);
                        break;
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                ProjectZero.LOGGER.warn("RedGateClockOverlay: could not attach to Gui LayeredDraw", e);
            }
        }
    }

    private static void render(GuiGraphics g, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;
        if (!mc.level.dimension().equals(RedGateService.RED_GATE) || !ClientRedGateCache.isInRedGate()) return;

        RedWorldFx.renderHud(g, deltaTracker.getGameTimeDeltaPartialTick(false));
        String line = ClientRedGateCache.hudLine();
        String hazard = ClientRedGateCache.hazardType();
        float level = ClientRedGateCache.hazardLevel(deltaTracker.getGameTimeDeltaPartialTick(false));
        boolean nightChill = "frost".equals(hazard) || ClientRedGateCache.isInsideNight() && "chill".equals(hazard);
        boolean gauge = level > 0.005F;
        String tag = nightChill || gauge ? "RED GATE · " + net.minecraft.network.chat.Component.translatable("hazard.projectzero." + hazard).getString() : "RED GATE";

        int textW = Math.max(mc.font.width(line), mc.font.width(tag));
        int w = textW + 14;
        int h = gauge ? 29 : 24;
        // Sit neatly under the top-left player frame (never overlapping minimap or boss bar)
        int x = 8;
        int y = 54;

        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, OUTER_GLOW);
        g.fill(x, y, x + w, y + h, PANEL_BG);
        int border = nightChill ? BORDER_CHILL : level > 0.6F ? BORDER_WARN : BORDER_CYAN;
        g.fill(x, y, x + w, y + 1, border);
        g.fill(x, y + h - 1, x + w, y + h, border);
        g.fill(x, y, x + 1, y + h, border);
        g.fill(x + w - 1, y, x + w, y + h, border);

        g.drawString(mc.font, tag, x + 6, y + 4, LABEL_COLOR, false);
        g.drawString(mc.font, line, x + 6, y + 13, VALUE_COLOR, false);
        if (gauge) {
            int full = w - 12;
            g.fill(x + 6, y + 23, x + 6 + full, y + 26, 0xFF16263C);
            g.fill(x + 6, y + 23, x + 6 + Math.round(full * Math.min(1F, level)), y + 26, level > 0.6F ? BORDER_WARN : BORDER_CYAN);
        }
    }
}
