package com.projectzero.combat.forged;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** A weapon forged from monster parts. Its trait lives in {@link ForgedWeaponTraits}. */
public class ForgedWeaponItem extends SwordItem {
    private final ForgedWeapon weapon;

    public ForgedWeaponItem(ForgedWeapon weapon) {
        this(weapon, new ForgedTier(weapon));
    }

    private ForgedWeaponItem(ForgedWeapon weapon, Tier tier) {
        super(tier, new Properties().rarity(weapon.rarity)
                .attributes(SwordItem.createAttributes(tier, weapon.baseDamage, weapon.speed)));
        this.weapon = weapon;
    }

    public ForgedWeapon weapon() {
        return weapon;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        super.appendHoverText(stack, ctx, out, flag);
        out.add(Component.translatable(weapon.traitKey()).withStyle(ChatFormatting.AQUA));
        out.add(Component.translatable("tooltip.projectzero.forged.repair",
                weapon.signaturePart().getDescription()).withStyle(ChatFormatting.GRAY));
    }

    private record ForgedTier(ForgedWeapon weapon) implements Tier {
        @Override public int getUses() { return weapon.durability; }
        @Override public float getSpeed() { return 7.0F; }
        @Override public float getAttackDamageBonus() { return weapon.tierDamage; }
        @Override public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_IRON_TOOL; }
        @Override public int getEnchantmentValue() { return 14; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(weapon.signaturePart()); }
    }
}
