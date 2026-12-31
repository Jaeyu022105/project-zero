package com.projectzero.client.anim.npc;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.npc.anim.NpcAnimId;
import com.projectzero.npc.anim.NpcAnimRules;
import com.projectzero.npc.anim.NpcTemperament;
import com.projectzero.npc.moments.NpcMomentDefinition;
import com.projectzero.npc.moments.NpcMomentRegistry;
import net.minecraft.util.Mth;

import java.util.List;

/**
 * Keyframed pose library for Project Zero NPCs (same eased-keyframe design as {@code PlayerPoses}),
 * covering all idle variants, talk gestures by mood, job work loops, tavern social poses, sleep/wake,
 * greets, world reactions, Hanging Mist Sect forms/sparring (migrated from {@code SectMemberPoses}),
 * combat moves, and data-driven JSON Life Moments with per-NPC variation &amp; temperament modulation.
 *
 * <p>TODO(claude-art): polish keyframe timing, cloth/robe sway, and expressive silhouettes via
 * {@code /pz npc anim} and {@code /pz npc moment} review commands.
 */
public final class NpcPoses {
    private NpcPoses() {}

    public record Key(float t, NpcPose pose) {}

    private static Key k(float t,
                         float hx, float hy, float hz,
                         float bx, float by, float bz,
                         float rax, float ray, float raz,
                         float lax, float lay, float laz,
                         float rlx, float rly, float rlz,
                         float llx, float lly, float llz,
                         float re, float le, float rk, float lk,
                         float dropPx) {
        return new Key(t, new NpcPose(hx, hy, hz, bx, by, bz, rax, ray, raz, lax, lay, laz,
                rlx, rly, rlz, llx, lly, llz, re, le, rk, lk, dropPx, 0F, 0F));
    }

    private static Key k(float t,
                         float hx, float hy, float bx, float by,
                         float rax, float ray, float raz,
                         float lax, float lay, float laz,
                         float rlx, float llx,
                         float re, float le, float rk, float lk,
                         float dropPx) {
        return k(t, hx, hy, 0F, bx, by, 0F, rax, ray, raz, lax, lay, laz,
                rlx, 0F, 0F, llx, 0F, 0F, re, le, rk, lk, dropPx);
    }

    // ---- Idle variants ----
    private static final Key[] IDLE_ARMS_CROSSED = {
            k(0.0F, 0.03F, 0F, 0.02F, 0F, -0.78F, -0.68F, -0.18F, -0.76F, 0.68F, 0.18F, 0.04F, -0.04F, 1.08F, 1.06F, 0.05F, 0.04F, 0F),
            k(0.5F, -0.02F, 0.08F, 0.04F, 0.04F, -0.80F, -0.70F, -0.18F, -0.78F, 0.70F, 0.18F, 0.05F, -0.05F, 1.12F, 1.08F, 0.06F, 0.04F, 0.2F),
            k(1.0F, 0.03F, 0F, 0.02F, 0F, -0.78F, -0.68F, -0.18F, -0.76F, 0.68F, 0.18F, 0.04F, -0.04F, 1.08F, 1.06F, 0.05F, 0.04F, 0F)
    };
    private static final Key[] IDLE_HANDS_BEHIND_BACK = {
            k(0.0F, -0.04F, 0F, -0.03F, 0F, 0.42F, 0.55F, -0.22F, 0.42F, -0.55F, 0.22F, 0F, 0F, 0.65F, 0.65F, 0.02F, 0.02F, 0F),
            k(0.5F, -0.06F, -0.10F, -0.05F, -0.03F, 0.46F, 0.58F, -0.22F, 0.46F, -0.58F, 0.22F, 0.04F, -0.03F, 0.70F, 0.70F, 0.03F, 0.03F, 0F),
            k(1.0F, -0.04F, 0F, -0.03F, 0F, 0.42F, 0.55F, -0.22F, 0.42F, -0.55F, 0.22F, 0F, 0F, 0.65F, 0.65F, 0.02F, 0.02F, 0F)
    };
    private static final Key[] IDLE_LEAN_WALL = {
            k(0.0F, 0.05F, 0.08F, -0.12F, 0.06F, -0.70F, -0.62F, -0.15F, -0.72F, 0.62F, 0.15F, -0.18F, 0.22F, 0.98F, 0.95F, 0.05F, 0.55F, 0.6F),
            k(0.5F, 0.08F, -0.06F, -0.14F, 0.04F, -0.72F, -0.64F, -0.15F, -0.74F, 0.64F, 0.15F, -0.16F, 0.24F, 1.02F, 0.98F, 0.06F, 0.58F, 0.7F),
            k(1.0F, 0.05F, 0.08F, -0.12F, 0.06F, -0.70F, -0.62F, -0.15F, -0.72F, 0.62F, 0.15F, -0.18F, 0.22F, 0.98F, 0.95F, 0.05F, 0.55F, 0.6F)
    };
    private static final Key[] IDLE_STRETCH = {
            k(0.0F, 0F, 0F, 0F, 0F, -0.3F, 0F, 0.1F, -0.3F, 0F, -0.1F, 0F, 0F, 0.3F, 0.3F, 0.05F, 0.05F, 0F),
            k(0.32F, -0.35F, 0F, -0.16F, 0F, -2.95F, 0F, 0.32F, -2.95F, 0F, -0.32F, -0.05F, 0.05F, 0.18F, 0.18F, 0.02F, 0.02F, -0.4F),
            k(0.62F, -0.22F, 0.28F, -0.08F, 0.25F, -2.65F, 0.1F, 0.45F, -2.55F, -0.1F, -0.45F, 0F, 0F, 0.30F, 0.30F, 0.05F, 0.05F, -0.2F),
            k(0.84F, 0.08F, -0.24F, 0.04F, -0.18F, -1.1F, 0F, 0.25F, -1.1F, 0F, -0.25F, 0F, 0F, 0.45F, 0.45F, 0.08F, 0.08F, 0.2F),
            k(1.0F, 0F, 0F, 0F, 0F, 0F, 0F, 0.05F, 0F, 0F, -0.05F, 0F, 0F, 0.15F, 0.15F, 0F, 0F, 0F)
    };

    // ---- Talk gestures ----
    private static final Key[] TALK_OPEN_HAND = {
            k(0.0F, 0F, 0F, 0.02F, 0F, -0.55F, -0.1F, 0.12F, -0.35F, 0.1F, -0.1F, 0F, 0F, 0.72F, 0.55F, 0F, 0F, 0F),
            k(0.35F, -0.05F, 0.08F, 0.04F, 0.08F, -1.05F, 0.22F, 0.38F, -0.68F, -0.12F, -0.22F, 0F, 0F, 0.45F, 0.58F, 0F, 0F, 0F),
            k(0.70F, 0.04F, -0.06F, 0.02F, -0.05F, -0.82F, -0.08F, 0.20F, -0.85F, 0.18F, -0.30F, 0F, 0F, 0.62F, 0.48F, 0F, 0F, 0F),
            k(1.0F, 0F, 0F, 0F, 0F, -0.40F, 0F, 0.08F, -0.30F, 0F, -0.08F, 0F, 0F, 0.45F, 0.40F, 0F, 0F, 0F)
    };
    private static final Key[] TALK_POINT = {
            k(0.0F, 0F, 0F, 0.04F, 0.06F, -0.75F, 0F, 0.08F, -0.25F, 0F, -0.12F, 0F, 0F, 0.85F, 0.45F, 0F, 0F, 0F),
            k(0.30F, -0.04F, 0F, 0.08F, -0.10F, -1.48F, -0.08F, 0.06F, -0.35F, 0.12F, -0.15F, 0.05F, -0.05F, 0.14F, 0.55F, 0.04F, 0.04F, 0F),
            k(0.72F, -0.02F, 0.04F, 0.06F, -0.08F, -1.35F, -0.05F, 0.08F, -0.32F, 0.10F, -0.12F, 0.05F, -0.05F, 0.20F, 0.50F, 0.04F, 0.04F, 0F),
            k(1.0F, 0F, 0F, 0F, 0F, -0.45F, 0F, 0.06F, -0.20F, 0F, -0.06F, 0F, 0F, 0.45F, 0.35F, 0F, 0F, 0F)
    };
    private static final Key[] TALK_SHRUG = {
            k(0.0F, 0F, 0F, 0F, 0F, -0.45F, 0F, 0.18F, -0.45F, 0F, -0.18F, 0F, 0F, 0.70F, 0.70F, 0F, 0F, 0F),
            k(0.32F, 0.06F, 0.10F, 0.04F, 0F, -0.82F, 0.28F, 0.65F, -0.82F, -0.28F, -0.65F, 0F, 0F, 0.92F, 0.92F, 0.05F, 0.05F, -0.5F),
            k(0.72F, 0.08F, 0.12F, 0.04F, 0F, -0.78F, 0.25F, 0.60F, -0.78F, -0.25F, -0.60F, 0F, 0F, 0.88F, 0.88F, 0.04F, 0.04F, -0.3F),
            k(1.0F, 0F, 0F, 0F, 0F, -0.25F, 0F, 0.10F, -0.25F, 0F, -0.10F, 0F, 0F, 0.35F, 0.35F, 0F, 0F, 0F)
    };
    private static final Key[] TALK_NOD = {
            k(0.0F, -0.05F, 0F, 0F, 0F, -0.35F, 0F, 0.08F, -0.35F, 0F, -0.08F, 0F, 0F, 0.55F, 0.55F, 0F, 0F, 0F),
            k(0.28F, 0.30F, 0F, 0.06F, 0F, -0.45F, -0.1F, 0.10F, -0.40F, 0.1F, -0.10F, 0F, 0F, 0.65F, 0.60F, 0F, 0F, 0.2F),
            k(0.56F, -0.04F, 0F, 0.01F, 0F, -0.35F, 0F, 0.08F, -0.35F, 0F, -0.08F, 0F, 0F, 0.55F, 0.55F, 0F, 0F, 0F),
            k(0.80F, 0.24F, 0F, 0.04F, 0F, -0.42F, -0.08F, 0.08F, -0.38F, 0.08F, -0.08F, 0F, 0F, 0.60F, 0.55F, 0F, 0F, 0.1F),
            k(1.0F, 0F, 0F, 0F, 0F, -0.25F, 0F, 0.06F, -0.25F, 0F, -0.06F, 0F, 0F, 0.35F, 0.35F, 0F, 0F, 0F)
    };
    private static final Key[] TALK_HEAD_SHAKE = {
            k(0.0F, 0.04F, 0F, 0F, 0F, -0.45F, -0.15F, 0.10F, -0.45F, 0.15F, -0.10F, 0F, 0F, 0.65F, 0.65F, 0F, 0F, 0F),
            k(0.25F, 0.06F, 0.36F, 0.02F, -0.05F, -0.58F, -0.10F, 0.18F, -0.48F, 0.12F, -0.12F, 0F, 0F, 0.72F, 0.65F, 0F, 0F, 0F),
            k(0.55F, 0.06F, -0.36F, 0.02F, 0.05F, -0.58F, 0.12F, 0.22F, -0.48F, -0.10F, -0.14F, 0F, 0F, 0.68F, 0.65F, 0F, 0F, 0F),
            k(0.82F, 0.04F, 0.22F, 0.01F, -0.03F, -0.48F, 0F, 0.14F, -0.42F, 0F, -0.10F, 0F, 0F, 0.60F, 0.55F, 0F, 0F, 0F),
            k(1.0F, 0F, 0F, 0F, 0F, -0.25F, 0F, 0.06F, -0.25F, 0F, -0.06F, 0F, 0F, 0.35F, 0.35F, 0F, 0F, 0F)
    };
    private static final Key[] TALK_HAPPY = {
            k(0.0F, -0.06F, 0F, -0.03F, 0F, -0.75F, 0.1F, 0.22F, -0.75F, -0.1F, -0.22F, 0F, 0F, 0.65F, 0.65F, 0F, 0F, -0.2F),
            k(0.35F, -0.14F, 0.12F, -0.06F, 0.08F, -1.35F, 0.28F, 0.48F, -1.25F, -0.22F, -0.42F, 0F, 0F, 0.42F, 0.48F, 0F, 0F, -0.5F),
            k(0.70F, -0.06F, -0.10F, -0.03F, -0.06F, -1.05F, 0.18F, 0.36F, -1.10F, -0.18F, -0.36F, 0F, 0F, 0.55F, 0.55F, 0F, 0F, -0.2F),
            k(1.0F, 0F, 0F, 0F, 0F, -0.35F, 0F, 0.10F, -0.35F, 0F, -0.10F, 0F, 0F, 0.35F, 0.35F, 0F, 0F, 0F)
    };
    private static final Key[] TALK_WORRIED = {
            k(0.0F, 0.14F, 0F, 0.08F, 0F, -0.82F, -0.38F, -0.06F, -0.78F, 0.38F, 0.06F, 0F, 0F, 1.05F, 1.02F, 0.08F, 0.08F, 0.4F),
            k(0.42F, 0.18F, 0.16F, 0.10F, 0.05F, -0.96F, -0.45F, -0.04F, -0.88F, 0.42F, 0.05F, 0F, 0F, 1.15F, 1.10F, 0.10F, 0.10F, 0.5F),
            k(0.75F, 0.16F, -0.14F, 0.09F, -0.05F, -0.88F, -0.40F, -0.06F, -0.82F, 0.40F, 0.06F, 0F, 0F, 1.08F, 1.05F, 0.08F, 0.08F, 0.4F),
            k(1.0F, 0.08F, 0F, 0.04F, 0F, -0.55F, -0.20F, 0F, -0.55F, 0.20F, 0F, 0F, 0F, 0.72F, 0.72F, 0.04F, 0.04F, 0.1F)
    };
    private static final Key[] TALK_ANGRY = {
            k(0.0F, 0.08F, 0F, 0.10F, 0.12F, -1.15F, 0.15F, 0.22F, -0.65F, 0.15F, -0.25F, 0.10F, -0.12F, 0.85F, 0.75F, 0.12F, 0.12F, 0.3F),
            k(0.32F, 0.12F, -0.06F, 0.16F, -0.18F, -1.68F, -0.18F, 0.18F, -0.85F, 0.10F, -0.32F, 0.16F, -0.16F, 0.28F, 0.88F, 0.16F, 0.16F, 0.5F),
            k(0.66F, 0.10F, 0.08F, 0.14F, 0.12F, -1.05F, 0.12F, 0.28F, -1.35F, -0.10F, -0.22F, 0.12F, -0.12F, 0.78F, 0.38F, 0.14F, 0.14F, 0.4F),
            k(1.0F, 0.04F, 0F, 0.06F, 0F, -0.55F, 0F, 0.12F, -0.55F, 0F, -0.12F, 0.04F, -0.04F, 0.55F, 0.55F, 0.05F, 0.05F, 0F)
    };

    // ---- Work loops ----
    private static final Key[] WORK_FARMER_HOE = {
            k(0.0F, 0.28F, 0F, 0.28F, 0.22F, -1.45F, -0.15F, 0.10F, -1.15F, 0.45F, -0.05F, 0.18F, -0.22F, 0.40F, 0.65F, 0.28F, 0.24F, 1.2F),
            k(0.45F, 0.38F, 0F, 0.42F, -0.18F, -0.78F, -0.28F, 0.05F, -0.68F, 0.52F, -0.05F, 0.25F, -0.18F, 0.85F, 0.92F, 0.42F, 0.35F, 2.0F),
            k(1.0F, 0.28F, 0F, 0.28F, 0.22F, -1.45F, -0.15F, 0.10F, -1.15F, 0.45F, -0.05F, 0.18F, -0.22F, 0.40F, 0.65F, 0.28F, 0.24F, 1.2F)
    };
    private static final Key[] WORK_FARMER_KNEEL = {
            k(0.0F, 0.42F, 0F, 0.38F, 0F, -0.95F, -0.18F, 0.08F, -0.88F, 0.18F, -0.08F, -0.95F, 0.45F, 0.65F, 0.68F, 1.35F, 1.25F, 5.2F),
            k(0.5F, 0.48F, 0.12F, 0.44F, 0.08F, -1.12F, -0.12F, 0.12F, -0.98F, 0.12F, -0.12F, -0.95F, 0.45F, 0.42F, 0.55F, 1.35F, 1.25F, 5.5F),
            k(1.0F, 0.42F, 0F, 0.38F, 0F, -0.95F, -0.18F, 0.08F, -0.88F, 0.18F, -0.08F, -0.95F, 0.45F, 0.65F, 0.68F, 1.35F, 1.25F, 5.2F)
    };
    private static final Key[] WORK_WELL_HAUL = {
            k(0.0F, 0.20F, 0F, 0.24F, 0.10F, -1.45F, -0.20F, 0.05F, -0.85F, 0.20F, -0.05F, -0.12F, 0.14F, 0.35F, 0.85F, 0.25F, 0.25F, 1.0F),
            k(0.5F, 0.12F, 0F, -0.06F, -0.10F, -0.72F, -0.22F, 0.08F, -1.48F, 0.22F, -0.08F, 0.12F, -0.12F, 0.95F, 0.32F, 0.18F, 0.18F, 0.4F),
            k(1.0F, 0.20F, 0F, 0.24F, 0.10F, -1.45F, -0.20F, 0.05F, -0.85F, 0.20F, -0.05F, -0.12F, 0.14F, 0.35F, 0.85F, 0.25F, 0.25F, 1.0F)
    };
    private static final Key[] WORK_CARTER_CRATE = {
            k(0.0F, 0.28F, 0F, 0.36F, 0F, -1.15F, -0.25F, 0.12F, -1.15F, 0.25F, -0.12F, -0.25F, -0.25F, 0.45F, 0.45F, 0.62F, 0.62F, 2.2F),
            k(0.45F, -0.04F, 0F, -0.08F, 0.14F, -1.05F, -0.22F, 0.14F, -1.05F, 0.22F, -0.14F, 0.05F, -0.05F, 0.95F, 0.95F, 0.10F, 0.10F, 0.2F),
            k(0.80F, 0.05F, -0.12F, 0.10F, -0.12F, -1.20F, -0.20F, 0.10F, -1.20F, 0.20F, -0.10F, 0.05F, -0.05F, 0.72F, 0.72F, 0.15F, 0.15F, 0.5F),
            k(1.0F, 0.28F, 0F, 0.36F, 0F, -1.15F, -0.25F, 0.12F, -1.15F, 0.25F, -0.12F, -0.25F, -0.25F, 0.45F, 0.45F, 0.62F, 0.62F, 2.2F)
    };
    private static final Key[] WORK_SMITH_HAMMER = {
            k(0.0F, 0.18F, 0F, 0.12F, 0.25F, -2.45F, 0.18F, 0.22F, -0.88F, 0.25F, -0.10F, 0.18F, -0.18F, 0.75F, 0.82F, 0.22F, 0.22F, 0.8F),
            k(0.32F, 0.28F, 0F, 0.30F, -0.22F, -0.78F, -0.18F, 0.05F, -0.92F, 0.28F, -0.08F, 0.22F, -0.22F, 0.22F, 0.88F, 0.32F, 0.32F, 1.5F),
            k(0.55F, 0.24F, 0F, 0.22F, -0.10F, -1.10F, -0.10F, 0.08F, -0.90F, 0.25F, -0.08F, 0.18F, -0.18F, 0.55F, 0.85F, 0.25F, 0.25F, 1.0F),
            k(1.0F, 0.18F, 0F, 0.12F, 0.25F, -2.45F, 0.18F, 0.22F, -0.88F, 0.25F, -0.10F, 0.18F, -0.18F, 0.75F, 0.82F, 0.22F, 0.22F, 0.8F)
    };
    // Quench: dips the hot blade into the trough, then lifts it to the light to check the edge.
    private static final Key[] WORK_SMITH_QUENCH = {
            k(0.0F, 0.35F, 0F, 0.30F, 0F, -0.75F, -0.10F, 0.05F, -0.85F, 0.25F, -0.05F, 0.10F, -0.10F, 0.20F, 0.50F, 0.25F, 0.25F, 1.2F),
            k(0.40F, 0.48F, 0F, 0.42F, 0F, -0.55F, -0.10F, 0.05F, -0.70F, 0.25F, -0.05F, 0.10F, -0.10F, 0.10F, 0.40F, 0.36F, 0.36F, 1.9F),
            k(0.75F, -0.05F, 0.18F, 0.06F, 0.12F, -1.40F, -0.22F, 0.10F, -0.90F, 0.25F, -0.05F, 0.05F, -0.05F, 0.65F, 0.60F, 0.10F, 0.10F, 0.3F),
            k(1.0F, 0.35F, 0F, 0.30F, 0F, -0.75F, -0.10F, 0.05F, -0.85F, 0.25F, -0.05F, 0.10F, -0.10F, 0.20F, 0.50F, 0.25F, 0.25F, 1.2F)
    };
    // Knead: heels of both hands push the dough away, roll it back, the body rocking with each push.
    private static final Key[] WORK_BAKER_KNEAD = {
            k(0.0F, 0.35F, 0F, 0.20F, 0F, -0.98F, -0.28F, 0.05F, -0.98F, 0.28F, -0.05F, 0F, 0F, 0.95F, 0.95F, 0.08F, 0.08F, 0.3F),
            k(0.5F, 0.42F, 0F, 0.40F, 0F, -0.70F, -0.15F, 0.05F, -0.70F, 0.15F, -0.05F, 0.05F, -0.05F, 0.25F, 0.25F, 0.20F, 0.20F, 0.9F),
            k(1.0F, 0.35F, 0F, 0.20F, 0F, -0.98F, -0.28F, 0.05F, -0.98F, 0.28F, -0.05F, 0F, 0F, 0.95F, 0.95F, 0.08F, 0.08F, 0.3F)
    };
    // Saw: the off hand pins the plank, the saw arm drives long strokes, shoulders turning into the push.
    private static final Key[] WORK_CARPENTER_SAW = {
            k(0.0F, 0.42F, -0.12F, 0.30F, 0.18F, -0.55F, 0.10F, 0.05F, -0.85F, 0.35F, -0.10F, 0.25F, -0.20F, 1.25F, 0.40F, 0.25F, 0.20F, 1.0F),
            k(0.5F, 0.42F, -0.12F, 0.38F, 0.02F, -1.08F, 0.05F, 0.05F, -0.85F, 0.35F, -0.10F, 0.25F, -0.20F, 0.15F, 0.40F, 0.32F, 0.22F, 1.3F),
            k(1.0F, 0.42F, -0.12F, 0.30F, 0.18F, -0.55F, 0.10F, 0.05F, -0.85F, 0.35F, -0.10F, 0.25F, -0.20F, 1.25F, 0.40F, 0.25F, 0.20F, 1.0F)
    };
    // Scrape: both fists on a two-handled blade, drawn down the stretched hide in long strokes.
    private static final Key[] WORK_TANNER_SCRAPE = {
            k(0.0F, 0.30F, 0F, 0.18F, 0F, -1.30F, -0.30F, 0.05F, -1.30F, 0.30F, -0.05F, 0.15F, -0.15F, 0.70F, 0.70F, 0.15F, 0.15F, 0.4F),
            k(0.6F, 0.45F, 0F, 0.45F, 0F, -0.55F, -0.25F, 0.05F, -0.55F, 0.25F, -0.05F, 0.15F, -0.15F, 0.15F, 0.15F, 0.40F, 0.40F, 1.8F),
            k(1.0F, 0.30F, 0F, 0.18F, 0F, -1.30F, -0.30F, 0.05F, -1.30F, 0.30F, -0.05F, 0.15F, -0.15F, 0.70F, 0.70F, 0.15F, 0.15F, 0.4F)
    };
    // Brush: long strokes down a horse's flank, the free hand resting on its back.
    private static final Key[] WORK_STABLE_BRUSH = {
            k(0.0F, 0.10F, 0.25F, 0.05F, 0.20F, -1.55F, 0.35F, 0.10F, -1.35F, -0.15F, -0.05F, 0F, 0F, 0.55F, 0.35F, 0.05F, 0.05F, 0F),
            k(0.45F, 0.18F, 0.25F, 0.12F, 0.10F, -1.00F, 0.05F, 0.10F, -1.35F, -0.15F, -0.05F, 0F, 0F, 0.30F, 0.35F, 0.10F, 0.10F, 0.4F),
            k(0.75F, 0.14F, 0.25F, 0.08F, 0.25F, -1.30F, 0.45F, 0.10F, -1.35F, -0.15F, -0.05F, 0F, 0F, 0.75F, 0.35F, 0.06F, 0.06F, 0.1F),
            k(1.0F, 0.10F, 0.25F, 0.05F, 0.20F, -1.55F, 0.35F, 0.10F, -1.35F, -0.15F, -0.05F, 0F, 0F, 0.55F, 0.35F, 0.05F, 0.05F, 0F)
    };
    // Prayer: palms together at the chest, head bowed, a slow breath and sway.
    private static final Key[] WORK_PRIEST_PRAY = {
            k(0.0F, 0.38F, 0F, 0.06F, 0F, -1.05F, -0.58F, 0F, -1.05F, 0.58F, 0F, 0F, 0F, 1.35F, 1.35F, 0.02F, 0.02F, 0F),
            k(0.5F, 0.46F, 0.04F, 0.10F, 0.03F, -1.10F, -0.58F, 0F, -1.10F, 0.58F, 0F, 0F, 0F, 1.40F, 1.40F, 0.04F, 0.04F, 0.2F),
            k(1.0F, 0.38F, 0F, 0.06F, 0F, -1.05F, -0.58F, 0F, -1.05F, 0.58F, 0F, 0F, 0F, 1.35F, 1.35F, 0.02F, 0.02F, 0F)
    };
    private static final Key[] WORK_SHOPKEEP_ARRANGE = {
            k(0.0F, 0.15F, -0.15F, 0.10F, -0.18F, -1.05F, 0.12F, 0.10F, -0.82F, 0.28F, -0.08F, 0F, 0F, 0.62F, 0.72F, 0.06F, 0.06F, 0.2F),
            k(0.5F, 0.12F, 0.18F, 0.08F, 0.20F, -0.88F, -0.25F, 0.08F, -1.12F, -0.10F, -0.12F, 0F, 0F, 0.75F, 0.55F, 0.06F, 0.06F, 0.2F),
            k(1.0F, 0.15F, -0.15F, 0.10F, -0.18F, -1.05F, 0.12F, 0.10F, -0.82F, 0.28F, -0.08F, 0F, 0F, 0.62F, 0.72F, 0.06F, 0.06F, 0.2F)
    };
    private static final Key[] WORK_RECEPTION_WRITE = {
            k(0.0F, 0.34F, 0F, 0.12F, 0F, -0.92F, -0.30F, 0.05F, -0.82F, 0.32F, -0.05F, 0F, 0F, 0.92F, 0.88F, 0F, 0F, 0.2F),
            k(0.35F, 0.36F, -0.06F, 0.14F, 0.03F, -0.86F, -0.18F, 0.08F, -0.82F, 0.32F, -0.05F, 0F, 0F, 0.82F, 0.88F, 0F, 0F, 0.2F),
            k(0.70F, 0.34F, 0.06F, 0.13F, -0.02F, -0.95F, -0.34F, 0.04F, -0.82F, 0.32F, -0.05F, 0F, 0F, 0.96F, 0.88F, 0F, 0F, 0.2F),
            k(1.0F, 0.34F, 0F, 0.12F, 0F, -0.92F, -0.30F, 0.05F, -0.82F, 0.32F, -0.05F, 0F, 0F, 0.92F, 0.88F, 0F, 0F, 0.2F)
    };
    private static final Key[] WORK_RECEPTION_STAMP = {
            k(0.0F, 0.22F, 0F, 0.06F, 0.10F, -1.65F, -0.15F, 0.12F, -0.85F, 0.30F, -0.05F, 0F, 0F, 0.72F, 0.88F, 0F, 0F, 0F),
            k(0.34F, 0.36F, 0F, 0.22F, -0.08F, -0.82F, -0.28F, 0.05F, -0.85F, 0.30F, -0.05F, 0F, 0F, 0.95F, 0.88F, 0.12F, 0.12F, 0.8F),
            k(0.70F, 0.32F, 0F, 0.16F, -0.05F, -0.88F, -0.26F, 0.05F, -0.85F, 0.30F, -0.05F, 0F, 0F, 0.92F, 0.88F, 0.08F, 0.08F, 0.4F),
            k(1.0F, 0.15F, 0F, 0.04F, 0F, -0.60F, -0.15F, 0.05F, -0.60F, 0.15F, -0.05F, 0F, 0F, 0.65F, 0.65F, 0F, 0F, 0F)
    };
    private static final Key[] WORK_APPRAISER_WEIGH = {
            k(0.0F, 0.22F, -0.08F, 0.06F, 0.05F, -1.02F, -0.25F, 0.10F, -0.95F, 0.28F, -0.08F, 0F, 0F, 0.92F, 0.88F, 0F, 0F, 0F),
            k(0.35F, 0.18F, 0.10F, 0.04F, -0.06F, -1.22F, -0.18F, 0.16F, -0.78F, 0.24F, -0.10F, 0F, 0F, 0.78F, 0.96F, 0F, 0F, 0F),
            k(0.70F, 0.24F, -0.10F, 0.07F, 0.06F, -0.82F, -0.28F, 0.08F, -1.18F, 0.20F, -0.14F, 0F, 0F, 0.98F, 0.78F, 0F, 0F, 0F),
            k(1.0F, 0.22F, -0.08F, 0.06F, 0.05F, -1.02F, -0.25F, 0.10F, -0.95F, 0.28F, -0.08F, 0F, 0F, 0.92F, 0.88F, 0F, 0F, 0F)
    };
    private static final Key[] WORK_TAVERN_WIPE = {
            k(0.0F, 0.22F, 0F, 0.16F, 0.14F, -0.95F, -0.45F, 0.08F, -0.72F, 0.22F, -0.10F, 0F, 0F, 0.72F, 0.82F, 0.08F, 0.08F, 0.3F),
            k(0.5F, 0.24F, 0.10F, 0.18F, -0.14F, -1.05F, 0.32F, 0.24F, -0.72F, 0.22F, -0.10F, 0F, 0F, 0.45F, 0.82F, 0.08F, 0.08F, 0.4F),
            k(1.0F, 0.22F, 0F, 0.16F, 0.14F, -0.95F, -0.45F, 0.08F, -0.72F, 0.22F, -0.10F, 0F, 0F, 0.72F, 0.82F, 0.08F, 0.08F, 0.3F)
    };
    private static final Key[] WORK_TAVERN_POUR = {
            k(0.0F, 0.14F, 0F, 0.08F, 0.10F, -1.35F, -0.20F, 0.32F, -0.82F, 0.32F, -0.08F, 0F, 0F, 0.85F, 0.88F, 0F, 0F, 0F),
            k(0.42F, 0.24F, -0.06F, 0.12F, -0.06F, -1.52F, -0.42F, 0.58F, -0.88F, 0.36F, -0.05F, 0F, 0F, 0.62F, 0.92F, 0.05F, 0.05F, 0.2F),
            k(0.80F, 0.18F, 0F, 0.10F, -0.04F, -1.15F, -0.25F, 0.18F, -0.92F, 0.25F, -0.05F, 0F, 0F, 0.72F, 0.78F, 0F, 0F, 0F),
            k(1.0F, 0.10F, 0F, 0.04F, 0F, -0.70F, -0.15F, 0.10F, -0.65F, 0.15F, -0.08F, 0F, 0F, 0.65F, 0.65F, 0F, 0F, 0F)
    };

    // ---- Social & Tavern ----
    private static final Key[] SIT_BENCH = {
            k(0.0F, 0.02F, 0F, 0.04F, 0F, -0.48F, -0.12F, 0.10F, -0.48F, 0.12F, -0.10F, -1.42F, -1.42F, 0.75F, 0.75F, 1.38F, 1.38F, 6.2F),
            k(0.5F, -0.02F, 0.10F, 0.06F, 0.04F, -0.52F, -0.14F, 0.12F, -0.46F, 0.14F, -0.10F, -1.40F, -1.44F, 0.78F, 0.72F, 1.36F, 1.40F, 6.3F),
            k(1.0F, 0.02F, 0F, 0.04F, 0F, -0.48F, -0.12F, 0.10F, -0.48F, 0.12F, -0.10F, -1.42F, -1.42F, 0.75F, 0.75F, 1.38F, 1.38F, 6.2F)
    };
    private static final Key[] EAT_DRINK = {
            k(0.0F, 0.04F, 0F, 0.06F, 0F, -0.58F, -0.18F, 0.08F, -0.45F, 0.15F, -0.08F, -1.40F, -1.40F, 0.85F, 0.72F, 1.38F, 1.38F, 6.0F),
            k(0.36F, -0.22F, 0F, -0.04F, 0F, -1.32F, -0.32F, 0.08F, -0.48F, 0.18F, -0.08F, -1.40F, -1.40F, 1.25F, 0.72F, 1.38F, 1.38F, 5.9F),
            k(0.68F, -0.18F, 0F, -0.02F, 0F, -1.25F, -0.30F, 0.08F, -0.48F, 0.18F, -0.08F, -1.40F, -1.40F, 1.22F, 0.72F, 1.38F, 1.38F, 5.9F),
            k(1.0F, 0.04F, 0F, 0.06F, 0F, -0.58F, -0.18F, 0.08F, -0.45F, 0.15F, -0.08F, -1.40F, -1.40F, 0.85F, 0.72F, 1.38F, 1.38F, 6.0F)
    };
    private static final Key[] TOAST = {
            k(0.0F, -0.04F, 0F, 0F, 0F, -0.90F, -0.15F, 0.12F, -0.35F, 0.12F, -0.10F, 0F, 0F, 0.85F, 0.55F, 0F, 0F, 0F),
            k(0.38F, -0.16F, 0.08F, -0.06F, -0.12F, -1.85F, -0.25F, 0.18F, -0.42F, 0.15F, -0.12F, 0F, 0F, 0.35F, 0.62F, 0F, 0F, -0.3F),
            k(0.68F, -0.18F, 0.06F, -0.05F, -0.10F, -1.78F, -0.22F, 0.16F, -0.42F, 0.15F, -0.12F, 0F, 0F, 0.42F, 0.62F, 0F, 0F, -0.2F),
            k(1.0F, 0F, 0F, 0F, 0F, -0.65F, -0.10F, 0.08F, -0.30F, 0.10F, -0.08F, 0F, 0F, 0.65F, 0.45F, 0F, 0F, 0F)
    };
    private static final Key[] LAUGH = {
            k(0.0F, -0.18F, 0F, -0.10F, 0F, -0.65F, -0.25F, 0.25F, -0.65F, 0.25F, -0.25F, 0F, 0F, 0.85F, 0.85F, 0.08F, 0.08F, 0F),
            k(0.25F, -0.32F, 0.12F, -0.18F, 0.06F, -0.82F, -0.32F, 0.35F, -0.78F, 0.32F, -0.35F, 0F, 0F, 1.05F, 1.02F, 0.12F, 0.12F, -0.4F),
            k(0.50F, -0.14F, -0.10F, -0.06F, -0.06F, -0.62F, -0.22F, 0.22F, -0.62F, 0.22F, -0.22F, 0F, 0F, 0.82F, 0.82F, 0.06F, 0.06F, 0.2F),
            k(0.75F, -0.28F, 0.08F, -0.15F, 0.05F, -0.78F, -0.30F, 0.30F, -0.74F, 0.30F, -0.30F, 0F, 0F, 0.98F, 0.95F, 0.10F, 0.10F, -0.3F),
            k(1.0F, 0F, 0F, 0F, 0F, -0.30F, 0F, 0.08F, -0.30F, 0F, -0.08F, 0F, 0F, 0.45F, 0.45F, 0F, 0F, 0F)
    };

    // ---- Aboard the trains (hips at the entity's own height, as a riding player's) ----
    private static final Key[] TRAIN_SIT = {
            k(0.0F, 0.02F, 0F, 0.02F, 0F, -0.62F, -0.16F, 0.04F, -0.62F, 0.16F, -0.04F, -1.41F, -1.43F, 0.55F, 0.55F, 1.36F, 1.40F, 0F),
            k(0.5F, -0.03F, 0.08F, 0.04F, 0.03F, -0.64F, -0.18F, 0.05F, -0.60F, 0.18F, -0.05F, -1.42F, -1.41F, 0.58F, 0.52F, 1.38F, 1.36F, 0F),
            k(1.0F, 0.02F, 0F, 0.02F, 0F, -0.62F, -0.16F, 0.04F, -0.62F, 0.16F, -0.04F, -1.41F, -1.43F, 0.55F, 0.55F, 1.36F, 1.40F, 0F)
    };
    private static final Key[] TRAIN_READ = {
            k(0.0F, 0.42F, 0.04F, 0.08F, 0F, -1.02F, -0.34F, 0.02F, -1.02F, 0.34F, -0.02F, -1.41F, -1.41F, 1.12F, 1.12F, 1.38F, 1.38F, 0F),
            k(0.45F, 0.40F, -0.10F, 0.09F, 0F, -1.04F, -0.34F, 0.02F, -1.02F, 0.34F, -0.02F, -1.41F, -1.41F, 1.13F, 1.12F, 1.38F, 1.38F, 0F),
            k(0.88F, 0.42F, 0.10F, 0.08F, 0F, -1.02F, -0.34F, 0.02F, -1.02F, 0.34F, -0.02F, -1.41F, -1.41F, 1.12F, 1.12F, 1.38F, 1.38F, 0F),
            k(0.94F, 0.40F, 0.06F, 0.08F, 0F, -1.14F, -0.10F, 0.02F, -1.02F, 0.34F, -0.02F, -1.41F, -1.41F, 1.22F, 1.12F, 1.38F, 1.38F, 0F),
            k(1.0F, 0.42F, 0.04F, 0.08F, 0F, -1.02F, -0.34F, 0.02F, -1.02F, 0.34F, -0.02F, -1.41F, -1.41F, 1.12F, 1.12F, 1.38F, 1.38F, 0F)
    };
    private static final Key[] TRAIN_DOZE = {
            k(0.0F, 0.42F, 0.10F, 0.10F, 0F, -0.52F, -0.48F, 0F, -0.50F, 0.48F, 0F, -1.38F, -1.40F, 0.85F, 0.88F, 1.22F, 1.26F, 0F),
            k(0.62F, 0.66F, 0.14F, 0.16F, 0F, -0.50F, -0.48F, 0F, -0.48F, 0.48F, 0F, -1.38F, -1.40F, 0.85F, 0.88F, 1.22F, 1.26F, 0F),
            k(0.70F, 0.24F, 0.06F, 0.06F, 0F, -0.54F, -0.48F, 0F, -0.52F, 0.48F, 0F, -1.38F, -1.40F, 0.85F, 0.88F, 1.22F, 1.26F, 0F),
            k(1.0F, 0.42F, 0.10F, 0.10F, 0F, -0.52F, -0.48F, 0F, -0.50F, 0.48F, 0F, -1.38F, -1.40F, 0.85F, 0.88F, 1.22F, 1.26F, 0F)
    };
    private static final Key[] TRAIN_CHAT = {
            k(0.0F, 0F, 0F, 0.04F, 0.04F, -0.72F, -0.10F, 0.10F, -0.60F, 0.18F, -0.04F, -1.41F, -1.41F, 0.70F, 0.55F, 1.38F, 1.38F, 0F),
            k(0.22F, -0.08F, 0.06F, 0.02F, 0.08F, -1.12F, 0.14F, 0.26F, -0.62F, 0.18F, -0.04F, -1.41F, -1.41F, 0.80F, 0.55F, 1.38F, 1.38F, 0F),
            k(0.40F, 0.10F, -0.04F, 0.05F, 0.02F, -0.86F, -0.12F, 0.12F, -0.60F, 0.18F, -0.04F, -1.41F, -1.41F, 0.95F, 0.55F, 1.38F, 1.38F, 0F),
            k(0.55F, 0F, 0F, 0.03F, 0F, -0.62F, -0.16F, 0.04F, -0.62F, 0.16F, -0.04F, -1.41F, -1.41F, 0.55F, 0.55F, 1.38F, 1.38F, 0F),
            k(0.70F, 0.16F, 0F, 0.03F, 0F, -0.62F, -0.16F, 0.04F, -0.62F, 0.16F, -0.04F, -1.41F, -1.41F, 0.55F, 0.55F, 1.38F, 1.38F, 0F),
            k(0.78F, -0.04F, 0F, 0.03F, 0F, -0.62F, -0.16F, 0.04F, -0.62F, 0.16F, -0.04F, -1.41F, -1.41F, 0.55F, 0.55F, 1.38F, 1.38F, 0F),
            k(1.0F, 0F, 0F, 0.04F, 0.04F, -0.72F, -0.10F, 0.10F, -0.60F, 0.18F, -0.04F, -1.41F, -1.41F, 0.70F, 0.55F, 1.38F, 1.38F, 0F)
    };
    private static final Key[] TRAIN_EAT = {
            k(0.0F, 0.06F, 0F, 0.04F, 0F, -0.74F, -0.26F, 0.04F, -0.62F, 0.18F, -0.04F, -1.41F, -1.41F, 0.95F, 0.55F, 1.38F, 1.38F, 0F),
            k(0.40F, 0.04F, 0.04F, 0.04F, 0F, -0.76F, -0.26F, 0.04F, -0.62F, 0.18F, -0.04F, -1.41F, -1.41F, 0.98F, 0.55F, 1.38F, 1.38F, 0F),
            k(0.52F, 0.10F, 0F, 0.02F, 0F, -1.22F, -0.46F, 0.02F, -0.62F, 0.18F, -0.04F, -1.41F, -1.41F, 1.62F, 0.55F, 1.38F, 1.38F, 0F),
            k(0.66F, 0.14F, 0F, 0.02F, 0F, -1.20F, -0.46F, 0.02F, -0.62F, 0.18F, -0.04F, -1.41F, -1.41F, 1.60F, 0.55F, 1.38F, 1.38F, 0F),
            k(1.0F, 0.06F, 0F, 0.04F, 0F, -0.74F, -0.26F, 0.04F, -0.62F, 0.18F, -0.04F, -1.41F, -1.41F, 0.95F, 0.55F, 1.38F, 1.38F, 0F)
    };
    private static final Key[] TRAIN_DRIVE_SEATED = {
            k(0.0F, 0.04F, 0F, 0.10F, 0F, -1.12F, -0.12F, 0F, -1.10F, 0.12F, 0F, -1.41F, -1.41F, 0.42F, 0.45F, 1.38F, 1.38F, 0F),
            k(0.5F, 0.02F, 0.16F, 0.10F, 0.03F, -1.00F, -0.12F, 0F, -1.10F, 0.12F, 0F, -1.41F, -1.41F, 0.62F, 0.45F, 1.38F, 1.38F, 0F),
            k(0.75F, 0.05F, -0.14F, 0.10F, 0F, -1.12F, -0.12F, 0F, -1.10F, 0.12F, 0F, -1.41F, -1.41F, 0.42F, 0.45F, 1.38F, 1.38F, 0F),
            k(1.0F, 0.04F, 0F, 0.10F, 0F, -1.12F, -0.12F, 0F, -1.10F, 0.12F, 0F, -1.41F, -1.41F, 0.42F, 0.45F, 1.38F, 1.38F, 0F)
    };
    private static final Key[] TRAIN_DRIVE = {
            k(0.0F, 0F, 0.10F, 0.04F, 0.06F, -0.30F, 0F, 0.08F, -1.52F, 0.20F, -0.05F, 0.06F, -0.08F, 0.35F, 0.30F, 0.06F, 0.10F, 0F),
            k(0.45F, -0.02F, 0.45F, 0.05F, 0.12F, -0.34F, 0F, 0.10F, -1.50F, 0.18F, -0.05F, 0.06F, -0.08F, 0.38F, 0.34F, 0.06F, 0.10F, 0F),
            k(0.75F, 0.06F, -0.10F, 0.08F, 0F, -0.95F, -0.20F, 0.04F, -1.40F, 0.20F, -0.05F, 0.04F, -0.06F, 0.55F, 0.50F, 0.08F, 0.10F, 0F),
            k(1.0F, 0F, 0.10F, 0.04F, 0.06F, -0.30F, 0F, 0.08F, -1.52F, 0.20F, -0.05F, 0.06F, -0.08F, 0.35F, 0.30F, 0.06F, 0.10F, 0F)
    };
    private static final Key[] TRAIN_STOKE = {
            k(0.0F, 0.30F, 0F, 0.30F, 0.35F, -0.45F, -0.35F, 0.05F, -0.80F, 0.45F, 0F, 0.18F, -0.28F, 0.70F, 0.55F, 0.28F, 0.40F, 1.0F),
            k(0.28F, 0.38F, 0F, 0.42F, 0.30F, -0.60F, -0.30F, 0.05F, -0.95F, 0.40F, 0F, 0.16F, -0.36F, 0.50F, 0.40F, 0.36F, 0.55F, 1.6F),
            k(0.48F, 0.10F, 0F, 0.12F, -0.05F, -1.15F, -0.25F, 0.02F, -1.30F, 0.35F, 0F, 0.10F, -0.20F, 0.42F, 0.35F, 0.18F, 0.28F, 0.6F),
            k(0.60F, 0.12F, 0F, 0.18F, -0.20F, -1.40F, -0.15F, 0.02F, -1.42F, 0.25F, 0F, 0.16F, -0.24F, 0.18F, 0.20F, 0.20F, 0.30F, 0.7F),
            k(0.80F, 0.15F, 0F, 0.10F, 0.10F, -0.70F, -0.30F, 0.05F, -0.85F, 0.42F, 0F, 0.08F, -0.14F, 0.70F, 0.60F, 0.14F, 0.22F, 0.4F),
            k(1.0F, 0.30F, 0F, 0.30F, 0.35F, -0.45F, -0.35F, 0.05F, -0.80F, 0.45F, 0F, 0.18F, -0.28F, 0.70F, 0.55F, 0.28F, 0.40F, 1.0F)
    };
    private static final Key[] TRAIN_PUNCH = {
            k(0.0F, 0.24F, 0F, 0.12F, 0F, -0.95F, -0.22F, 0.04F, -0.90F, 0.36F, -0.02F, 0.02F, -0.02F, 0.60F, 0.85F, 0.04F, 0.04F, 0F),
            k(0.30F, 0.34F, 0F, 0.16F, 0F, -0.90F, -0.42F, 0.02F, -0.92F, 0.42F, -0.02F, 0.02F, -0.02F, 0.92F, 0.95F, 0.04F, 0.04F, 0F),
            k(0.42F, 0.40F, 0F, 0.18F, 0F, -0.82F, -0.46F, 0.02F, -0.94F, 0.42F, -0.02F, 0.02F, -0.02F, 1.05F, 0.95F, 0.06F, 0.06F, 0F),
            k(0.52F, 0.32F, 0F, 0.15F, 0F, -0.92F, -0.40F, 0.02F, -0.92F, 0.42F, -0.02F, 0.02F, -0.02F, 0.90F, 0.95F, 0.04F, 0.04F, 0F),
            k(0.72F, 0.10F, 0F, 0.14F, 0F, -1.20F, -0.05F, 0.06F, -0.85F, 0.32F, -0.02F, 0.02F, -0.02F, 0.30F, 0.80F, 0.04F, 0.04F, 0F),
            k(0.86F, 0.28F, 0F, 0.18F, 0F, -1.10F, -0.05F, 0.06F, -0.85F, 0.32F, -0.02F, 0.02F, -0.02F, 0.35F, 0.80F, 0.04F, 0.04F, 0F),
            k(1.0F, 0.24F, 0F, 0.12F, 0F, -0.95F, -0.22F, 0.04F, -0.90F, 0.36F, -0.02F, 0.02F, -0.02F, 0.60F, 0.85F, 0.04F, 0.04F, 0F)
    };

    // ---- Sleep & Wake ----
    private static final Key[] SLEEP_BED = {
            k(0.0F, 0.08F, 0.15F, 0F, 0F, -0.35F, -0.18F, 0.12F, -0.25F, 0.14F, -0.10F, -0.08F, -0.20F, 0.55F, 0.42F, 0.18F, 0.38F, 0F),
            k(0.5F, 0.10F, 0.18F, 0.02F, 0F, -0.38F, -0.20F, 0.14F, -0.28F, 0.16F, -0.12F, -0.06F, -0.24F, 0.58F, 0.45F, 0.20F, 0.42F, 0.1F),
            k(1.0F, 0.08F, 0.15F, 0F, 0F, -0.35F, -0.18F, 0.12F, -0.25F, 0.14F, -0.10F, -0.08F, -0.20F, 0.55F, 0.42F, 0.18F, 0.38F, 0F)
    };

    // ---- Greetings ----
    private static final Key[] GREET_WAVE = {
            k(0.0F, -0.04F, 0F, 0F, 0F, -1.85F, 0F, 0.35F, -0.15F, 0F, -0.08F, 0F, 0F, 0.55F, 0.25F, 0F, 0F, 0F),
            k(0.25F, -0.06F, 0.08F, -0.03F, -0.05F, -2.55F, 0.10F, 0.72F, -0.18F, 0F, -0.10F, 0F, 0F, 0.32F, 0.25F, 0F, 0F, -0.2F),
            k(0.50F, -0.04F, -0.06F, -0.02F, 0.04F, -2.45F, -0.12F, 0.22F, -0.18F, 0F, -0.10F, 0F, 0F, 0.48F, 0.25F, 0F, 0F, -0.1F),
            k(0.75F, -0.06F, 0.08F, -0.03F, -0.04F, -2.52F, 0.10F, 0.68F, -0.18F, 0F, -0.10F, 0F, 0F, 0.35F, 0.25F, 0F, 0F, -0.2F),
            k(1.0F, 0F, 0F, 0F, 0F, -0.35F, 0F, 0.10F, -0.10F, 0F, -0.06F, 0F, 0F, 0.25F, 0.20F, 0F, 0F, 0F)
    };
    private static final Key[] GREET_NOD = {
            k(0.0F, 0F, 0F, 0F, 0F, -0.20F, 0F, 0.06F, -0.20F, 0F, -0.06F, 0F, 0F, 0.25F, 0.25F, 0F, 0F, 0F),
            k(0.40F, 0.34F, 0F, 0.08F, 0F, -0.28F, 0F, 0.08F, -0.28F, 0F, -0.08F, 0F, 0F, 0.35F, 0.35F, 0.04F, 0.04F, 0.3F),
            k(1.0F, 0F, 0F, 0F, 0F, -0.15F, 0F, 0.05F, -0.15F, 0F, -0.05F, 0F, 0F, 0.20F, 0.20F, 0F, 0F, 0F)
    };

    // ---- Reactions ----
    private static final Key[] REACT_FLINCH = {
            k(0.0F, -0.18F, 0.22F, -0.20F, 0.25F, -1.25F, 0.35F, 0.65F, -1.15F, -0.35F, -0.65F, -0.15F, 0.15F, 0.95F, 0.92F, 0.28F, 0.28F, 1.0F),
            k(0.45F, -0.10F, 0.14F, -0.12F, 0.14F, -0.95F, 0.20F, 0.42F, -0.90F, -0.20F, -0.42F, -0.08F, 0.08F, 0.72F, 0.72F, 0.18F, 0.18F, 0.5F),
            k(1.0F, 0F, 0F, 0F, 0F, -0.20F, 0F, 0.10F, -0.20F, 0F, -0.10F, 0F, 0F, 0.25F, 0.25F, 0F, 0F, 0F)
    };
    private static final Key[] REACT_COWER = {
            k(0.0F, 0.35F, 0F, 0.42F, 0F, -2.05F, -0.48F, 0.28F, -2.05F, 0.48F, -0.28F, -0.58F, -0.52F, 1.38F, 1.38F, 0.95F, 0.92F, 3.8F),
            k(0.5F, 0.42F, 0.12F, 0.46F, 0.06F, -2.15F, -0.52F, 0.32F, -2.12F, 0.52F, -0.32F, -0.60F, -0.54F, 1.42F, 1.42F, 0.98F, 0.96F, 4.1F),
            k(1.0F, 0.35F, 0F, 0.42F, 0F, -2.05F, -0.48F, 0.28F, -2.05F, 0.48F, -0.28F, -0.58F, -0.52F, 1.38F, 1.38F, 0.95F, 0.92F, 3.8F)
    };
    private static final Key[] REACT_THUNDER = {
            k(0.0F, -0.68F, 0.15F, -0.12F, 0.08F, -0.82F, 0.10F, 0.38F, -0.78F, -0.10F, -0.38F, 0F, 0F, 0.85F, 0.82F, 0.12F, 0.12F, 0.5F),
            k(0.55F, -0.75F, -0.18F, -0.10F, -0.05F, -0.65F, 0.05F, 0.22F, -0.60F, -0.05F, -0.22F, 0F, 0F, 0.65F, 0.65F, 0.06F, 0.06F, 0.2F),
            k(1.0F, -0.15F, 0F, 0F, 0F, -0.20F, 0F, 0.08F, -0.20F, 0F, -0.08F, 0F, 0F, 0.30F, 0.30F, 0F, 0F, 0F)
    };
    private static final Key[] REACT_GATE_LIGHT = {
            k(0.0F, -0.48F, 0.12F, -0.10F, 0.14F, -2.05F, -0.55F, 0.18F, -0.45F, 0.12F, -0.22F, -0.12F, 0.12F, 1.15F, 0.45F, 0.12F, 0.12F, 0.2F),
            k(0.5F, -0.52F, -0.08F, -0.12F, 0.18F, -2.12F, -0.58F, 0.20F, -0.50F, 0.14F, -0.25F, -0.14F, 0.14F, 1.20F, 0.48F, 0.14F, 0.14F, 0.3F),
            k(1.0F, -0.48F, 0.12F, -0.10F, 0.14F, -2.05F, -0.55F, 0.18F, -0.45F, 0.12F, -0.22F, -0.12F, 0.12F, 1.15F, 0.45F, 0.12F, 0.12F, 0.2F)
    };

    // ---- Hanging Mist Sect (migrated from SectMemberPoses + staff kata & broom sweep) ----
    private static final Key[] SECT_MEDITATE = {
            k(0.0F, 0.10F, 0F, 0F, 0.06F, 0F, 0F, -0.74F, -0.46F, 0.08F, -0.74F, 0.46F, -0.08F,
                    -1.35F, -0.42F, 0.18F, -1.35F, 0.42F, -0.18F, 1.12F, 1.12F, 1.55F, 1.55F, 7.2F),
            k(0.5F, 0.06F, 0F, 0F, 0.04F, 0F, 0F, -0.78F, -0.48F, 0.08F, -0.78F, 0.48F, -0.08F,
                    -1.35F, -0.42F, 0.18F, -1.35F, 0.42F, -0.18F, 1.15F, 1.15F, 1.55F, 1.55F, 7.0F),
            k(1.0F, 0.10F, 0F, 0F, 0.06F, 0F, 0F, -0.74F, -0.46F, 0.08F, -0.74F, 0.46F, -0.08F,
                    -1.35F, -0.42F, 0.18F, -1.35F, 0.42F, -0.18F, 1.12F, 1.12F, 1.55F, 1.55F, 7.2F)
    };
    private static final Key[] SECT_STAFF_KATA = {
            k(0.0F, 0.04F, 0F, 0.08F, 0.42F, -1.25F, 0.45F, 0.18F, -1.05F, 0.55F, -0.12F, -0.25F, 0.28F, 0.72F, 0.85F, 0.32F, 0.25F, 1.2F),
            k(0.28F, 0.06F, 0F, 0.14F, -0.58F, -1.72F, -0.35F, 0.08F, -1.35F, 0.25F, -0.08F, 0.30F, -0.25F, 0.20F, 0.45F, 0.28F, 0.35F, 1.4F),
            k(0.55F, 0.02F, 0F, 0.10F, 0.52F, -2.35F, 0.25F, 0.22F, -1.65F, -0.15F, -0.18F, -0.20F, 0.22F, 0.38F, 0.52F, 0.22F, 0.28F, 0.8F),
            k(0.80F, 0.14F, 0F, 0.28F, -0.42F, -0.72F, -0.65F, 0.12F, -0.82F, 0.38F, -0.10F, 0.26F, -0.30F, 0.55F, 0.75F, 0.42F, 0.38F, 1.8F),
            k(1.0F, 0.04F, 0F, 0.08F, 0.42F, -1.25F, 0.45F, 0.18F, -1.05F, 0.55F, -0.12F, -0.25F, 0.28F, 0.72F, 0.85F, 0.32F, 0.25F, 1.2F)
    };
    private static final Key[] SECT_SWEEP_BROOM = {
            k(0.0F, 0.24F, -0.12F, 0.18F, -0.28F, -0.88F, -0.45F, 0.08F, -0.72F, 0.45F, -0.05F, 0.10F, -0.10F, 0.72F, 0.78F, 0.18F, 0.18F, 0.6F),
            k(0.5F, 0.24F, 0.14F, 0.20F, 0.28F, -0.95F, 0.38F, 0.18F, -0.78F, 0.20F, -0.12F, -0.10F, 0.10F, 0.52F, 0.85F, 0.20F, 0.20F, 0.7F),
            k(1.0F, 0.24F, -0.12F, 0.18F, -0.28F, -0.88F, -0.45F, 0.08F, -0.72F, 0.45F, -0.05F, 0.10F, -0.10F, 0.72F, 0.78F, 0.18F, 0.18F, 0.6F)
    };

    // ---- Combat poses (Story Hunters & Ashen Rogues) ----
    private static final Key[] COMBAT_READY = {
            k(0.0F, 0.04F, 0F, 0.12F, 0.25F, -0.95F, -0.15F, 0.18F, -0.82F, 0.35F, -0.18F, -0.20F, 0.22F, 0.82F, 0.90F, 0.28F, 0.25F, 1.0F),
            k(0.5F, 0.06F, 0F, 0.15F, 0.28F, -1.02F, -0.18F, 0.20F, -0.86F, 0.38F, -0.20F, -0.22F, 0.24F, 0.88F, 0.94F, 0.32F, 0.28F, 1.3F),
            k(1.0F, 0.04F, 0F, 0.12F, 0.25F, -0.95F, -0.15F, 0.18F, -0.82F, 0.35F, -0.18F, -0.20F, 0.22F, 0.82F, 0.90F, 0.28F, 0.25F, 1.0F)
    };
    private static final Key[] COMBAT_ATTACK_SWORD = {
            k(0.0F, 0.05F, 0F, -0.08F, 0.52F, -2.25F, 0.75F, 0.38F, -0.55F, 0.20F, -0.22F, -0.28F, 0.22F, 0.62F, 0.75F, 0.22F, 0.28F, 0.6F),
            k(0.42F, 0.08F, 0F, 0.18F, -0.68F, -0.82F, -0.95F, 0.10F, 0.25F, -0.15F, -0.28F, 0.32F, -0.28F, 0.15F, 0.45F, 0.32F, 0.35F, 1.4F),
            k(0.76F, 0.06F, 0F, 0.14F, -0.55F, -0.78F, -0.88F, 0.08F, 0.20F, -0.12F, -0.25F, 0.24F, -0.22F, 0.20F, 0.45F, 0.24F, 0.28F, 1.0F),
            k(1.0F, 0.04F, 0F, 0.10F, 0.15F, -0.95F, -0.12F, 0.15F, -0.75F, 0.28F, -0.16F, -0.15F, 0.15F, 0.75F, 0.82F, 0.22F, 0.22F, 0.8F)
    };
    private static final Key[] COMBAT_ATTACK_HEAVY = {
            k(0.0F, -0.12F, 0F, -0.22F, 0.20F, -2.95F, 0.15F, 0.22F, -2.65F, -0.15F, -0.22F, -0.32F, 0.24F, 0.45F, 0.45F, 0.28F, 0.24F, 0.4F),
            k(0.45F, 0.18F, 0F, 0.32F, -0.18F, -0.48F, -0.12F, 0.05F, -0.48F, 0.12F, -0.05F, 0.38F, -0.30F, 0.12F, 0.12F, 0.58F, 0.52F, 2.2F),
            k(0.80F, 0.14F, 0F, 0.22F, -0.10F, -0.55F, -0.10F, 0.05F, -0.55F, 0.10F, -0.05F, 0.25F, -0.22F, 0.20F, 0.20F, 0.38F, 0.35F, 1.4F),
            k(1.0F, 0.04F, 0F, 0.10F, 0.10F, -0.95F, 0F, 0.12F, -0.82F, 0.20F, -0.12F, -0.10F, 0.10F, 0.72F, 0.78F, 0.20F, 0.20F, 0.6F)
    };
    private static final Key[] COMBAT_ATTACK_FIST = {
            k(0.0F, 0.06F, 0F, 0.08F, 0.45F, -1.15F, -0.35F, 0.10F, -1.25F, 0.42F, -0.08F, -0.22F, 0.22F, 1.15F, 1.15F, 0.25F, 0.25F, 0.9F),
            k(0.36F, 0.04F, 0F, 0.14F, -0.58F, -1.68F, 0.05F, 0.04F, -1.22F, 0.45F, -0.08F, 0.26F, -0.22F, 0.12F, 1.18F, 0.32F, 0.28F, 1.2F),
            k(0.72F, 0.05F, 0F, 0.10F, -0.42F, -1.55F, 0.02F, 0.04F, -1.20F, 0.42F, -0.08F, 0.18F, -0.18F, 0.22F, 1.12F, 0.24F, 0.24F, 0.9F),
            k(1.0F, 0.05F, 0F, 0.08F, 0.22F, -1.15F, -0.32F, 0.08F, -1.22F, 0.40F, -0.08F, -0.15F, 0.15F, 1.10F, 1.10F, 0.22F, 0.22F, 0.8F)
    };
    private static final Key[] COMBAT_ATTACK_BOW = {
            k(0.0F, 0.02F, -0.28F, 0.04F, -0.45F, -1.55F, -0.22F, 0.05F, -1.52F, 0.42F, -0.05F, -0.20F, 0.24F, 1.12F, 0.15F, 0.20F, 0.20F, 0.6F),
            k(0.60F, 0.02F, -0.32F, 0.05F, -0.52F, -1.58F, -0.32F, 0.08F, -1.55F, 0.45F, -0.05F, -0.22F, 0.26F, 1.28F, 0.10F, 0.22F, 0.22F, 0.7F),
            k(0.85F, 0.02F, -0.22F, 0.02F, -0.38F, -1.35F, 0.10F, 0.18F, -1.50F, 0.40F, -0.05F, -0.16F, 0.18F, 0.65F, 0.18F, 0.16F, 0.16F, 0.4F),
            k(1.0F, 0F, 0F, 0.04F, -0.10F, -0.80F, -0.10F, 0.08F, -0.85F, 0.18F, -0.08F, 0F, 0F, 0.65F, 0.55F, 0.10F, 0.10F, 0.2F)
    };
    private static final Key[] COMBAT_BLOCK = {
            k(0.0F, 0.08F, 0F, 0.14F, 0.15F, -1.25F, -0.58F, 0.12F, -1.38F, 0.58F, -0.12F, -0.25F, 0.22F, 0.92F, 0.98F, 0.36F, 0.34F, 1.4F),
            k(1.0F, 0.08F, 0F, 0.14F, 0.15F, -1.25F, -0.58F, 0.12F, -1.38F, 0.58F, -0.12F, -0.25F, 0.22F, 0.92F, 0.98F, 0.36F, 0.34F, 1.4F)
    };
    private static final Key[] COMBAT_DODGE = {
            k(0.0F, 0.14F, 0F, 0.34F, 0.28F, 0.65F, 0F, 0.32F, 0.55F, 0F, -0.32F, -0.52F, 0.38F, 0.55F, 0.55F, 0.85F, 0.72F, 2.8F),
            k(0.5F, 0.18F, 0F, 0.42F, -0.32F, 0.80F, 0F, 0.40F, 0.72F, 0F, -0.40F, 0.40F, -0.48F, 0.65F, 0.65F, 0.95F, 0.88F, 3.2F),
            k(1.0F, 0.04F, 0F, 0.12F, 0F, -0.60F, 0F, 0.14F, -0.60F, 0F, -0.14F, 0F, 0F, 0.65F, 0.65F, 0.20F, 0.20F, 0.6F)
    };

    /**
     * Samples the target {@link NpcPose} for an NPC animation state or data-driven Life Moment,
     * applying per-entity seed variation, temperament tempo/amplitude modulation, and occasional
     * one-off flourishes so side-by-side NPCs never move in lockstep.
     */
    public static NpcPose sample(NpcAnimId anim, String momentId, float elapsedTicks,
                                 NpcTemperament temperament, int seedHash) {
        if (anim.isMomentPhase() && momentId != null && !momentId.isEmpty()) {
            return sampleMoment(momentId, anim, elapsedTicks, temperament, seedHash);
        }

        com.projectzero.client.manners.HumanClips.Clip clip = com.projectzero.client.manners.HumanClips.of(anim);
        if (clip != null) return clip.sample(elapsedTicks);

        // Per-entity tempo variation (0.88..1.14) * temperament tempo so peers never synchronize.
        float seedTempo = 0.88F + (Math.floorMod(seedHash, 27) / 100.0F);
        float tempo = temperament.tempo() * seedTempo;
        float tTicks = Math.max(0F, elapsedTicks * tempo);

        return switch (anim) {
            case IDLE_ARMS_CROSSED -> sampleKeys(IDLE_ARMS_CROSSED, loopT(tTicks, 90F, seedHash));
            case IDLE_HANDS_BEHIND_BACK -> sampleKeys(IDLE_HANDS_BEHIND_BACK, loopT(tTicks, 100F, seedHash));
            case IDLE_LEAN_WALL -> sampleKeys(IDLE_LEAN_WALL, loopT(tTicks, 110F, seedHash));
            case IDLE_STRETCH, WAKE_STRETCH -> sampleKeys(IDLE_STRETCH, clampT(tTicks, 44F));

            case TALK_OPEN_HAND -> sampleKeys(TALK_OPEN_HAND, clampT(tTicks, 48F));
            case TALK_POINT -> sampleKeys(TALK_POINT, clampT(tTicks, 46F));
            case TALK_SHRUG -> sampleKeys(TALK_SHRUG, clampT(tTicks, 44F));
            case TALK_NOD -> sampleKeys(TALK_NOD, clampT(tTicks, 40F));
            case TALK_HEAD_SHAKE -> sampleKeys(TALK_HEAD_SHAKE, clampT(tTicks, 42F));
            case TALK_HAPPY -> sampleKeys(TALK_HAPPY, clampT(tTicks, 46F));
            case TALK_WORRIED -> sampleKeys(TALK_WORRIED, clampT(tTicks, 52F));
            case TALK_ANGRY -> sampleKeys(TALK_ANGRY, clampT(tTicks, 44F));

            case WORK_FARMER_HOE -> sampleKeys(WORK_FARMER_HOE, loopT(tTicks, 34F, seedHash));
            case WORK_FARMER_KNEEL -> sampleKeys(WORK_FARMER_KNEEL, loopT(tTicks, 46F, seedHash));
            case WORK_WELL_HAUL -> sampleKeys(WORK_WELL_HAUL, loopT(tTicks, 32F, seedHash));
            case WORK_CARTER_CRATE -> sampleKeys(WORK_CARTER_CRATE, loopT(tTicks, 56F, seedHash));
            case WORK_SMITH_HAMMER -> sampleKeys(WORK_SMITH_HAMMER, loopT(tTicks, 26F, seedHash));
            case WORK_SMITH_QUENCH -> sampleKeys(WORK_SMITH_QUENCH, loopT(tTicks, 44F, seedHash));
            case WORK_BAKER_KNEAD -> sampleKeys(WORK_BAKER_KNEAD, loopT(tTicks, 30F, seedHash));
            case WORK_CARPENTER_SAW -> sampleKeys(WORK_CARPENTER_SAW, loopT(tTicks, 22F, seedHash));
            case WORK_TANNER_SCRAPE -> sampleKeys(WORK_TANNER_SCRAPE, loopT(tTicks, 36F, seedHash));
            case WORK_STABLE_BRUSH -> sampleKeys(WORK_STABLE_BRUSH, loopT(tTicks, 28F, seedHash));
            case WORK_PRIEST_PRAY -> sampleKeys(WORK_PRIEST_PRAY, loopT(tTicks, 120F, seedHash));
            case WORK_SHOPKEEP_ARRANGE -> sampleKeys(WORK_SHOPKEEP_ARRANGE, loopT(tTicks, 52F, seedHash));
            case WORK_RECEPTION_WRITE -> sampleKeys(WORK_RECEPTION_WRITE, loopT(tTicks, 42F, seedHash));
            case WORK_RECEPTION_STAMP -> sampleKeys(WORK_RECEPTION_STAMP, clampT(tTicks, 28F));
            case WORK_APPRAISER_WEIGH -> sampleKeys(WORK_APPRAISER_WEIGH, loopT(tTicks, 58F, seedHash));
            case WORK_TAVERN_WIPE -> sampleKeys(WORK_TAVERN_WIPE, loopT(tTicks, 32F, seedHash));
            case WORK_TAVERN_POUR -> sampleKeys(WORK_TAVERN_POUR, clampT(tTicks, 40F));

            case SIT_BENCH -> sampleKeys(SIT_BENCH, loopT(tTicks, 96F, seedHash));
            case TRAIN_SIT -> sampleKeys(TRAIN_SIT, loopT(tTicks, 120F, seedHash));
            case TRAIN_READ -> sampleKeys(TRAIN_READ, loopT(tTicks, 220F, seedHash));
            case TRAIN_DOZE -> sampleKeys(TRAIN_DOZE, loopT(tTicks, 150F, seedHash));
            case TRAIN_CHAT -> sampleKeys(TRAIN_CHAT, loopT(tTicks, 104F, seedHash));
            case TRAIN_EAT -> sampleKeys(TRAIN_EAT, loopT(tTicks, 90F, seedHash));
            case TRAIN_DRIVE_SEATED -> sampleKeys(TRAIN_DRIVE_SEATED, loopT(tTicks, 160F, seedHash));
            case TRAIN_DRIVE -> sampleKeys(TRAIN_DRIVE, loopT(tTicks, 170F, seedHash));
            case TRAIN_STOKE -> sampleKeys(TRAIN_STOKE, loopT(tTicks, 58F, seedHash));
            case TRAIN_PUNCH -> sampleKeys(TRAIN_PUNCH, loopT(tTicks, 48F, 0));

            case EAT_DRINK -> sampleKeys(EAT_DRINK, loopT(tTicks, 74F, seedHash));
            case TOAST -> sampleKeys(TOAST, clampT(tTicks, 42F));
            case LAUGH -> sampleKeys(LAUGH, clampT(tTicks, 40F));
            case SLEEP_BED -> sampleKeys(SLEEP_BED, loopT(tTicks, 88F, seedHash));

            case GREET_WAVE -> sampleKeys(GREET_WAVE, clampT(tTicks, 34F));
            case GREET_NOD -> sampleKeys(GREET_NOD, clampT(tTicks, 28F));

            case REACT_FLINCH -> sampleKeys(REACT_FLINCH, clampT(tTicks, 15F));
            case REACT_COWER -> sampleKeys(REACT_COWER, loopT(tTicks, 36F, seedHash));
            case REACT_THUNDER -> sampleKeys(REACT_THUNDER, clampT(tTicks, 42F));
            case REACT_GATE_LIGHT -> sampleKeys(REACT_GATE_LIGHT, loopT(tTicks, 64F, seedHash));

            case SECT_MEDITATE -> sampleKeys(SECT_MEDITATE, loopT(tTicks, 96F, seedHash));
            case SECT_DAWN_TRAINING, SECT_STAFF_KATA -> sampleKeys(SECT_STAFF_KATA, loopT(tTicks, 68F, seedHash));
            case SECT_SWEEP_BROOM -> sampleKeys(SECT_SWEEP_BROOM, loopT(tTicks, 36F, seedHash));
            case SECT_SPAR_IDLE -> sampleKeys(COMBAT_READY, loopT(tTicks, 44F, seedHash));
            case SECT_SPAR_JAB -> sampleKeys(COMBAT_ATTACK_SWORD, clampT(tTicks, 16F));
            case SECT_SPAR_SWEEP -> sampleKeys(COMBAT_ATTACK_HEAVY, clampT(tTicks, 20F));
            case SECT_SPAR_TWIN_1 -> sampleKeys(COMBAT_ATTACK_SWORD, clampT(tTicks, 14F));
            case SECT_SPAR_TWIN_2 -> sampleKeys(COMBAT_ATTACK_HEAVY, clampT(tTicks, 16F));
            case SECT_SPAR_STAGGER -> sampleKeys(REACT_FLINCH, clampT(tTicks, 24F));

            case COMBAT_READY -> sampleKeys(COMBAT_READY, loopT(tTicks, 40F, seedHash));
            case COMBAT_ATTACK_SWORD -> sampleKeys(COMBAT_ATTACK_SWORD, clampT(tTicks, 16F));
            case COMBAT_ATTACK_HEAVY -> sampleKeys(COMBAT_ATTACK_HEAVY, clampT(tTicks, 22F));
            case COMBAT_ATTACK_FIST -> sampleKeys(COMBAT_ATTACK_FIST, clampT(tTicks, 14F));
            case COMBAT_ATTACK_BOW -> sampleKeys(COMBAT_ATTACK_BOW, clampT(tTicks, 24F));
            case COMBAT_BLOCK -> sampleKeys(COMBAT_BLOCK, 0.5F);
            case COMBAT_DODGE -> sampleKeys(COMBAT_DODGE, clampT(tTicks, 14F));

            default -> NpcPose.ZERO;
        };
    }

    /** Samples EnemyAttackPhase-driven combat poses (used by Sect sparring and hostile rogue/hunter combos). */
    public static NpcPose sampleEnemyAttackPhase(EnemyAttackPhase phase, String attackId, int phaseTick) {
        float prog = Mth.clamp(phaseTick / 8.0F, 0F, 1F);
        return switch (phase) {
            case IDLE -> sampleKeys(COMBAT_READY, 0.5F);
            case STAGGER -> sampleKeys(REACT_FLINCH, 0.15F);
            case WINDUP, SIGNAL -> {
                Key[] set = selectCombatKeys(attackId);
                yield sampleKeys(set, Mth.lerp(prog, 0.0F, 0.25F));
            }
            case STRIKE, END_POSE -> {
                Key[] set = selectCombatKeys(attackId);
                yield sampleKeys(set, Mth.lerp(prog, 0.35F, 0.72F));
            }
            case RECOVER -> {
                Key[] set = selectCombatKeys(attackId);
                yield sampleKeys(set, Mth.lerp(prog, 0.72F, 1.0F));
            }
            default -> sampleKeys(COMBAT_READY, 0.5F);
        };
    }

    private static Key[] selectCombatKeys(String attackId) {
        if (attackId == null) return COMBAT_ATTACK_SWORD;
        return switch (attackId) {
            case "low_sweep", "twin_strike_2", "heavy_cleave",
                 "thane_hammer_fall", "thane_mountain_blow", "thane_broad_swing", "thane_back_swing", "thane_two_strokes" -> COMBAT_ATTACK_HEAVY;
            case "fist_combo", "iron_palm", "thane_shoulder" -> COMBAT_ATTACK_FIST;
            case "bow_shot" -> COMBAT_ATTACK_BOW;
            default -> COMBAT_ATTACK_SWORD;
        };
    }

    /**
     * Samples a data-driven Life Moment JSON definition with:
     * <ul>
     *     <li>Smooth settle-in / get-up transitions (turn, hop/crouch, settle onto perch).</li>
     *     <li>Per-loop seeded tempo variation + small pauses + left/right amplitude asymmetry.</li>
     *     <li>Temperament personality shaping (lively swings briskly and glances around; dreamy slows
     *         down; grumpy crosses arms and dampens leg-swinging!).</li>
     *     <li>Occasional one-off flourishes (from {@code flourish_keyframes}, or a gentle sigh/sky-glance).</li>
     * </ul>
     */
    private static NpcPose sampleMoment(String momentId, NpcAnimId phase, float elapsedTicks,
                                        NpcTemperament temperament, int seedHash) {
        NpcMomentDefinition def = NpcMomentRegistry.getClient(momentId);
        if (def == null || def.keyframes().isEmpty()) {
            return NpcPose.ZERO;
        }

        float dropPx = -def.yOffset() * 16.0F;
        float pitchDeg = "lie_back".equals(def.poseStyle()) ? -86.0F : 0.0F;

        // First frame of the moment (used as target for settle-in and start for get-up).
        NpcPose basePose = fromMomentKey(def.keyframes().get(0), dropPx, pitchDeg);

        if (phase == NpcAnimId.MOMENT_SETTLE_IN) {
            float p = clampT(elapsedTicks, NpcAnimRules.MOMENT_SETTLE_TICKS);
            // Mid-transition hop/crouch so the NPC visibly bends knees and lowers onto the perch!
            NpcPose midHop = new NpcPose(
                    0.12F, 0F, 0F, 0.25F, 0.15F, 0F,
                    -0.45F, 0F, 0.25F, -0.45F, 0F, -0.25F,
                    -0.55F, 0F, 0F, -0.55F, 0F, 0F,
                    0.55F, 0.55F, 0.85F, 0.85F,
                    dropPx * 0.45F, pitchDeg * 0.35F, 0F);
            return p < 0.45F
                    ? NpcPose.lerp(NpcPose.ZERO, midHop, p / 0.45F)
                    : NpcPose.lerp(midHop, basePose, (p - 0.45F) / 0.55F);
        }

        if (phase == NpcAnimId.MOMENT_GET_UP) {
            float p = clampT(elapsedTicks, NpcAnimRules.MOMENT_GET_UP_TICKS);
            NpcPose pushOff = new NpcPose(
                    0.18F, 0F, 0F, 0.32F, 0F, 0F,
                    -0.55F, 0F, 0.22F, -0.55F, 0F, -0.22F,
                    -0.48F, 0F, 0F, -0.48F, 0F, 0F,
                    0.45F, 0.45F, 0.78F, 0.78F,
                    dropPx * 0.40F, pitchDeg * 0.30F, 0F);
            return p < 0.45F
                    ? NpcPose.lerp(basePose, pushOff, p / 0.45F)
                    : NpcPose.lerp(pushOff, NpcPose.ZERO, (p - 0.45F) / 0.55F);
        }

        // ACTIVE loop with per-loop timing variation, small pauses, and occasional flourish!
        float seedTempo = 0.85F + (Math.floorMod(seedHash, 31) / 100.0F);
        float loopLen = Math.max(18.0F, def.loopTicks() / (temperament.tempo() * seedTempo));
        // Include a subtle pause between cycles (10% pause window varied per loop)
        float phaseOffset = Math.floorMod(seedHash * 17, 100) / 100.0F * loopLen;
        float total = elapsedTicks + phaseOffset;
        int loopIndex = (int) Math.floor(total / (loopLen * 1.12F));
        float inCycle = total - loopIndex * (loopLen * 1.12F);
        float t = Mth.clamp(inCycle / loopLen, 0.0F, 1.0F);

        // One-off flourish roughly every 3rd–5th cycle!
        int flourishHash = Math.floorMod(seedHash ^ (loopIndex * 0x9E3779B9), 100);
        boolean doFlourish = flourishHash < (int) (24 * temperament.expressiveness());

        List<NpcMomentDefinition.MomentKeyframe> activeKeys =
                (doFlourish && !def.flourishKeyframes().isEmpty()) ? def.flourishKeyframes() : def.keyframes();

        NpcPose raw = sampleMomentKeys(activeKeys, t, dropPx, pitchDeg);

        // Apply per-NPC left/right amplitude asymmetry & temperament personality!
        float asymR = 0.90F + (Math.floorMod(seedHash, 21) / 100.0F);
        float asymL = 0.90F + (Math.floorMod(seedHash >>> 4, 21) / 100.0F);
        float play = temperament.playfulness();

        // Grumpy NPCs on sitting perches cross their arms and dampen leg swinging!
        boolean grumpySit = temperament == NpcTemperament.GRUMPY
                && ("sit_edge".equals(def.poseStyle()) || "sit_low".equals(def.poseStyle()));
        if (grumpySit) {
            return new NpcPose(
                    raw.headX() * 0.5F + 0.08F, raw.headY() * 0.4F, raw.headZ() * 0.3F,
                    raw.bodyX() * 0.6F + 0.06F, raw.bodyY() * 0.3F, raw.bodyZ() * 0.3F,
                    -0.78F, -0.68F, -0.18F,
                    -0.76F, 0.68F, 0.18F,
                    Mth.lerp(play, -1.42F, raw.rLegX()), raw.rLegY(), raw.rLegZ(),
                    Mth.lerp(play, -1.42F, raw.lLegX()), raw.lLegY(), raw.lLegZ(),
                    1.12F, 1.10F,
                    Mth.lerp(play, 1.38F, raw.rKnee()), Mth.lerp(play, 1.38F, raw.lKnee()),
                    dropPx, pitchDeg, 0F);
        }

        // Extra spontaneous sigh/sky-glance flourish when no custom flourish_keyframes exist
        float skyGlanceX = (doFlourish && def.flourishKeyframes().isEmpty()) ? -0.22F * Mth.sin(t * Mth.PI) : 0F;
        float skyGlanceY = (doFlourish && def.flourishKeyframes().isEmpty()) ? 0.28F * Mth.sin(t * Mth.PI) * (loopIndex % 2 == 0 ? 1F : -1F) : 0F;

        return new NpcPose(
                raw.headX() + skyGlanceX, raw.headY() * temperament.expressiveness() + skyGlanceY, raw.headZ(),
                raw.bodyX(), raw.bodyY() * asymR, raw.bodyZ(),
                raw.rArmX() * (0.85F + 0.15F * asymR), raw.rArmY(), raw.rArmZ(),
                raw.lArmX() * (0.85F + 0.15F * asymL), raw.lArmY(), raw.lArmZ(),
                Mth.lerp(0.5F + 0.5F * play, basePose.rLegX(), raw.rLegX() * (0.92F + 0.08F * asymR)), raw.rLegY(), raw.rLegZ(),
                Mth.lerp(0.5F + 0.5F * play, basePose.lLegX(), raw.lLegX() * (0.92F + 0.08F * asymL)), raw.lLegY(), raw.lLegZ(),
                raw.rElbow(), raw.lElbow(),
                Mth.lerp(0.5F + 0.5F * play, basePose.rKnee(), raw.rKnee()),
                Mth.lerp(0.5F + 0.5F * play, basePose.lKnee(), raw.lKnee()),
                dropPx, pitchDeg, 0F);
    }

    private static NpcPose sampleMomentKeys(List<NpcMomentDefinition.MomentKeyframe> keys, float t,
                                            float dropPx, float pitchDeg) {
        if (keys.size() == 1 || t <= keys.get(0).t()) {
            return fromMomentKey(keys.get(0), dropPx, pitchDeg);
        }
        for (int i = 0; i < keys.size() - 1; i++) {
            var a = keys.get(i);
            var b = keys.get(i + 1);
            if (t <= b.t()) {
                float span = Math.max(0.0001F, b.t() - a.t());
                float f = Mth.clamp((t - a.t()) / span, 0F, 1F);
                return NpcPose.lerp(fromMomentKey(a, dropPx, pitchDeg), fromMomentKey(b, dropPx, pitchDeg), f);
            }
        }
        return fromMomentKey(keys.get(keys.size() - 1), dropPx, pitchDeg);
    }

    private static NpcPose fromMomentKey(NpcMomentDefinition.MomentKeyframe k, float dropPx, float pitchDeg) {
        return new NpcPose(
                k.headX(), k.headY(), k.headZ(),
                k.bodyX(), k.bodyY(), k.bodyZ(),
                k.rArmX(), k.rArmY(), k.rArmZ(),
                k.lArmX(), k.lArmY(), k.lArmZ(),
                k.rLegX(), k.rLegY(), k.rLegZ(),
                k.lLegX(), k.lLegY(), k.lLegZ(),
                k.rElbow(), k.lElbow(), k.rKnee(), k.lKnee(),
                dropPx, pitchDeg, 0F);
    }

    private static NpcPose sampleKeys(Key[] keys, float t) {
        if (keys.length == 1 || t <= keys[0].t()) return keys[0].pose();
        for (int i = 0; i < keys.length - 1; i++) {
            Key a = keys[i], b = keys[i + 1];
            if (t <= b.t()) {
                float span = Math.max(0.0001F, b.t() - a.t());
                float f = Mth.clamp((t - a.t()) / span, 0F, 1F);
                return NpcPose.lerp(a.pose(), b.pose(), f);
            }
        }
        return keys[keys.length - 1].pose();
    }

    private static float loopT(float ticks, float period, int seedHash) {
        float off = Math.floorMod(seedHash * 13, 100) / 100.0F;
        return ((ticks / period) + off) % 1.0F;
    }

    private static float clampT(float ticks, float duration) {
        return Mth.clamp(ticks / Math.max(1F, duration), 0F, 1F);
    }
}
