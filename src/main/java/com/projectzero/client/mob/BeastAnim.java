package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.beast.AbstractBeastEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Shared animation helpers for the round 1 beast models (game-feel skill §8): a smoothed 0..1 progress
 * through the current attack phase, a hurt flinch, and a death curl. Every beast model calls these so the
 * five attack phases, flinch and death read the same way across the family.
 */
public final class BeastAnim {
    private BeastAnim() {}

    /** 0..1 through the current phase, eased, using the partial tick so poses never snap. */
    public static float phaseT(AbstractBeastEntity e, float ageInTicks, float ticksToFull) {
        float raw = (e.syncedPhaseTick() + (ageInTicks - (int) ageInTicks)) / ticksToFull;
        float t = Mth.clamp(raw, 0F, 1F);
        return t * t * (3F - 2F * t);
    }

    /** 1 at the start of the hurt flash fading to 0, for a flinch away from the hit. */
    public static float flinch(AbstractBeastEntity e, float ageInTicks) {
        if (e.hurtTime <= 0) return 0F;
        float partial = ageInTicks - (int) ageInTicks;
        return Mth.clamp((e.hurtTime - partial) / 10F, 0F, 1F);
    }

    /** 0..1 over the death animation (vanilla tips the body over; this curls the limbs in first). */
    public static float death(AbstractBeastEntity e, float ageInTicks) {
        if (e.deathTime <= 0) return 0F;
        float partial = ageInTicks - (int) ageInTicks;
        return Mth.clamp((e.deathTime + partial) / 12F, 0F, 1F);
    }

    /** True while the attack phase is one of the given ones. */
    public static boolean in(AbstractBeastEntity e, EnemyAttackPhase... phases) {
        EnemyAttackPhase p = e.syncedAttackPhase();
        for (EnemyAttackPhase q : phases) if (p == q) return true;
        return false;
    }

    /** Wind-up and signal share the readable "coil" pose; strike and end pose share the "release". */
    public static boolean coiling(AbstractBeastEntity e) {
        return in(e, EnemyAttackPhase.WINDUP, EnemyAttackPhase.SIGNAL);
    }

    public static boolean releasing(AbstractBeastEntity e) {
        return in(e, EnemyAttackPhase.STRIKE, EnemyAttackPhase.END_POSE);
    }

    public static void curl(float d, ModelPart... legs) {
        for (ModelPart p : legs) p.xRot += d * 0.9F;
    }
}
