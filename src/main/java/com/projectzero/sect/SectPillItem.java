package com.projectzero.sect;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Simple consumable Hanging Mist Sect pill (60s buff) sold by the Herbalist.
 *
 * <p>TODO(claude-art): replace placeholder 16x16 pill icons.
 */
public class SectPillItem extends Item {
    public enum Kind {
        CLEAR_BREATH("tooltip.projectzero.pill.clear_breath"),
        STEADY_ROOT("tooltip.projectzero.pill.steady_root"),
        LIGHT_BODY("tooltip.projectzero.pill.light_body");

        public final String tooltipKey;

        Kind(String tooltipKey) {
            this.tooltipKey = tooltipKey;
        }
    }

    private final Kind kind;

    public SectPillItem(Kind kind) {
        super(new Properties().stacksTo(16).food(new FoodProperties.Builder()
                .nutrition(1)
                .saturationModifier(0.1F)
                .alwaysEdible()
                .fast()
                .build()));
        this.kind = kind;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide() && entity instanceof ServerPlayer player) {
            long until = level.getGameTime() + SectRules.PILL_DURATION_TICKS;
            switch (kind) {
                case CLEAR_BREATH -> {
                    player.getPersistentData().putLong("projectzero:clear_breath_until", until);
                }
                case STEADY_ROOT -> {
                    player.getPersistentData().putLong("projectzero:steady_root_until", until);
                    player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, SectRules.PILL_DURATION_TICKS, 0));
                }
                case LIGHT_BODY -> {
                    player.addEffect(new MobEffectInstance(MobEffects.JUMP, SectRules.PILL_DURATION_TICKS, 1));
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, SectRules.PILL_DURATION_TICKS, 0));
                }
            }
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        super.appendHoverText(stack, ctx, out, flag);
        out.add(Component.translatable(kind.tooltipKey).withStyle(ChatFormatting.AQUA));
    }
}
