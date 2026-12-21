package com.projectzero.client.sea;

import com.projectzero.ProjectZero;
import com.projectzero.registry.ModItems;
import com.projectzero.sea.SeaRules;
import com.projectzero.sea.SeaZone;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-side underwater fog scaling per {@link SeaZone} (DESIGN-DOCUMENT.md §33a).
 * Night Vision and Conduit Power remain applied by vanilla before this multiplier scales the far plane.
 * Wearing the Tideglass Helm moves visibility one zone step lighter.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SeaFog {
    private SeaFog() {}

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (event.getCamera().getFluidInCamera() != FogType.WATER) return;
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;

        BlockPos camPos = BlockPos.containing(event.getCamera().getPosition());
        SeaZone zone = SeaZone.of(player.level(), camPos);
        if (zone == SeaZone.NONE) return;

        if (player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.TIDEGLASS_HELM.get())) {
            zone = zone.lighterStep();
        }
        float scale = SeaRules.fogScale(zone);
        if (scale >= 0.999F) return;

        float far = Math.max(6.0F, event.getFarPlaneDistance() * scale);
        float near = Math.min(event.getNearPlaneDistance(), far * 0.45F);
        event.setFarPlaneDistance(far);
        event.setNearPlaneDistance(near);
        event.setCanceled(true);
    }
}
