package com.projectzero.lords;

/** Numbers of the seven biome lords (DESIGN-DOCUMENT §22j). Health and damage are doubled per rank by the lair. */
public final class LordRules {
    private LordRules() {}

    public enum Lord {
        DAWNANTLER("dawnantler", 260, 11, 0.27, 6, 2.8F, 4.8F, 220),
        GOLDHIDE("goldhide", 280, 13, 0.30, 5, 3.0F, 4.0F, 260),
        NEEDLEQUEEN("needlequeen", 270, 12, 0.30, 9, 3.0F, 3.6F, 260),
        NINELAMP("ninelamp", 300, 12, 0.31, 6, 2.9F, 5.0F, 320),
        STORMROC("stormroc", 320, 13, 0.27, 7, 3.8F, 6.0F, 340),
        RIME_JARL("rime_jarl", 380, 15, 0.24, 14, 3.8F, 10.6F, 420),
        VYRE("vyre", 380, 14, 0.26, 12, 4.4F, 6.4F, 440);

        public final String key;
        public final double health, attack, speed, armor;
        public final float width, height;
        public final int xp;

        Lord(String key, double health, double attack, double speed, double armor, float width, float height, int xp) {
            this.key = key;
            this.health = health;
            this.attack = attack;
            this.speed = speed;
            this.armor = armor;
            this.width = width;
            this.height = height;
            this.xp = xp;
        }
    }

    // Dawnantler
    static final int SNARE_TICKS = 34, SLEEPERS = 2;
    // Goldhide
    static final double ROAR_RADIUS = 11, ROAR_POISE = 40;
    // Needlequeen
    static final int CLING_TICKS = 58;
    static final double WALL_REACH = 26;
    // Ninelamp: a soul blow puts a lantern out; plain blows to the tails need this share of its health for one
    public static final int LAMPS = 9;
    static final double LAMP_HEALTH_SHARE = 0.035;
    static final int RELIGHT_TICKS = 260, DARK_TICKS = 110;
    // Winged lords
    static final double FLY_HEIGHT = 13, CIRCLE_RADIUS = 13, DIVE_SPEED = 1.35;
    static final int CIRCLE_TICKS = 120, DIVE_WARNING = 26;
    static final double GUST_REACH = 17, GUST_PUSH = 1.55;
    static final double CARRY_HEIGHT = 9;
    static final int CARRY_TICKS = 70;
    // Trophies
    static final float RESIST = 0.6F, WEAK_RESIST = 0.75F;
    static final int GLIDE_SHIFT_TICKS = 6;
}
