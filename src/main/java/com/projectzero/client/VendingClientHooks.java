package com.projectzero.client;

import com.projectzero.city.VendingOffer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.util.List;

/** Client-only boundary for the server opened vending screen. */
public final class VendingClientHooks {
    private VendingClientHooks() {}
    public static void open(BlockPos pos, List<VendingOffer> offers) {
        Minecraft.getInstance().setScreen(new com.projectzero.client.transit.VendingScreen(pos, offers));
    }
}
