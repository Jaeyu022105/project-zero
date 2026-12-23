package com.projectzero.client;

import com.projectzero.ProjectZero;
import com.projectzero.combat.ParryRules;
import com.projectzero.network.GuardPacket;
import com.projectzero.network.ModNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-side guard input tracker: watches right-click (with melee weapons or shields) and the
 * optional {@link ModKeyBindings#GUARD} key, sending {@link GuardPacket} on press/release.
 * Leaves vanilla food, blocks, bows, potions, and shield blocking intact.
 *
 * <p>Note: after absorbing a plain block, the server drops the guard into block recovery; holding
 * right-click through a block requires releasing and pressing again to raise a fresh guard.
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientGuardHandler {
    private ClientGuardHandler() {}

    private static boolean guarding;

    public static boolean isGuarding() { return guarding; }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null || mc.isPaused() || !player.isAlive()) {
            if (guarding) {
                guarding = false;
                if (mc.getConnection() != null) {
                    ModNetwork.sendToServer(new GuardPacket(false));
                }
            }
            return;
        }

        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        boolean keyGuard = ModKeyBindings.GUARD.isDown() && ParryRules.canGuard(main, off);
        boolean rightClickGuard = mc.options.keyUse.isDown() && ParryRules.canRightClickGuard(main, off);
        boolean wantGuard = !ClientDodgeHandler.isRolling() && (keyGuard || rightClickGuard);

        if (wantGuard != guarding) {
            if (wantGuard) com.projectzero.client.anim.MeleeAttackClient.feint(player);    // first, so the guard can go up
            guarding = wantGuard;
            ModNetwork.sendToServer(new GuardPacket(wantGuard));
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        guarding = false;
        ClientParryFeedback.reset();
    }
}
