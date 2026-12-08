package com.projectzero.client.magic;

import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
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
 * Full-screen magic feedback for this client: the Flashpoint white frame (off with the
 * {@code spellFlashes} option, which leaves a faint edge glow) and Ward Break cracks along the
 * screen edges (§9e).
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class MagicHudFx {
    private MagicHudFx() {}

    private static boolean installed;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (installed || mc.gui == null) return;
        installed = true;
        try {
            for (Field f : Gui.class.getDeclaredFields()) {
                if (f.getType() == LayeredDraw.class) {
                    f.setAccessible(true);
                    ((LayeredDraw) f.get(mc.gui)).add(MagicHudFx::render);
                    return;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            ProjectZero.LOGGER.warn("Magic HUD fx: could not attach to Gui LayeredDraw", e);
        }
    }

    private static final net.minecraft.resources.ResourceLocation[] IMPACT = new net.minecraft.resources.ResourceLocation[4];
    /** God Wand's impact frames (HyIsNoob, used with permission; see CREDITS.md), 1920x1080. */
    private static final net.minecraft.resources.ResourceLocation[] GW_IMPACT = new net.minecraft.resources.ResourceLocation[4];

    static {
        for (int i = 0; i < IMPACT.length; i++) {
            IMPACT[i] = ProjectZero.id("textures/gui/magic/impact_frame_" + i + ".png");
            GW_IMPACT[i] = ProjectZero.id("textures/godwand/vfx/impact_frame_" + i + ".png");
        }
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        int w = g.guiWidth(), h = g.guiHeight();
        float partial = delta.getGameTimeDeltaPartialTick(false);
        if (ClientMagicFx.impactTicks > 0 && !Minecraft.getInstance().options.hideGui) {
            // Manga-burst impact frame: one drawn frame per tick, stretched over the screen.
            int frame = Math.min(IMPACT.length - 1, ClientMagicFx.impactTotal - ClientMagicFx.impactTicks);
            float a = com.projectzero.magic.MagicRules.IMPACT_FRAME_ALPHA * (frame == IMPACT.length - 1 ? 0.6F : 1F);
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            g.setColor(1F, 1F, 1F, a);
            if (ClientConfig.GODWAND_ART.get()) {
                g.blit(GW_IMPACT[frame], 0, 0, w, h, 0F, 0F, 1920, 1080, 1920, 1080);
            } else {
                g.blit(IMPACT[frame], 0, 0, w, h, 0F, 0F, 320, 180, 320, 180);
            }
            g.setColor(1F, 1F, 1F, 1F);
            com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        }
        if (ClientMagicFx.flashTicks > 0) {
            float k = Math.max(0F, (ClientMagicFx.flashTicks - partial) / ClientMagicFx.flashTotal) * ClientMagicFx.flashStrength;
            if (ClientConfig.SPELL_FLASHES.get()) {
                g.fill(0, 0, w, h, ((int) (230 * k) << 24) | 0xFFFFFF);
            } else {
                int a = (int) (90 * k) << 24 | 0xFFFFFF;
                g.fill(0, 0, w, 3, a);
                g.fill(0, h - 3, w, h, a);
            }
        }
        if (ClientMagicFx.crackTicks > 0) {
            float k = Math.max(0F, (ClientMagicFx.crackTicks - partial) / ClientMagicFx.crackTotal) * ClientMagicFx.crackStrength;
            int a = (int) (200 * k);
            if (a > 4) cracks(g, w, h, (a << 24) | 0x7FD8FF);
        }
    }

    /** Thin jagged cracks running in from each corner, drawn as short 1-px steps. */
    private static void cracks(GuiGraphics g, int w, int h, int color) {
        int[][] starts = {{0, 0, 1, 1}, {w, 0, -1, 1}, {0, h, 1, -1}, {w, h, -1, -1}};
        java.util.Random rnd = new java.util.Random(7);
        for (int[] s : starts) {
            for (int branch = 0; branch < 3; branch++) {
                int x = s[0], y = s[1];
                int len = 20 + rnd.nextInt(30);
                for (int i = 0; i < len; i++) {
                    x += s[2] * (rnd.nextInt(3) == 0 ? 0 : 2);
                    y += s[3] * (rnd.nextInt(3) == 0 ? 0 : 2);
                    g.fill(x, y, x + 2, y + 1, color);
                }
            }
        }
    }
}
