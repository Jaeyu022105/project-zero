package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.orc.AbstractOrcEntity;
import net.minecraft.util.Mth;

/**
 * Orc attack poses on {@link OrcModel}, one method per attack id (DESIGN-DOCUMENT §22f, §22d). Each attack
 * gives a key pose for its wind-up, signal, strike and end pose; the model eases from the previous key into
 * the current one over the first ticks of a phase, and back to rest while it recovers. Tells are body
 * language only: the Brute drops its spiked shoulder before the charge, the Ravager cocks both blades, the
 * Bonecaller lifts the staff skull to the sky, the Warboss throws his arms wide before the war cry.
 *
 * <p>Arm keys: x raises the arm forward (negative = up), y and z are outward from the body on both sides.
 */
public final class OrcPoses {
    private OrcPoses() {}

    private static final float EASE = 5.0F;
    private static final float EASE_STRIKE = 2.0F;

    /** An additive key pose (radians, and pixels for crouch). */
    static final class Key {
        float lean, torsoY, chestX, headX, jaw, crouch, weapon, offhand;
        float rArmX, rArmY, rArmZ, rFore, lArmX, lArmY, lArmZ, lFore;

        Key body(float lean, float torsoY, float chestX) { this.lean = lean; this.torsoY = torsoY; this.chestX = chestX; return this; }
        Key right(float x, float y, float z, float fore) { rArmX = x; rArmY = y; rArmZ = z; rFore = fore; return this; }
        Key left(float x, float y, float z, float fore) { lArmX = x; lArmY = y; lArmZ = z; lFore = fore; return this; }
        Key crouch(float px) { crouch = px; return this; }
        Key head(float x, float jaw) { headX = x; this.jaw = jaw; return this; }
        /** Tilts the weapons in the fists (positive = tip down and forward). */
        Key grip(float weapon, float offhand) { this.weapon = weapon; this.offhand = offhand; return this; }

        static Key lerp(Key a, Key b, float t) {
            Key k = new Key();
            k.lean = Mth.lerp(t, a.lean, b.lean);
            k.torsoY = Mth.lerp(t, a.torsoY, b.torsoY);
            k.chestX = Mth.lerp(t, a.chestX, b.chestX);
            k.headX = Mth.lerp(t, a.headX, b.headX);
            k.jaw = Mth.lerp(t, a.jaw, b.jaw);
            k.crouch = Mth.lerp(t, a.crouch, b.crouch);
            k.weapon = Mth.lerp(t, a.weapon, b.weapon);
            k.offhand = Mth.lerp(t, a.offhand, b.offhand);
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

    public static void apply(OrcModel<?> model, AbstractOrcEntity entity, float ageInTicks) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        String id = entity.syncedAttackId();
        float tick = entity.syncedPhaseTick() + (ageInTicks - (int) ageInTicks);

        Key pose = switch (phase) {
            case IDLE -> REST;
            case STAGGER -> Key.lerp(REST, stagger(), ease(tick, EASE_STRIKE));
            case TRANSITION -> warCry(EnemyAttackPhase.SIGNAL, ageInTicks);
            case RECOVER -> Key.lerp(keyFor(id, EnemyAttackPhase.END_POSE, ageInTicks), REST, ease(tick, 10.0F));
            default -> {
                EnemyAttackPhase prev = switch (phase) {
                    case SIGNAL -> EnemyAttackPhase.WINDUP;
                    case STRIKE -> EnemyAttackPhase.SIGNAL;
                    case END_POSE -> EnemyAttackPhase.STRIKE;
                    default -> null;
                };
                Key from = prev == null ? REST : keyFor(id, prev, ageInTicks);
                float e = phase == EnemyAttackPhase.STRIKE ? EASE_STRIKE : EASE;
                yield Key.lerp(from, keyFor(id, phase, ageInTicks), ease(tick, e));
            }
        };
        put(model, pose);
    }

    private static float ease(float tick, float len) {
        float t = Mth.clamp(tick / len, 0F, 1F);
        return t * t * (3F - 2F * t);
    }

    private static Key keyFor(String id, EnemyAttackPhase phase, float age) {
        return switch (id) {
            case "brute_cleave" -> bruteCleave(phase);
            case "shoulder_charge" -> shoulderCharge(phase);
            case "frenzy_slash" -> frenzySlash(phase);
            case "leap_cleave" -> leapCleave(phase);
            case "bone_staff_hit" -> boneStaffHit(phase);
            case "raise_bone_shield" -> raiseBoneShield(phase);
            case "rider_hack" -> riderHack(phase);
            case "cleaver_chain" -> cleaverChain(phase);
            case "war_cry" -> warCry(phase, age);
            case "warg_charge" -> wargCharge(phase);
            default -> bruteCleave(phase);
        };
    }

    /** Brute, parryable: the great-axe goes up over the head in both fists, the back arches, then it chops down. */
    public static Key bruteCleave(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(0F, 0.1F, -0.25F).right(-2.5F, 0F, -0.25F, -0.5F).left(-2.4F, 0F, -0.3F, -0.5F).grip(-0.4F, 0F).crouch(1F).head(-0.15F, 0.2F);
            case SIGNAL -> new Key().body(0F, 0.15F, -0.4F).right(-2.8F, 0F, -0.3F, -0.6F).left(-2.7F, 0F, -0.35F, -0.6F).grip(-0.6F, 0F).crouch(0.5F).head(-0.25F, 0.45F);
            case STRIKE -> new Key().body(0.15F, 0F, 0.45F).right(-0.6F, 0F, -0.2F, -0.1F).left(-0.5F, 0F, -0.3F, -0.1F).grip(0.5F, 0F).crouch(2.5F);
            default -> new Key().body(0.2F, 0F, 0.5F).right(-0.35F, 0F, -0.15F, 0F).left(-0.3F, 0F, -0.25F, 0F).grip(0.7F, 0F).crouch(3F);
        };
    }

    /** Brute, unparryable: drops the spiked left shoulder forward, paws the ground, then barrels in. */
    public static Key shoulderCharge(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(0.25F, 0.55F, 0.1F).left(0.15F, 0F, -0.05F, -0.6F).right(0.35F, 0.2F, 0.2F, 0F).crouch(2.5F).head(-0.25F, 0.3F);
            case SIGNAL -> new Key().body(0.4F, 0.75F, 0.15F).left(0.2F, 0F, -0.1F, -0.8F).right(0.5F, 0.25F, 0.25F, 0F).crouch(3.5F).head(-0.4F, 0.6F);
            case STRIKE -> new Key().body(0.55F, 0.7F, 0.2F).left(0.1F, 0F, -0.1F, -0.8F).right(0.7F, 0.3F, 0.3F, 0F).crouch(2.5F).head(-0.5F, 0.5F);
            default -> new Key().body(0.3F, 0.4F, 0.1F).left(0F, 0F, 0F, -0.4F).right(0.4F, 0.2F, 0.2F, 0F).crouch(1.5F).head(-0.25F, 0.2F);
        };
    }

    /** Ravager, parryable: both blades cocked high on the right, a fast cross-body slash, then the left follows. */
    public static Key frenzySlash(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(0.1F, 0.55F, 0F).right(-2.0F, 0.6F, 0.6F, -0.6F).left(-1.1F, 0.2F, 0.3F, -0.7F).grip(-0.3F, -0.2F).crouch(1.5F).head(0F, 0.3F);
            case SIGNAL -> new Key().body(0.15F, 0.7F, 0.05F).right(-2.3F, 0.7F, 0.7F, -0.7F).left(-1.3F, 0.3F, 0.4F, -0.8F).grip(-0.4F, -0.2F).crouch(2F).head(0F, 0.5F);
            case STRIKE -> new Key().body(0.2F, -0.6F, 0.2F).right(-1.2F, -0.9F, -0.2F, 0F).left(-1.7F, 0.6F, 0.5F, -0.6F).grip(0.3F, -0.3F).crouch(2F);
            default -> new Key().body(0.2F, 0.45F, 0.2F).right(-0.6F, 0.5F, 0.3F, 0F).left(-1.2F, -0.9F, -0.2F, 0F).grip(0.2F, 0.3F).crouch(2F).head(0F, 0.3F);
        };
    }

    /** Ravager: crouches deep with the blades swept back, springs with both blades overhead, lands chopping. */
    public static Key leapCleave(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(0.35F, 0F, 0.1F).right(0.7F, 0F, 0.35F, -0.2F).left(0.7F, 0F, 0.35F, -0.2F).crouch(4.5F).head(-0.35F, 0.3F);
            case SIGNAL -> new Key().body(-0.1F, 0F, -0.35F).right(-2.7F, 0F, 0.2F, -0.4F).left(-2.7F, 0F, 0.2F, -0.4F).grip(-0.5F, -0.5F).crouch(-1F).head(-0.3F, 0.7F);
            case STRIKE -> new Key().body(0.25F, 0F, 0.5F).right(-0.6F, 0F, 0.15F, 0F).left(-0.6F, 0F, 0.15F, 0F).grip(0.6F, 0.6F).crouch(4F);
            default -> new Key().body(0.3F, 0F, 0.5F).right(-0.35F, 0F, 0.25F, 0F).left(-0.35F, 0F, 0.25F, 0F).grip(0.8F, 0.8F).crouch(4F).head(-0.2F, 0.2F);
        };
    }

    /** Bonecaller: draws the staff back over the right shoulder, then clubs down with the skull end. */
    public static Key boneStaffHit(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(0F, 0.4F, -0.1F).right(-2.4F, 0.3F, 0.1F, -0.5F).left(-1.4F, 0F, -0.4F, -0.8F).grip(0.2F, 0F).crouch(1F);
            case SIGNAL -> new Key().body(0F, 0.5F, -0.2F).right(-2.7F, 0.3F, 0.1F, -0.6F).left(-1.6F, 0F, -0.4F, -0.9F).grip(0.1F, 0F).crouch(1.2F).head(-0.1F, 0.3F);
            case STRIKE -> new Key().body(0.1F, -0.3F, 0.35F).right(-1.0F, -0.2F, -0.1F, -0.2F).left(-0.9F, 0F, -0.3F, -0.3F).grip(1.2F, 0F).crouch(2F);
            default -> new Key().body(0.1F, -0.35F, 0.4F).right(-0.8F, -0.2F, -0.1F, -0.1F).left(-0.7F, 0F, -0.3F, -0.2F).grip(1.3F, 0F).crouch(2F);
        };
    }

    /** Bonecaller: lifts the staff skull to the sky and opens the free hand, then stamps the staff down. */
    public static Key raiseBoneShield(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(-0.1F, 0F, -0.2F).right(-2.4F, 0F, 0.15F, -0.2F).left(-1.5F, 0.4F, 0.5F, -0.3F).grip(-0.1F, 0F).head(-0.35F, 0.4F);
            case SIGNAL -> new Key().body(-0.15F, 0F, -0.35F).right(-2.8F, 0F, 0.15F, -0.1F).left(-1.9F, 0.5F, 0.7F, -0.2F).grip(-0.2F, 0F).crouch(-0.8F).head(-0.6F, 0.8F);
            case STRIKE -> new Key().body(0.1F, 0F, 0.3F).right(-0.8F, 0F, 0.1F, -0.2F).left(-0.6F, 0.6F, 0.9F, 0F).grip(0.7F, 0F).crouch(2.5F).head(0.1F, 0.5F);
            default -> new Key().body(0.1F, 0F, 0.25F).right(-0.7F, 0F, 0.1F, -0.2F).left(-0.4F, 0.5F, 0.8F, 0F).grip(0.6F, 0F).crouch(2F).head(0.05F, 0.3F);
        };
    }

    /** Warg Rider: the chopper goes up high to the side of the warg, then hacks down at whoever is on foot. */
    public static Key riderHack(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(0F, 0.4F, -0.1F).right(-2.3F, 0.5F, 0.8F, -0.6F).left(-0.6F, 0.2F, 0.3F, -0.4F).grip(-0.3F, 0F).head(0F, 0.3F);
            case SIGNAL -> new Key().body(0F, 0.5F, -0.2F).right(-2.6F, 0.6F, 0.9F, -0.7F).left(-0.7F, 0.2F, 0.4F, -0.5F).grip(-0.4F, 0F).head(0F, 0.5F);
            case STRIKE -> new Key().body(0.1F, -0.4F, 0.4F).right(-0.7F, 0.3F, 0.6F, 0F).left(-0.5F, 0.1F, 0.3F, -0.3F).grip(0.5F, 0F);
            default -> new Key().body(0.1F, -0.45F, 0.4F).right(-0.4F, 0.2F, 0.5F, 0F).left(-0.4F, 0.1F, 0.3F, -0.3F).grip(0.6F, 0F);
        };
    }

    /** Warboss, parryable: the cleaver is wound far back on the right, a flat forehand, then the backhand. */
    public static Key cleaverChain(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(0.1F, 0.7F, 0F).right(-1.9F, 0.7F, 0.8F, -0.7F).left(-0.6F, 0F, 0.4F, -0.6F).grip(-0.5F, 0F).crouch(1.5F).head(0F, 0.3F);
            case SIGNAL -> new Key().body(0.15F, 0.9F, 0.05F).right(-2.1F, 0.8F, 0.9F, -0.8F).left(-0.7F, 0F, 0.5F, -0.6F).grip(-0.6F, 0F).crouch(2F).head(-0.1F, 0.5F);
            case STRIKE -> new Key().body(0.2F, -0.75F, 0.25F).right(-1.2F, -1.0F, -0.3F, -0.1F).left(-0.4F, 0F, 0.6F, -0.4F).grip(0.4F, 0F).crouch(2.5F);
            default -> new Key().body(0.2F, 0.5F, 0.2F).right(-1.4F, 0.8F, 0.6F, -0.4F).left(-0.4F, 0F, 0.5F, -0.4F).grip(0.4F, 0F).crouch(2F).head(0F, 0.3F);
        };
    }

    /** Warboss: throws his arms wide, rears up and roars, fists shaking. */
    public static Key warCry(EnemyAttackPhase phase, float age) {
        float shake = Mth.sin(age * 1.6F) * 0.12F;
        return switch (phase) {
            case WINDUP -> new Key().body(0F, 0F, -0.15F).right(-0.5F, 0.2F, 1.0F, -0.8F).left(-0.5F, 0.2F, 1.0F, -0.8F).crouch(1.5F).head(-0.15F, 0.3F);
            case SIGNAL, STRIKE -> new Key().body(-0.1F, 0F, -0.4F).right(-2.2F + shake, 0F, 0.8F, -0.6F).left(-2.2F - shake, 0F, 0.8F, -0.6F)
                    .grip(-0.3F, 0F).crouch(-1F).head(-0.6F, 0.85F);
            default -> new Key().body(0F, 0F, 0.15F).right(-0.6F, 0F, 0.5F, -0.4F).left(-0.6F, 0F, 0.5F, -0.4F).crouch(1F).head(0F, 0.5F);
        };
    }

    /** Warboss, unparryable: head down and roaring, the cleaver dragged behind, then a heavy rush. */
    public static Key wargCharge(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(0.3F, 0.25F, 0.1F).right(0.5F, 0.2F, 0.3F, -0.2F).left(-0.5F, 0F, 0.2F, -0.5F).grip(0.5F, 0F).crouch(3F).head(-0.35F, 0.6F);
            case SIGNAL -> new Key().body(0.45F, 0.3F, 0.15F).right(0.6F, 0.2F, 0.35F, -0.2F).left(-0.6F, 0F, 0.2F, -0.6F).grip(0.6F, 0F).crouch(3F).head(-0.5F, 0.8F);
            case STRIKE -> new Key().body(0.6F, 0.3F, 0.2F).right(0.7F, 0.2F, 0.3F, -0.2F).left(-0.7F, 0F, 0.2F, -0.5F).grip(0.6F, 0F).crouch(2.5F).head(-0.6F, 0.6F);
            default -> new Key().body(0.3F, 0.15F, 0.1F).right(0.3F, 0.1F, 0.2F, -0.1F).left(-0.3F, 0F, 0.2F, -0.3F).grip(0.4F, 0F).crouch(1.5F).head(-0.3F, 0.3F);
        };
    }

    /** Staggered by a parry or a poise break: rocked back on its heels, arms flung out. */
    public static Key stagger() {
        return new Key().body(-0.2F, 0F, -0.4F).right(0.2F, 0.3F, 0.7F, 0F).left(0.2F, 0.3F, 0.7F, 0F).crouch(1F).head(-0.35F, 0.45F);
    }

    private static void put(OrcModel<?> m, Key k) {
        m.hips.xRot += k.lean;
        m.leftThigh.xRot -= k.lean;     // the legs stay planted under a leaning body
        m.rightThigh.xRot -= k.lean;
        m.torso.yRot += k.torsoY;       // positive brings the left shoulder forward
        m.chest.xRot += k.chestX;
        m.head.xRot += k.headX - k.lean * 0.6F - k.chestX * 0.5F;   // eyes stay on the target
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
        m.weapon.xRot += k.weapon;
        if (m.offhand != null) m.offhand.xRot += k.offhand;
    }
}
