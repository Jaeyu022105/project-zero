package com.projectzero.magic.legendary;

import com.projectzero.magic.DreadSounds;

import com.projectzero.magic.MagicElement;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Dawnlance (our own legendary design): a spear that calls light down from the sky. Right-click marks
 * the aimed spot and the line toward it; five pillars of light smite down one after another, ending on
 * the mark. Undead take double.
 */
public class DawnlanceItem extends SwordItem {
    public DawnlanceItem() {
        super(Tiers.NETHERITE, new Properties().fireResistant().rarity(Rarity.EPIC)
                .attributes(SwordItem.createAttributes(Tiers.NETHERITE, 5, -2.8F)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer p) {
            Vec3 mark = Legendary.aim(p, 40);
            Vec3 start = p.position();
            for (int k = 1; k <= 5; k++) {
                Vec3 at = start.add(mark.subtract(start).scale(k / 5.0));
                Vec3 ground = new Vec3(at.x, groundY(p, at), at.z);
                Legendary.pillar(p, ground, 6 + k * 4, k == 5 ? 3.5 : 2.2, k == 5 ? 20 : 12, MagicElement.SUN);
            }
            DreadSounds.spell(p.serverLevel(), p.getX(), p.getY() + 1, p.getZ(), SoundEvents.TRIDENT_RETURN, 1.5F, 0.6F);
            p.getCooldowns().addCooldown(this, 120);
        }
        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private static double groundY(ServerPlayer p, Vec3 at) {
        int y = p.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (int) Math.floor(at.x), (int) Math.floor(at.z));
        return Math.abs(y - at.y) > 8 ? at.y : y;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        out.add(Component.translatable("item.projectzero.dawnlance.tip").withStyle(ChatFormatting.YELLOW));
    }
}
