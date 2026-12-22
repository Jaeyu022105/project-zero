package com.projectzero.myth.item;

import com.projectzero.myth.projectile.BronzeQuillArrowEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Arrow crafted from 1 bronze_quill + 1 stick + 1 feather -> 4 (§33e).
 * Deals slightly more base damage than a vanilla arrow.
 *
 * TODO(claude-art): draw a dedicated 16x16 Bronze Quill Arrow icon; currently uses vanilla arrow model parent.
 */
public class BronzeQuillArrowItem extends ArrowItem {
    public BronzeQuillArrowItem(Properties properties) {
        super(properties);
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack ammo, LivingEntity shooter, @Nullable ItemStack weapon) {
        return new BronzeQuillArrowEntity(level, shooter, ammo.copyWithCount(1), weapon);
    }

    @Override
    public Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction direction) {
        BronzeQuillArrowEntity arrow = new BronzeQuillArrowEntity(level, pos.x(), pos.y(), pos.z(),
                stack.copyWithCount(1), null);
        arrow.pickup = AbstractArrow.Pickup.ALLOWED;
        return arrow;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.projectzero.bronze_quill_arrow.tip").withStyle(ChatFormatting.GRAY));
    }
}
