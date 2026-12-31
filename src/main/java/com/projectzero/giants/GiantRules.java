package com.projectzero.giants;

import com.projectzero.gates.GateRank;

/** Numbers of the giants, the Cyclops and the titan (DESIGN-DOCUMENT §36s to §36u). First guesses: the balance pass may move all of them. */
public final class GiantRules {
    private GiantRules() {}

    // ---------------------------------------------------------------- frost and fire giants; the rank multiplies health and attack by eight
    public static final GateRank RANK = GateRank.B;
    public static final float WIDTH = 3.2F, HEIGHT = 7.2F, EYE = 6.4F;
    public static final double HEALTH = 85, ATTACK = 2.1, SPEED = 0.24, ARMOR = 10;
    public static final int XP = 320;
    /** One in this many chances the game gives them is taken, and never with another within {@link #SPAWN_APART} blocks. */
    public static final int SPAWN_ONE_IN = 3;
    public static final double SPAWN_APART = 150;
    /** What each suffers from: heat for the one, frost for the other. */
    public static final float WEAKNESS = 1.6F;
    /** The fire giant in rain or water. */
    public static final double WET_ATTACK = -0.3, WET_SPEED = -0.25;
    /** Ticks without anybody to fight before the bar goes away. */
    public static final int CALM_TICKS = 100;

    // ---------------------------------------------------------------- boulders
    public static final float BOULDER_SIZE = 1.9F;
    public static final double BOULDER_RADIUS = 3.2, BOULDER_GRAVITY = 0.05;
    /** What a hit does to a ship; the longship has about 60 (§36l). */
    public static final float BOULDER_SHIP = 16F;

    // ---------------------------------------------------------------- Polyphemus
    public static final GateRank CYCLOPS_RANK = GateRank.B;
    public static final float CYCLOPS_WIDTH = 4.0F, CYCLOPS_HEIGHT = 8.0F, CYCLOPS_EYE = 8.4F;
    public static final double CYCLOPS_HEALTH = 125, CYCLOPS_ATTACK = 2.5, CYCLOPS_SPEED = 0.23, CYCLOPS_ARMOR = 8;
    public static final int CYCLOPS_XP = 700;
    public static final float EYE_DAMAGE = 2.2F;
    /** Share of his health the eye takes before it is out. */
    public static final float EYE_SHARE = 0.16F;
    /** Share of his health the glowing stake takes when it goes into the sleeping eye. */
    public static final float STAKE_SHARE = 0.35F;
    /** How far he sees a ship or a swimmer from his shore, and how close a careless step wakes him. */
    public static final double WATCH = 72, WAKE = 13, WAKE_SNEAKING = 3.5;
    /** Blind: how far he hears a step, a run, and how fast somebody must move to be heard at all (blocks per tick). */
    public static final double HEARS = 26, HEARS_CLOSE = 3.6, HEARD_SPEED = 0.05;
    public static final int FORGETS = 50, GLOW_TICKS = 1200;
    public static final double HOME_RANGE = 34;

    // ---------------------------------------------------------------- the titan (§36u)
    public static final double TITAN_HEALTH = 1600, TITAN_ATTACK = 20, TITAN_ARMOR = 14;
    public static final int TITAN_XP = 2200;
    /** Three seals, each with this much of its own; then the brow stands open. */
    public static final float SEAL_HEALTH = 110F;
    /** The hide lets this share of a blow through while seals hold; the open brow doubles. */
    public static final float HIDE = 0.08F, HIDE_OPEN = 0.3F, BROW = 2.0F;
    /** What breaking one seal takes from the whole. */
    public static final float SEAL_SHARE = 0.17F;
    public static final double TITAN_REACH = 26, TITAN_WAKE = 30, TITAN_FORGET = 70;
    /** Stamina per second while hanging on, and per second more while he shakes. */
    public static final float GRIP_COST = 3F, SHAKE_COST = 16F;
    /** Stamina for a blow struck while hanging on. */
    public static final float BLOW_COST = 8;
    /** Ticks a new climber has before he shakes or reaches for them. */
    public static final int CLIMB_GRACE = 70;
    public static final double CLIMB_SPEED = 0.13;
    public static final int HAND_STAYS = 80;
    /** A fall off him never takes more than this share of a climber's health. */
    public static final float FALL_SHARE = 0.35F;
}
