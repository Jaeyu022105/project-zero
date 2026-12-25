package com.projectzero.combat.enemy;

import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Implemented by mobs whose melee and ranged attacks are driven by {@link EnemyAttackController}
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

    /** Optional gate checked before starting a new attack (e.g. whiff backoff or fleeing). */
    default boolean canStartAttack(LivingEntity target) {
        return true;
    }

    /** Optional per-attack filter evaluated when picking an attack (e.g. "only if an ally is nearby"). */
    default boolean canPickAttack(EnemyAttack attack, LivingEntity target) {
        return true;
    }

    /** How far above and below its body an attack still hits (a breath from the air reaches the ground). */
    default double verticalReach(EnemyAttack attack) {
        return 0.8;
    }

    /** Number of shared attack tokens required to start {@code attack} (default 1; heavy bosses/captains may cost 2). */
    default int attackTokenCost(EnemyAttack attack) {
        return 1;
    }

    /** Called every server tick while the controller is {@link EnemyAttackPhase#IDLE}. */
    default void tickIdleBehaviour(@Nullable LivingEntity target) {}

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

    /** Optional override controlling whether {@code candidate} may be damaged by this mob's attack. */
    default boolean isValidAttackVictim(LivingEntity candidate, boolean defaultValid) {
        return defaultValid;
    }

    /** Optional custom 3D aim direction for projectile attacks (e.g. rider-aimed wyvern fireball). */
    default @Nullable net.minecraft.world.phys.Vec3 customAimDirection(EnemyAttack attack) {
        return null;
    }

    /** Optional world position projectiles leave from (e.g. a wyvern's mouth); null means eye height at the centre. */
    default @Nullable net.minecraft.world.phys.Vec3 customProjectileOrigin(EnemyAttack attack) {
        return null;
    }

    /** Whether the controller should lock the mob's facing during SIGNAL/STRIKE/END_POSE/RECOVER. */
    default boolean lockFacingDuringAttack() {
        return true;
    }

    /** Whether the controller should apply the attack's strike lunge velocity impulse. */
    default boolean applyLungeDuringAttack(EnemyAttack attack) {
        return true;
    }

    /** Whether a melee attack's directional cone should sweep behind the mob instead of in front. */
    default boolean invertAttackFacing(EnemyAttack attack) {
        return false;
    }
}
