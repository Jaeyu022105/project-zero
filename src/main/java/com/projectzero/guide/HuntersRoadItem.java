package com.projectzero.guide;

import com.projectzero.client.ScreenClientHooks;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import java.util.List;

/**
 * The Hunter's Road ({@code projectzero:hunters_road}) playthrough guide book item
 * (DESIGN-DOCUMENT.md §27).
 *
 * <p>Right-click asks the server to run a fresh criteria check, sync progress, and open
 * {@code GuideBookScreen}. Glints on the client whenever any completed entry or chapter seal
 * reward is waiting to be claimed.
 */
public class HuntersRoadItem extends Item {
    public HuntersRoadItem() {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            GuideService.openBook(sp);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        Boolean clientFoil = DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> ScreenClientHooks::guideHasUnclaimed);
        return Boolean.TRUE.equals(clientFoil) || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.projectzero.hunters_road.desc").withStyle(ChatFormatting.GRAY));
    }
}
