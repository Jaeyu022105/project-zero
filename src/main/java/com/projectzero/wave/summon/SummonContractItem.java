package com.projectzero.wave.summon;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** A summon contract: use it (as a summoner) to bind that summon to your roster. */
public class SummonContractItem extends Item {
    private final SummonSpecies species;

    public SummonContractItem(SummonSpecies species, Properties props) {
        super(props);
        this.species = species;
    }

    public SummonSpecies species() {
        return species;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp && SummonService.bindContract(sp, species)) {
            stack.consume(1, player);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Grade " + species.gradeLabel(1)).withStyle(species.gradeColor(1)));
        tip.add(Component.literal(String.join(" > ", species.forms)).withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal(species.blurb).withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.literal("Use to bind (summoner jobs only).").withStyle(ChatFormatting.AQUA));
    }
}
