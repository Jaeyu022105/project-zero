package com.projectzero.shrine.guardian;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** What a guardian gives to someone who has stood its test. Used, it calls; used on another player while sneaking, it names an heir. */
public class GuardianTokenItem extends Item {
    private final GuardianKind kind;

    public GuardianTokenItem(GuardianKind kind) {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
        this.kind = kind;
    }

    public GuardianKind kind() { return kind; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer sp) GuardianService.use(sp, kind, player.isSecondaryUseActive());
        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Player) || !player.isSecondaryUseActive()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer from && target instanceof ServerPlayer to) GuardianService.passDown(from, to, kind);
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("tooltip.projectzero.guardian." + kind.getSerializedName()).withStyle(ChatFormatting.AQUA));
        out.add(Component.translatable("tooltip.projectzero.guardian.use").withStyle(ChatFormatting.GRAY));
        if (kind == GuardianKind.LANTERNWHALE) out.add(Component.translatable("tooltip.projectzero.guardian.ferry").withStyle(ChatFormatting.GRAY));
        out.add(Component.translatable("tooltip.projectzero.guardian.heir").withStyle(ChatFormatting.DARK_GRAY));
    }
}
