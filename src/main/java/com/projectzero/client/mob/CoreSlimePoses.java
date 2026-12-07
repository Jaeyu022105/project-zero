package com.projectzero.client.mob;

import com.projectzero.combat.enemy.EnemyAttackPhase;
import com.projectzero.mobs.slime.AbstractCoreSlimeEntity;
import net.minecraft.util.Mth;

/**
 * Squash and stretch for core slimes ({@link CoreSlimeRenderer}). The jelly flattens and spreads as it winds
 * up, shoots tall on the strike, and sags back while it recovers; at rest it breathes, and when it moves it
 * wobbles from side to side in time with its slide.
 */
public final class CoreSlimePoses {
    private CoreSlimePoses() {}

    public record Squash(float sx, float sy, float sz) {}

    public static Squash computeSquash(AbstractCoreSlimeEntity entity, float partialTick) {
        EnemyAttackPhase phase = entity.syncedAttackPhase();
        float t = entity.tickCount + partialTick;
        float tick = entity.syncedPhaseTick() + partialTick;
        Squash key = switch (phase) {
            case WINDUP -> new Squash(1.22F, 0.72F, 1.22F);
            case SIGNAL -> new Squash(1.30F, 0.62F, 1.30F);
            case STRIKE -> new Squash(0.82F, 1.32F, 0.82F);
            case END_POSE -> new Squash(1.18F, 0.78F, 1.18F);
            case RECOVER -> new Squash(1.06F, 0.94F, 1.06F);
            default -> null;
        };
        if (key != null) {
            // ease into the key over a few ticks, with a little overshoot jiggle
            float e = Mth.clamp(tick / (phase == EnemyAttackPhase.STRIKE ? 2F : 4F), 0F, 1F);
            float jiggle = Mth.sin(tick * 1.3F) * 0.05F * (1F - e);
            return new Squash(Mth.lerp(e, 1F, key.sx()) - jiggle, Mth.lerp(e, 1F, key.sy()) + jiggle,
                    Mth.lerp(e, 1F, key.sz()) - jiggle);
        }
        float bob = Mth.sin(t * 0.16F) * 0.05F;
        float speed = Math.min(1F, entity.walkAnimation.speed(partialTick));
        float pos = entity.walkAnimation.position(partialTick);
        float sway = Mth.sin(pos * 0.9F) * 0.09F * speed;
        float hop = Math.abs(Mth.cos(pos * 0.9F)) * 0.10F * speed;
        return new Squash(1.0F - bob + sway, 1.0F + bob + hop - 0.05F * speed, 1.0F - bob - sway);
    }
}
