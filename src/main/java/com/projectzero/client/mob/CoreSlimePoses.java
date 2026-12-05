package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.slime.AbstractCoreSlimeEntity;
import net.minecraft.util.Mth;

/**
 * Procedural squash-and-stretch poses for core slimes.
 *
 * <p>TODO(claude-art): drive real 3D slime jelly & core animations from these hooks.
 */
public final class CoreSlimePoses {
    private CoreSlimePoses() {}

    public record Squash(float sx, float sy, float sz) {}

    public static Squash computeSquash(AbstractCoreSlimeEntity entity, float partialTick) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        float t = entity.tickCount + partialTick;
        return switch (phase) {
            case WINDUP -> new Squash(1.22F, 0.72F, 1.22F);
            case SIGNAL -> new Squash(1.30F, 0.62F, 1.30F);
            case STRIKE -> new Squash(0.82F, 1.32F, 0.82F);
            case END_POSE -> new Squash(1.18F, 0.78F, 1.18F);
            case RECOVER -> new Squash(1.06F, 0.94F, 1.06F);
            default -> {
                float bob = Mth.sin(t * 0.16F) * 0.06F;
                yield new Squash(1.0F - bob, 1.0F + bob, 1.0F - bob);
            }
        };
    }
}
