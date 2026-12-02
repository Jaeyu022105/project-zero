package com.projectzero.combat;

import com.projectzero.anim.PlayerAnim;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

/** Server and client agree on attack anticipation from the held item's {@link WeaponClass}. */
public final class WeaponFeelRules {
    private WeaponFeelRules() {}

    public static boolean isMelee(ItemStack stack) {
        return WeaponClassRules.isMelee(stack);
    }

    public static int strikeTicks(ItemStack stack, double attackSpeed) {
        WeaponClass wc = WeaponClassRules.classify(stack, attackSpeed);
        if (wc == null) return 3;
        if (wc == WeaponClass.TOOL) {
            if (attackSpeed >= 3.2) return 2;
            if (attackSpeed >= 2.2) return 3;
            if (attackSpeed >= 1.5) return 4;
            if (attackSpeed >= 0.9) return 6;
            return 8;
        }
        return WeaponClassRules.windupTicks(wc);
    }

    public static int strikeTicks(net.minecraft.world.entity.player.Player player, ItemStack stack, double attackSpeed) {
        int base = strikeTicks(stack, attackSpeed);
        return base + ArmorWeightRules.windupPenalty(player, base);
    }

    public static PlayerAnim animation(ItemStack stack, int combo, double attackSpeed) {
        WeaponClass wc = WeaponClassRules.classify(stack, attackSpeed);
        if (wc == null) return PlayerAnim.WEAPON_FIST;
        return WeaponClassRules.animation(wc, combo);
    }

    public static double attackSpeed(net.minecraft.world.entity.LivingEntity player) {
        return player.getAttributeValue(Attributes.ATTACK_SPEED);
    }
}
