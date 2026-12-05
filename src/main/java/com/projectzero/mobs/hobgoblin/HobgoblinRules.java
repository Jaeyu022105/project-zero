package com.projectzero.mobs.hobgoblin;

import com.projectzero.ProjectZero;
import net.minecraft.resources.ResourceLocation;

/**
 * Balance numbers for the Hobgoblin shield-wall family (DESIGN-DOCUMENT.md §22f).
 */
public final class HobgoblinRules {
    private HobgoblinRules() {}

    // Affinity 2.0: planned kind and elemental leanings from §22f (wired by Affinity 2.0 pass).
    // Weak: Blunt, Lightning | Resist: Slash
    public static final String KIND = "humanoid";

    /** Normal-sized disciplined humanoid hitbox. */
    public static final float HITBOX_WIDTH = 0.7F;
    public static final float HITBOX_HEIGHT = 2.0F;
    public static final float RENDER_SCALE = 1.0F;

    /** Slower, steady march speed. */
    public static final double MOVEMENT_SPEED = 0.25;
    public static final double SHIELDBEARER_SPEED = 0.22;
    public static final double FOLLOW_RANGE = 28.0;

    // Base stats before rank scaling.
    public static final double SHIELDBEARER_HEALTH = 30.0;
    public static final double SHIELDBEARER_ATTACK = 5.0;
    public static final double SHIELDBEARER_ARMOR = 4.0;
    public static final double SHIELDBEARER_KB_RESIST = 0.35;

    public static final double SPEARMAN_HEALTH = 24.0;
    public static final double SPEARMAN_ATTACK = 6.0;
    public static final double SPEARMAN_ARMOR = 2.0;
    public static final double SPEARMAN_KB_RESIST = 0.15;

    public static final double CAPTAIN_HEALTH = 60.0;
    public static final double CAPTAIN_ATTACK = 7.0;
    public static final double CAPTAIN_ARMOR = 6.0;
    public static final double CAPTAIN_KB_RESIST = 0.50;

    // Shield wall mechanics.
    /** Front 120-degree block cone: cos(60°) = 0.5. */
    public static final double SHIELD_FRONT_DOT_THRESHOLD = 0.5;
    /** Small bounce pushback applied to a melee attacker hitting the front of a raised shield. */
    public static final double SHIELD_BOUNCE_PUSHBACK = 0.38;
    /** Poise damage dealt to a Shieldbearer when blocking a projectile. */
    public static final double PROJECTILE_SHIELD_POISE = 4.0;
    /** Max fraction of max poise a single guard-break hit can deal (ensures hammers break in 2-3 hits). */
    public static final double MAX_SINGLE_HIT_POISE_FRACTION = 0.48;
    /** Extra ticks after stagger ends before Shieldbearer raises shield again (~40t total drop window). */
    public static final int SHIELD_DROP_RECOVERY_TICKS = 10;

    // Captain horn & formation.
    public static final int HORN_CHANNEL_TICKS = 40;
    public static final double HORN_RADIUS = 24.0;
    public static final double HORN_ARMOR_BONUS = 2.0;
    public static final int HORN_BUFF_TICKS = 400; // 20 seconds
    public static final ResourceLocation HORN_ARMOR_MOD_ID = ProjectZero.id("hobgoblin_horn_armor");
    public static final double FORMATION_SPACING = 1.2;
    public static final double SPEARMAN_BEHIND_DIST = 1.6;
    public static final int FORMATION_RECALC_INTERVAL = 20;

    /** Captain swings consume 2 melee attack tokens. */
    public static final int CAPTAIN_TOKEN_COST = 2;
}
