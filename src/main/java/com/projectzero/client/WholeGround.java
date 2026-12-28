package com.projectzero.client;

import com.projectzero.ProjectZero;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Closes holes in the ground. The game works out anew which 16-block sections can be seen only when the eye moves by 8
 * blocks. In between it adds the sections that were just built, one by one, and one whose neighbours toward the eye
 * come later is passed over and stays away: after a jump up from a street, large pieces of the land were sky for as
 * long as one stood still (2026-12-28). So while sections are still coming in, the whole view is worked out again once
 * a second. The game does that beside the drawing.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class WholeGround {
    private WholeGround() {}

    private static int ticks, drawn;

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || ++ticks % 20 != 0) return;
        LevelRenderer renderer = mc.levelRenderer;
        int now = renderer.countRenderedSections();
        if (now == drawn && renderer.hasRenderedAllSections()) return;
        drawn = now;
        renderer.needsUpdate();
    }
}
