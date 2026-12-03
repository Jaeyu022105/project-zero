package com.projectzero.combat;

import com.projectzero.anim.PlayerAnim;
import net.minecraft.world.item.*;
import org.jetbrains.annotations.Nullable;

/**
 * Server-authoritative weapon class resolution and per-class combat numbers (DESIGN-DOCUMENT.md §12b).
 *
 * <p>Classification checks {@code #projectzero:weapon_class/<name>} item tags first so datapacks can
 * reclassify any item (including vanilla swords/axes), then falls back to item type / attack speed.
 * Bows, crossbows, fishing rods, shields, throwable potions, blocks, and food-on-a-stick return null.
 */
public final class WeaponClassRules {
    private WeaponClassRules() {}

    public record Resolution(WeaponClass weaponClass, boolean fromTag) {}

    public record Stats(
            int windupTicks,
            double poiseDamage,
            int comboLength,
            double reachBonus,
            double runLunge,
            int drawTicks,
            boolean breaksGuards,
            PlayerAnim[] comboAnims
    ) {}

    // TODO(claude-art): replace placeholder WeaponClass combo animations with per-class poses.
    public static Stats stats(WeaponClass wc) {
        return switch (wc) {
            case FIST -> new Stats(1, 2.0, 3, 0.0, 0.32, 3, false,
                    new PlayerAnim[]{PlayerAnim.WEAPON_FIST});
            case DAGGER -> new Stats(2, 4.0, 4, 0.0, 0.42, 4, false,
                    new PlayerAnim[]{PlayerAnim.WEAPON_DAGGER});
            case SHORT_SWORD -> new Stats(2, 5.0, 3, 0.0, 0.38, 4, false,
                    new PlayerAnim[]{PlayerAnim.WEAPON_SWORD, PlayerAnim.WEAPON_SWORD_BACK});
            case LONGSWORD -> new Stats(3, 6.0, 3, 0.0, 0.36, 5, false,
                    new PlayerAnim[]{PlayerAnim.WEAPON_SWORD, PlayerAnim.WEAPON_SWORD_BACK});
            case GREATSWORD -> new Stats(7, 15.0, 2, 0.35, 0.22, 8, false,
                    new PlayerAnim[]{PlayerAnim.WEAPON_HEAVY});
            case CURVED_BLADE -> new Stats(3, 6.0, 3, 0.0, 0.40, 4, false,
                    new PlayerAnim[]{PlayerAnim.WEAPON_SWORD, PlayerAnim.WEAPON_SWORD_BACK});
            case SPEAR -> new Stats(4, 7.5, 3, 0.75, 0.34, 6, false,
                    new PlayerAnim[]{PlayerAnim.WEAPON_TRIDENT});
            case AXE -> new Stats(6, 10.5, 2, 0.0, 0.26, 6, false,
                    new PlayerAnim[]{PlayerAnim.WEAPON_AXE});
            case GREAT_AXE -> new Stats(8, 16.0, 2, 0.25, 0.20, 8, false,
                    new PlayerAnim[]{PlayerAnim.WEAPON_AXE, PlayerAnim.WEAPON_HEAVY});
            case HAMMER -> new Stats(8, 14.0, 2, 0.0, 0.20, 8, true,
                    new PlayerAnim[]{PlayerAnim.WEAPON_MACE});
            case GAUNTLET -> new Stats(2, 5.5, 4, 0.0, 0.38, 4, false,
                    new PlayerAnim[]{PlayerAnim.WEAPON_FIST, PlayerAnim.PUNCH});
            case SCYTHE -> new Stats(5, 9.0, 3, 0.65, 0.30, 7, false,
                    new PlayerAnim[]{PlayerAnim.WEAPON_HEAVY, PlayerAnim.WEAPON_SWORD_BACK});
            case WHIP -> new Stats(3, 4.5, 3, 1.00, 0.32, 5, false,
                    new PlayerAnim[]{PlayerAnim.WEAPON_DAGGER});
            case WAND -> new Stats(2, 3.0, 2, 0.0, 0.28, 4, false,
                    new PlayerAnim[]{PlayerAnim.CAST_UP});
            case STAFF -> new Stats(4, 6.5, 2, 0.40, 0.26, 6, false,
                    new PlayerAnim[]{PlayerAnim.WEAPON_TRIDENT});
            case TOOL -> new Stats(4, 6.0, 2, 0.0, 0.28, 5, false,
                    new PlayerAnim[]{PlayerAnim.WEAPON_AXE, PlayerAnim.WEAPON_SWORD});
        };
    }

    /** True if {@code stack} is a melee item (including empty hand = FIST). */
    public static boolean isMelee(ItemStack stack) {
        return resolve(stack, 4.0) != null;
    }

    /** Classifies {@code stack} using item tags first, then type/attack-speed fallback. Returns null if non-melee. */
    public static @Nullable WeaponClass classify(ItemStack stack, double attackSpeed) {
        Resolution res = resolve(stack, attackSpeed);
        return res == null ? null : res.weaponClass();
    }

    /** Classifies an outgoing stack by its own tags and vanilla item type, without player attributes. */
    public static @Nullable WeaponClass classifyByItemType(ItemStack stack) {
        if (stack.isEmpty()) return WeaponClass.FIST;
        for (WeaponClass wc : WeaponClass.values()) {
            if (stack.is(wc.itemTag)) return wc;
        }
        Item item = stack.getItem();
        if (item instanceof ProjectileWeaponItem || item instanceof FishingRodItem || item instanceof ShieldItem
                || item instanceof ThrowablePotionItem || item instanceof BlockItem
                || item instanceof FoodOnAStickItem) return null;
        if (item instanceof SwordItem) return WeaponClass.LONGSWORD;
        if (item instanceof AxeItem) return WeaponClass.AXE;
        if (item instanceof MaceItem) return WeaponClass.HAMMER;
        if (item instanceof TridentItem) return WeaponClass.SPEAR;
        if (item instanceof DiggerItem) return WeaponClass.TOOL;
        return null;
    }

    public static @Nullable Resolution resolve(ItemStack stack, double attackSpeed) {
        if (stack.isEmpty()) {
            return new Resolution(WeaponClass.FIST, false);
        }
        // 1. Item tags always take priority (allows datapacks to reclassify any weapon).
        for (WeaponClass wc : WeaponClass.values()) {
            if (stack.is(wc.itemTag)) {
                return new Resolution(wc, true);
            }
        }
        // 2. Exclude non-melee items (ranged, shields, throwables, blocks).
        Item item = stack.getItem();
        if (item instanceof ProjectileWeaponItem || item instanceof FishingRodItem || item instanceof ShieldItem
                || item instanceof ThrowablePotionItem || item instanceof BlockItem
                || item instanceof FoodOnAStickItem) {
            return null;
        }
        // 3. Fallback by vanilla/modded item type, then attack speed.
        if (item instanceof SwordItem) {
            return new Resolution(attackSpeed >= 2.8 ? WeaponClass.SHORT_SWORD : WeaponClass.LONGSWORD, false);
        }
        if (item instanceof AxeItem) return new Resolution(WeaponClass.AXE, false);
        if (item instanceof MaceItem) return new Resolution(WeaponClass.HAMMER, false);
        if (item instanceof TridentItem) return new Resolution(WeaponClass.SPEAR, false);
        if (item instanceof DiggerItem) return new Resolution(WeaponClass.TOOL, false);

        // Ordinary items (paper, food, materials, slips) carry no attack damage: they fight like a bare hand.
        // Only unknown modded weapons that really add attack damage fall through to the attack-speed guess.
        if (!addsAttackDamage(stack)) return new Resolution(WeaponClass.FIST, false);
        if (attackSpeed >= 3.2) return new Resolution(WeaponClass.DAGGER, false);
        if (attackSpeed >= 2.2) return new Resolution(WeaponClass.SHORT_SWORD, false);
        if (attackSpeed >= 1.5) return new Resolution(WeaponClass.LONGSWORD, false);
        if (attackSpeed >= 0.9) return new Resolution(WeaponClass.AXE, false);
        return new Resolution(WeaponClass.GREATSWORD, false);
    }

    private static boolean addsAttackDamage(ItemStack stack) {
        var mods = stack.getOrDefault(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,
                net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
        for (var entry : mods.modifiers()) {
            if (entry.attribute().equals(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)) return true;
        }
        return false;
    }

    public static int windupTicks(WeaponClass wc) {
        return stats(wc).windupTicks();
    }

    public static double poiseDamage(WeaponClass wc) {
        return stats(wc).poiseDamage();
    }

    public static int comboLength(WeaponClass wc) {
        return stats(wc).comboLength();
    }

    public static double reachBonus(WeaponClass wc) {
        return stats(wc).reachBonus();
    }

    public static double runLunge(WeaponClass wc) {
        return stats(wc).runLunge();
    }

    public static int drawTicks(WeaponClass wc) {
        return stats(wc).drawTicks();
    }

    /** Hammers and maces break guards (triple poise damage vs blocking targets, hook for future shield-break). */
    public static boolean breaksGuards(WeaponClass wc) {
        return stats(wc).breaksGuards();
    }

    public static PlayerAnim animation(WeaponClass wc, int combo) {
        PlayerAnim[] anims = stats(wc).comboAnims();
        return anims[Math.floorMod(combo, anims.length)];
    }
}
