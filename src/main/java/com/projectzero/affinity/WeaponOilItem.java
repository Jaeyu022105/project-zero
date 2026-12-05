package com.projectzero.affinity;

import com.projectzero.combat.WeaponClassRules;
import com.projectzero.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Consumable weapon oil (Sun, Frost, or Blight): hold in the offhand and a melee weapon in the
 * main hand, then right-click to coat the weapon with that element for 3 minutes (§22b).
 *
 * <p>TODO(claude-art): replace placeholder 16x16 oil vial icons.
 */
public class WeaponOilItem extends Item {
    private final DamageTag element;

    public WeaponOilItem(DamageTag element) {
        super(new Properties().stacksTo(16));
        this.element = element;
    }

    public DamageTag element() {
        return element;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack oilStack = player.getItemInHand(hand);
        if (hand != InteractionHand.OFF_HAND) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("message.projectzero.oil.use_offhand")
                        .withStyle(ChatFormatting.YELLOW), true);
            }
            return InteractionResultHolder.pass(oilStack);
        }

        ItemStack weapon = player.getMainHandItem();
        if (weapon.isEmpty() || !WeaponClassRules.isMelee(weapon)) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("message.projectzero.oil.need_weapon")
                        .withStyle(ChatFormatting.YELLOW), true);
            }
            return InteractionResultHolder.fail(oilStack);
        }

        if (!level.isClientSide()) {
            long until = level.getGameTime() + AffinityRules.OIL_DURATION_TICKS;
            weapon.set(ModDataComponents.WEAPON_OIL_ELEMENT.get(), element.key());
            weapon.set(ModDataComponents.WEAPON_OIL_UNTIL.get(), until);
            if (!player.getAbilities().instabuild) {
                oilStack.shrink(1);
            }
            level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(),
                    SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.85F, 1.15F);
            player.displayClientMessage(Component.translatable("message.projectzero.oil.applied",
                    Component.translatable("affinity.projectzero.tag." + element.key()))
                    .withStyle(ChatFormatting.AQUA), true);
        }
        return InteractionResultHolder.sidedSuccess(oilStack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        super.appendHoverText(stack, ctx, out, flag);
        out.add(Component.translatable("tooltip.projectzero.weapon_oil",
                Component.translatable("affinity.projectzero.tag." + element.key())).withStyle(ChatFormatting.GRAY));
    }
}
