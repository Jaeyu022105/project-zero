package com.projectzero.client.hud;

import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Hides the vanilla hearts above the hotbar while {@link PlayerFrameHud} shows the player's HP top left (owner,
 * 2026-12-21: "if we have our hp displayed here is there any point in displaying the hp vanilla display?").
 * Hunger, air, the vehicle's hearts, the XP bar and the hotbar stay exactly as vanilla draws them; the armor row
 * drops into the hearts' place so no empty gap is left.
 *
 * <p>Forge 52 has no per-element GUI events, so this wraps vanilla's hotbar-and-decorations layer: it draws that
 * layer as usual, but scissored around the hearts block (four rectangles that tile the rest of the screen), then
 * draws the armor row itself one row lower and the selected-item name over the cut-out. The rest of the layer
 * draws every pixel once, as before.
 */
final class VanillaHeartsHider {
    private VanillaHeartsHider() {}

    private static Method renderArmor;
    private static Field displayHealth;

    /** Finds vanilla's hotbar layer in the GUI's layer list and wraps it. Logs and leaves vanilla alone if not found. */
    @SuppressWarnings("unchecked")
    static void install(LayeredDraw root) {
        try {
            Field layersField = LayeredDraw.class.getDeclaredField("layers");
            layersField.setAccessible(true);
            List<LayeredDraw.Layer> top = (List<LayeredDraw.Layer>) layersField.get(root);
            if (top.isEmpty()) throw new IllegalStateException("no GUI layers");
            // Gui's constructor adds its main group first: camera overlays, crosshair, hotbar and decorations,
            // XP level, effects, boss bars. The group is wrapped in a lambda that holds the inner LayeredDraw.
            LayeredDraw inner = null;
            for (Field f : top.get(0).getClass().getDeclaredFields()) {
                if (f.getType() == LayeredDraw.class) {
                    f.setAccessible(true);
                    inner = (LayeredDraw) f.get(top.get(0));
                }
            }
            if (inner == null) throw new IllegalStateException("main GUI group not found");
            List<LayeredDraw.Layer> group = (List<LayeredDraw.Layer>) layersField.get(inner);
            if (group.size() != 6 || !group.get(2).getClass().getName().startsWith(Gui.class.getName()))
                throw new IllegalStateException("unexpected GUI layout (" + group.size() + " layers); another mod changed it");
            renderArmor = Gui.class.getDeclaredMethod("renderArmor", GuiGraphics.class, Player.class,
                    int.class, int.class, int.class, int.class);
            renderArmor.setAccessible(true);
            displayHealth = Gui.class.getDeclaredField("displayHealth");
            displayHealth.setAccessible(true);
            LayeredDraw.Layer hotbar = group.get(2);
            group.set(2, (g, delta) -> render(hotbar, g, delta));
        } catch (ReflectiveOperationException | RuntimeException e) {
            ProjectZero.LOGGER.warn("Player frame: could not hide the vanilla hearts; they stay on screen", e);
        }
    }

    private static void render(LayeredDraw.Layer hotbar, GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!ClientConfig.HIDE_VANILLA_HEARTS.get() || mc.gameMode == null || !mc.gameMode.canHurtPlayer()
                || !(mc.getCameraEntity() instanceof Player player) || !PlayerFrameHud.visible(mc)) {
            hotbar.render(g, delta);
            return;
        }
        // Vanilla's hearts layout (Gui#renderPlayerHealth).
        int left = g.guiWidth() / 2 - 91;
        int base = g.guiHeight() - 39;
        int shown;
        try {
            shown = displayHealth.getInt(mc.gui);
        } catch (IllegalAccessException e) {
            shown = 0;
        }
        float maxHealth = Math.max((float) player.getAttributeValue(Attributes.MAX_HEALTH),
                Math.max(shown, Mth.ceil(player.getHealth())));
        int absorb = Mth.ceil(player.getAbsorptionAmount());
        int rows = Mth.ceil((maxHealth + absorb) / 2.0F / 10.0F);
        int rowH = Math.max(10 - (rows - 2), 3);
        int armorTop = base - (rows - 1) * rowH - 10;
        // The cut-out: the armor row and every heart row, with room for the regen bounce (2 px up) and the
        // low-health shake (1 px down).
        int x0 = left - 1, x1 = left + 82, y0 = armorTop - 2, y1 = base + 10;
        int w = g.guiWidth(), h = g.guiHeight();
        pass(hotbar, g, delta, 0, 0, w, y0);
        pass(hotbar, g, delta, 0, y1, w, h);
        pass(hotbar, g, delta, 0, y0, x0, y1);
        pass(hotbar, g, delta, x1, y0, w, y1);
        // Inside the cut-out: the held item's name (when it reaches down that far) and the armor, one row lower.
        g.enableScissor(x0, y0, x1, y1);
        mc.gui.renderSelectedItemName(g, 0);
        try {
            renderArmor.invoke(null, g, player, base + 10, 1, rowH, left);
        } catch (ReflectiveOperationException ignored) {
            // the armor row stays hidden rather than breaking the HUD
        }
        g.disableScissor();
    }

    private static void pass(LayeredDraw.Layer hotbar, GuiGraphics g, DeltaTracker delta, int x0, int y0, int x1, int y1) {
        if (x1 <= x0 || y1 <= y0) return;
        g.enableScissor(x0, y0, x1, y1);
        hotbar.render(g, delta);
        g.disableScissor();
    }
}
