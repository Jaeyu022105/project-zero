package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.combat.enemy.EnemyAttackMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.util.Mth;

/**
 * Houzhan's poses, one method per attack (DESIGN-DOCUMENT §22c), on {@link HouzhanModel}. Each attack gives a
 * key pose for its wind-up, signal, strike and end pose; the model eases from the previous key into the
 * current one over the first few ticks of each phase, and back to rest during the recover phase.
 * Tells are body language only (no overlays): the Long Sweep winds the whole torso round low, the
 * Reaching Thrust draws the staff back before it slides out, the Pillar Slam rears up with both hands high.
 */
public final class HouzhanPoses {
    private HouzhanPoses() {}

    /** Ticks it takes to ease into a key pose. Strikes snap faster. */
    private static final float EASE = 5.0F;
    private static final float EASE_STRIKE = 2.0F;

    /** An additive key pose (radians, and pixels for crouch and staff). */
    static final class Key {
        float torsoY, chestX, headX, jaw, crouch, staff, staffX;
        float rArmX, rArmY, rArmZ, rFore, lArmX, lArmZ, lFore;

        Key torso(float y, float chestX) { this.torsoY = y; this.chestX = chestX; return this; }
        Key right(float x, float y, float z, float fore) { rArmX = x; rArmY = y; rArmZ = z; rFore = fore; return this; }
        Key left(float x, float z, float fore) { lArmX = x; lArmZ = z; lFore = fore; return this; }
        Key crouch(float px) { crouch = px; return this; }
        Key staff(float px) { staff = px; return this; }
        /** Tilts the staff in the hand, to keep it level when the arm comes up. */
        Key tilt(float x) { staffX = x; return this; }
        Key head(float x, float jaw) { headX = x; this.jaw = jaw; return this; }

        static Key lerp(Key a, Key b, float t) {
            Key k = new Key();
            k.torsoY = Mth.lerp(t, a.torsoY, b.torsoY);
            k.chestX = Mth.lerp(t, a.chestX, b.chestX);
            k.headX = Mth.lerp(t, a.headX, b.headX);
            k.jaw = Mth.lerp(t, a.jaw, b.jaw);
            k.crouch = Mth.lerp(t, a.crouch, b.crouch);
            k.staff = Mth.lerp(t, a.staff, b.staff);
            k.staffX = Mth.lerp(t, a.staffX, b.staffX);
            k.rArmX = Mth.lerp(t, a.rArmX, b.rArmX);
            k.rArmY = Mth.lerp(t, a.rArmY, b.rArmY);
            k.rArmZ = Mth.lerp(t, a.rArmZ, b.rArmZ);
            k.rFore = Mth.lerp(t, a.rFore, b.rFore);
            k.lArmX = Mth.lerp(t, a.lArmX, b.lArmX);
            k.lArmZ = Mth.lerp(t, a.lArmZ, b.lArmZ);
            k.lFore = Mth.lerp(t, a.lFore, b.lFore);
            return k;
        }
    }

    private static final Key REST = new Key();

    public static void apply(HouzhanModel<?> model, LivingEntity entity, float ageInTicks) {
        // Scripted death beat: stagger -> drop to one knee -> staff shrinks back & lowers.
        if (entity.deathTime > 0 && entity instanceof com.projectzero.mobs.ape.HouzhanEntity) {
            float dt = entity.deathTime + (ageInTicks - (int) ageInTicks);
            put(model, deathBeat(dt));
            return;
        }
        // Staging poses: seated motionless on throne, then 2.5 s rise + shoulder roll + staff plant.
        if (entity instanceof com.projectzero.mobs.ape.HouzhanEntity houzhan) {
            if (houzhan.isRestingOnThrone()) {
                put(model, throneSit(ageInTicks));
                return;
            }
            if (houzhan.isInIntroBeat()) {
                float t = houzhan.stageTick() + (ageInTicks - (int) ageInTicks);
                put(model, introBeat(t));
                return;
            }
        }
        if (!(entity instanceof EnemyAttackMob mob)) return;   // Mist Doubles just walk
        EnemyAttackPhase phase = mob.syncedAttackPhase();
        String id = mob.syncedAttackId();
        float tick = mob.syncedPhaseTick() + (ageInTicks - (int) ageInTicks);

        Key pose = switch (phase) {
            case IDLE -> REST;
            case STAGGER -> Key.lerp(REST, stagger(), ease(tick, EASE_STRIKE));
            case TRANSITION -> transition(ageInTicks);
            case RECOVER -> Key.lerp(keyFor(id, EnemyAttackPhase.END_POSE), REST, ease(tick, 10.0F));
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
        put(model, pose);
    }

    private static float ease(float tick, float len) {
        float t = Mth.clamp(tick / len, 0F, 1F);
        return t * t * (3F - 2F * t);
    }

    private static Key keyFor(String id, EnemyAttackPhase phase) {
        return switch (id) {
            case "long_sweep" -> longSweep(phase);
            case "vaulting_drop" -> vaultingDrop(phase);
            case "reaching_thrust" -> reachingThrust(phase);
            case "stone_plum_toss" -> stonePlumToss(phase);
            case "cloud_ride" -> cloudRide(phase);
            case "pillar_slam" -> pillarSlam(phase);
            default -> longSweep(phase);
        };
    }

    /** Not parryable, jump it: the torso winds far round and low, then the staff sweeps a wide flat arc. */
    public static Key longSweep(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().torso(0.75F, 0.15F).right(-0.5F, 0.3F, 0.45F, -0.2F).left(0.2F, -0.3F, 0F).crouch(2.5F);
            case SIGNAL -> new Key().torso(1.0F, 0.25F).right(-0.6F, 0.4F, 0.6F, -0.2F).left(0.3F, -0.4F, 0F).crouch(3.5F).head(0.1F, 0.2F);
            case STRIKE -> new Key().torso(-0.95F, 0.2F).right(-0.4F, -0.3F, 1.1F, 0F).left(-0.3F, -0.2F, 0F).crouch(3.5F).staff(6F);
            default -> new Key().torso(-1.15F, 0.25F).right(-0.3F, -0.4F, 1.0F, 0F).left(-0.3F, -0.2F, 0F).crouch(2.5F).staff(6F);
        };
    }

    /** Parryable: he plants the staff, rises up on it, then drops on the player from above. */
    public static Key vaultingDrop(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().torso(0F, -0.1F).right(-1.5F, 0F, 0.1F, -0.3F).left(-1.4F, -0.1F, -0.3F).crouch(4F);
            case SIGNAL -> new Key().torso(0F, -0.35F).right(-2.6F, 0F, 0.15F, -0.2F).left(-2.5F, -0.15F, -0.2F).crouch(-2F).head(-0.3F, 0.3F);
            case STRIKE -> new Key().torso(0F, 0.55F).right(-0.4F, 0F, 0F, 0F).left(-0.3F, 0F, 0F).crouch(4.5F);
            default -> new Key().torso(0F, 0.5F).right(-0.3F, 0F, 0F, 0F).left(-0.2F, 0F, 0F).crouch(3.5F);
        };
    }

    /** Parryable: the staff is drawn back along the flank, then its end segments slide out about 8 blocks' worth. */
    public static Key reachingThrust(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().torso(-0.45F, 0F).right(0.45F, 0.2F, 0.1F, -0.5F).left(-0.3F, -0.2F, 0F).crouch(1.5F).tilt(0.2F);
            case SIGNAL -> new Key().torso(-0.55F, 0.05F).right(0.55F, 0.25F, 0.1F, -0.6F).left(-0.4F, -0.25F, 0F).crouch(2F).head(0.15F, 0F).tilt(0.3F);
            case STRIKE -> new Key().torso(0.3F, 0.15F).right(-0.95F, -0.1F, 0F, -0.3F).left(-0.2F, 0F, 0F).crouch(3F).staff(20F).tilt(1.1F);
            default -> new Key().torso(0.3F, 0.15F).right(-0.9F, -0.1F, 0F, -0.3F).left(-0.2F, 0F, 0F).crouch(2.5F).staff(20F).tilt(1.05F);
        };
    }

    /** Shield-blockable throw: the free left hand goes high behind the head, then whips forward. */
    public static Key stonePlumToss(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().torso(-0.45F, -0.1F).left(-2.5F, 0.35F, -0.6F).crouch(1F);
            case SIGNAL -> new Key().torso(-0.55F, -0.15F).left(-2.8F, 0.4F, -0.8F).crouch(1F);
            case STRIKE -> new Key().torso(0.45F, 0.2F).left(-0.9F, -0.1F, 0F).crouch(1.5F);
            default -> new Key().torso(0.35F, 0.2F).left(-0.5F, 0F, 0F).crouch(1F);
        };
    }

    /** Phase 2: crouched low on his mist cloud, arms back, then a diving strike with the staff forward. */
    public static Key cloudRide(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().right(0.6F, 0F, 0.2F, 0F).left(0.6F, -0.2F, 0F).crouch(5F);
            case SIGNAL -> new Key().torso(0F, -0.2F).right(0.7F, 0F, 0.25F, 0F).left(0.7F, -0.25F, 0F).crouch(5F).head(-0.2F, 0.4F);
            case STRIKE -> new Key().torso(0F, 0.6F).right(-1.3F, 0F, 0F, 0F).left(-1.2F, 0F, 0F).crouch(2F).staff(8F);
            default -> new Key().torso(0F, 0.45F).right(-0.8F, 0F, 0F, 0F).left(-0.7F, 0F, 0F).crouch(3F).staff(8F);
        };
    }

    /** Phase 2, not parryable: rears up with both hands high while the staff grows, then a huge slam. */
    public static Key pillarSlam(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().torso(0F, -0.3F).right(-2.1F, 0F, -0.1F, -0.4F).left(-2.0F, 0.1F, -0.4F).crouch(-1.5F).staff(10F);
            case SIGNAL -> new Key().torso(0F, -0.45F).right(-2.35F, 0F, -0.1F, -0.5F).left(-2.25F, 0.1F, -0.5F).crouch(-2.5F).staff(16F).head(-0.35F, 0.5F);
            case STRIKE -> new Key().torso(0F, 0.75F).right(-0.15F, 0F, 0F, 0F).left(-0.1F, 0F, 0F).crouch(3.5F).staff(16F).tilt(-0.35F);
            default -> new Key().torso(0F, 0.7F).right(-0.1F, 0F, 0F, 0F).left(-0.1F, 0F, 0F).crouch(3F).staff(16F).tilt(-0.35F).head(0.2F, 0F);
        };
    }

    /** The 50% phase change: rears up, roars and beats his chest. */
    public static Key transition(float ageInTicks) {
        float beat = Mth.sin(ageInTicks * 0.9F);
        return new Key().torso(0F, -0.4F).right(-1.6F + beat * 0.5F, 0F, -0.5F, -1.4F)
                .left(-1.6F - beat * 0.5F, -0.5F, -1.4F).crouch(-2F).head(-0.55F, 0.7F);
    }

    /** Staggered by a parry or a poise break: thrown back, arms out. */
    public static Key stagger() {
        return new Key().torso(0F, -0.45F).right(0.2F, 0F, 0.7F, 0F).left(0.2F, 0.7F, 0F).crouch(1F).head(-0.35F, 0.4F);
    }

    /** Resting motionless on the stacked pillar-stone throne with staff laid across knees. */
    public static Key throneSit(float ageInTicks) {
        float slowBreath = Mth.sin(ageInTicks * 0.04F) * 0.015F;
        return new Key()
                .torso(0F, -0.35F + slowBreath)
                .right(-0.55F, 0.45F, 0.15F, -0.65F)
                .left(-0.55F, 0.15F, -0.65F)
                .crouch(6.2F)
                .head(0.28F, 0F)
                .tilt(-0.95F);
    }

    /** Entrance beat (50t): stands from throne, rolls shoulders back, plants staff into stone. */
    public static Key introBeat(float tick) {
        Key sit = throneSit(tick);
        Key rise = new Key().torso(0F, -0.25F).right(-0.35F, 0.2F, 0.35F, -0.4F).left(-0.3F, 0.35F, -0.3F)
                .crouch(0.5F).head(-0.15F, 0.1F).tilt(-0.3F);
        Key roll = new Key().torso(0.18F, -0.35F).right(-0.85F, 0F, 0.45F, -0.5F).left(-0.6F, 0.5F, -0.4F)
                .crouch(-0.5F).head(-0.2F, 0.25F).staff(4F);
        Key plant = new Key().torso(0F, 0.12F).right(-0.45F, 0F, 0.1F, -0.15F).left(-0.2F, 0.15F, -0.2F)
                .crouch(1.8F).head(0.05F, 0F).staff(2F).tilt(-0.1F);
        if (tick < 16F) {
            return Key.lerp(sit, rise, ease(tick, 16F));
        } else if (tick < 34F) {
            return Key.lerp(rise, roll, ease(tick - 16F, 18F));
        } else {
            return Key.lerp(roll, plant, ease(tick - 34F, 16F));
        }
    }

    /** Death beat (50t): staggers back, drops to one knee, staff shrinks to rest and bows low. */
    public static Key deathBeat(float tick) {
        Key stag = stagger();
        Key kneel = new Key().torso(0.15F, 0.35F).right(-0.25F, 0.15F, 0.35F, -0.35F).left(-0.45F, 0.25F, -0.55F)
                .crouch(5.5F).head(0.35F, 0.15F).staff(0F).tilt(0.45F);
        Key bow = new Key().torso(0.1F, 0.65F).right(0.35F, 0.25F, 0.5F, -0.2F).left(0.15F, 0.35F, -0.4F)
                .crouch(7.2F).head(0.65F, 0F).staff(-2F).tilt(0.95F);
        if (tick < 15F) {
            return Key.lerp(REST, stag, ease(tick, 15F));
        } else if (tick < 34F) {
            return Key.lerp(stag, kneel, ease(tick - 15F, 19F));
        } else {
            return Key.lerp(kneel, bow, ease(tick - 34F, 16F));
        }
    }

    private static void put(HouzhanModel<?> m, Key k) {
        m.torso.yRot += k.torsoY;
        m.chest.xRot += k.chestX;
        m.head.xRot += k.headX;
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
        m.rightArm.zRot += k.rArmZ;   // positive = out from the body on both sides
        m.rightForearm.xRot += k.rFore;
        m.leftArm.xRot += k.lArmX;
        m.leftArm.zRot -= k.lArmZ;
        m.leftForearm.xRot += k.lFore;
        m.staff.xRot += k.staffX;
        m.extendStaff(k.staff);
    }
}
