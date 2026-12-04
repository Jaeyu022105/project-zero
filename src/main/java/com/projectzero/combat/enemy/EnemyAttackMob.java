package com.projectzero.combat.enemy;

import net.minecraft.world.entity.LivingEntity;

/**
 * Implemented by mobs whose melee attacks are driven by {@link EnemyAttackController}
 * and synced via {@code SynchedEntityData} (DESIGN-DOCUMENT.md §10).
 */
public interface EnemyAttackMob {
    /** Folder name under {@code data/projectzero/enemy_attacks/<key>/}. */
    String enemyMobKey();

    EnemyAttackController attackController();

    String syncedAttackId();
    void setSyncedAttackId(String attackId);

    EnemyAttackPhase syncedAttackPhase();
    void setSyncedAttackPhase(EnemyAttackPhase phase);

    int syncedPhaseTick();
    void setSyncedPhaseTick(int tick);

    /** Current boss phase (1 for standard mobs and phase-1 bosses, 2+ for later phases). */
    default int bossPhase() {
        return 1;
    }

    /** Optional tick delta added to an attack's wind-up duration (e.g. negative in boss phase 2). */
    default int windupAdjustment(EnemyAttack attack) {
        return 0;
    }

    /** Optional gate checked before starting a new attack (e.g. pack attack cap). */
    default boolean canStartAttack(LivingEntity target) {
        return true;
    }

    /** Called on the server whenever an attack enters a new phase. */
    default void onAttackPhaseStart(EnemyAttack attack, EnemyAttackPhase phase) {}

    /** Called on the server when a strike hits {@code target} (not parried/cancelled). */
    default void onAttackHit(EnemyAttack attack, LivingEntity target) {}

    /** Called on the server when a {@link EnemyAttackPhase#TRANSITION} finishes. */
    default void onTransitionComplete() {}

    /** Short display name used in {@code /pz enemy debug} lines. */
    default String debugLabel() {
        return enemyMobKey();
    }
}
