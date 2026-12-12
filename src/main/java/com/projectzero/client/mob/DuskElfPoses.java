package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.duskborn.AbstractDuskbornEntity;
import net.minecraft.util.Mth;

/**
 * Duskborn attack poses on {@link DuskElfModel}, one method per attack id (DESIGN-DOCUMENT §22f). Elves are quick,
 * so tells are short but clean: the Dusk Blade draws its blade back low across the hip before the slash and sinks
 * into a crouch with its cloak drawn round before it vanishes; the Archer raises the bow and draws to the cheek;
 * the Hexweaver lifts the floating focus and pushes it out; the Warden lifts the glaive overhead for the slam and
 * winds it far round for the cleave.
 *
 * <p>Arm keys: x raises the arm forward (negative = up), y and z are outward from the body on both sides.
 */
public final class DuskElfPoses {
    private DuskElfPoses() {}

    private static final float EASE = 4.0F;
    private static final float EASE_STRIKE = 1.5F;

    static final class Key {
        float lean, torsoY, chestX, headX, crouch, weapon;
        float rArmX, rArmY, rArmZ, rFore, lArmX, lArmY, lArmZ, lFore;

        Key body(float lean, float torsoY, float chestX) { this.lean = lean; this.torsoY = torsoY; this.chestX = chestX; return this; }
        Key right(float x, float y, float z, float fore) { rArmX = x; rArmY = y; rArmZ = z; rFore = fore; return this; }
        Key left(float x, float y, float z, float fore) { lArmX = x; lArmY = y; lArmZ = z; lFore = fore; return this; }
        Key crouch(float px) { crouch = px; return this; }
        Key head(float x) { headX = x; return this; }
        Key grip(float weapon) { this.weapon = weapon; return this; }

        static Key lerp(Key a, Key b, float t) {
            Key k = new Key();
            k.lean = Mth.lerp(t, a.lean, b.lean);
            k.torsoY = Mth.lerp(t, a.torsoY, b.torsoY);
            k.chestX = Mth.lerp(t, a.chestX, b.chestX);
            k.headX = Mth.lerp(t, a.headX, b.headX);
            k.crouch = Mth.lerp(t, a.crouch, b.crouch);
            k.weapon = Mth.lerp(t, a.weapon, b.weapon);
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

    public static void apply(DuskElfModel<?> model, AbstractDuskbornEntity entity, float ageInTicks) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        String id = entity.syncedAttackId();
        float tick = entity.syncedPhaseTick() + (ageInTicks - (int) ageInTicks);
        Key pose = switch (phase) {
            case IDLE -> REST;
            case STAGGER -> Key.lerp(REST, stagger(), ease(tick, EASE_STRIKE));
            case TRANSITION -> stagger();
            case RECOVER -> Key.lerp(keyFor(id, EnemyAttackPhase.END_POSE), REST, ease(tick, 8.0F));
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
            case "dusk_slash" -> duskSlash(phase);
            case "shadow_vanish" -> shadowVanish(phase);
            case "dusk_shot" -> duskShot(phase);
            case "hex_bolt" -> hexBolt(phase);
            case "shadow_slam" -> shadowSlam(phase);
            case "warden_cleave" -> wardenCleave(phase);
            case "spell_edge" -> duskSlash(phase);
            case "spell_edge_2" -> spellEdgeBack(phase);
            case "dusk_lance" -> hexBolt(phase);
            default -> duskSlash(phase);
        };
    }

    /** Dusk Blade: blade drawn back low across the left hip, then a rising diagonal cut. */
    public static Key duskSlash(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(0.1F, -0.5F, 0.1F).right(-0.6F, -0.8F, -0.3F, -0.6F).left(-0.3F, 0.2F, 0.3F, -0.3F).grip(0.4F).crouch(1.5F);
            case SIGNAL -> new Key().body(0.15F, -0.65F, 0.15F).right(-0.5F, -0.9F, -0.35F, -0.7F).left(-0.4F, 0.3F, 0.4F, -0.3F).grip(0.5F).crouch(2F);
            case STRIKE -> new Key().body(0.1F, 0.6F, -0.1F).right(-2.2F, 0.7F, 0.6F, -0.2F).left(0.3F, 0.2F, 0.3F, 0F).grip(-0.2F).crouch(0.5F);
            default -> new Key().body(0.05F, 0.55F, -0.05F).right(-2.0F, 0.8F, 0.7F, -0.2F).left(0.3F, 0.2F, 0.3F, 0F).grip(-0.2F).crouch(0.5F);
        };
    }

    /** Spellblade's chained second cut: the blade comes back across high from the left in a flat backhand. */
    public static Key spellEdgeBack(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(0.05F, 0.7F, 0F).right(-1.6F, 0.9F, 0.4F, -0.5F).left(-0.5F, 0.3F, 0.3F, -0.4F).grip(0.2F).crouch(1F);
            case SIGNAL -> new Key().body(0.08F, 0.8F, 0.05F).right(-1.7F, 1.0F, 0.5F, -0.6F).left(-0.6F, 0.3F, 0.3F, -0.4F).grip(0.25F).crouch(1.2F);
            case STRIKE -> new Key().body(0.1F, -0.6F, 0.05F).right(-1.5F, -1.0F, -0.2F, -0.1F).left(0.2F, 0.2F, 0.3F, 0F).grip(0F).crouch(0.8F);
            default -> new Key().body(0.05F, -0.55F, 0F).right(-1.3F, -0.9F, -0.2F, -0.1F).left(0.2F, 0.2F, 0.3F, 0F).grip(0F).crouch(0.6F);
        };
    }

    /** Dusk Blade: sinks low and wraps the cloak arm across the face before it vanishes. */
    public static Key shadowVanish(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(0.3F, 0.2F, 0.2F).left(-1.6F, -0.9F, -0.2F, -0.8F).right(0.2F, 0F, 0.2F, 0F).crouch(3F).head(0.2F);
            case SIGNAL, STRIKE -> new Key().body(0.4F, 0.3F, 0.3F).left(-1.8F, -1.0F, -0.2F, -1.0F).right(0.3F, 0F, 0.25F, 0F).crouch(4F).head(0.3F);
            default -> new Key().body(0.2F, 0F, 0.1F).crouch(2F);
        };
    }

    /** Dusk Archer: bow arm straight out at the target, string hand drawn to the cheek, released on the strike. */
    public static Key duskShot(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(0F, 0.7F, 0F).left(-1.5F, -0.4F, 0F, 0.2F).right(-1.4F, -0.6F, 0F, -1.6F).head(0F);
            case SIGNAL -> new Key().body(0F, 0.85F, -0.05F).left(-1.55F, -0.5F, 0F, 0.3F).right(-1.5F, 0.2F, 0.3F, -2.1F);
            case STRIKE -> new Key().body(0F, 0.85F, -0.05F).left(-1.55F, -0.5F, 0F, 0.3F).right(-1.3F, 0.7F, 0.8F, -0.4F);
            default -> new Key().body(0F, 0.7F, 0F).left(-1.4F, -0.4F, 0F, 0.2F).right(-1.0F, 0.6F, 0.6F, -0.3F);
        };
    }

    /** Hexweaver: lifts the floating focus to the brow, then pushes it out at the target. */
    public static Key hexBolt(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(-0.05F, -0.3F, -0.1F).left(-2.4F, 0.3F, 0.2F, -0.9F).right(-0.4F, 0.3F, 0.5F, -0.4F).head(-0.1F);
            case SIGNAL -> new Key().body(-0.1F, -0.35F, -0.2F).left(-2.7F, 0.3F, 0.2F, -1.0F).right(-0.5F, 0.4F, 0.6F, -0.5F).head(-0.2F);
            case STRIKE -> new Key().body(0.15F, 0.2F, 0.15F).left(-1.6F, 0F, 0F, 0F).right(0.2F, 0.3F, 0.4F, 0F);
            default -> new Key().body(0.1F, 0.15F, 0.1F).left(-1.4F, 0F, 0F, 0F).right(0.1F, 0.3F, 0.4F, 0F);
        };
    }

    /** Dusk Warden: glaive raised overhead in both hands, back arched, then brought straight down. */
    public static Key shadowSlam(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(0F, 0F, -0.25F).right(-2.6F, 0F, -0.2F, -0.4F).left(-2.5F, 0F, -0.25F, -0.4F).grip(-0.5F).crouch(-0.5F).head(-0.15F);
            case SIGNAL -> new Key().body(-0.05F, 0F, -0.4F).right(-2.9F, 0F, -0.25F, -0.5F).left(-2.8F, 0F, -0.3F, -0.5F).grip(-0.7F).crouch(-1F).head(-0.25F);
            case STRIKE -> new Key().body(0.25F, 0F, 0.4F).right(-0.6F, 0F, -0.2F, 0F).left(-0.5F, 0F, -0.3F, 0F).grip(0.6F).crouch(3F);
            default -> new Key().body(0.3F, 0F, 0.45F).right(-0.4F, 0F, -0.15F, 0F).left(-0.35F, 0F, -0.25F, 0F).grip(0.8F).crouch(3F);
        };
    }

    /** Dusk Warden: winds the glaive far back on the right, then a wide flat sweep round to the left. */
    public static Key wardenCleave(EnemyAttackPhase phase) {
        return switch (phase) {
            case WINDUP -> new Key().body(0.1F, 0.8F, 0F).right(-1.4F, 0.9F, 0.7F, -0.4F).left(-1.0F, 0.4F, 0.1F, -0.6F).grip(-0.3F).crouch(2F);
            case SIGNAL -> new Key().body(0.15F, 1.0F, 0.05F).right(-1.5F, 1.0F, 0.8F, -0.5F).left(-1.1F, 0.5F, 0.1F, -0.7F).grip(-0.4F).crouch(2.5F);
            case STRIKE -> new Key().body(0.15F, -0.9F, 0.1F).right(-1.4F, -0.9F, -0.2F, -0.2F).left(-1.2F, -0.6F, -0.3F, -0.3F).grip(0.1F).crouch(2.5F);
            default -> new Key().body(0.1F, -1.0F, 0.1F).right(-1.2F, -1.0F, -0.2F, -0.1F).left(-1.0F, -0.7F, -0.3F, -0.2F).grip(0.2F).crouch(2F);
        };
    }

    public static Key stagger() {
        return new Key().body(-0.15F, 0F, -0.35F).right(0.2F, 0.3F, 0.6F, 0F).left(0.2F, 0.3F, 0.6F, 0F).crouch(1F).head(-0.3F);
    }

    private static void put(DuskElfModel<?> m, Key k) {
        m.hips.xRot += k.lean;
        m.leftThigh.xRot -= k.lean;
        m.rightThigh.xRot -= k.lean;
        m.torso.yRot += k.torsoY;
        m.chest.xRot += k.chestX;
        m.head.xRot += k.headX - (k.lean + k.chestX) * 0.5F;
        m.head.yRot -= k.torsoY * 0.6F;          // eyes stay on the target while the body twists
        m.hips.y += k.crouch;
        m.leftThigh.xRot -= k.crouch * 0.1F;
        m.rightThigh.xRot -= k.crouch * 0.1F;
        m.leftShin.xRot += k.crouch * 0.18F;
        m.rightShin.xRot += k.crouch * 0.18F;
        m.leftFoot.xRot -= k.crouch * 0.08F;
        m.rightFoot.xRot -= k.crouch * 0.08F;
        m.rightArm.xRot += k.rArmX;
        m.rightArm.yRot += k.rArmY;
        m.rightArm.zRot += k.rArmZ;
        m.rightForearm.xRot += k.rFore;
        m.leftArm.xRot += k.lArmX;
        m.leftArm.yRot -= k.lArmY;
        m.leftArm.zRot -= k.lArmZ;
        m.leftForearm.xRot += k.lFore;
        if (m.weapon != null) m.weapon.xRot += k.weapon;
    }
}
