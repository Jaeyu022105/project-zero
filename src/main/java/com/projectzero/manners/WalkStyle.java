package com.projectzero.manners;

/** How somebody carries themselves on the move (§49). The ordinal goes over the network and into the save. */
public enum WalkStyle {
    NORMAL,
    /** Leaning back, one hand in the pocket, no hurry at all. */
    NONCHALANT,
    /** A spring in every step: the body bounces and rolls from side to side, arms swinging wide. */
    JOLLY,
    /** Chest out, chin up, arms held off the body. */
    PROUD,
    /** Quick and upright, elbows working. */
    BRISK,
    /** Hands held together in front, head down. */
    SHY,
    /** Heavy feet, hanging arms. */
    WEARY,
    /** Hands behind the back, looking about. */
    DREAMY,
    /** Badly hurt: a hand on the ribs and a limp. Comes by itself, never picked. */
    HURT;

    public String key() { return "manners.projectzero.walk." + name().toLowerCase(java.util.Locale.ROOT); }

    public static WalkStyle byId(int id) {
        WalkStyle[] all = values();
        return id >= 0 && id < all.length ? all[id] : NORMAL;
    }
}
