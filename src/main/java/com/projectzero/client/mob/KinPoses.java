package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.gates.hidden.HiddenWardenEntity;
import com.projectzero.gates.red.mob.GullWraithEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

/**
 * Attack poses for the kin builds that had none: the Aurelline of the Drowned Colonnade (Hollow Chorister,
 * Brine Lancer, Gull-wraith, the Last Magistrate) and the hidden-dungeon Warden. Each eases between the
 * wind-up, strike and recovery keys of the enemy attack framework (game-feel: the tell is the pose, never
 * an overlay). The Gull-wraith's arm bones are wings: they flap in flight and fold on the ground.
 */
public final class KinPoses {
    private KinPoses() {}

    @SuppressWarnings("unchecked")
    public static <A extends Mob> HumanoidModel<A> cast(HumanoidModel<?> model) {
        return (HumanoidModel<A>) model;
    }

    private static float ease(EnemyAttackMob mob, float over) {
        float t = Math.min(1F, mob.syncedPhaseTick() / over);
        return t * t * (3F - 2F * t);
    }

    private static void stagger(KinModel<?> m, float t) {
        m.body.xRot -= 0.3F * t;
        m.head.xRot -= 0.4F * t;
        m.rightArm.xRot -= 0.6F * t;
        m.leftArm.xRot -= 0.6F * t;
        m.rightArm.zRot += 0.5F * t;
        m.leftArm.zRot -= 0.5F * t;
    }

    /** Hollow Chorister: the hymn (tablet up, head thrown back) and the shove (both palms out). */
    public static <T extends Mob & EnemyAttackMob> void chorister(KinModel<T> m, T e, float ls, float la, float age) {
        m.body.xRot += 0.04F + Mth.sin(age * 0.05F) * 0.02F;
        m.leftArm.xRot = Math.min(m.leftArm.xRot, -0.55F);                 // the tablet is always held out
        EnemyAttackPhase ph = e.syncedAttackPhase();
        float t = ease(e, 8F);
        if (ph == EnemyAttackPhase.STAGGER) { stagger(m, t); return; }
        if (!ph.isActiveAttack()) return;
        boolean wind = ph == EnemyAttackPhase.WINDUP || ph == EnemyAttackPhase.SIGNAL;
        if ("chorister_shove".equals(e.syncedAttackId())) {
            float k = wind ? t : ph == EnemyAttackPhase.RECOVER ? 1F - t : 1F;
            m.body.xRot += wind ? -0.15F * t : 0.3F * k;
            m.rightArm.xRot = wind ? Mth.lerp(t, m.rightArm.xRot, 0.5F) : -1.55F * k;
            m.leftArm.xRot = wind ? Mth.lerp(t, m.leftArm.xRot, 0.3F) : -1.55F * k;
        } else {
            float k = wind ? t : ph == EnemyAttackPhase.RECOVER ? 1F - t : 1F;
            m.head.xRot = -0.6F * k;
            m.leftArm.xRot = -0.55F - 1.6F * k;
            m.rightArm.xRot = -0.4F * k;
            m.rightArm.zRot = 0.9F * k;
            m.body.xRot -= 0.12F * k;
        }
    }

    /** Brine Lancer: a long thrust from the hip, and the undertow (spear raised, hooked down and back). */
    public static <T extends Mob & EnemyAttackMob> void lancer(KinModel<T> m, T e, float ls, float la, float age) {
        m.rightArm.xRot = Math.min(m.rightArm.xRot, -0.35F);                // spear carried low and forward
        EnemyAttackPhase ph = e.syncedAttackPhase();
        float t = ease(e, 6F);
        if (ph == EnemyAttackPhase.STAGGER) { stagger(m, t); return; }
        if (!ph.isActiveAttack()) return;
        boolean wind = ph == EnemyAttackPhase.WINDUP || ph == EnemyAttackPhase.SIGNAL;
        float k = ph == EnemyAttackPhase.RECOVER ? 1F - t : 1F;
        if ("lancer_undertow".equals(e.syncedAttackId())) {
            if (wind) {
                m.rightArm.xRot = Mth.lerp(t, -0.35F, -2.5F);
                m.body.yRot = -0.35F * t;
            } else {
                m.rightArm.xRot = Mth.lerp(k, -0.35F, -0.7F);
                m.body.yRot = 0.6F * k;
                m.body.xRot += 0.25F * k;
            }
        } else {
            if (wind) {
                m.rightArm.xRot = Mth.lerp(t, -0.35F, 0.35F);
                m.body.yRot = -0.5F * t;
                m.leftArm.xRot = -0.8F * t;
            } else {
                m.rightArm.xRot = Mth.lerp(k, -0.35F, -1.6F);
                m.body.yRot = 0.35F * k;
                m.body.xRot += 0.2F * k;
            }
        }
    }

    /** Last Magistrate: Weighing (scale raised high), Tide Verdict (both arms up), Sentence (huge overhead). */
    public static <T extends Mob & EnemyAttackMob> void magistrate(KinModel<T> m, T e, float ls, float la, float age) {
        m.rightArm.xRot = Math.min(m.rightArm.xRot * 0.4F, -0.45F);         // slow, deliberate, scale held out
        m.leftArm.xRot *= 0.4F;
        m.rightLeg.xRot *= 0.6F;
        m.leftLeg.xRot *= 0.6F;
        EnemyAttackPhase ph = e.syncedAttackPhase();
        float t = ease(e, 10F);
        if (ph == EnemyAttackPhase.STAGGER || ph == EnemyAttackPhase.TRANSITION) {
            stagger(m, t);
            return;
        }
        if (!ph.isActiveAttack()) return;
        boolean wind = ph == EnemyAttackPhase.WINDUP || ph == EnemyAttackPhase.SIGNAL;
        float k = ph == EnemyAttackPhase.RECOVER ? 1F - t : 1F;
        switch (e.syncedAttackId()) {
            case "tide_verdict" -> {
                float a = wind ? t : k;
                m.rightArm.xRot = -0.45F - 2.2F * a;
                m.leftArm.xRot = -2.5F * a;
                m.leftArm.zRot = -0.3F * a;
                m.rightArm.zRot = 0.3F * a;
                m.head.xRot = -0.45F * a;
            }
            case "sentence" -> {
                if (wind) {
                    m.rightArm.xRot = Mth.lerp(t, -0.45F, -3.05F);
                    m.leftArm.xRot = Mth.lerp(t, 0F, -2.9F);
                    m.body.xRot -= 0.22F * t;
                } else {
                    m.rightArm.xRot = Mth.lerp(k, -0.45F, -0.55F);
                    m.leftArm.xRot = Mth.lerp(k, 0F, -0.55F);
                    m.body.xRot += 0.4F * k;
                    m.head.xRot = 0.3F * k;
                }
            }
            default -> {                                                     // weighing
                if (wind) {
                    m.rightArm.xRot = Mth.lerp(t, -0.45F, -2.8F);
                    m.rightArm.zRot = 0.25F * t;
                    m.head.xRot = -0.25F * t;
                } else {
                    m.rightArm.xRot = Mth.lerp(k, -0.45F, -1.1F);
                    m.body.yRot = 0.3F * k;
                    m.body.xRot += 0.25F * k;
                }
            }
        }
    }

    /** Gull-wraith: wings flap in flight, fold at rest, sweep back for the swoop. */
    public static void gull(KinModel<GullWraithEntity> m, GullWraithEntity e, float ls, float la, float age) {
        m.rightArm.xRot = 0F;
        m.leftArm.xRot = 0F;
        m.rightLeg.xRot = 0F;
        m.leftLeg.xRot = 0F;
        ModelPart rt = m.part("right_wingtip"), lt = m.part("left_wingtip");
        boolean swoop = "gull_swoop".equals(e.syncedAttackId()) && e.syncedAttackPhase().isActiveAttack();
        if (e.onGround()) {
            m.rightArm.zRot = -1.25F;
            m.leftArm.zRot = 1.25F;
            m.rightArm.yRot = 0.5F;
            m.leftArm.yRot = -0.5F;
            if (rt != null) rt.zRot = 2.4F;
            if (lt != null) lt.zRot = -2.4F;
        } else if (swoop) {
            m.rightArm.zRot = 0.2F;
            m.leftArm.zRot = -0.2F;
            m.rightArm.yRot = 0.85F;
            m.leftArm.yRot = -0.85F;
            m.head.xRot = 0.5F;
            m.body.xRot = 0.35F;
            if (rt != null) rt.zRot = 0.3F;
            if (lt != null) lt.zRot = -0.3F;
        } else {
            float f = Mth.sin(age * 0.55F);
            m.rightArm.zRot = -0.15F + f * 0.75F;
            m.leftArm.zRot = 0.15F - f * 0.75F;
            m.rightArm.yRot = 0F;
            m.leftArm.yRot = 0F;
            float lag = Mth.sin(age * 0.55F - 0.9F) * 0.45F;                 // the wingtip follows a beat late
            if (rt != null) rt.zRot = lag;
            if (lt != null) lt.zRot = -lag;
        }
    }

    /** Hidden Warden: knuckle-walks, and only the seals that are still whole are shown (and glow). */
    public static void warden(KinModel<HiddenWardenEntity> m, HiddenWardenEntity e, float ls, float la, float age) {
        m.rightArm.xRot *= 0.55F;
        m.leftArm.xRot *= 0.55F;
        m.rightLeg.xRot *= 0.6F;
        m.leftLeg.xRot *= 0.6F;
        m.body.xRot += Mth.sin(age * 0.06F) * 0.03F;
        int mask = e.intactSealsMask();
        ModelPart l = m.part("seal_left"), r = m.part("seal_right"), c = m.part("seal_chest");
        if (l != null) l.visible = (mask & 1) != 0;
        if (r != null) r.visible = (mask & 2) != 0;
        if (c != null) c.visible = (mask & 4) != 0;
    }
}
