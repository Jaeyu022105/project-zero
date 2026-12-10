package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.ape.HouzhanEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * Houzhan's poses, one method per attack and maneuver (DESIGN-DOCUMENT §22c, §22i), on
 * {@link HouzhanModel}. Each attack gives a key pose for its wind-up, signal, strike and end pose;
 * the model eases from the previous key into the current one over the first few ticks of each
 * phase, and back to rest during recover. Tells are body language only (no overlays).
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
        float hipsX, hipsY, hipsZ, legKick;

        Key torso(float y, float chestX) { this.torsoY = y; this.chestX = chestX; return this; }
        Key right(float x, float y, float z, float fore) { rArmX = x; rArmY = y; rArmZ = z; rFore = fore; return this; }
        Key left(float x, float z, float fore) { lArmX = x; lArmZ = z; lFore = fore; return this; }
        Key crouch(float px) { crouch = px; return this; }
        Key staff(float px) { staff = px; return this; }
        /** Tilts the staff in the hand, to keep it level when the arm comes up. */
        Key tilt(float x) { staffX = x; return this; }
        Key head(float x, float jaw) { headX = x; this.jaw = jaw; return this; }
        Key hips(float x, float y, float z) { hipsX = x; hipsY = y; hipsZ = z; return this; }
        Key kick(float rad) { legKick = rad; return this; }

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
            k.hipsX = Mth.lerp(t, a.hipsX, b.hipsX);
            k.hipsY = Mth.lerp(t, a.hipsY, b.hipsY);
            k.hipsZ = Mth.lerp(t, a.hipsZ, b.hipsZ);
            k.legKick = Mth.lerp(t, a.legKick, b.legKick);
            return k;
        }
    }

    private static final Key REST = new Key();

    public static void apply(HouzhanModel<?> model, LivingEntity entity, float ageInTicks) {
        float partial = ageInTicks - (int) ageInTicks;

        // Scripted death beat: stagger -> drop to one knee -> staff shrinks back & lowers.
        if (entity.deathTime > 0 && entity instanceof HouzhanEntity) {
            float dt = entity.deathTime + partial;
            put(model, deathBeat(dt));
            return;
        }
        // Staging & signature maneuver poses on HouzhanEntity.
        if (entity instanceof HouzhanEntity houzhan) {
            if (houzhan.isRestingOnThrone()) {
                put(model, throneSit(ageInTicks));
                return;
            }
            if (houzhan.isInIntroBeat()) {
                float t = houzhan.stageTick() + partial;
                put(model, introBeat(t));
                return;
            }
            int maneuver = houzhan.maneuver();
            if (maneuver != HouzhanEntity.MANEUVER_NONE
                    && maneuver != HouzhanEntity.MANEUVER_PLUNGE_WINDUP
                    && maneuver != HouzhanEntity.MANEUVER_PLUNGE_DIVE) {
                float mt = houzhan.maneuverTick() + partial;
                Key mp = switch (maneuver) {
                    case HouzhanEntity.MANEUVER_LEDGE_LEAP -> crouchLeap(mt);
                    case HouzhanEntity.MANEUVER_LEDGE_CLING -> wallCling(ageInTicks);
                    case HouzhanEntity.MANEUVER_FALL_OFF -> fallOff(mt);
                    case HouzhanEntity.MANEUVER_PERCH_CLIMB -> perchClimb(mt);
                    case HouzhanEntity.MANEUVER_PERCH_BALANCE -> tipPerchBalance(ageInTicks);
                    default -> REST;
                };
                put(model, mp);
                return;
            }
        }

        if (!(entity instanceof EnemyAttackMob mob)) return;   // Mist Doubles just walk
        EnemyAttackPhase phase = mob.syncedAttackPhase();
        String id = mob.syncedAttackId();
        float tick = mob.syncedPhaseTick() + partial;

        // Continuous rotational animation for Staff Wheel (1.5 turns feet-first around the planted staff).
        if (("staff_wheel".equals(id) || "staff_wheel_out".equals(id)) && phase != EnemyAttackPhase.IDLE) {
            put(model, staffWheelDynamic(id, phase, tick));
            return;
        }

        Key pose = switch (phase) {
            case IDLE -> REST;
            case STAGGER -> Key.lerp(REST, stagger(), ease(tick, EASE_STRIKE));
            case TRANSITION -> transition(ageInTicks);
            case RECOVER -> {
                float recEase = "plunging_staff".equals(id) ? 26.0F : 10.0F;
                yield Key.lerp(keyFor(id, EnemyAttackPhase.END_POSE), REST, ease(tick, recEase));
            }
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
            case "ledge_relay" -> ledgeRelayWindup(phase);
            case "plunging_staff" -> plungingStaff(phase);
            case "tip_perch" -> tipPerchPlant(phase);
            case "tip_perch_heel" -> tipPerchHeel(phase);
            case "tip_perch_fell" -> tipPerchFell(phase);
            default -> longSweep(phase);
        };
    }

    // ---- Signature move poses (§22i) ----

    /** Coiled crouch anticipation before launching toward a cave wall anchor. */
    public static Key ledgeRelayWindup(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().torso(0F, 0.35F).right(0.45F, 0F, 0.35F, -0.5F).left(-0.6F, 0.35F, -0.4F).crouch(5.5F).head(-0.35F, 0F);
            default -> crouchLeap(2.0F);
        };
    }

    /** Mid-air crouch-leap between wall anchors: knees tucked, body pitched forward, staff tucked. */
    public static Key crouchLeap(float tick) {
        float tuck = Mth.sin(Mth.clamp(tick / 11.0F, 0F, 1F) * Mth.PI);
        return new Key()
                .hips(0.45F * tuck, 0F, 0F)
                .torso(0F, 0.35F)
                .right(0.55F, 0.25F, 0.3F, -0.75F)
                .left(-1.15F, 0.35F, -0.45F)
                .crouch(4.0F * tuck)
                .staff(-3.0F)
                .head(-0.35F, 0.15F);
    }

    /** Clinging to a cave wall or pillar side: feet and left hand braced on rock, staff tucked at flank. */
    public static Key wallCling(float ageInTicks) {
        float grip = Mth.sin(ageInTicks * 0.25F) * 0.03F;
        return new Key()
                .hips(-0.18F, 0.22F, 0.08F)
                .torso(-0.2F, 0.35F + grip)
                .right(0.6F, 0.35F, 0.2F, -0.95F)
                .left(-1.85F, 0.45F, -0.55F)
                .crouch(5.2F)
                .staff(-4.0F)
                .tilt(-0.65F)
                .head(0.25F, 0.1F);
    }

    /** Overhead staff windup on the final wall anchor -> straight-line plunge -> floor-stuck punish window. */
    public static Key plungingStaff(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().hips(-0.12F, 0F, 0F).torso(0F, -0.3F)
                    .right(-2.3F, 0F, -0.15F, -0.55F).left(-2.15F, 0.15F, -0.55F)
                    .crouch(2.5F).staff(10F).head(-0.3F, 0.25F);
            case SIGNAL -> new Key().hips(-0.2F, 0F, 0F).torso(0F, -0.45F)
                    .right(-2.65F, 0F, -0.1F, -0.6F).left(-2.55F, 0.1F, -0.6F)
                    .crouch(1.0F).staff(15F).head(-0.35F, 0.5F);
            case STRIKE -> new Key().hips(0.65F, 0F, 0F).torso(0F, 0.55F)
                    .right(-1.2F, 0F, 0F, -0.15F).left(-1.15F, 0F, -0.15F)
                    .crouch(2.0F).staff(16F).tilt(0.45F);
            default -> new Key().hips(0.1F, 0F, 0F).torso(0F, 0.65F)
                    .right(-0.35F, 0F, 0.1F, -0.15F).left(-0.35F, 0.1F, -0.15F)
                    .crouch(5.5F).staff(12F).tilt(-0.55F).head(0.35F, 0F);
        };
    }

    /** Staff Wheel: plants upright staff, swings whole body 1.5 turns feet-first, then high kick & pull free. */
    private static Key staffWheelDynamic(String id, EnemyAttackPhase phase, float tick) {
        if ("staff_wheel".equals(id)) {
            if (phase == EnemyAttackPhase.WINDUP) {
                return Key.lerp(REST, new Key().torso(0.35F, 0.15F)
                        .right(-0.85F, 0F, 0.15F, -0.3F).left(-0.85F, 0.15F, -0.3F)
                        .crouch(2.5F).staff(8F).tilt(-1.1F), ease(tick, 6.0F));
            }
            if (phase == EnemyAttackPhase.SIGNAL) {
                return new Key().hips(0F, 0.4F, 0.65F).torso(0.45F, 0.1F)
                        .right(-1.1F, 0F, 0.2F, -0.2F).left(-1.0F, 0.2F, -0.2F)
                        .crouch(1.0F).staff(10F).tilt(-1.15F).kick(0.55F);
            }
            // STRIKE + END_POSE: full 360-degree low kick wheel around the upright staff.
            float progress = phase == EnemyAttackPhase.STRIKE
                    ? Mth.clamp(tick / 6.0F, 0F, 1F)
                    : 1.0F + Mth.clamp(tick / 6.0F, 0F, 0.25F);
            float spin = progress * Mth.TWO_PI;
            return new Key().hips(0.1F, spin, 1.15F).torso(0.25F, 0F)
                    .right(-1.45F, 0F, 0.25F, -0.15F).left(-1.35F, 0.25F, -0.15F)
                    .crouch(-1.0F).staff(12F).tilt(-1.2F).kick(1.25F);
        }
        // staff_wheel_out: final half-turn (1.5 turns total) into high kick on the way out, then pull free.
        if (phase == EnemyAttackPhase.WINDUP || phase == EnemyAttackPhase.SIGNAL) {
            float t = phase == EnemyAttackPhase.WINDUP ? tick / 9.0F : (4.0F + tick) / 9.0F;
            float spin = Mth.TWO_PI + Mth.clamp(t, 0F, 1F) * Mth.PI * 0.7F;
            return new Key().hips(-0.15F, spin, 0.95F).torso(-0.2F, -0.1F)
                    .right(-1.4F, 0F, 0.25F, -0.15F).left(-1.1F, 0.3F, -0.2F)
                    .crouch(-1.5F).staff(12F).tilt(-1.2F).kick(1.45F);
        }
        if (phase == EnemyAttackPhase.STRIKE) {
            return new Key().hips(-0.35F, Mth.PI * 3.0F, 0.45F).torso(-0.55F, -0.2F)
                    .right(-0.9F, 0F, 0.35F, -0.2F).left(-0.4F, 0.5F, -0.2F)
                    .crouch(-2.0F).staff(8F).tilt(-0.9F).kick(1.75F).head(-0.2F, 0.35F);
        }
        if (phase == EnemyAttackPhase.END_POSE) {
            return new Key().torso(0.2F, 0.3F)
                    .right(-0.65F, 0F, 0.15F, -0.25F).left(-0.55F, 0.15F, -0.25F)
                    .crouch(3.2F).staff(4F).tilt(-0.8F);
        }
        return Key.lerp(new Key().torso(0.2F, 0.3F).right(-0.65F, 0F, 0.15F, -0.25F)
                .left(-0.55F, 0.15F, -0.25F).crouch(3.2F).staff(4F).tilt(-0.8F), REST, ease(tick, 14.0F));
    }

    /** Tip Perch: planting the staff upright before lengthening it straight up ~8 blocks. */
    public static Key tipPerchPlant(EnemyAttackPhase phase) {
        return new Key().torso(0F, 0.2F).right(-0.5F, 0F, 0.1F, -0.2F).left(-0.45F, 0.1F, -0.2F)
                .crouch(4.5F).staff(14F).tilt(-1.25F);
    }

    /** Rising up on the lengthening staff toward the perch tip. */
    public static Key perchClimb(float tick) {
        float t = ease(tick, 10.0F);
        return new Key().torso(0F, 0.25F * t)
                .right(0.55F * t, 0F, 0.1F, -0.35F)
                .left(-0.4F, 0.35F, -0.45F)
                .crouch(Mth.lerp(t, 2.0F, 5.2F))
                .staff(Mth.lerp(t, 12F, 26F))
                .tilt(-1.32F)
                .head(0.25F * t, 0F);
    }

    /** Crouched perched on top of the 8-block vertical staff, subtly shifting weight as he tracks the player. */
    public static Key tipPerchBalance(float ageInTicks) {
        float sway = Mth.sin(ageInTicks * 0.18F) * 0.06F;
        return new Key()
                .hips(0.1F, 0F, sway)
                .torso(0F, 0.35F)
                .right(0.65F, 0F, 0.12F, -0.35F)
                .left(-0.35F, 0.45F + sway, -0.5F)
                .crouch(5.4F)
                .staff(26F)
                .tilt(-1.32F)
                .head(0.32F, 0F);
    }

    /** Tip Perch finisher A (parryable): diving heel drop straight onto the player. */
    public static Key tipPerchHeel(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().hips(-0.15F, 0F, 0F).torso(0F, -0.25F)
                    .right(-1.6F, 0F, 0.3F, -0.35F).left(-1.5F, 0.3F, -0.35F)
                    .crouch(2.0F).staff(16F).tilt(-1.1F).head(0.2F, 0.2F);
            case SIGNAL -> new Key().hips(-0.35F, 0F, 0F).torso(0F, -0.35F)
                    .right(-2.0F, 0F, 0.45F, -0.25F).left(-1.9F, 0.45F, -0.25F)
                    .crouch(-2.0F).staff(8F).kick(0.95F).head(0.3F, 0.45F);
            case STRIKE -> new Key().hips(0.35F, 0F, 0F).torso(0F, 0.45F)
                    .right(0.45F, 0F, 0.55F, -0.15F).left(0.45F, 0.55F, -0.15F)
                    .crouch(3.5F).staff(4F).kick(1.35F);
            default -> new Key().torso(0F, 0.45F).right(-0.2F, 0F, 0.25F, -0.2F)
                    .left(-0.2F, 0.25F, -0.2F).crouch(5.0F);
        };
    }

    /** Tip Perch finisher B (not parryable, jump/sidestep): tips the lengthened staff over like a felled tree. */
    public static Key tipPerchFell(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().hips(0.18F, 0F, 0F).torso(0F, 0.1F)
                    .right(-1.25F, 0F, 0.1F, -0.35F).left(-1.2F, 0.1F, -0.35F)
                    .crouch(3.5F).staff(26F).tilt(-1.05F);
            case SIGNAL -> new Key().hips(0.45F, 0F, 0F).torso(0F, 0.35F)
                    .right(-1.9F, 0F, 0.1F, -0.3F).left(-1.8F, 0.1F, -0.3F)
                    .crouch(2.0F).staff(26F).tilt(-0.55F).head(-0.2F, 0.45F);
            case STRIKE -> new Key().hips(0.1F, 0F, 0F).torso(0F, 0.85F)
                    .right(-1.15F, 0F, 0F, 0F).left(-1.1F, 0F, 0F)
                    .crouch(4.0F).staff(28F).tilt(0.45F);
            default -> new Key().torso(0F, 0.78F).right(-0.95F, 0F, 0F, 0F)
                    .left(-0.9F, 0F, 0F).crouch(4.2F).staff(22F).tilt(0.35F).head(0.25F, 0F);
        };
    }

    /** Knocked off a cave wall anchor or shaken off Tip Perch: flailing tumble downward. */
    public static Key fallOff(float tick) {
        float flail = Mth.sin(tick * 0.7F) * 0.35F;
        return new Key()
                .hips(-0.85F, 0F, flail * 0.6F)
                .torso(0F, -0.45F)
                .right(-1.1F + flail, 0F, 0.95F, -0.25F)
                .left(-1.1F - flail, 0.95F, -0.25F)
                .crouch(1.5F)
                .staff(0F)
                .head(-0.45F, 0.6F);
    }

    // ---- Existing Houzhan attack poses ----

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
        m.hips.xRot += k.hipsX;
        m.hips.yRot += k.hipsY;
        m.hips.zRot += k.hipsZ;
        m.torso.yRot += k.torsoY;
        m.chest.xRot += k.chestX;
        m.head.xRot += k.headX;
        m.jaw.xRot += k.jaw;
        m.hips.y += k.crouch;
        m.leftThigh.xRot -= k.crouch * 0.09F + k.legKick * 0.6F;
        m.rightThigh.xRot -= k.crouch * 0.09F + k.legKick;
        m.leftShin.xRot += k.crouch * 0.16F - k.legKick * 0.45F;
        m.rightShin.xRot += k.crouch * 0.16F - k.legKick * 0.75F;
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
