package com.projectzero.koi;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluids;

import java.util.List;

/** A koi in a bucket of water; says which kind it holds and whether it is still a fry. */
public class KoiBucketItem extends MobBucketItem {
    public KoiBucketItem(Properties p) {
        super(KoiContent.KOI, () -> Fluids.WATER, () -> SoundEvents.BUCKET_EMPTY_FISH, p);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        CompoundTag t = stack.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag();
        if (!t.contains("Variety")) return;
        lines.add(Component.translatable("koi.projectzero." + t.getString("Variety")).withStyle(ChatFormatting.GOLD));
        if (t.getInt("KoiAge") < KoiRules.GROW_TICKS) lines.add(Component.translatable("koi.projectzero.fry").withStyle(ChatFormatting.GRAY));
        else if (t.getInt("Meals") >= KoiRules.TRUST_MEALS) lines.add(Component.translatable("koi.projectzero.trusts").withStyle(ChatFormatting.GRAY));
    }
}
