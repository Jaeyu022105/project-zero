package com.projectzero.mobs.goblin;

import com.projectzero.ProjectZero;
import net.minecraft.resources.ResourceLocation;

/**
 * Balance numbers for the Goblin pack family (DESIGN-DOCUMENT.md §22f).
 */
public final class GoblinRules {
    private GoblinRules() {}

    // Affinity 2.0: planned kind and elemental leanings from §22f (wired by Affinity 2.0 pass).
    // Weak: Slash, Fire | Resist: none
    public static final String KIND = "humanoid";

    /** Shared small-humanoid hitbox dimensions. */
    public static final float HITBOX_WIDTH = 0.6F;
    public static final float HITBOX_HEIGHT = 1.2F;

    /** Placeholder humanoid model scale. */
    public static final float RENDER_SCALE = 0.65F;

    /** Fast, skittish movement speed and aggro follow range. */
    public static final double MOVEMENT_SPEED = 0.33;
    public static final double FOLLOW_RANGE = 26.0;

    // Base stats before rank scaling.
    public static final double CUTTER_HEALTH = 12.0;
    public static final double CUTTER_ATTACK = 3.0;

    public static final double SLINGER_HEALTH = 10.0;
    public static final double SLINGER_ATTACK = 3.0;

    public static final double HEXER_HEALTH = 10.0;
    public static final double HEXER_ATTACK = 2.0;

    public static final double TOTEM_BEARER_HEALTH = 16.0;
    public static final double TOTEM_BEARER_ATTACK = 3.0;

    // Slinger & Hexer spacing.
    public static final double SLINGER_PREFERRED_DIST = 9.5;
    public static final double SLINGER_MIN_COMFORT_DIST = 6.5;
    public static final double HEXER_PREFERRED_DIST = 7.0;

    // Hexer curse debuff (5 seconds = 100 ticks; Affinity 2.0 will replace with Hex "Curse" ailment).
    public static final int CURSE_DURATION_TICKS = 100;

    // War totem tuning.
    public static final double TOTEM_BUFF_RADIUS = 10.0;
    public static final double TOTEM_DAMAGE_BONUS = 0.20;
    public static final double TOTEM_SPEED_BONUS = 0.20;
    public static final int TOTEM_HITS_TO_BREAK = 3;
    public static final int TOTEM_MAX_LIFETIME_TICKS = 2400; // 2 minutes
    public static final int TOTEM_BEARER_DEAD_GRACE_TICKS = 200; // 10 seconds after bearer dies
    public static final int TOTEM_PLANT_CHANNEL_TICKS = 30;
    public static final ResourceLocation TOTEM_ATK_MOD_ID = ProjectZero.id("goblin_war_totem_atk");
    public static final ResourceLocation TOTEM_SPD_MOD_ID = ProjectZero.id("goblin_war_totem_spd");

    // Pack morale & fleeing.
    public static final float LEADER_DEATH_FLEE_HP_RATIO = 0.60F;
    public static final int PACK_FLEE_TICKS = 120; // 6 seconds
    public static final double PACK_ALERT_RADIUS = 32.0;

    // Cutter theft tuning.
    public static final double THEFT_CHANCE = 0.15;
    public static final int THEFT_FLEE_TICKS = 200; // 10 seconds
    public static final double THEFT_ESCAPE_DESPAWN_DIST = 48.0;
}
