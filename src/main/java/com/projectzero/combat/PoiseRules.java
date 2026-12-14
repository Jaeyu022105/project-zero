package com.projectzero.combat;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Balance numbers for mob poise, stagger, and future player armor poise (DESIGN-DOCUMENT.md §10, §12b).
 */
public final class PoiseRules {
    private PoiseRules() {}

    /** Minimum poise pool for any living mob. */
    public static final double MIN_POISE = 10.0;
    /** Normal mob poise = max(MIN_POISE, maxHealth * 0.5). */
    public static final double NORMAL_POISE_PER_HP = 0.5;
    /** Boss poise (#projectzero:bosses, #c:bosses, gate bosses) = max(MIN_POISE, maxHealth * 1.2). */
    public static final double BOSS_POISE_PER_HP = 1.2;

    /** Poise damage by weapon weight (WeaponFeelRules.strikeTicks: 2t light = 4, 8t heavy = 14, scaled linearly). */
    public static final double LIGHT_STRIKE_TICKS = 2.0;
    public static final double HEAVY_STRIKE_TICKS = 8.0;
    public static final double LIGHT_POISE_DAMAGE = 4.0;
    public static final double HEAVY_POISE_DAMAGE = 14.0;
    /** Bare-hand (1-tick) poise damage. */
    public static final double FIST_POISE_DAMAGE = 2.0;

    /** Boss poise damage from a single clean parry (35% of pool -> 3 parries break stance). */
    public static final double BOSS_PARRY_POISE_FRACTION = 0.35;

    /** Ticks without taking poise damage before poise begins refilling. */
    public static final int POISE_REGEN_DELAY_TICKS = 60;
    /** Fixed poise refilled per tick once regen begins. */
    public static final double POISE_REGEN_PER_TICK = 0.5;

    /** Stagger durations when poise hits 0. */
    public static final int NORMAL_STAGGER_TICKS = 30;
    public static final int BOSS_STAGGER_TICKS = 50;
    /** Player stagger duration on poise break (Task 6). */
    public static final int PLAYER_STAGGER_TICKS = 22;
    /** Maximum consecutive hit-stun / stagger ticks a player can suffer from melee before gaining immunity (Task 6). */
    public static final int MAX_PLAYER_HITSTUN_TICKS = 30;
    /** Poise & hit-stun immunity duration granted to a player after hitting the 30-tick cap (Task 6). */
    public static final int PLAYER_POISE_IMMUNITY_TICKS = 10;
    /** Damage multiplier against a staggered mob. */
    public static final float STAGGERED_DAMAGE_MULT = 1.25F;

    /** Computes maximum poise pool for any living entity (mobs and PvP players). */
    public static double poiseFor(LivingEntity entity) {
        if (entity instanceof Player player) {
            return playerPoisePool(player);
        }
        double mult = BossAffinity.isBoss(entity) ? BOSS_POISE_PER_HP : NORMAL_POISE_PER_HP;
        return Math.max(MIN_POISE, entity.getMaxHealth() * mult * com.projectzero.gates.MobScaling.poiseMultiplier(entity));
    }

    /** Player poise pool for PvP / guard-break staggers, scaled by armor weight (doubled by Rooted Stance). */
    public static double playerPoisePool(Player player) {
        double base = switch (ArmorWeightRules.overall(player)) {
            case NONE -> 20.0;
            case LIGHT -> 26.0;
            case MEDIUM -> 40.0;
            case HEAVY -> 60.0;
        };
        if (com.projectzero.sect.SectSkillBehaviors.isRooted(player)) {
            base *= 2.0;
        }
        return base;
    }

    /** Computes poise damage for a player's melee strike using its {@link WeaponClass}. */
    public static double meleePoiseDamage(ItemStack held, double attackSpeed) {
        WeaponClass wc = WeaponClassRules.classify(held, attackSpeed);
        if (wc == null) return FIST_POISE_DAMAGE;
        return WeaponClassRules.poiseDamage(wc);
    }

    /** Poise damage dealt by a clean parry (breaks normal mobs immediately, 35% of pool on bosses). */
    public static double parryPoiseDamage(LivingEntity attacker, double maxPoise) {
        return BossAffinity.isBoss(attacker) ? maxPoise * BOSS_PARRY_POISE_FRACTION : maxPoise;
    }

    public static int staggerTicks(LivingEntity entity) {
        if (entity instanceof Player) return PLAYER_STAGGER_TICKS;
        return BossAffinity.isBoss(entity) ? BOSS_STAGGER_TICKS : NORMAL_STAGGER_TICKS;
    }

    /**
     * Player poise threshold: players do not get a poise bar; incoming damage above this threshold
     * cancels a pending melee wind-up (NONE/LIGHT = 0, MEDIUM = 4.0, HEAVY = 8.0).
     */
    public static double playerPoise(Player player) {
        double base = ArmorWeightRules.interruptThreshold(player);
        if (com.projectzero.sect.SectSkillBehaviors.isRooted(player)) {
            return Math.max(8.0, base * 2.0);
        }
        return base;
    }
}
