package com.projectzero.anim;

import com.projectzero.ProjectZero;
import com.projectzero.client.ClientSkillVisuals;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SkillVisualPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Broadcasts distinct hand poses for bare-hand interactions and block placement. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class InteractionAnimationEvents {
    private InteractionAnimationEvents() {}

    @SubscribeEvent
    public static void onBlockUse(PlayerInteractEvent.RightClickBlock event) {
        PlayerAnim animation = event.getItemStack().isEmpty() ? PlayerAnim.INTERACT_BLOCK
                : event.getItemStack().getItem() instanceof net.minecraft.world.item.BlockItem ? PlayerAnim.PLACE_BLOCK : null;
        play(event, animation);
    }

    @SubscribeEvent
    public static void onEntityUse(PlayerInteractEvent.EntityInteract event) {
        play(event, event.getItemStack().isEmpty() ? PlayerAnim.INTERACT_ENTITY : null);
    }

    private static void play(PlayerInteractEvent event, PlayerAnim animation) {
        if (animation == null || event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND
                || !(event.getEntity() instanceof ServerPlayer player)
                || player.level().isClientSide()) return;
        ModNetwork.sendToTrackingAndSelf(player, new SkillVisualPacket(player.getId(),
                ClientSkillVisuals.Kind.ANIM.ordinal(), animation.ordinal(), animation.ticks));
    }
}
