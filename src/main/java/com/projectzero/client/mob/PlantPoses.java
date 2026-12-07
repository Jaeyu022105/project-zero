package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.util.Mth;

/**
 * Drives the mutated plants' attack poses (Snapjaw, Spitbloom, Thornwalker, Rift-vine; DESIGN-DOCUMENT §22f).
 * Each attack is two poses blended by weight: the anticipation (wind-up and signal: a jaw gapes, a pod swells,
 * a whip rears, a vine coils) and the strike (snap, spit, slam, lash). {@link #drive} turns the synced phase
 * into those two weights, eased, so the models only describe the two poses.
 */
public final class PlantPoses {
    private PlantPoses() {}

    /** Eased weights: {@code wind} (0..1 anticipation), {@code hit} (0..1 strike), {@code stagger} (0..1). */
    public record Drive(float wind, float hit, float stagger) {
        static final Drive NONE = new Drive(0F, 0F, 0F);
    }

    public static Drive drive(EnemyAttackMob mob, float ageInTicks) {
        float tick = mob.syncedPhaseTick() + (ageInTicks - (int) ageInTicks);
        return switch (mob.syncedAttackPhase()) {
            case WINDUP -> new Drive(0.7F * ease(tick, 6F), 0F, 0F);
            case SIGNAL -> new Drive(0.7F + 0.3F * ease(tick, 4F), 0F, 0F);
            case STRIKE -> {
                float e = ease(tick, 2F);
                yield new Drive(1F - e, e, 0F);
            }
            case END_POSE -> new Drive(0F, 1F, 0F);
            case RECOVER -> new Drive(0F, 1F - ease(tick, 8F), 0F);
            case STAGGER -> new Drive(0F, 0F, ease(tick, 2F));
            default -> Drive.NONE;
        };
    }

    /** Which attack is playing (for plants with two). */
    public static String attack(EnemyAttackMob mob) {
        return mob.syncedAttackPhase() == EnemyAttackPhase.IDLE ? "" : mob.syncedAttackId();
    }

    private static float ease(float tick, float len) {
        float t = Mth.clamp(tick / len, 0F, 1F);
        return t * t * (3F - 2F * t);
    }
}
