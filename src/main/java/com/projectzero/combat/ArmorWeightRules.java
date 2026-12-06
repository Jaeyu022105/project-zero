package com.projectzero.combat;

import com.projectzero.ProjectZero;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;

/**
 * Server-authoritative armor weight classification and effect numbers (DESIGN-DOCUMENT.md §12b).
 *
 * <p>Per-piece weights check {@code #projectzero:armor_weight/{light,medium,heavy}} first, then
 * fall back to vanilla {@link ArmorMaterials}. Overall player weight sums the 4 armor slots with
 * chestplate counting double (max score 15): 0 = NONE, 1..6 = LIGHT, 7..11 = MEDIUM, 12+ = HEAVY.
 */
public final class ArmorWeightRules {
    private ArmorWeightRules() {}

    public static final ResourceLocation SPEED_MODIFIER_ID = ProjectZero.id("armor_weight_speed");
    public static final ResourceLocation KB_RES_MODIFIER_ID = ProjectZero.id("armor_weight_kb_res");

    /** Overall weighted-sum bucket thresholds (chest counts x2; max 15). */
    public static final int LIGHT_MAX_SCORE = 6;
    public static final int MEDIUM_MAX_SCORE = 11;

    /** Heavy armor adds +1 wind-up tick only on weapon classes with >= 4 base wind-up ticks. */
    public static final int HEAVY_WINDUP_MIN_BASE = 4;

    public record Stats(
            double moveSpeedMult,
            double knockbackResistance,
            double windupInterruptThreshold,
            int parryWindowDelta,
            int heavyWindupPenalty
    ) {}

    public static Stats stats(ArmorWeight weight) {
        return switch (weight) {
            case NONE -> new Stats(0.0, 0.0, 0.0, 0, 0);
            case LIGHT -> new Stats(+0.03, 0.0, 0.0, +1, 0);
            case MEDIUM -> new Stats(0.0, 0.10, 4.0, 0, 0);
            case HEAVY -> new Stats(-0.06, 0.25, 8.0, -1, 1);
        };
    }

    /** Classifies a single armor piece from tags first, then vanilla material / defense fallback. */
    public static ArmorWeight pieceWeight(ItemStack stack) {
        if (stack.isEmpty()) return ArmorWeight.NONE;
        if (stack.is(ArmorWeight.HEAVY.itemTag)) return ArmorWeight.HEAVY;
        if (stack.is(ArmorWeight.MEDIUM.itemTag)) return ArmorWeight.MEDIUM;
        if (stack.is(ArmorWeight.LIGHT.itemTag)) return ArmorWeight.LIGHT;

        if (stack.getItem() instanceof com.projectzero.magic.armor.MageArmorItem) {
            // Robes are Light; Battlemage plates make them Medium (MAGIC-COMBAT-PLAN §10h).
            return com.projectzero.magic.armor.MageArmor.battlemage(stack) ? ArmorWeight.MEDIUM : ArmorWeight.LIGHT;
        }
        if (!(stack.getItem() instanceof ArmorItem armor)) {
            return ArmorWeight.NONE;
        }
        Holder<ArmorMaterial> mat = armor.getMaterial();
        if (mat.is(ArmorMaterials.LEATHER) || mat.is(ArmorMaterials.TURTLE)) return ArmorWeight.LIGHT;
        if (mat.is(ArmorMaterials.CHAIN) || mat.is(ArmorMaterials.GOLD) || mat.is(ArmorMaterials.IRON)) {
            return ArmorWeight.MEDIUM;
        }
        if (mat.is(ArmorMaterials.DIAMOND) || mat.is(ArmorMaterials.NETHERITE)) return ArmorWeight.HEAVY;

        int def = armor.getDefense();
        if (def >= 6) return ArmorWeight.HEAVY;
        if (def >= 4) return ArmorWeight.MEDIUM;
        return ArmorWeight.LIGHT;
    }

    /** Weighted sum across the four armor slots (chest counts double). */
    public static int weightedScore(Player player) {
        int head = pieceWeight(player.getItemBySlot(EquipmentSlot.HEAD)).pieceScore;
        int chest = pieceWeight(player.getItemBySlot(EquipmentSlot.CHEST)).pieceScore * 2;
        int legs = pieceWeight(player.getItemBySlot(EquipmentSlot.LEGS)).pieceScore;
        int feet = pieceWeight(player.getItemBySlot(EquipmentSlot.FEET)).pieceScore;
        return head + chest + legs + feet;
    }

    /** Overall armor weight bucket for {@code player}. */
    public static ArmorWeight overall(Player player) {
        int score = weightedScore(player);
        if (score <= 0) return ArmorWeight.NONE;
        if (score <= LIGHT_MAX_SCORE) return ArmorWeight.LIGHT;
        if (score <= MEDIUM_MAX_SCORE) return ArmorWeight.MEDIUM;
        return ArmorWeight.HEAVY;
    }

    public static double interruptThreshold(Player player) {
        return stats(overall(player)).windupInterruptThreshold();
    }

    public static int parryWindowDelta(Player player) {
        return stats(overall(player)).parryWindowDelta();
    }

    public static int windupPenalty(Player player, int baseWindupTicks) {
        if (baseWindupTicks < HEAVY_WINDUP_MIN_BASE) return 0;
        return stats(overall(player)).heavyWindupPenalty();
    }
}
