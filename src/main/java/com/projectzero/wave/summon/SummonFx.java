package com.projectzero.wave.summon;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Small shared effects for summon abilities. */
public final class SummonFx {
    private SummonFx() {}

    public static void line(ServerLevel level, ParticleOptions p, Vec3 from, Vec3 to, double step) {
        Vec3 d = to.subtract(from);
        int n = Math.max(2, (int) (d.length() / step));
        for (int i = 0; i <= n; i++) {
            Vec3 at = from.add(d.scale(i / (double) n));
            level.sendParticles(p, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
    }

    public static void ring(ServerLevel level, ParticleOptions p, Vec3 c, double r, int n) {
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            level.sendParticles(p, c.x + Math.cos(a) * r, c.y + 0.1, c.z + Math.sin(a) * r, 1, 0, 0.02, 0, 0);
        }
    }

    /** Living foes around {@code c}: never the owner, other players, or anything the owner owns. */
    public static List<LivingEntity> foes(AbstractSummon summon, Vec3 c, double r) {
        LivingEntity owner = summon.getOwner();
        return summon.level().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r), e -> e.isAlive()
                && e != summon && e != owner && !(e instanceof Player)
                && !(e instanceof TamableAnimal t && owner != null && t.isOwnedBy(owner))
                && e.distanceToSqr(c) <= r * r);
    }

    /** Owner-side allies around {@code c}: the owner and the owner's summons and pets. */
    public static List<LivingEntity> allies(AbstractSummon summon, Vec3 c, double r) {
        LivingEntity owner = summon.getOwner();
        return summon.level().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r), e -> e.isAlive()
                && (e == owner || e instanceof TamableAnimal t && owner != null && t.isOwnedBy(owner))
                && e.distanceToSqr(c) <= r * r);
    }

    public static void hit(AbstractSummon summon, LivingEntity target, float amount) {
        target.hurt(summon.damageSources().mobAttack(summon), amount);
    }

    public static void effect(LivingEntity e, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> fx,
                              int ticks, int amp) {
        e.addEffect(new MobEffectInstance(fx, ticks, amp, false, true));
    }

    public static @Nullable LivingEntity nearestFoe(AbstractSummon summon, double r) {
        LivingEntity best = null;
        double bd = Double.MAX_VALUE;
        for (LivingEntity e : foes(summon, summon.position(), r)) {
            if (!(e instanceof net.minecraft.world.entity.monster.Enemy)) continue;
            double d = e.distanceToSqr(summon);
            if (d < bd) {
                bd = d;
                best = e;
            }
        }
        return best;
    }
}
