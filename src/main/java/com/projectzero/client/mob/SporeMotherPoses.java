package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.plant.SporeMotherEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Spore Mother poses on {@link SporeMotherModel}, one method per attack (DESIGN-DOCUMENT §22d). Tells are
 * body language only: the cap rears back and swells before a spore cloud, the grab tendril rises and coils
 * before it lashes, and the bud sacs bloat before they hatch.
 */
public final class SporeMotherPoses {
    private SporeMotherPoses() {}

    public static void apply(SporeMotherModel model, SporeMotherEntity entity, float ageInTicks) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        float t = Mth.clamp((entity.syncedPhaseTick() + (ageInTicks - (int) ageInTicks)) / 4.0F, 0F, 1F);
        if (entity.isGrabbing()) {
            holdGrab(model, ageInTicks);
            return;
        }
        switch (phase) {
            case IDLE, RECOVER -> { }
            case STAGGER -> stagger(model, t);
            default -> {
                switch (entity.syncedAttackId()) {
                    case "tendril_grab" -> tendrilGrab(model, phase, t);
                    case "hatch_bud" -> hatchBud(model, phase, t);
                    default -> sporeCloud(model, phase, t);
                }
            }
        }
    }

    /** The cap rears back and swells, then pumps down hard to breathe the cloud out. */
    public static void sporeCloud(SporeMotherModel m, EnemyAttackPhase phase, float t) {
        switch (phase) {
            case WINDUP, SIGNAL -> {
                m.cap.xRot -= 0.3F * t;
                m.upperStalk.xRot -= 0.12F * t;
                m.cap.xScale += 0.10F * t;
                m.cap.zScale += 0.10F * t;
                m.cap.yScale += 0.12F * t;
            }
            default -> {
                float k = phase == EnemyAttackPhase.STRIKE ? 1F : 1F - t * 0.5F;
                m.cap.xRot += 0.28F * k;
                m.upperStalk.xRot += 0.10F * k;
                m.cap.yScale -= 0.08F * k;
                for (ModelPart f : m.fringe) f.xRot += 0.4F * k;
            }
        }
    }

    /** The grab tendril lifts and coils over her maw, then lashes straight out at the player. */
    public static void tendrilGrab(SporeMotherModel m, EnemyAttackPhase phase, float t) {
        var arm = m.tendril[SporeMotherModel.GRAB_TENDRIL];
        switch (phase) {
            case WINDUP, SIGNAL -> {
                arm[0].xRot += 0.9F * t;
                for (int j = 1; j < arm.length; j++) arm[j].xRot -= 0.45F * t;   // coiled back
                m.upperStalk.xRot += 0.08F * t;
            }
            default -> extend(arm, phase == EnemyAttackPhase.STRIKE ? 1F : 1F - t * 0.3F);
        }
    }

    /** While a player is held: the tendril stays stretched out and strains. */
    public static void holdGrab(SporeMotherModel m, float ageInTicks) {
        var arm = m.tendril[SporeMotherModel.GRAB_TENDRIL];
        extend(arm, 1F);
        for (ModelPart p : arm) p.zRot += Mth.sin(ageInTicks * 0.6F) * 0.04F;
    }

    private static void extend(ModelPart[] arm, float k) {
        arm[0].xRot += 1.35F * k;
        for (int j = 1; j < arm.length; j++) {
            arm[j].xRot = Mth.lerp(k, arm[j].xRot, -0.1F);
            arm[j].zRot = Mth.lerp(k, arm[j].zRot, 0F);
        }
    }

    /** The bud sacs bloat, then one bursts (it shrinks away as the Snapjaw drops out). */
    public static void hatchBud(SporeMotherModel m, EnemyAttackPhase phase, float t) {
        switch (phase) {
            case WINDUP, SIGNAL -> {
                for (ModelPart b : m.buds) {
                    float s = 1F + 0.45F * t;
                    b.xScale *= s;
                    b.yScale *= s;
                    b.zScale *= s;
                }
                m.stalk.zRot += Mth.sin(t * 20F) * 0.02F;
            }
            default -> {
                ModelPart burst = m.buds[0];
                float s = phase == EnemyAttackPhase.STRIKE ? 0.2F : 0.2F + 0.8F * t;
                burst.xScale = burst.yScale = burst.zScale = s;
            }
        }
    }

    public static void stagger(SporeMotherModel m, float t) {
        m.stalk.xRot -= 0.2F * t;
        m.cap.xRot -= 0.2F * t;
        m.cap.zRot += 0.1F * t;
    }

}
