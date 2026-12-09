package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.giant.MonolithGiantEntity;
import net.minecraft.util.Mth;

/**
 * Five-phase keyframed attack and stagger poses for {@link MonolithGiantModel}
 * (DESIGN-DOCUMENT.md §24a). Stagger drops the giant to one knee, lowering its glowing
 * mana-geode eye lantern to melee height.
 */
public final class MonolithGiantPoses {
    private MonolithGiantPoses() {}

    private static final float EASE = 6.0F;
    private static final float EASE_STRIKE = 2.5F;

    private static final class Key {
        float torsoY, chestX, headX, crouch, rArmX, rArmZ, rFore, lArmX, lArmZ, lFore, menhirX;

        Key torso(float y, float cx) { this.torsoY = y; this.chestX = cx; return this; }
        Key right(float x, float z, float f) { rArmX = x; rArmZ = z; rFore = f; return this; }
        Key left(float x, float z, float f) { lArmX = x; lArmZ = z; lFore = f; return this; }
        Key crouch(float px) { crouch = px; return this; }
        Key head(float x) { headX = x; return this; }
        Key menhir(float x) { menhirX = x; return this; }

        static Key lerp(Key a, Key b, float t) {
            Key k = new Key();
            k.torsoY = Mth.lerp(t, a.torsoY, b.torsoY);
            k.chestX = Mth.lerp(t, a.chestX, b.chestX);
            k.headX = Mth.lerp(t, a.headX, b.headX);
            k.crouch = Mth.lerp(t, a.crouch, b.crouch);
            k.rArmX = Mth.lerp(t, a.rArmX, b.rArmX);
            k.rArmZ = Mth.lerp(t, a.rArmZ, b.rArmZ);
            k.rFore = Mth.lerp(t, a.rFore, b.rFore);
            k.lArmX = Mth.lerp(t, a.lArmX, b.lArmX);
            k.lArmZ = Mth.lerp(t, a.lArmZ, b.lArmZ);
            k.lFore = Mth.lerp(t, a.lFore, b.lFore);
            k.menhirX = Mth.lerp(t, a.menhirX, b.menhirX);
            return k;
        }
    }

    private static final Key REST = new Key();

    public static void apply(MonolithGiantModel m, MonolithGiantEntity entity, float ageInTicks) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        String id = entity.syncedAttackId();
        float tick = entity.syncedPhaseTick() + (ageInTicks - (int) ageInTicks);

        Key pose = switch (phase) {
            case IDLE -> REST;
            case STAGGER -> Key.lerp(REST, stagger(), ease(tick, EASE_STRIKE));
            case RECOVER -> Key.lerp(keyFor(id, EnemyAttackPhase.END_POSE), REST, ease(tick, 12.0F));
            default -> {
                EnemyAttackPhase prev = switch (phase) {
                    case SIGNAL -> EnemyAttackPhase.WINDUP;
                    case STRIKE -> EnemyAttackPhase.SIGNAL;
                    case END_POSE -> EnemyAttackPhase.STRIKE;
                    default -> null;
                };
                Key from = prev == null ? REST : keyFor(id, prev);
                float e = phase == EnemyAttackPhase.STRIKE ? EASE_STRIKE : EASE;
                yield Key.lerp(from, keyFor(id, phase), ease(tick, e));
            }
        };

        m.torso.yRot += pose.torsoY;
        m.chest.xRot += pose.chestX;
        m.head.xRot += pose.headX;
        m.hips.y += pose.crouch;
        m.leftThigh.xRot -= pose.crouch * 0.08F;
        m.rightThigh.xRot -= pose.crouch * 0.08F;
        m.leftShin.xRot += pose.crouch * 0.14F;
        m.rightShin.xRot += pose.crouch * 0.14F;
        m.rightArm.xRot += pose.rArmX;
        m.rightArm.zRot += pose.rArmZ;
        m.rightForearm.xRot += pose.rFore;
        m.leftArm.xRot += pose.lArmX;
        m.leftArm.zRot -= pose.lArmZ;
        m.leftForearm.xRot += pose.lFore;
        m.menhir.xRot += pose.menhirX;
    }

    private static float ease(float tick, float len) {
        float t = Mth.clamp(tick / len, 0F, 1F);
        return t * t * (3F - 2F * t);
    }

    private static Key keyFor(String id, EnemyAttackPhase phase) {
        return switch (id) {
            case "menhir_sweep" -> menhirSweep(phase);
            case "menhir_crush" -> menhirCrush(phase);
            case "boulder_hurl" -> boulderHurl(phase);
            case "seismic_stomp" -> seismicStomp(phase);
            default -> menhirCrush(phase);
        };
    }

    private static Key menhirSweep(EnemyAttackPhase p) {
        return switch (p) {
            case WINDUP -> new Key().torso(0.75F, 0.15F).right(-0.35F, 0.55F, -0.25F).left(0.2F, 0.25F, 0F).crouch(2.5F);
            case SIGNAL -> new Key().torso(0.95F, 0.22F).right(-0.4F, 0.75F, -0.35F).left(0.3F, 0.35F, 0F).crouch(3.2F);
            case STRIKE -> new Key().torso(-0.95F, 0.25F).right(-0.5F, -0.45F, 0.1F).left(-0.3F, 0.2F, 0F).crouch(3.0F).menhir(0.35F);
            default -> new Key().torso(-1.1F, 0.25F).right(-0.45F, -0.4F, 0.1F).left(-0.2F, 0.2F, 0F).crouch(2.2F).menhir(0.3F);
        };
    }

    private static Key menhirCrush(EnemyAttackPhase p) {
        return switch (p) {
            case WINDUP -> new Key().torso(0F, -0.25F).right(-2.0F, 0.15F, -0.5F).left(-1.5F, 0.2F, -0.4F).crouch(-1.0F);
            case SIGNAL -> new Key().torso(0F, -0.4F).right(-2.4F, 0.2F, -0.6F).left(-1.8F, 0.25F, -0.5F).crouch(-2.0F).head(-0.25F);
            case STRIKE -> new Key().torso(0F, 0.65F).right(-0.25F, 0F, 0.2F).left(-0.2F, 0.1F, 0F).crouch(3.5F).menhir(-0.35F);
            default -> new Key().torso(0F, 0.6F).right(-0.2F, 0F, 0.2F).left(-0.2F, 0.1F, 0F).crouch(3.2F).menhir(-0.3F);
        };
    }

    private static Key boulderHurl(EnemyAttackPhase p) {
        return switch (p) {
            case WINDUP -> new Key().torso(-0.45F, -0.15F).left(-2.2F, 0.35F, -0.7F).crouch(1.5F);
            case SIGNAL -> new Key().torso(-0.6F, -0.2F).left(-2.6F, 0.45F, -0.8F).crouch(1.5F).head(-0.15F);
            case STRIKE -> new Key().torso(0.55F, 0.25F).left(-0.6F, 0.1F, 0.1F).crouch(2.0F);
            default -> new Key().torso(0.45F, 0.2F).left(-0.4F, 0.1F, 0F).crouch(1.2F);
        };
    }

    private static Key seismicStomp(EnemyAttackPhase p) {
        return switch (p) {
            case WINDUP -> new Key().torso(0F, -0.2F).right(-0.6F, 0.35F, -0.3F).left(-0.6F, 0.35F, -0.3F).crouch(-1.5F);
            case SIGNAL -> new Key().torso(0F, -0.3F).right(-0.9F, 0.5F, -0.4F).left(-0.9F, 0.5F, -0.4F).crouch(-2.8F).head(-0.2F);
            case STRIKE -> new Key().torso(0F, 0.35F).right(0.15F, 0.2F, 0F).left(0.15F, 0.2F, 0F).crouch(4.0F);
            default -> new Key().torso(0F, 0.25F).right(0.1F, 0.15F, 0F).left(0.1F, 0.15F, 0F).crouch(2.8F);
        };
    }

    /** Kneels forward when poise-staggered, bringing its glowing mana-geode eye down to melee reach. */
    private static Key stagger() {
        return new Key().torso(0F, 0.55F).right(0.35F, 0.45F, -0.2F).left(0.35F, 0.45F, -0.2F).crouch(7.2F).head(0.45F);
    }
}
