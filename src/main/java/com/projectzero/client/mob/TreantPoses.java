package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import net.minecraft.util.Mth;

/**
 * Attack poses for the Rootwalker and Old Mossback ({@link TreantModel}), one method per attack id
 * (DESIGN-DOCUMENT §22f, §22d). Both are slow and heavy, so every tell is long and readable: the bark slam
 * rears both arms high, the root snare drives one hand into the ground, the boulder throw bends down to tear
 * the stone up before heaving it overhead, the moss shove draws both fists back to the hip, and the root
 * eruption lifts both fists to the sky before pounding the earth.
 *
 * <p>Arm keys: x raises the arm forward (negative = up), y and z are outward from the body on both sides.
 */
public final class TreantPoses {
    private TreantPoses() {}

    private static final float EASE = 6.0F;
    private static final float EASE_STRIKE = 2.5F;

    static final class Key {
        float lean, torsoY, chestX, headX, jaw, crouch;
        float rArmX, rArmY, rArmZ, rFore, lArmX, lArmY, lArmZ, lFore;

        Key body(float lean, float torsoY, float chestX) { this.lean = lean; this.torsoY = torsoY; this.chestX = chestX; return this; }
        Key right(float x, float y, float z, float fore) { rArmX = x; rArmY = y; rArmZ = z; rFore = fore; return this; }
        Key left(float x, float y, float z, float fore) { lArmX = x; lArmY = y; lArmZ = z; lFore = fore; return this; }
        Key both(float x, float y, float z, float fore) { return right(x, y, z, fore).left(x, y, z, fore); }
        Key crouch(float px) { crouch = px; return this; }
        Key head(float x, float jaw) { headX = x; this.jaw = jaw; return this; }

        static Key lerp(Key a, Key b, float t) {
            Key k = new Key();
            k.lean = Mth.lerp(t, a.lean, b.lean);
            k.torsoY = Mth.lerp(t, a.torsoY, b.torsoY);
            k.chestX = Mth.lerp(t, a.chestX, b.chestX);
            k.headX = Mth.lerp(t, a.headX, b.headX);
            k.jaw = Mth.lerp(t, a.jaw, b.jaw);
            k.crouch = Mth.lerp(t, a.crouch, b.crouch);
            k.rArmX = Mth.lerp(t, a.rArmX, b.rArmX);
            k.rArmY = Mth.lerp(t, a.rArmY, b.rArmY);
            k.rArmZ = Mth.lerp(t, a.rArmZ, b.rArmZ);
            k.rFore = Mth.lerp(t, a.rFore, b.rFore);
            k.lArmX = Mth.lerp(t, a.lArmX, b.lArmX);
            k.lArmY = Mth.lerp(t, a.lArmY, b.lArmY);
            k.lArmZ = Mth.lerp(t, a.lArmZ, b.lArmZ);
            k.lFore = Mth.lerp(t, a.lFore, b.lFore);
            return k;
        }
    }

    private static final Key REST = new Key();

    /** {@code weight} fades the whole pose (the Rootwalker uses it while it wakes). */
    public static void apply(TreantModel<?> model, EnemyAttackMob mob, float ageInTicks, float weight) {
        EnemyAttackPhase phase = mob.syncedAttackPhase();
        String id = mob.syncedAttackId();
        float tick = mob.syncedPhaseTick() + (ageInTicks - (int) ageInTicks);

        Key pose = switch (phase) {
            case IDLE -> REST;
            case STAGGER -> Key.lerp(REST, stagger(), ease(tick, EASE_STRIKE));
            case TRANSITION -> roar(ageInTicks);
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
        put(model, weight >= 1F ? pose : Key.lerp(REST, pose, weight));
    }

    private static float ease(float tick, float len) {
        float t = Mth.clamp(tick / len, 0F, 1F);
        return t * t * (3F - 2F * t);
    }

    private static Key keyFor(String id, EnemyAttackPhase phase) {
        return switch (id) {
            case "bark_slam" -> barkSlam(phase);
            case "root_snare" -> rootSnare(phase);
            case "boulder_throw" -> boulderThrow(phase);
            case "moss_shove" -> mossShove(phase);
            case "root_eruption" -> rootEruption(phase);
            default -> barkSlam(phase);
        };
    }

    /** Rootwalker: both branch arms rear up over the crown, then hammer down together. */
    public static Key barkSlam(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(-0.05F, 0F, -0.2F).both(-2.6F, 0F, 0.1F, -0.5F).crouch(-0.5F).head(-0.1F, 0.2F);
            case SIGNAL -> new Key().body(-0.1F, 0F, -0.3F).both(-2.9F, 0F, 0.05F, -0.6F).crouch(-1F).head(-0.2F, 0.4F);
            case STRIKE -> new Key().body(0.2F, 0F, 0.4F).both(-0.6F, 0F, -0.05F, -0.2F).crouch(3F);
            default -> new Key().body(0.25F, 0F, 0.45F).both(-0.4F, 0F, 0F, -0.1F).crouch(3.5F);
        };
    }

    /** Rootwalker: raises the right hand, then plunges its fingers into the ground; roots seize the target. */
    public static Key rootSnare(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(0F, 0.3F, -0.1F).right(-2.3F, 0.2F, 0.3F, -0.4F).left(-0.3F, 0F, 0.3F, 0F).head(0F, 0.2F);
            case SIGNAL -> new Key().body(0F, 0.35F, -0.15F).right(-2.6F, 0.2F, 0.35F, -0.5F).left(-0.4F, 0F, 0.35F, 0F).crouch(0.5F).head(0F, 0.4F);
            case STRIKE -> new Key().body(0.35F, -0.2F, 0.5F).right(-0.9F, 0F, 0.1F, 0.2F).left(-0.2F, 0F, 0.4F, 0F).crouch(4F);
            default -> new Key().body(0.4F, -0.2F, 0.55F).right(-0.8F, 0F, 0.1F, 0.25F).left(-0.2F, 0F, 0.4F, 0F).crouch(4.5F);
        };
    }

    /** Both: bends down and tears a stone out of the ground, heaves it up over the head, then hurls it. */
    public static Key boulderThrow(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(0.45F, 0F, 0.4F).both(-0.9F, 0F, -0.1F, -0.1F).crouch(4F).head(-0.2F, 0.2F);
            case SIGNAL -> new Key().body(-0.15F, 0F, -0.35F).both(-2.9F, 0F, -0.12F, -0.9F).crouch(-0.5F).head(-0.25F, 0.5F);
            case STRIKE -> new Key().body(0.3F, 0F, 0.4F).both(-1.1F, 0F, -0.05F, 0F).crouch(1.5F).head(0F, 0.4F);
            default -> new Key().body(0.25F, 0F, 0.35F).both(-0.7F, 0F, 0F, 0F).crouch(1.5F).head(0F, 0.2F);
        };
    }

    /** Old Mossback, unparryable: both boulder fists drawn back to the hips, then a two-handed shove. */
    public static Key mossShove(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(-0.1F, 0F, -0.15F).both(1.0F, 0.1F, 0.25F, -0.9F).crouch(2F).head(-0.1F, 0.3F);
            case SIGNAL -> new Key().body(-0.15F, 0F, -0.2F).both(1.15F, 0.15F, 0.3F, -1.1F).crouch(2.5F).head(-0.15F, 0.5F);
            case STRIKE -> new Key().body(0.35F, 0F, 0.3F).both(-1.9F, -0.1F, -0.1F, 0.3F).crouch(2F);
            default -> new Key().body(0.3F, 0F, 0.25F).both(-1.75F, -0.1F, -0.1F, 0.3F).crouch(1.5F).head(0F, 0.2F);
        };
    }

    /** Old Mossback: rears up with both fists high, then pounds the ground; roots burst out in a line. */
    public static Key rootEruption(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(-0.3F, 0F, -0.3F).both(-2.4F, 0F, 0.2F, -0.4F).crouch(-1F).head(-0.3F, 0.4F);
            case SIGNAL -> new Key().body(-0.4F, 0F, -0.4F).both(-2.8F, 0F, 0.15F, -0.5F).crouch(-2F).head(-0.45F, 0.7F);
            case STRIKE -> new Key().body(0.35F, 0F, 0.45F).both(-0.5F, 0F, 0.1F, 0F).crouch(4F).head(0F, 0.3F);
            default -> new Key().body(0.4F, 0F, 0.5F).both(-0.3F, 0F, 0.15F, 0F).crouch(4F).head(0.05F, 0.2F);
        };
    }

    /** Phase change: rears back, arms wide, a long creaking roar. */
    public static Key roar(float ageInTicks) {
        float shake = Mth.sin(ageInTicks * 1.2F) * 0.08F;
        return new Key().body(-0.35F, 0F, -0.35F).both(-1.4F + shake, 0.3F, 0.9F, -0.4F).crouch(-1.5F).head(-0.5F, 0.8F);
    }

    /** Staggered: rocked back, arms flung wide like branches in a gale. */
    public static Key stagger() {
        return new Key().body(-0.2F, 0F, -0.3F).both(-0.6F, 0.2F, 0.7F, 0F).crouch(1F).head(-0.3F, 0.4F);
    }

    private static void put(TreantModel<?> m, Key k) {
        m.hips.xRot += k.lean;
        m.leftThigh.xRot -= k.lean;     // roots stay planted under a leaning trunk
        m.rightThigh.xRot -= k.lean;
        m.torso.yRot += k.torsoY;
        m.chest.xRot += k.chestX;
        m.head.xRot += k.headX - (k.lean + k.chestX) * 0.4F;
        m.jaw.xRot += k.jaw;
        m.hips.y += k.crouch;
        m.leftThigh.xRot -= k.crouch * 0.09F;
        m.rightThigh.xRot -= k.crouch * 0.09F;
        m.leftShin.xRot += k.crouch * 0.16F;
        m.rightShin.xRot += k.crouch * 0.16F;
        m.leftFoot.xRot -= k.crouch * 0.07F;
        m.rightFoot.xRot -= k.crouch * 0.07F;
        m.rightArm.xRot += k.rArmX;
        m.rightArm.yRot += k.rArmY;
        m.rightArm.zRot += k.rArmZ;
        m.rightForearm.xRot += k.rFore;
        m.leftArm.xRot += k.lArmX;
        m.leftArm.yRot -= k.lArmY;
        m.leftArm.zRot -= k.lArmZ;
        m.leftForearm.xRot += k.lFore;
    }
}
