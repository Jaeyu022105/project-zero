package com.projectzero.wave.hostile;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.phys.Vec3;

/** Projectiles the wave's hostiles spit. */
final class WaveShots {
    private WaveShots() {}

    static void fireball(Mob shooter, LivingEntity target) {
        Vec3 d = target.getEyePosition().subtract(shooter.getEyePosition()).normalize();
        SmallFireball ball = new SmallFireball(shooter.level(), shooter, d);
        ball.setPos(shooter.getX() + d.x * 0.7, shooter.getEyeY() - 0.15, shooter.getZ() + d.z * 0.7);
        shooter.level().addFreshEntity(ball);
    }
}
