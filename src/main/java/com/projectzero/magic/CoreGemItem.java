package com.projectzero.magic;

import com.projectzero.registry.ModDataComponents;
import com.projectzero.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Catalyst core (MAGIC-COMBAT-PLAN §3a): sets the element of a catalyst's Strike (Mana Bolt and
 * Piercing Ray). Use it with the catalyst in the off-hand, out of combat, to socket it; the old
 * core comes back. TODO(Skill Workbench): the plan swaps cores at the workbench, which does not
 * exist yet; the out-of-combat rule keeps it from being a mid-fight swap.
 */
public class CoreGemItem extends Item {
    private final MagicElement element;

    public CoreGemItem(MagicElement element, Properties properties) {
        super(properties.stacksTo(16));
        this.element = element;
    }

    public MagicElement element() {
        return element;
    }

    public static @Nullable MagicElement coreOf(ItemStack catalyst) {
        String raw = catalyst.get(ModDataComponents.CATALYST_CORE.get());
        return raw == null ? null : MagicElement.byName(raw);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gem = player.getItemInHand(hand);
        ItemStack cat = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (!(cat.getItem() instanceof CatalystItem) || cat.getItem() instanceof TestWandItem) {
            if (!level.isClientSide()) player.displayClientMessage(Component.translatable("magic.projectzero.core.need_catalyst")
                    .withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(gem);
        }
        if (level.isClientSide()) return InteractionResultHolder.success(gem);
        ServerPlayer sp = (ServerPlayer) player;
        if (!ManaControl.calm(sp)) {
            sp.displayClientMessage(Component.translatable("magic.projectzero.core.in_combat").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(gem);
        }
        MagicElement old = coreOf(cat);
        if (old == element) return InteractionResultHolder.fail(gem);
        cat.set(ModDataComponents.CATALYST_CORE.get(), element.id());
        if (!player.getAbilities().instabuild) gem.shrink(1);
        if (old != null) {
            Item back = ModItems.coreGem(old);
            if (back != null && !player.getInventory().add(new ItemStack(back))) player.drop(new ItemStack(back), false);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.PLAYERS, 1.0F, 1.4F);
        sp.displayClientMessage(Component.translatable("magic.projectzero.core.socketed", Component.translatable(
                "magic.projectzero.element." + element.id())).withStyle(ChatFormatting.AQUA), true);
        return InteractionResultHolder.consume(gem);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.projectzero.core.what").withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("tooltip.projectzero.core.how").withStyle(ChatFormatting.DARK_GRAY));
    }
}
