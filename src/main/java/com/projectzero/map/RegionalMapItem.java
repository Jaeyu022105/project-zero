package com.projectzero.map;

import com.projectzero.anim.PlayerAnim;
import com.projectzero.client.ClientSkillVisuals;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SkillVisualPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A consumable chart that marks a broad square as known without exposing terrain. */
public final class RegionalMapItem extends Item {
    public RegionalMapItem(Properties properties) { super(properties); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            MapExplorationService.reveal(serverPlayer, MapRules.REGIONAL_MAP_RADIUS_CHUNKS, true);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            ModNetwork.sendToTrackingAndSelf(serverPlayer, new SkillVisualPacket(serverPlayer.getId(),
                    ClientSkillVisuals.Kind.ANIM.ordinal(), PlayerAnim.MAP_CHART.ordinal(), PlayerAnim.MAP_CHART.ticks));
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("item.projectzero.regional_map.used"), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
