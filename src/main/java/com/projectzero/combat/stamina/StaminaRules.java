package com.projectzero.combat.stamina;

import com.projectzero.combat.ArmorWeight;
import com.projectzero.combat.ArmorWeightRules;
import com.projectzero.combat.ShieldKind;
import com.projectzero.combat.ShieldRules;
import com.projectzero.combat.WeaponClass;
import com.projectzero.combat.WeaponClassRules;
import com.projectzero.combat.WeaponFeelRules;
import com.projectzero.leveling.LevelingService;
import com.projectzero.leveling.PlayerStats;
import com.projectzero.leveling.Stat;
import com.projectzero.leveling.StatEffects;
import net.minecraft.world.entity.player.Player;

/**
 * All Souls stamina economy numbers (DESIGN-DOCUMENT.md §26a, Task 4).
 */
public final class StaminaRules {
    private StaminaRules() {}

    /** Base max stamina and cap: 100 + 1 per AGI point above base (cap 200). */
    public static final float BASE_MAX = 100.0F;
    public static final float MAX_CAP = 200.0F;

    /** Base costs before armor-weight multiplier. */
    public static final float ROLL_COST = 18.0F;
    public static final float BACKSTEP_COST = 10.0F;
    public static final float SPRINT_COST_PER_SECOND = 2.0F;
    public static final float SPRINT_COST_PER_TICK = SPRINT_COST_PER_SECOND / 20.0F;

    /** Regeneration: 30/s after 0.6 s (12 ticks) without spending; half while guarding, none while sprinting. */
    public static final float REGEN_PER_SECOND = 30.0F;
    public static final float REGEN_PER_TICK = REGEN_PER_SECOND / 20.0F;
    public static final int REGEN_DELAY_TICKS = 12;
    public static final float GUARD_REGEN_MULT = 0.5F;

    /** Exhausted lockout: hitting 0 stamina blocks attacks/rolls/sprinting until recovered to 20%. */
    public static final float EXHAUSTED_RECOVERY_FRACTION = 0.20F;

    /** Guarded-hit stamina drain factor per point of blocked damage. */
    public static final float BUCKLER_GUARD_COST_FACTOR = 2.0F;
    public static final float ROUND_GUARD_COST_FACTOR = 1.8F;
    public static final float KITE_GUARD_COST_FACTOR = 1.5F;
    public static final float TOWER_GUARD_COST_FACTOR = 1.2F;
    /** Flat-blade guard (two-handed heavy weapon, no shield) costs more stamina per blocked hit than a shield. */
    public static final float FLAT_BLADE_GUARD_COST_FACTOR = 2.6F;
    public static final float WEAPON_GUARD_COST_FACTOR = 2.2F;

    /** Guard-break stagger duration when stamina empties while guarding. */
    public static final int GUARD_BREAK_STAGGER_TICKS = 25;

    /** Max stamina = 100 + 1 per AGI point above base, capped at 200. */
    public static float maxStamina(Player player) {
        PlayerStats stats = LevelingService.get(player);
        int agiAboveBase = Math.max(0, StatEffects.effectiveBonus(player, stats, Stat.AGILITY));
        return Math.min(MAX_CAP, BASE_MAX + agiAboveBase);
    }

    /** Armor weight multiplier on all stamina costs: light/none x1.0, medium x1.15, heavy x1.3. */
    public static float armorCostMultiplier(Player player) {
        return armorCostMultiplier(ArmorWeightRules.overall(player));
    }

    public static float armorCostMultiplier(ArmorWeight weight) {
        return switch (weight) {
            case NONE, LIGHT -> 1.0F;
            case MEDIUM -> 1.15F;
            case HEAVY -> 1.30F;
        };
    }

    public static float scaledCost(Player player, float baseCost) {
        if (player.getAbilities().instabuild) return 0.0F;
        return Math.max(0.0F, baseCost * armorCostMultiplier(player));
    }

    /** Stamina drained when blocking {@code blockedDamage} with the player's current shield or weapon. */
    public static float guardHitCost(Player player, float blockedDamage) {
        if (player.getAbilities().instabuild || blockedDamage <= 0.0F) return 0.0F;
        ShieldKind shield = ShieldRules.activeShieldKind(player);
        float factor;
        if (shield != null) {
            factor = switch (shield) {
                case BUCKLER -> BUCKLER_GUARD_COST_FACTOR;
                case ROUND -> ROUND_GUARD_COST_FACTOR;
                case KITE -> KITE_GUARD_COST_FACTOR;
                case TOWER -> TOWER_GUARD_COST_FACTOR;
            };
        } else {
            WeaponClass wc = WeaponClassRules.classify(player.getMainHandItem(), WeaponFeelRules.attackSpeed(player));
            factor = WeaponClassRules.isHeavyBlade(wc) ? FLAT_BLADE_GUARD_COST_FACTOR : WEAPON_GUARD_COST_FACTOR;
        }
        return blockedDamage * factor * armorCostMultiplier(player);
    }
}
