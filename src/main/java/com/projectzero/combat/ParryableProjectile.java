package com.projectzero.combat;

/**
 * Implemented by enemy projectiles (such as {@code projectzero:sling_stone}) that may be
 * cleanly parried like a melee hit when their originating attack is marked {@code parryable}.
 */
public interface ParryableProjectile {
    boolean isParryable();
}
