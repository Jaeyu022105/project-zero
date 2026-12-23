package com.projectzero.combat;

import com.projectzero.anim.PlayerAnim;
import com.projectzero.combat.hit.HitShape;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import org.jetbrains.annotations.Nullable;

/**
 * Server-authoritative weapon class resolution and per-class combat numbers (DESIGN-DOCUMENT.md §12b, §26a).
 *
 * <p>Classification checks {@code #projectzero:weapon_class/<name>} item tags first so datapacks can
 * reclassify any item (including vanilla swords/axes), then falls back to item type / attack speed.
 * Bows, crossbows, fishing rods, shields, throwable potions, blocks, and food-on-a-stick return null.
 */
public final class WeaponClassRules {
    private WeaponClassRules() {}

    /** Creative mode reach extension added on top of every class's base reach (Task 1 point 2). */
    public static final double CREATIVE_REACH_BONUS = 1.5;

    public record Resolution(WeaponClass weaponClass, boolean fromTag) {}

    public record Stats(
            int windupTicks,
            double poiseDamage,
            int comboLength,
            double reach,
            double runLunge,
            int drawTicks,
            boolean breaksGuards,
            HitShape defaultShape,
            PlayerAnim[] comboAnims
    ) {}

    // comboAnims only feed MoveSetLoader.fallbackFor; the real per-class poses are in the moveset JSONs.
    public static Stats stats(WeaponClass wc) {
        return switch (wc) {
            case FIST -> new Stats(1, 2.0, 4, 2.6, 0.32, 3, false,
                    HitShape.arc(0.0, 95.0),
                    new PlayerAnim[]{PlayerAnim.WEAPON_FIST});
            case DAGGER -> new Stats(2, 4.0, 4, 2.8, 0.42, 4, false,
                    HitShape.arc(0.0, 85.0),
                    new PlayerAnim[]{PlayerAnim.WEAPON_DAGGER});
            case SHORT_SWORD -> new Stats(2, 5.0, 3, 3.2, 0.38, 4, false,
                    HitShape.arc(0.0, 105.0),
                    new PlayerAnim[]{PlayerAnim.WEAPON_SWORD, PlayerAnim.WEAPON_SWORD_BACK});
            case LONGSWORD -> new Stats(3, 6.0, 3, 3.5, 0.36, 5, false,
                    HitShape.arc(0.0, 115.0),
                    new PlayerAnim[]{PlayerAnim.WEAPON_SWORD, PlayerAnim.WEAPON_SWORD_BACK});
            case GREATSWORD -> new Stats(7, 15.0, 3, 4.2, 0.22, 8, false,
                    HitShape.arc(0.4, 145.0),
                    new PlayerAnim[]{PlayerAnim.HEAVY_SLASH_1, PlayerAnim.HEAVY_SLASH_2, PlayerAnim.HEAVY_SPIN});
            case CURVED_BLADE -> new Stats(3, 6.0, 3, 3.3, 0.40, 4, false,
                    HitShape.arc(0.0, 125.0),
                    new PlayerAnim[]{PlayerAnim.WEAPON_SWORD, PlayerAnim.WEAPON_SWORD_BACK});
            case SPEAR -> new Stats(4, 7.5, 3, 4.6, 0.34, 6, false,
                    HitShape.line(0.85),
                    new PlayerAnim[]{PlayerAnim.WEAPON_TRIDENT});
            case AXE -> new Stats(6, 10.5, 2, 3.4, 0.26, 6, false,
                    HitShape.arc(0.0, 115.0),
                    new PlayerAnim[]{PlayerAnim.WEAPON_AXE});
            case GREAT_AXE -> new Stats(8, 16.0, 3, 4.0, 0.20, 8, false,
                    HitShape.arc(0.4, 145.0),
                    new PlayerAnim[]{PlayerAnim.HEAVY_SLASH_1, PlayerAnim.HEAVY_SLASH_2, PlayerAnim.HEAVY_SPIN});
            case HAMMER -> new Stats(8, 14.0, 3, 3.5, 0.20, 8, true,
                    HitShape.arc(0.2, 130.0),
                    new PlayerAnim[]{PlayerAnim.HEAVY_SLASH_1, PlayerAnim.HEAVY_SLASH_2, PlayerAnim.HEAVY_SPIN});
            case GAUNTLET -> new Stats(2, 5.5, 4, 2.8, 0.38, 4, false,
                    HitShape.arc(0.0, 95.0),
                    new PlayerAnim[]{PlayerAnim.WEAPON_FIST, PlayerAnim.BOX_CROSS});
            case SCYTHE -> new Stats(5, 9.0, 3, 4.4, 0.30, 7, false,
                    HitShape.arc(0.6, 155.0),
                    new PlayerAnim[]{PlayerAnim.SCYTHE_REAP, PlayerAnim.HEAVY_SLASH_2, PlayerAnim.HEAVY_SPIN});
            case WHIP -> new Stats(3, 4.5, 3, 5.0, 0.32, 5, false,
                    HitShape.line(0.95),
                    new PlayerAnim[]{PlayerAnim.WHIP_LASH});
            case WAND -> new Stats(2, 3.0, 2, 3.0, 0.28, 4, false,
                    HitShape.arc(0.0, 90.0),
                    new PlayerAnim[]{PlayerAnim.CAST_UP});
            case STAFF -> new Stats(4, 6.5, 3, 4.0, 0.26, 6, false,
                    HitShape.arc(0.3, 120.0),
                    new PlayerAnim[]{PlayerAnim.WEAPON_TRIDENT});
            case TOOL -> new Stats(4, 6.0, 2, 3.0, 0.28, 5, false,
                    HitShape.arc(0.0, 100.0),
                    new PlayerAnim[]{PlayerAnim.WEAPON_AXE, PlayerAnim.WEAPON_SWORD});
            // Rapier: fastest point work, long narrow reach, little poise. Katana: draw-cut speed with a
            // longsword's bite. Their real moves live in data/projectzero/movesets/{rapier,katana}.json.
            case RAPIER -> new Stats(2, 4.5, 4, 3.9, 0.46, 4, false,
                    HitShape.line(0.70),
                    new PlayerAnim[]{PlayerAnim.RAPIER_LUNGE});
            case KATANA -> new Stats(3, 6.5, 3, 3.6, 0.40, 3, false,
                    HitShape.arc(0.0, 120.0),
                    new PlayerAnim[]{PlayerAnim.KATANA_DRAW});
            // Mace (§32b): one-handed, slightly faster than the hammer, same guard-break poise, offhand free for shields.
            case MACE -> new Stats(6, 13.0, 3, 3.3, 0.28, 6, true,
                    HitShape.arc(0.1, 110.0),
                    new PlayerAnim[]{PlayerAnim.MACE_CHOP, PlayerAnim.MACE_BACKHAND, PlayerAnim.MACE_CRESCENT});
            // Any item that is no weapon: as weak as a bare fist, but swung as the thing it is.
            case IMPROVISED -> new Stats(2, 2.0, 2, 2.8, 0.30, 0, false,
                    HitShape.arc(0.0, 95.0),
                    new PlayerAnim[]{PlayerAnim.ITEM_SWAT, PlayerAnim.ITEM_BACKSWAT});
            case TWIN_DAGGERS -> new Stats(2, 4.0, 4, 2.8, 0.44, 4, false,
                    HitShape.arc(0.0, 95.0),
                    new PlayerAnim[]{PlayerAnim.TWIN_RIGHT, PlayerAnim.TWIN_LEFT});
        };
    }

    /** True for the heavy two-handed blade/haft classes that use heavy-blade rules and flat-blade guard. */
    public static boolean isHeavyBlade(@Nullable WeaponClass wc) {
        return wc == WeaponClass.GREATSWORD || wc == WeaponClass.GREAT_AXE
                || wc == WeaponClass.HAMMER || wc == WeaponClass.SCYTHE;
    }

    /** Exact base melee reach in blocks for {@code wc} (shared by client and server). */
    public static double reach(WeaponClass wc) {
        return stats(wc).reach();
    }

    /** Effective reach in blocks for {@code player} holding {@code wc}. Creative adds +1.5; armor weight does not change reach. */
    public static double effectiveReach(Player player, WeaponClass wc) {
        return reach(wc) + (player.getAbilities().instabuild ? CREATIVE_REACH_BONUS : 0.0);
    }

    public static HitShape defaultShape(WeaponClass wc) {
        return stats(wc).defaultShape();
    }

    /** True if {@code stack} is a melee item (including empty hand = FIST). */
    public static boolean isMelee(ItemStack stack) {
        return resolve(stack, 4.0) != null;
    }

    /**
     * The class {@code player} fights with right now: the main-hand item, except that an empty hand in
     * worn gauntlets (gear GAUNTLETS slot) fights as {@link WeaponClass#GAUNTLET}, not a bare fist.
     * Gauntlets are worn gear, never held like a sword (owner playtest 2026-12-14).
     */
    public static @Nullable WeaponClass forPlayer(Player player) {
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty() && wearsGauntlets(player)) return WeaponClass.GAUNTLET;
        WeaponClass wc = classify(held, WeaponFeelRules.attackSpeed(player));
        return wc == WeaponClass.DAGGER && isDagger(player.getOffhandItem()) ? WeaponClass.TWIN_DAGGERS : wc;
    }

    /** By item alone: the off hand has no attack speed of its own to guess an unknown weapon's class from. */
    private static boolean isDagger(ItemStack stack) {
        return classifyByItemType(stack) == WeaponClass.DAGGER;
    }

    /**
     * True when worn gauntlets join in with the held weapon's combo ({@code gauntlet_chain} in its moveset):
     * punches from the free hand beside a one-handed weapon, a pommel strike or shoulder ram with a two-handed one.
     * Something in the off hand (a shield, a torch) keeps the weapon's own combo.
     */
    public static boolean gauntletsJoinIn(Player player) {
        return !player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty() && wearsGauntlets(player);
    }

    /** Worn gauntlets: the server reads the gear slots, the client the synced worn-gear copy. */
    public static boolean wearsGauntlets(Player player) {
        if (player.level().isClientSide()) return com.projectzero.client.ClientWornGear.gauntlets(player.getId()) != null;
        return com.projectzero.equipment.EquipmentService.wearsGauntlets(player);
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
        if (item instanceof MaceItem) return WeaponClass.MACE;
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
        if (item instanceof MaceItem) return new Resolution(WeaponClass.MACE, false);
        if (item instanceof TridentItem) return new Resolution(WeaponClass.SPEAR, false);
        if (item instanceof DiggerItem) return new Resolution(WeaponClass.TOOL, false);

        // Ordinary items (paper, food, materials, slips) carry no attack damage: you hit with the item itself. Boxing is for
        // empty hands and gauntlets only (owner 2026-12-23).
        // Only unknown modded weapons that really add attack damage fall through to the attack-speed guess.
        if (!addsAttackDamage(stack)) return new Resolution(WeaponClass.IMPROVISED, false);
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

    /** Positive reach bonus over vanilla's 3.0 base entity interaction range. */
    public static double reachBonus(WeaponClass wc) {
        return Math.max(0.0, stats(wc).reach() - 3.0);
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
