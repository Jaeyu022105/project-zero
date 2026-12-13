package com.projectzero.combat;

import com.projectzero.leveling.LevelingService;
import com.projectzero.leveling.PlayerStats;
import com.projectzero.leveling.Stat;
import com.projectzero.leveling.StatEffects;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.UseAnim;

/**
 * Balance numbers for blocking, parrying, and riposte timing (DESIGN-DOCUMENT.md §10).
 */
public final class ParryRules {
    private ParryRules() {}

    /** Base clean-parry window in ticks after raising guard. */
    public static final int BASE_PARRY_WINDOW_TICKS = 4;
    /** Max extra parry window ticks granted by Sense: +3 * p / (p + 100). */
    public static final double SENSE_WINDOW_MAX_BONUS = 3.0;
    /** Max extra parry window ticks granted by Agility (half of Sense): +1.5 * p / (p + 100). */
    public static final double AGILITY_WINDOW_MAX_BONUS = 1.5;
    public static final double WINDOW_STAT_SOFT_K = 100.0;
    /** Cap on total stat bonus ticks added to BASE_PARRY_WINDOW_TICKS (max 7t total). */
    public static final int MAX_STAT_WINDOW_BONUS = 3;

    /** Damage multiplier when a hit is caught by a plain block from the front (outside parry window). */
    public static final float BLOCK_DAMAGE_MULT = 0.5F;
    /** Recovery ticks after absorbing a plain block; cannot attack or re-guard during recovery. */
    public static final int BLOCK_RECOVERY_TICKS = 8;
    /** Anti-spam recovery ticks when dropping a guard that caught nothing. */
    public static final int WHIFF_RECOVERY_TICKS = 6;
    /** Minimum ticks between accepted C2S GuardPackets from the same player. */
    public static final int GUARD_PACKET_MIN_INTERVAL_TICKS = 2;

    /** Knockback impulse applied to the attacker on a clean parry. */
    public static final double PARRY_KNOCKBACK = 0.75;
    /** Placeholder stagger duration for normal mobs before PoiseService is wired in Task 2. */
    public static final int MOB_STAGGER_TICKS = 30;
    /** Dot-product cutoff in XZ for frontal guarding (>= 0.0 means within 90 degrees of look direction). */
    public static final double FRONT_DOT_THRESHOLD = 0.0;

    /** Ticks after a poise-breaking parry during which the parrier can land a riposte. */
    public static final int RIPOSTE_WINDOW_TICKS = 20;
    /** Riposte damage multiplier on normal mobs. */
    public static final float RIPOSTE_DAMAGE_MULT = 2.5F;
    /** Riposte damage multiplier on bosses. */
    public static final float RIPOSTE_BOSS_DAMAGE_MULT = 2.0F;
    /** Finisher hitstop ticks sent to the client on a riposte. */
    public static final int RIPOSTE_HITSTOP_TICKS = 6;

    public static float riposteMultiplier(net.minecraft.world.entity.LivingEntity target) {
        return BossAffinity.isBoss(target) ? RIPOSTE_BOSS_DAMAGE_MULT : RIPOSTE_DAMAGE_MULT;
    }

    /**
     * Returns the player's clean parry window in ticks:
     * 4 base + stat bonus (capped at +3) + shield kind delta (buckler +2, kite -1; tower = 0 / cannot parry).
     */
    public static int parryWindowTicks(Player player) {
        ShieldKind shield = ShieldRules.activeShieldKind(player);
        if (shield != null && !ShieldRules.stats(shield).canParry()) {
            return 0;
        }
        PlayerStats stats = LevelingService.get(player);
        int senseP = StatEffects.effectiveBonus(player, stats, Stat.SENSE);
        int agilityP = StatEffects.effectiveBonus(player, stats, Stat.AGILITY);
        double senseBonus = SENSE_WINDOW_MAX_BONUS * senseP / (senseP + WINDOW_STAT_SOFT_K);
        double agilityBonus = AGILITY_WINDOW_MAX_BONUS * agilityP / (agilityP + WINDOW_STAT_SOFT_K);
        int extra = Math.min(MAX_STAT_WINDOW_BONUS, Math.max(0, (int) Math.floor(senseBonus + agilityBonus)));
        int shieldDelta = shield != null ? ShieldRules.stats(shield).parryWindowDelta() : 0;
        int armorDelta = ArmorWeightRules.parryWindowDelta(player);
        return Math.max(2, BASE_PARRY_WINDOW_TICKS + extra + shieldDelta + armorDelta);
    }

    /** Flat-blade guard raise delay in ticks for two-handed heavy weapons without a shield (Task 3). */
    public static final int FLAT_BLADE_RAISE_TICKS = 8;

    /** True when {@code player} is holding a two-handed heavy weapon with no shield (flat-blade guard). */
    public static boolean isFlatBladeGuard(Player player) {
        if (ShieldRules.activeShieldKind(player) != null) return false;
        WeaponClass wc = WeaponClassRules.classify(player.getMainHandItem(), WeaponFeelRules.attackSpeed(player));
        return WeaponClassRules.isHeavyBlade(wc);
    }

    /** Plain-block incoming damage multiplier for {@code player} (shield kind overrides; flat-blade matches medium shield). */
    public static float plainBlockMultiplier(Player player) {
        ShieldKind shield = ShieldRules.activeShieldKind(player);
        if (shield != null) return ShieldRules.stats(shield).blockDamageMult();
        if (isFlatBladeGuard(player)) return ShieldRules.stats(ShieldKind.ROUND).blockDamageMult();
        return BLOCK_DAMAGE_MULT;
    }

    /** True if the player is holding a non-empty melee weapon or a shield capable of guarding. */
    public static boolean canGuard(Player player) {
        return canGuard(player.getMainHandItem(), player.getOffhandItem());
    }

    public static boolean canGuard(ItemStack main, ItemStack off) {
        // Catalysts ward instead of guarding (MAGIC-COMBAT-PLAN §5a).
        if (main.getItem() instanceof com.projectzero.magic.CatalystItem) return false;
        if (main.getItem() instanceof ShieldItem || off.getItem() instanceof ShieldItem) return true;
        return !main.isEmpty() && WeaponFeelRules.isMelee(main);
    }

    /**
     * True if right-click with this held pair should also trigger guard without hijacking vanilla use items.
     * Skips guard whenever the main hand has a vanilla use action (food, bow, potion, etc.), even with a shield in the off hand.
     */
    public static boolean canRightClickGuard(ItemStack main, ItemStack off) {
        if (main.getItem() instanceof com.projectzero.magic.CatalystItem) return false;
        if (!main.isEmpty() && !(main.getItem() instanceof ShieldItem) && hasVanillaUseAction(main)) {
            return false;
        }
        if (main.getItem() instanceof ShieldItem || off.getItem() instanceof ShieldItem) return true;
        if (main.isEmpty() || !WeaponFeelRules.isMelee(main)) return false;
        return off.isEmpty() || !hasVanillaUseAction(off);
    }

    private static boolean hasVanillaUseAction(ItemStack stack) {
        return stack.has(DataComponents.FOOD) || stack.getUseAnimation() != UseAnim.NONE;
    }
}
