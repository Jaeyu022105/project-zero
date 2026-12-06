package com.projectzero.magic;

import com.projectzero.fx.Fx;
import com.projectzero.skills.HitJuice;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Seeker Motes (MAGIC-COMBAT-PLAN §6a): motes orbit the caster for a while and each fires at
 * whatever the caster hits next, homing in. Arcane Detonation pops the ones still orbiting.
 */
public final class MoteService {
    private MoteService() {}

    private static final class Motes {
        int count;
        long until;
        double damage, poise;
        MagicElement element = MagicElement.ARCANE;
        long lastFire;
    }

    private static final Map<UUID, Motes> MOTES = new ConcurrentHashMap<>();

    public static void summon(CastContext c, int count, double damage, double poise) {
        Motes m = MOTES.computeIfAbsent(c.player().getUUID(), k -> new Motes());
        m.count = Math.min(MagicRules.MOTE_COUNT * 2, m.count + count);
        m.until = c.player().serverLevel().getGameTime() + MagicRules.MOTE_TICKS;
        m.damage = damage;
        m.poise = poise;
        m.element = c.spec().element();
    }

    public static int count(ServerPlayer p) {
        Motes m = MOTES.get(p.getUUID());
        return m == null ? 0 : m.count;
    }

    public static void tick(ServerPlayer p) {
        Motes m = MOTES.get(p.getUUID());
        if (m == null) return;
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        if (m.count <= 0 || now >= m.until) {
            MOTES.remove(p.getUUID());
            return;
        }
        if (now % 2 == 0) {
            for (int i = 0; i < m.count; i++) {
                double a = now * 0.22 + i * (Math.PI * 2 / m.count);
                Vec3 at = orbit(p, a, i);
                level.sendParticles(Fx.glow(m.element.core, 0.55F), at.x, at.y, at.z, 1, 0, 0, 0, 0);
            }
        }
    }

    private static Vec3 orbit(ServerPlayer p, double a, int i) {
        return new Vec3(p.getX() + Math.cos(a) * 0.85, p.getY() + 1.4 + 0.15 * Math.sin(a * 2 + i), p.getZ() + Math.sin(a) * 0.85);
    }

    /** The caster hit something: one mote fires at it (at most one per 4 ticks). */
    public static void onOwnerHit(ServerPlayer p, LivingEntity target) {
        Motes m = MOTES.get(p.getUUID());
        if (m == null || m.count <= 0 || !MagicDamage.canHit(p, target)) return;
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        if (now - m.lastFire < 4) return;
        m.lastFire = now;
        m.count--;
        Vec3 from = orbit(p, now * 0.22, 0);
        SpellProjectileEntity mote = SpellProjectileEntity.create(level, p, m.element, 0.14F, (float) m.damage, (float) m.poise, 0, 40)
                .kind(SpellProjectileEntity.KIND_MOTE).homing(target);
        mote.setPos(from);
        mote.setDeltaMovement(target.getBoundingBox().getCenter().subtract(from).normalize().scale(0.9));
        level.addFreshEntity(mote);
        level.playSound(null, from.x, from.y, from.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.5F, 2.0F);
    }

    /** Arcane Detonation: orbiting motes burst around the caster. Returns how many went off. */
    public static int detonate(ServerPlayer p, double radius) {
        Motes m = MOTES.remove(p.getUUID());
        if (m == null || m.count <= 0) return 0;
        ServerLevel level = p.serverLevel();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(radius),
                e -> MagicDamage.canHit(p, e) && e.distanceToSqr(p) <= radius * radius)) {
            MagicDamage.hit(p, e, m.damage * m.count * 0.6, m.poise * 2, m.element, null, HitJuice.Weight.HEAVY);
        }
        level.sendParticles(Fx.glow(m.element.core, 1.6F), p.getX(), p.getY() + 1.4, p.getZ(), m.count, 0.8, 0.3, 0.8, 0.05);
        return m.count;
    }

    public static void clear(ServerPlayer p) {
        MOTES.remove(p.getUUID());
    }

    public static void clearAll() {
        MOTES.clear();
    }
}
