package com.projectzero.mobs.wyvern;

import com.projectzero.registry.ModMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * Wyvern Bone Spear (polearm: {@code #projectzero:weapon_class/spear}) and Wyvern Bone Greatsword
 * ({@code #projectzero:weapon_class/greatsword}), crafted from wyvern bone & scales (§23f).
 *
 * <p>TODO(claude-art): replace placeholder 16x16 weapon sprites and custom weapon poses.
 */
public class WyvernBoneWeaponItem extends SwordItem {
    public static final Tier WYVERN_BONE_TIER = new Tier() {
        @Override public int getUses() { return 1480; }
        @Override public float getSpeed() { return 8.0F; }
        @Override public float getAttackDamageBonus() { return 3.0F; }
        @Override public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_DIAMOND_TOOL; }
        @Override public int getEnchantmentValue() { return 14; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(ModMaterials.WYVERN_BONE.get()); }
    };

    private final String tooltipKey;

    public WyvernBoneWeaponItem(int bonusAttackDamage, float attackSpeed, String tooltipKey) {
        super(WYVERN_BONE_TIER, new Properties()
                .rarity(Rarity.RARE)
                .attributes(SwordItem.createAttributes(WYVERN_BONE_TIER, bonusAttackDamage, attackSpeed)));
        this.tooltipKey = tooltipKey;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> out, TooltipFlag flag) {
        super.appendHoverText(stack, ctx, out, flag);
        out.add(Component.translatable(tooltipKey).withStyle(ChatFormatting.GRAY));
    }
}
