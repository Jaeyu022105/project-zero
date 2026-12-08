package com.projectzero.magic;

import com.projectzero.fx.Fx;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.skills.HitJuice;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Beams that swell the longer they are held (owner, 2026-12-07: "that same scale and destructive capability
 * to our existing magics", after the Staff of Condensed Ruin's beam). Thin for 35 ticks, then ×1.026 a tick
 * up to radius 35 at level 200; they bore everything they touch out to the server's max range. Used by the
 * channelled beams (each tick of the channel), full-charge one-shot beams (they linger after firing and
 * follow your gaze) and the legendary beams (while the item is held).
 */
public final class SwellBeam {
    private SwellBeam() {}

    /** Radius after {@code held} ticks. */
    public static double radius(int level, boolean wand, int held, double start) {
        double cap = MagicRules.SWELL_MAX_RADIUS * MagicRules.terrainLevelFactor(level) * (wand ? MagicRules.WAND_SPELL_SCALE : 1.0);
        if (held < MagicRules.SWELL_GROW_AFTER) return Math.min(start, cap);
        return Math.max(start, Math.min(cap, start * Math.pow(MagicRules.SWELL_GROWTH, held - MagicRules.SWELL_GROW_AFTER)));
    }

    /**
     * One tick of a swelling beam from {@code from} along {@code dir}: hits on its line every few ticks,
     * the beam drawn, and the bore. Returns where it ends.
     */
    public static Vec3 tick(ServerPlayer p, String spell, int held, Vec3 from, Vec3 dir, double r, MagicElement el,
                            int rgb, double dmg, boolean draw) {
        ServerLevel level = p.serverLevel();
        Vec3 d = dir.normalize();
        double range = MagicRules.aimRange();
        Vec3 hit = ElementBlast.farHit(p, from, d, range);
        Vec3 end = hit != null ? hit : from.add(d.scale(range));
        if (dmg > 0 && held % MagicRules.SWELL_HIT_EVERY == 0) {
            for (LivingEntity e : MagicSpells.beamTargets(p, from, end, Math.max(0.6, r), 32)) {
                e.invulnerableTime = 0;
                MagicDamage.hit(p, e, dmg, 1.0, el, null, HitJuice.Weight.LIGHT);
            }
        }
        if (draw) {
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BEAM, from.x, from.y, from.z, end.x, end.y, end.z,
                    (float) Math.max(0.15, r), rgb, 3, held >= MagicRules.SWELL_GROW_AFTER ? 3 : 1));
            level.sendParticles(Fx.glow(el.core, (float) Math.min(8.0, 1.0 + r * 0.6)), end.x, end.y, end.z, 2, r * 0.2, r * 0.2, r * 0.2, 0);
        }
        dig(p, spell, held, from, d, hit, r, el);
        return end;
    }

    /** It bores on from where it touches, as wide as it is (wider than a trench: a crater a second). */
    public static void dig(ServerPlayer p, String spell, int held, Vec3 from, Vec3 d, Vec3 hit, double r, MagicElement el) {
        if (hit == null || held % MagicRules.SWELL_DIG_EVERY != 0 || !BlockBlast.enabled(p.serverLevel(), spell)) return;
        double left = MagicRules.aimRange() - hit.distanceTo(from);
        if (left <= 1) return;
        ElementBlast.trench(p, spell, hit.subtract(d.scale(0.5)), d, Math.min(MagicRules.SWELL_DIG, left),
                Math.max(1.2, Math.min(r, MagicRules.BLAST_TUNNEL_MAX_RADIUS)), el);
        if (r > MagicRules.BLAST_TUNNEL_MAX_RADIUS && held % MagicRules.SWELL_CRATER_EVERY == 0) {
            ElementBlast.crater(p, spell, hit, r, el);
        }
    }

    /**
     * A full-charge one-shot beam lingers {@link MagicRules#SWELL_LINGER_TICKS} after it fires, from the
     * caster along their gaze, swelling as it goes. {@code startHeld} skips the thin phase already spent charging.
     */
    public static void linger(CastContext c, String spell, double dmg, int startHeld) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        boolean wand = c.wand();
        int lvl = c.level();
        double start = Math.max(MagicRules.SWELL_START_RADIUS, ElementBlast.trenchRadius(c) * 0.5);
        for (int i = 1; i <= MagicRules.SWELL_LINGER_TICKS; i++) {
            final int held = startHeld + i;
            final boolean last = i == MagicRules.SWELL_LINGER_TICKS;
            MagicScheduler.later(i, () -> {
                if (!p.isAlive() || p.serverLevel() != level || p.isRemoved()) return;
                double r = radius(lvl, wand, held, start);
                Vec3 eye = p.getEyePosition();
                Vec3 from = eye.add(p.getLookAngle().scale(1.2)).add(0, -0.2, 0);
                tick(p, spell, held, from, p.getLookAngle(), r, el, el.edge, dmg, true);
                if (held % 20 == 0) DreadSounds.play(level, from, DreadSounds.element(el), (float) (1.5 + r * 0.2), 0.8F);
                if (last) DreadSounds.release(level, from, el, DreadSounds.tierOf(r));
            });
        }
    }
}
