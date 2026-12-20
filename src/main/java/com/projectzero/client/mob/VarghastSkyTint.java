package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import com.projectzero.mobs.varghast.VarghastEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Varghast's phase 3 howl turns the sky blood-red (DESIGN-DOCUMENT.md §22c): while an unchained Varghast is
 * within {@link #RANGE} blocks, the fog and horizon ease toward deep red, and ease back after it dies or the
 * player leaves.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class VarghastSkyTint {
    private VarghastSkyTint() {}

    private static final double RANGE = 120.0;
    private static final float MAX_TINT = 0.75F;

    private static float target = 0F;
    private static float strength = 0F;
    private static float strengthO = 0F;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        strengthO = strength;
        if (mc.level == null || mc.player == null) {
            target = 0F;
            strength = 0F;
            return;
        }
        if (mc.player.tickCount % 10 == 0) {
            AABB box = mc.player.getBoundingBox().inflate(RANGE);
            target = mc.level.getEntitiesOfClass(VarghastEntity.class, box, v -> v.isAlive() && v.bossPhase() >= 3)
                    .isEmpty() ? 0F : 1F;
        }
        strength += (target - strength) * 0.03F;
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float s = Mth.lerp((float) event.getPartialTick(), strengthO, strength) * MAX_TINT;
        if (s < 0.002F) return;
        event.setRed(Mth.lerp(s, event.getRed(), 0.52F));
        event.setGreen(Mth.lerp(s, event.getGreen(), 0.05F));
        event.setBlue(Mth.lerp(s, event.getBlue(), 0.06F));
    }
}
