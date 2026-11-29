package com.projectzero.combat;

import com.projectzero.anim.PlayerAnim;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;

/** Server and client agree on attack anticipation from the held item's weight class. */
public final class WeaponFeelRules {
    private WeaponFeelRules() {}

    public static boolean isMelee(ItemStack stack) {
        if (stack.isEmpty()) return true;
        Item item = stack.getItem();
        return !(item instanceof ProjectileWeaponItem || item instanceof FishingRodItem || item instanceof ShieldItem
                || item instanceof ThrowablePotionItem || item instanceof BlockItem
                || item instanceof FoodOnAStickItem);
    }

    public static int strikeTicks(ItemStack stack, double attackSpeed) {
        if (stack.isEmpty()) return 1;
        Item item = stack.getItem();
        if (item instanceof SwordItem) return attackSpeed >= 2.8 ? 2 : 3;
        if (item instanceof TridentItem) return 4;
        if (item instanceof AxeItem) return 6;
        if (item instanceof MaceItem) return 8;
        if (attackSpeed >= 3.2) return 2;
        if (attackSpeed >= 2.2) return 3;
        if (attackSpeed >= 1.5) return 4;
        if (attackSpeed >= 0.9) return 6;
        return 8;
    }

    public static PlayerAnim animation(ItemStack stack, int combo, double attackSpeed) {
        if (stack.isEmpty()) return PlayerAnim.WEAPON_FIST;
        Item item = stack.getItem();
        if (item instanceof SwordItem) return (combo & 1) == 0 ? PlayerAnim.WEAPON_SWORD : PlayerAnim.WEAPON_SWORD_BACK;
        if (item instanceof TridentItem) return PlayerAnim.WEAPON_TRIDENT;
        if (item instanceof AxeItem) return PlayerAnim.WEAPON_AXE;
        if (item instanceof MaceItem) return PlayerAnim.WEAPON_MACE;
        if (attackSpeed >= 2.8) return PlayerAnim.WEAPON_DAGGER;
        return PlayerAnim.WEAPON_HEAVY;
    }

    public static double attackSpeed(net.minecraft.world.entity.LivingEntity player) {
        return player.getAttributeValue(Attributes.ATTACK_SPEED);
    }
}
