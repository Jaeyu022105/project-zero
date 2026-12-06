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
            if (c.tap) continue; // taps conjure around the caster: nothing at the catalyst
            if (c.ending()) {
                if (c.endAge == 1) endBurst(level, entry.getKey(), c, mc);
                continue;
            }
            if (c.phase != CastStatePacket.PHASE_OPENING && c.phase != CastStatePacket.PHASE_CHARGING
                    && c.phase != CastStatePacket.PHASE_CHANNEL) continue;
            if (reduced && c.age % 2 == 1) continue;
            Entity e = level.getEntity(entry.getKey());
            if (e == null) continue;
            boolean fp = e == mc.player && mc.options.getCameraType().isFirstPerson();
            Vec3 look = e.getLookAngle();
            Vec3 at = e.getEyePosition().add(look.scale(MagicRenderer.circleDistance(fp, c.staff(), c.circle))).add(0, fp ? -0.12 : -0.2, 0);
            float r = c.circle * (fp ? 0.8F : 1F);
            int count = 1 + c.tier;
            MagicElement el = MagicElement.byId(c.element);
            for (int i = 0; i < count; i++) around(level, el, at, look, r, level.random);
            if (pressure(c)) {
                // Pressure: mana rushes in from the rim, faster and faster, before it lets go.
                float p = Math.min(1F, c.tierAge / 10F);
                Vec3 right = look.cross(new Vec3(0, 1, 0));
                right = right.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : right.normalize();
                Vec3 up = right.cross(look).normalize();
                for (int i = 0; i < 3 + c.tier; i++) {
                    double a = level.random.nextDouble() * Math.PI * 2;
                    Vec3 from = at.add(right.scale(Math.cos(a) * r * 1.1)).add(up.scale(Math.sin(a) * r * 1.1));
                    Vec3 v = at.subtract(from).scale((0.6 + 0.4 * p) / com.projectzero.fx.Fx.INFLOW_DIVISOR);
                    level.addParticle(com.projectzero.fx.Fx.inflow(el.edge, 0.9F + c.circle * 0.2F), from.x, from.y, from.z, v.x, v.y, v.z);
                }
            }
        }
    }

    /**
     * The moment a circle ends: a released circle throws its element outward from the rim (more for a
     * higher charge tier); a broken one (Backlash) spits smoke and shards inward.
     */
    private static void endBurst(ClientLevel level, int id, ClientCastCache.Cast c, Minecraft mc) {
        boolean release = c.endPhase == CastStatePacket.PHASE_RELEASE;
        boolean backlash = c.endPhase == CastStatePacket.PHASE_BACKLASH;
        if (!release && !backlash) return;
        Entity e = level.getEntity(id);
        if (e == null) return;
        boolean fp = e == mc.player && mc.options.getCameraType().isFirstPerson();
        Vec3 look = e.getLookAngle();
        Vec3 at = e.getEyePosition().add(look.scale(MagicRenderer.circleDistance(fp, c.staff(), c.circle))).add(0, fp ? -0.12 : -0.2, 0);
        float r = c.circle * (fp ? 0.8F : 1F);
        MagicElement el = MagicElement.byId(c.element);
        boolean full = release && c.maxTier >= 2 && c.tier >= c.maxTier;
        if (full) fullRelease(level, e, c, el, mc);
        Vec3 right = look.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : right.normalize();
        Vec3 up = right.cross(look).normalize();
        int n = (mc.options.particles().get() == ParticleStatus.DECREASED ? 4 : 8) + 4 * c.tier;
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            Vec3 out = right.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
            Vec3 p = at.add(out.scale(r));
            if (release) {
                Vec3 v = out.scale(0.12 + 0.03 * c.tier).add(look.scale(0.1));
                com.projectzero.fx.ElementParticles.burst(com.projectzero.fx.ElementParticles.client(level), el,
                        p.x, p.y, p.z, level.random, 1, 0.02, 0.01);
                level.addParticle(com.projectzero.fx.Fx.spark(el.edge, 0.8F), p.x, p.y, p.z, v.x, v.y, v.z);
            } else {
                Vec3 v = out.scale(-0.08);
                level.addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE, p.x, p.y, p.z, v.x, v.y + 0.02, v.z);
                if (i % 2 == 0) level.addParticle(com.projectzero.fx.Fx.shard(el.edge, 0.8F), p.x, p.y, p.z, -v.x, 0.05, -v.z);
            }
        }
    }

    /**
     * A full-charge release (owner, 2026-12-06: big spells): a shockwave ring rolls out over the ground
     * from the caster's feet for everyone nearby; the caster's own screen gets a short white flash and
     * the manga-burst impact frames (each behind its own option).
     */
    private static void fullRelease(ClientLevel level, Entity e, ClientCastCache.Cast c, MagicElement el, Minecraft mc) {
        float reach = c.circle * (c.staff() ? 2.4F : 1.6F);
        ClientMagicFx.add(new com.projectzero.network.SpellFxPacket(com.projectzero.network.SpellFxPacket.KIND_RING,
                e.getX(), e.getY(), e.getZ(), 0, 0, 0, reach, el.edge, 14, 30));
        if (e != mc.player) return;
        if (ScreenShaders.enabled()) {
            ScreenShaders.burst(e.getEyePosition().add(e.getLookAngle().scale(MagicRenderer.circleDistance(false, c.staff(), c.circle))),
                    c.staff() ? 1F : 0.6F, true);
        } else if (com.projectzero.config.ClientConfig.SPELL_FLASHES.get()) {
            ClientMagicFx.flashTicks = ClientMagicFx.flashTotal = 3;
            ClientMagicFx.flashStrength = 0.35F;
        }
        ClientMagicFx.impactFrame(com.projectzero.magic.MagicRules.IMPACT_FRAME_TICKS);
    }

    /**
     * Ward panels in their element: a struck panel sheds its element's particles, a shattered one throws
     * shards and element bits outward (owner, 2026-12-06: everything in its element).
     */
    public static void tickWards() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.options.particles().get() == ParticleStatus.MINIMAL) return;
        for (var entry : ClientWardCache.all().entrySet()) {
            ClientWardCache.Ward w = entry.getValue();
            int n = w.hp.length;
            if (n == 0) continue;
            Entity e = level.getEntity(entry.getKey());
            if (e == null) continue;
            MagicElement el = MagicElement.byId(w.element);
            double step = com.projectzero.magic.MagicRules.WARD_ARC_DEGREES / n, half = com.projectzero.magic.MagicRules.WARD_ARC_DEGREES / 2;
            double radius = n > 3 ? 1.25 : 1.0;
            double yaw = Math.toRadians(e.getYRot());
            for (int i = 0; i < n; i++) {
                boolean hit = w.flash[i] == 1, shatter = w.shatter[i] == 1;
                if (!hit && !shatter) continue;
                // Panel centre, in the same frame the renderer uses (negative angles on the caster's left).
                double ang = Math.toRadians(-half + (i + 0.5) * step);
                double lx = -Math.sin(ang) * radius, lz = Math.cos(ang) * radius;
                double wx = lx * Math.cos(yaw) - lz * Math.sin(yaw), wz = lx * Math.sin(yaw) + lz * Math.cos(yaw);
                Vec3 p = new Vec3(e.getX() + wx, e.getY() + e.getBbHeight() * 0.55, e.getZ() + wz);
                Vec3 out = new Vec3(wx, 0, wz).normalize();
                int count = shatter ? 10 : 4;
                for (int j = 0; j < count; j++) {
                    double y = (level.random.nextDouble() - 0.5) * e.getBbHeight();
                    com.projectzero.fx.ElementParticles.burst(com.projectzero.fx.ElementParticles.client(level), el,
                            p.x, p.y + y, p.z, level.random, 1, 0.15, 0.01);
                    if (shatter) level.addParticle(com.projectzero.fx.Fx.shard(el.edge, 1.0F), p.x, p.y + y, p.z,
                            out.x * 0.2 + (level.random.nextDouble() - 0.5) * 0.1, 0.05, out.z * 0.2 + (level.random.nextDouble() - 0.5) * 0.1);
                }
            }
        }
    }

    /** The last charge tier, held: the pressure stage before a full release. */
    public static boolean pressure(ClientCastCache.Cast c) {
        return !c.ending() && c.phase == CastStatePacket.PHASE_CHARGING && c.maxTier >= 2 && c.tier >= c.maxTier;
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
            if (f.m.kind() == com.projectzero.network.SpellFxPacket.KIND_METEOR) {
                // A falling star sheds its element from the head every tick, and bursts where it lands.
                var m = f.m;
                float life = f.progress(0F);
                double ease = life * life;
                Vec3 head = new Vec3(m.x0(), m.y0(), m.z0()).lerp(new Vec3(m.x1(), m.y1(), m.z1()), ease);
                MagicElement el = byColor(m.rgb());
                burst(level, el, head, level.random, 2, m.width() * 0.5);
                if (f.age >= m.ticks() - 1 && !f.landed) {
                    f.landed = true;
                    burst(level, el, new Vec3(m.x1(), m.y1() + 0.3, m.z1()), level.random, 16, m.width() * 1.5);
                }
                continue;
            }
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
