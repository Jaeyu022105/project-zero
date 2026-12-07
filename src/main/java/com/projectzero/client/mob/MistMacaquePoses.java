package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.ape.MistMacaqueEntity;
import net.minecraft.util.Mth;

/**
 * Mist Macaque poses on {@link MistMacaqueModel}, one method per attack (DESIGN-DOCUMENT §22c). Tells are body
 * language only: it rears up on its hind legs before a snatch and coils low before a leap.
 */
public final class MistMacaquePoses {
    private MistMacaquePoses() {}

    public static void apply(MistMacaqueModel model, MistMacaqueEntity entity, float ageInTicks) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        String id = entity.syncedAttackId();
        float t = Mth.clamp((entity.syncedPhaseTick() + (ageInTicks - (int) ageInTicks)) / 3.0F, 0F, 1F);
        switch (phase) {
            case IDLE, RECOVER -> { }
            case STAGGER -> stagger(model, t);
            default -> {
                if ("leap_scratch".equals(id)) {
                    leapScratch(model, phase, t);
                } else {
                    snatchSwipe(model, phase, t);
                }
            }
        }
    }

    /** Rears up on its hind legs, reaches for the hotbar with the right hand, then snatches and drops. */
    public static void snatchSwipe(MistMacaqueModel m, EnemyAttackPhase phase, float t) {
        boolean tell = phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL;
        float rear = tell ? t : 1F - t;
        m.torso.xRot -= 0.9F * rear;
        m.neck.xRot += 0.5F * rear;
        m.hips.y += 0.5F * rear;
        m.leftArm.xRot += 0.6F * rear;
        if (tell) {
            m.rightArm.xRot -= 0.8F * t;
            m.rightArm.zRot += 0.3F * t;
            m.jaw.xRot += 0.35F * t;
        } else {
            m.rightArm.xRot -= 1.6F * (1F - t * 0.5F);
            m.torso.yRot += 0.4F * t;
        }
    }

    /** Coils low with its forelimbs tucked, then springs with both hands out to rake. */
    public static void leapScratch(MistMacaqueModel m, EnemyAttackPhase phase, float t) {
        if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) {
            m.hips.y += 1.5F * t;
            m.leftThigh.xRot -= 0.5F * t;
            m.rightThigh.xRot -= 0.5F * t;
            m.leftShin.xRot += 0.6F * t;
            m.rightShin.xRot += 0.6F * t;
            m.leftArm.xRot += 0.5F * t;
            m.rightArm.xRot += 0.5F * t;
            m.head.xRot -= 0.3F * t;
        } else {
            m.torso.xRot -= 0.35F;
            m.leftArm.xRot -= 1.5F;
            m.rightArm.xRot -= 1.5F;
            m.leftArm.zRot -= 0.35F;
            m.rightArm.zRot += 0.35F;
            m.leftThigh.xRot += 0.8F;
            m.rightThigh.xRot += 0.8F;
            m.jaw.xRot += 0.4F;
        }
    }

    public static void stagger(MistMacaqueModel m, float t) {
        m.torso.xRot -= 0.5F * t;
        m.leftArm.zRot -= 0.7F * t;
        m.rightArm.zRot += 0.7F * t;
        m.head.xRot -= 0.3F * t;
    }
}
