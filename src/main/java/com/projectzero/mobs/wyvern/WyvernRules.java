package com.projectzero.mobs.wyvern;

import com.projectzero.registry.ModMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Balance, taming, growth, and animation constants for Wyverns (DESIGN-DOCUMENT.md §22f, §23f).
 */
public final class WyvernRules {
    private WyvernRules() {}

    /** Real creature size: large winged drake (~8.5-block wingspan, imposing perched stance). */
    public static final float WYVERN_WIDTH = 2.40F;
    public static final float WYVERN_HEIGHT = 2.20F;
    /** Hitbox caps so a grown wyvern still fits through the world (the model grows past them). */
    public static final float MAX_HITBOX_WIDTH = 4.2F;
    public static final float MAX_HITBOX_HEIGHT = 4.0F;
    /** Base render scale of the model (YoungWyvernRenderer); multiplied by the growth stage. */
    public static final float RENDER_SCALE = 1.38F;
    /** Saddle seat top and offset ahead of the entity centre, in model blocks (tools/mobs/wyvern.py). */
    public static final float SEAT_HEIGHT = 1.66F;
    public static final float SEAT_FORWARD = 0.17F;
    public static final double WYVERN_HEALTH = 95.0;
    public static final double WYVERN_ATTACK = 11.5;
    public static final double WYVERN_ARMOR = 6.0;
    public static final double WYVERN_KB_RESIST = 0.65;
    public static final double WYVERN_SPEED = 0.34;

    // ---- taming (DESIGN-DOCUMENT.md §23f: young-only taming)
    /** Wild young wyvern becomes calm once brought at or below one third of its max health. */
    public static final float TAME_CALM_HEALTH_FRACTION = 1.0F / 3.0F;
    /** Duration the subdued young wyvern stays calm and accepts meat (20 seconds). */
    public static final int TAME_CALM_TICKS = 20 * 20;
    /** Brief cooldown after being hit out of calm before it can be subdued again. */
    public static final int TAME_CALM_RETRY_COOLDOWN = 60;
    /** Random number of feedings required to tame a calm young wyvern (inclusive). */
    public static final int TAME_FEEDINGS_MIN = 4;
    public static final int TAME_FEEDINGS_MAX = 6;
    /** Radius in blocks within which nearby wild wyverns aggro onto a player taming a young one. */
    public static final double WILD_PROTECT_RADIUS = 24.0;
    /** Small health restored per feeding during taming so the subdued wyvern does not die easily. */
    public static final float TAME_FEED_HEAL = 4.0F;
    /** Health restored when feeding an already-tamed wyvern raw beast meat. */
    public static final float TAMED_FEED_HEAL = 12.0F;

    // ---- growth (DESIGN-DOCUMENT.md §23f: 3 in-game days while fed)
    /** Total ticks to reach full adulthood while fed (3 in-game days = 72,000 ticks). */
    public static final int GROWTH_ADULT_TICKS = 3 * 24_000;
    /** Threshold ticks to reach juvenile stage (1.5 in-game days = 36,000 ticks). */
    public static final int GROWTH_JUVENILE_TICKS = GROWTH_ADULT_TICKS / 2;
    /** Fed duration granted per raw beast meat feeding (18,000 ticks = 0.75 in-game day). */
    public static final int FED_TICKS_PER_MEAT = 18_000;
    /** Maximum stored fed duration (36,000 ticks = 1.5 in-game days). */
    public static final int MAX_FED_TICKS = 36_000;
    /** Immediate growth ticks added per raw beast meat feeding (0.2 in-game day). */
    public static final int FEED_GROWTH_BOOST_TICKS = 4_800;

    public static final net.minecraft.resources.ResourceLocation GROWTH_HEALTH_MOD =
            com.projectzero.ProjectZero.id("wyvern_growth_health");
    public static final net.minecraft.resources.ResourceLocation GROWTH_ATTACK_MOD =
            com.projectzero.ProjectZero.id("wyvern_growth_attack");
    public static final net.minecraft.resources.ResourceLocation GROWTH_ARMOR_MOD =
            com.projectzero.ProjectZero.id("wyvern_growth_armor");

    // ---- follow / defend companion tuning
    public static final double FOLLOW_START_DIST = 11.0;
    public static final double FOLLOW_STOP_DIST = 5.0;
    public static final double FOLLOW_TELEPORT_DIST = 34.0;
    public static final double FOLLOW_SPEED_MOD = 1.15;

    // ---- Wyvernhide armor set bonus (§23f)
    /** Durability multiplier (similar to diamond-lite / heavy leather: 26x base slot durability). */
    public static final int WYVERNHIDE_DURABILITY_MULT = 26;
    /** Extra safe fall distance in blocks while wearing the full Wyvernhide set. */
    public static final float WYVERNHIDE_SAFE_FALL_BONUS = 3.0F;
    /** Fall damage multiplier while wearing the full Wyvernhide set (50% reduction). */
    public static final float WYVERNHIDE_FALL_DAMAGE_MULT = 0.50F;
    /** Maximum downward fall speed while sneak-gliding in the full Wyvernhide set (blocks/tick). */
    public static final double WYVERNHIDE_GLIDE_SINK = 0.14;
    /** Forward glide nudge per tick while sneak-gliding in Wyvernhide armor. */
    public static final double WYVERNHIDE_GLIDE_THRUST = 0.032;
    /** Horizontal glide speed cap while sneak-gliding in Wyvernhide armor (blocks/tick). */
    public static final double WYVERNHIDE_GLIDE_MAX_SPEED = 0.44;
    /** Maximum continuous glide ticks per airtime (60 ticks = 3 seconds). */
    public static final int WYVERNHIDE_GLIDE_MAX_TICKS = 60;

    // ---- client animation feel (YoungWyvernModel)
    /** How fast the wings fold or open per tick when landing or taking off (0..1). */
    public static final float WING_FOLD_RATE = 0.18F;
    /** Tail spring: share of the body's turn pushed into the tail each tick. */
    public static final float TAIL_SPRING_PUSH = 0.35F;
    /** Tail spring: how strongly it returns to straight. */
    public static final float TAIL_SPRING_STIFFNESS = 0.12F;
    /** Tail spring: velocity kept each tick (lower settles faster). */
    public static final float TAIL_SPRING_DAMPING = 0.80F;
    /** Flight feel: how fast airspeed, climb and bank follow the real motion each tick (0..1). */
    public static final float FLIGHT_SMOOTHING = 0.2F;
    /** Bank angle (radians) per radian of body turn per tick. */
    public static final float BANK_PER_TURN = 6.0F;
    /** Airspeed (blocks/tick) at which the membranes are fully filled with wind. */
    public static final float FULL_WIND_SPEED = 0.45F;

    /** Raw beast meat accepted for taming, healing, and feeding wyverns (§23f). */
    public static boolean isTamingMeat(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Item item = stack.getItem();
        return item == Items.BEEF
                || item == Items.MUTTON
                || item == Items.PORKCHOP
                || item == Items.RABBIT
                || item == ModMaterials.RAW_BEAST_MEAT.get();
    }
}
