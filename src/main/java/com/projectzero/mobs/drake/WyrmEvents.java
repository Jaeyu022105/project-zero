package com.projectzero.mobs.drake;

import com.projectzero.ProjectZero;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Registers {@link WyrmCommands} on the Forge bus (§26d). */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WyrmEvents {
    private WyrmEvents() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        WyrmCommands.register(event.getDispatcher());
    }
}
