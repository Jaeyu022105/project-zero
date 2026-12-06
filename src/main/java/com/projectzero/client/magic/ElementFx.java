package com.projectzero.client.magic;

import com.projectzero.magic.MagicElement;
import com.projectzero.network.CastStatePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Each element's own particles (owner, 2026-12-06: "fire with fire effects etc"). Used around a
 * casting circle while it charges, along a spell's flight and where it lands, so Sun spells burn,
 * Frost spells snow, Storm spells crackle, Hex spells smoke violet, Soul spells shed wisps, Blight
 * spells drip spores and Geomancy spells shed grit.
 */
public final class ElementFx {
    private ElementFx() {}

    /** Particles around every live casting circle (called each client tick). */
    public static void tickCircles() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.options.particles().get() == ParticleStatus.MINIMAL) return;
        boolean reduced = mc.options.particles().get() == ParticleStatus.DECREASED;
        for (var entry : ClientCastCache.all().entrySet()) {
            ClientCastCache.Cast c = entry.getValue();
            if (c.ending()) continue;
            if (c.phase != CastStatePacket.PHASE_OPENING && c.phase != CastStatePacket.PHASE_CHARGING
                    && c.phase != CastStatePacket.PHASE_CHANNEL) continue;
            if (reduced && c.age % 2 == 1) continue;
            Entity e = level.getEntity(entry.getKey());
            if (e == null) continue;
            boolean fp = e == mc.player && mc.options.getCameraType().isFirstPerson();
            Vec3 look = e.getLookAngle();
            Vec3 at = e.getEyePosition().add(look.scale(fp ? 1.55 : c.staff() ? 1.1 : 0.85)).add(0, fp ? -0.12 : -0.2, 0);
            float r = c.circle * (fp ? 0.8F : 1F);
            int count = 1 + c.tier;
            for (int i = 0; i < count; i++) around(level, MagicElement.byId(c.element), at, look, r, level.random);
        }
    }

    /** One particle on the rim of a circle facing {@code look}. */
    private static void around(ClientLevel level, MagicElement el, Vec3 center, Vec3 look, float r, RandomSource rnd) {
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : right.normalize();
        Vec3 up = right.cross(look).normalize();
        double a = rnd.nextDouble() * Math.PI * 2;
        Vec3 p = center.add(right.scale(Math.cos(a) * r)).add(up.scale(Math.sin(a) * r));
        burst(level, el, p, rnd, 1, 0.02);
    }

    /** Beams, arcs and spikes get their element's particles along their length on the tick they appear. */
    public static void tickFx() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.options.particles().get() == ParticleStatus.MINIMAL) return;
        for (ClientMagicFx.Fx f : ClientMagicFx.active()) {
            if (f.age != 1) continue;
            var m = f.m;
            MagicElement el = byColor(m.rgb());
            if (m.kind() == com.projectzero.network.SpellFxPacket.KIND_RING) {
                // A shockwave sheds its element round its edge: a ring of fire, frost, sparks...
                double r = m.width();
                int n = (int) Math.min(48, 6 + r * 6);
                for (int i = 0; i < n; i++) {
                    double ang = i * Math.PI * 2 / n;
                    burst(level, el, new Vec3(m.x0() + Math.cos(ang) * r * 0.8, m.y0() + 0.3, m.z0() + Math.sin(ang) * r * 0.8),
                            level.random, 1, 0.3);
                }
                continue;
            }
            if (m.kind() != com.projectzero.network.SpellFxPacket.KIND_BEAM && m.kind() != com.projectzero.network.SpellFxPacket.KIND_ARC
                    && m.kind() != com.projectzero.network.SpellFxPacket.KIND_SPIKE) continue;
            Vec3 a = new Vec3(m.x0(), m.y0(), m.z0()), b = new Vec3(m.x1(), m.y1(), m.z1());
            double len = a.distanceTo(b);
            int n = (int) Math.min(40, len * (mc.options.particles().get() == ParticleStatus.DECREASED ? 0.7 : 1.5));
            for (int i = 0; i < n; i++) burst(level, el, a.lerp(b, level.random.nextDouble()), level.random, 1, 0.25);
        }
    }

    /** The element whose rim colour this is (packets that carry only a colour), Arcane if none. */
    public static MagicElement byColor(int rgb) {
        for (MagicElement e : MagicElement.values()) if (e.edge == rgb || e.core == rgb) return e;
        return MagicElement.ARCANE;
    }

    public static void burst(ClientLevel level, MagicElement el, Vec3 p, RandomSource rnd, int n, double spread) {
        com.projectzero.fx.ElementParticles.burst(com.projectzero.fx.ElementParticles.client(level), el, p.x, p.y, p.z, rnd, n, spread, 0.01);
    }
}
