package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.giant.SkyridgeColossusEntity;
import net.minecraft.util.Mth;

/**
 * Five-phase monumental poses for {@link SkyridgeColossusModel} (DESIGN-DOCUMENT.md §25b).
 * {@code titan_hand_slam} pins the right slab-hand flat on the ground through END_POSE and RECOVER
 * so players can punish the glowing palm weak point.
 */
public final class SkyridgeColossusPoses {
    private SkyridgeColossusPoses() {}

    private static final float EASE = 8.0F;
    private static final float EASE_STRIKE = 3.0F;

    private static final class Key {
        float torsoY, chestX, headX, crouch, rArmX, rArmZ, rFore, lArmX, lArmZ, lFore;

        Key torso(float y, float cx) { this.torsoY = y; this.chestX = cx; return this; }
        Key right(float x, float z, float f) { rArmX = x; rArmZ = z; rFore = f; return this; }
        Key left(float x, float z, float f) { lArmX = x; lArmZ = z; lFore = f; return this; }
        Key crouch(float px) { crouch = px; return this; }
        Key head(float x) { headX = x; return this; }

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
            return k;
        }
    }

    private static final Key REST = new Key();

    public static void apply(SkyridgeColossusModel m, SkyridgeColossusEntity entity, float ageInTicks) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        String id = entity.syncedAttackId();
        float tick = entity.syncedPhaseTick() + (ageInTicks - (int) ageInTicks);

        Key pose = switch (phase) {
            case IDLE -> REST;
            case STAGGER -> Key.lerp(REST, stagger(), ease(tick, 6.0F));
            case RECOVER -> {
                // Keep the slab-hand pinned on the ground during the first half of titan_hand_slam recovery.
                if ("titan_hand_slam".equals(id) && tick < 20.0F) {
                    yield keyFor(id, EnemyAttackPhase.END_POSE);
                }
                float rTick = "titan_hand_slam".equals(id) ? tick - 20.0F : tick;
                yield Key.lerp(keyFor(id, EnemyAttackPhase.END_POSE), REST, ease(rTick, 16.0F));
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

        m.torso.yRot += pose.torsoY;
        m.chest.xRot += pose.chestX;
        m.head.xRot += pose.headX;
        m.hips.y += pose.crouch;
        m.leftThigh.xRot -= pose.crouch * 0.06F;
        m.rightThigh.xRot -= pose.crouch * 0.06F;
        m.leftShin.xRot += pose.crouch * 0.11F;
        m.rightShin.xRot += pose.crouch * 0.11F;
        m.rightArm.xRot += pose.rArmX;
        m.rightArm.zRot += pose.rArmZ;
        m.rightForearm.xRot += pose.rFore;
        m.leftArm.xRot += pose.lArmX;
        m.leftArm.zRot -= pose.lArmZ;
        m.leftForearm.xRot += pose.lFore;
    }

    private static float ease(float tick, float len) {
        float t = Mth.clamp(tick / len, 0F, 1F);
        return t * t * (3F - 2F * t);
    }

    private static Key keyFor(String id, EnemyAttackPhase phase) {
        return switch (id) {
            case "titan_hand_slam" -> handSlam(phase);
            case "ridge_sweep" -> ridgeSweep(phase);
            case "tremor_stomp" -> tremorStomp(phase);
            default -> handSlam(phase);
        };
    }

    private static Key handSlam(EnemyAttackPhase p) {
        return switch (p) {
            case WINDUP -> new Key().torso(0.25F, -0.25F).right(-2.1F, 0.25F, -0.35F).left(0.2F, 0.2F, 0F).crouch(-1.0F);
            case SIGNAL -> new Key().torso(0.35F, -0.35F).right(-2.55F, 0.35F, -0.45F).left(0.25F, 0.3F, 0F).crouch(-2.0F).head(-0.2F);
            case STRIKE -> new Key().torso(-0.15F, 0.68F).right(-0.85F, -0.15F, 0.35F).left(0.3F, 0.25F, 0F).crouch(5.5F).head(0.25F);
            default -> new Key().torso(-0.15F, 0.72F).right(-0.82F, -0.15F, 0.38F).left(0.25F, 0.25F, 0F).crouch(6.0F).head(0.3F);
        };
    }

    private static Key ridgeSweep(EnemyAttackPhase p) {
        return switch (p) {
            case WINDUP -> new Key().torso(0.65F, 0.2F).left(-0.45F, 0.65F, -0.2F).right(0.2F, 0.25F, 0F).crouch(2.0F);
            case SIGNAL -> new Key().torso(0.85F, 0.28F).left(-0.55F, 0.85F, -0.25F).right(0.25F, 0.3F, 0F).crouch(3.0F);
            case STRIKE -> new Key().torso(-0.85F, 0.32F).left(-0.65F, -0.5F, 0.15F).right(-0.2F, 0.2F, 0F).crouch(3.2F);
            default -> new Key().torso(-0.95F, 0.28F).left(-0.55F, -0.45F, 0.1F).right(-0.15F, 0.15F, 0F).crouch(2.5F);
        };
    }

    private static Key tremorStomp(EnemyAttackPhase p) {
        return switch (p) {
            case WINDUP -> new Key().torso(0F, -0.2F).right(-0.55F, 0.4F, -0.25F).left(-0.55F, 0.4F, -0.25F).crouch(-1.5F);
            case SIGNAL -> new Key().torso(0F, -0.32F).right(-0.85F, 0.6F, -0.35F).left(-0.85F, 0.6F, -0.35F).crouch(-3.0F).head(-0.2F);
            case STRIKE -> new Key().torso(0F, 0.38F).right(0.2F, 0.2F, 0F).left(0.2F, 0.2F, 0F).crouch(4.8F);
            default -> new Key().torso(0F, 0.28F).right(0.15F, 0.15F, 0F).left(0.15F, 0.15F, 0F).crouch(3.5F);
        };
    }

    private static Key stagger() {
        return new Key().torso(0F, 0.65F).right(0.25F, 0.5F, -0.15F).left(0.25F, 0.5F, -0.15F).crouch(8.5F).head(0.45F);
    }
}
