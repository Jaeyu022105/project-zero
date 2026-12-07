package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.orc.WargEntity;
import net.minecraft.util.Mth;

/**
 * Warg poses on {@link WargModel}, one method per attack (DESIGN-DOCUMENT §22f). Tells are body language:
 * the head drops and the lips pull back before a bite; the haunches sink before a pounce.
 */
public final class WargPoses {
    private WargPoses() {}

    public static void apply(WargModel model, WargEntity entity, float ageInTicks) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        float t = Mth.clamp((entity.syncedPhaseTick() + (ageInTicks - (int) ageInTicks)) / 3.0F, 0F, 1F);
        switch (phase) {
            case IDLE -> { }
            case STAGGER -> stagger(model, t);
            case RECOVER -> { }
            default -> {
                if ("warg_pounce".equals(entity.syncedAttackId())) {
                    pounce(model, phase, t);
                } else {
                    bite(model, phase, t);
                }
            }
        }
    }

    /** Head low and drawn back with the jaw parted, then a snapping lunge. */
    public static void bite(WargModel m, EnemyAttackPhase phase, float t) {
        switch (phase) {
            case WINDUP, SIGNAL -> {
                m.neck.xRot += 0.35F * t;
                m.head.xRot -= 0.25F * t;
                m.jaw.xRot += 0.35F * t;
                m.chest.z += 1.2F * t;
                m.leftEar.xRot += 0.3F * t;
                m.rightEar.xRot += 0.3F * t;
            }
            case STRIKE -> {
                m.neck.xRot -= 0.15F;
                m.head.xRot += 0.1F;
                m.jaw.xRot += 0.7F * (1F - t);
                m.chest.z -= 2.0F;
                m.leftFront.xRot -= 0.4F;
                m.rightFront.xRot -= 0.3F;
            }
            default -> {
                m.jaw.xRot += 0.1F;
                m.neck.xRot += 0.1F;
            }
        }
    }

    /** Haunches sink and the forequarters lower, then a full-length leap with the forepaws reaching. */
    public static void pounce(WargModel m, EnemyAttackPhase phase, float t) {
        switch (phase) {
            case WINDUP, SIGNAL -> {
                m.chest.y += 2.0F * t;
                m.chest.xRot += 0.12F * t;
                m.leftThigh.xRot -= 0.5F * t;
                m.rightThigh.xRot -= 0.5F * t;
                m.leftShank.xRot += 0.4F * t;
                m.rightShank.xRot += 0.4F * t;
                m.leftFront.xRot += 0.4F * t;
                m.rightFront.xRot += 0.4F * t;
                m.neck.xRot += 0.3F * t;
            }
            case STRIKE, END_POSE -> {
                m.chest.xRot -= 0.25F;
                m.leftFront.xRot -= 1.3F;
                m.rightFront.xRot -= 1.2F;
                m.leftThigh.xRot += 0.9F;
                m.rightThigh.xRot += 0.9F;
                m.neck.xRot -= 0.2F;
                m.jaw.xRot += 0.6F;
            }
            default -> { }
        }
    }

    public static void stagger(WargModel m, float t) {
        m.chest.xRot -= 0.2F * t;
        m.neck.xRot -= 0.4F * t;
        m.head.zRot += 0.3F * t;
        m.jaw.xRot += 0.3F * t;
    }
}
