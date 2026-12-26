package com.projectzero.client.sky;

import com.projectzero.ProjectZero;
import com.projectzero.config.ClientConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * Water beading on your view inside a cloud (DESIGN §43): small square drops that gather while you are in it, run down when
 * they are heavy enough and dry off outside. Only round the edges, so the middle of the screen stays clear for a fight.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class CloudDrops {
    private CloudDrops() {}

    private static final int MOST = 34;
    /** Share of the way from the middle of the screen to its edge that stays dry. */
    private static final float DRY = 0.55F;

    private static final class Drop {
        float x, y, yO, speed, water;
        int age, size;
    }

    private static final List<Drop> DROPS = new ArrayList<>();
    private static boolean installed;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!installed && mc.gui != null) install(mc);
        if (mc.level == null || mc.player == null) {
            DROPS.clear();
            return;
        }
        if (mc.isPaused()) return;
        boolean wet = CloudMarks.on() && SkyState.cloudsOn(mc.level) && ClientConfig.ATMOSPHERE.get() && SkyState.cameraInCloud > 0.35F
                && mc.options.getCameraType().isFirstPerson();
        RandomSource rnd = mc.level.random;
        if (wet && DROPS.size() < MOST && rnd.nextFloat() < 0.3F * SkyState.cameraInCloud) {
            Drop d = new Drop();
            d.x = rnd.nextFloat();
            d.y = d.yO = rnd.nextFloat();
            d.size = rnd.nextInt(5) == 0 ? 3 : 2;
            d.water = 0.3F;
            if (Math.max(Math.abs(d.x - 0.5F), Math.abs(d.y - 0.5F)) * 2F > DRY) DROPS.add(d);
        }
        for (Drop d : DROPS) {
            d.age++;
            d.yO = d.y;
            d.water = Mth.clamp(d.water + (wet ? 0.02F : -0.025F), 0F, 1F);
            // full drops let go, run a little and catch again
            if (d.size == 3 && d.age > 50) d.speed = SkyTextures.hash(d.age / 9, (int) (d.x * 997)) > 0.55F ? 0.012F : 0F;
            d.y += d.speed;
        }
        DROPS.removeIf(d -> d.water <= 0F || d.y > 1.02F || d.age > 400);
    }

    private static void install(Minecraft mc) {
        installed = true;
        try {
            for (Field f : Gui.class.getDeclaredFields()) {
                if (f.getType() == LayeredDraw.class) {
                    f.setAccessible(true);
                    ((LayeredDraw) f.get(mc.gui)).add(CloudDrops::render);
                    return;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            ProjectZero.LOGGER.warn("CloudDrops: could not attach to Gui LayeredDraw", e);
        }
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        if (DROPS.isEmpty() || Minecraft.getInstance().options.hideGui) return;
        float partial = delta.getGameTimeDeltaPartialTick(false);
        for (Drop d : DROPS) {
            int x = (int) (d.x * g.guiWidth()), y = (int) (Mth.lerp(partial, d.yO, d.y) * g.guiHeight()), s = d.size;
            float a = d.water * 0.6F;
            if (d.speed > 0F) g.fill(x + 1, y - 9, x + 2, y, argb(a * 0.25F, 0xEAF4FF));       // the track it leaves
            g.fill(x, y, x + s, y + s + 1, argb(a * 0.45F, 0xB9CEE2));
            g.fill(x, y + s, x + s, y + s + 1, argb(a * 0.5F, 0x5D7388));
            g.fill(x, y, x + 1, y + 1, argb(a, 0xFFFFFF));
        }
    }

    private static int argb(float a, int rgb) {
        return Mth.clamp((int) (a * 255F), 0, 255) << 24 | rgb;
    }
}
