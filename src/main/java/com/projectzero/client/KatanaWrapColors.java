package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The katana's grip wrap and cord (tint 0 on the model, tools/textures/blades_3d.py) are black by
 * default and take any dye colour the player gives them (owner 2026-12-19: "you can put your own wrap
 * but the default wrap is black"). The katana is in {@code #minecraft:dyeable}, so the vanilla dye
 * recipe works in a crafting grid; the planned forging minigame (DESIGN-DOCUMENT §16b) can set the
 * same {@code dyed_color} component when the smith picks a wrap.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class KatanaWrapColors {
    private KatanaWrapColors() {}

    /** The default wrap: a soft black, a little lifted so the diamond pattern still reads. */
    public static final int DEFAULT_WRAP = 0x1E1C22;

    @SubscribeEvent
    public static void onItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> {
            if (tint != 0) return -1;
            DyedItemColor dye = stack.get(DataComponents.DYED_COLOR);
            return 0xFF000000 | (dye == null ? DEFAULT_WRAP : dye.rgb());
        }, ModItems.IRON_KATANA.get());
    }
}
