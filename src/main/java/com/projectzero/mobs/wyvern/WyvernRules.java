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

    // ---- follow / defend companion tuning
    public static final double FOLLOW_START_DIST = 11.0;
    public static final double FOLLOW_STOP_DIST = 5.0;
    public static final double FOLLOW_TELEPORT_DIST = 34.0;
    public static final double FOLLOW_SPEED_MOD = 1.15;

    // ---- client animation feel (YoungWyvernModel)
    /** How fast the wings fold or open per tick when landing or taking off (0..1). */
    public static final float WING_FOLD_RATE = 0.18F;
    /** Tail spring: share of the body's turn pushed into the tail each tick. */
    public static final float TAIL_SPRING_PUSH = 0.35F;
    /** Tail spring: how strongly it returns to straight. */
    public static final float TAIL_SPRING_STIFFNESS = 0.12F;
    /** Tail spring: velocity kept each tick (lower settles faster). */
    public static final float TAIL_SPRING_DAMPING = 0.80F;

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
