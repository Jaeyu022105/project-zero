package com.projectzero.combat.enemy;

/**
 * Five-phase enemy attack state machine plus idle, stagger, and boss phase transition
 * (DESIGN-DOCUMENT.md §10, game-feel §1).
 */
public enum EnemyAttackPhase {
    IDLE,
    WINDUP,
    SIGNAL,
    STRIKE,
    END_POSE,
    RECOVER,
    STAGGER,
    TRANSITION;

    private static final EnemyAttackPhase[] VALUES = values();

    public static EnemyAttackPhase byOrdinal(int ordinal) {
        if (ordinal < 0 || ordinal >= VALUES.length) return IDLE;
        return VALUES[ordinal];
    }

    public boolean isActiveAttack() {
        return this == WINDUP || this == SIGNAL || this == STRIKE || this == END_POSE || this == RECOVER;
    }
}
