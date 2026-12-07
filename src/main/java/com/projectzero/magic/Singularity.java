package com.projectzero.magic;

import com.projectzero.config.ServerConfig;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.skills.HitJuice;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A deployed singularity, God Wand style (owner, 2026-12-07: the destruction in the screenshots, "Deployed.
 * Click to collapse"). Used by Collapse Star (cast again to collapse) and Stone Crown's cage (collapses when
 * the cage closes).
 * <ol>
 *   <li>Deploy: a purple-black core with a spinning vortex. The ground round it rips loose, nearest first, and
 *       the blocks spiral into the core, leaving a hollow sphere; pink threads stretch from the core to the
 *       debris. Creatures are dragged in.</li>
 *   <li>Collapse: the core implodes, then blasts a large crater and flings everything it gathered outward.</li>
 * </ol>
 * The carving is an erase stream, so gamerules, protections and the block budget all apply.
 */
public final class Singularity {
    private Singularity() {}

    private static final class Active {
        final ServerPlayer caster;
        final ServerLevel level;
        final String spell;
        final Vec3 center;
        final double r, craterR, dmg;
        final MagicElement el;
        final List<Integer> gathered = new ArrayList<>();
        final List<Vec3> threads = new ArrayList<>();
        final long deployedAt;
        boolean collapsed;

        Active(ServerPlayer caster, String spell, Vec3 center, double r, double craterR, double dmg, MagicElement el) {
            this.caster = caster;
            this.level = caster.serverLevel();
            this.spell = spell;
            this.center = center;
            this.r = r;
            this.craterR = craterR;
            this.dmg = dmg;
            this.el = el;
            this.deployedAt = level.getGameTime();
        }

        double coreR() {
            return MagicRules.SINGULARITY_CORE + r * MagicRules.SINGULARITY_CORE_PER_RADIUS;
        }
    }

    private static final Map<UUID, Active> ACTIVE = new HashMap<>();

    public static boolean active(ServerPlayer p) {
        Active a = ACTIVE.get(p.getUUID());
        return a != null && !a.collapsed && a.level == p.serverLevel();
    }

    /**
     * Deploys a singularity at {@code center} that hollows a sphere of radius {@code r}, and collapses on its own
     * after {@code maxHold} ticks unless {@link #collapse} comes first; the collapse crater is {@code craterR}.
     */
    public static void deploy(ServerPlayer p, String spell, Vec3 center, double r, double craterR, double dmg, MagicElement el, int maxHold) {
        Active old = ACTIVE.get(p.getUUID());
        if (old != null && !old.collapsed) collapse(p);
        Active a = new Active(p, spell, center, r, craterR, dmg, el);
        ACTIVE.put(p.getUUID(), a);
        ServerLevel level = a.level;
        RandomSource rnd = level.getRandom();
        double core = a.coreR();
        int life = maxHold + 20;
        VoidFx.send(level, center, VoidFx.billboard(VoidFx.VORTEX, rnd.nextInt(256), center, null, core * 4.0, 0x101010 | 0xE0000000, life,
                VoidFx.GROW | VoidFx.SPIN));
        VoidFx.send(level, center, VoidFx.billboard(VoidFx.SMOKE, rnd.nextInt(256), center, null, core * 2.6, 0xD0000000 | 0x12041C, life,
                VoidFx.GROW | VoidFx.SPIN));
        VoidFx.send(level, center, VoidFx.orb(VoidFx.PURPLE, VoidFx.UNSTABLE + 1, center, null, core, VoidFx.TINT_PURPLE, life,
                VoidFx.GROW | VoidFx.PULSE));
        VoidFx.send(level, center, VoidFx.disc(VoidFx.SHOCK, rnd.nextInt(256), center, new Vec3(0.2, 1, 0.1), core * 3.2, VoidFx.TINT_PINK, life,
                VoidFx.GROW | VoidFx.SPIN));
        DreadSounds.windup(level, center, r * 4);
        DreadSounds.spell(level, center.x, center.y, center.z, SoundEvents.WARDEN_SONIC_CHARGE, 6F, 0.4F);

        // The sphere to hollow, nearest first; it rips out over the rip ticks.
        List<BlockPos> sphere = new ArrayList<>();
        int ri = (int) Math.ceil(r);
        BlockPos c = BlockPos.containing(center);
        for (int dx = -ri; dx <= ri; dx++) for (int dy = -ri; dy <= ri; dy++) for (int dz = -ri; dz <= ri; dz++) {
            if (dx * dx + dy * dy + dz * dz > r * r) continue;
            sphere.add(c.offset(dx, dy, dz));
        }
        sphere.sort(Comparator.comparingInt(b -> b.distManhattan(c) * 0 + (int) b.distSqr(c)));
        BlockBlast.Stream carve = BlockBlast.stream(p, spell, center, el, MagicRules.BLAST_HARDNESS_ULTIMATE, MagicRules.BLAST_ULT_MAX_BLOCKS);
        int rip = MagicRules.SINGULARITY_RIP_TICKS;
        int visuals = Math.max(40, ServerConfig.maxDebris() / 3);
        int perTick = Math.max(1, visuals / rip);
        int[] cursor = {0};
        for (int t = 0; t <= maxHold; t++) {
            final int tt = t;
            MagicScheduler.later(t, () -> {
                if (a.collapsed || ACTIVE.get(p.getUUID()) != a || p.serverLevel() != level) return;
                if (tt < rip) {
                    double reach = r * (tt + 1) / (double) rip;
                    List<BlockPos> batch = new ArrayList<>();
                    while (cursor[0] < sphere.size() && sphere.get(cursor[0]).distSqr(c) <= reach * reach) {
                        BlockPos b = sphere.get(cursor[0]++);
                        if (!level.isLoaded(b)) continue;
                        BlockState st = level.getBlockState(b);
                        if (st.isAir()) continue;
                        batch.add(b);
                    }
                    if (carve != null) carve.add(batch);
                    // The ripped blocks spiral in: a sample of them as tumbling visuals.
                    for (int k = 0; k < perTick && !batch.isEmpty(); k++) {
                        BlockPos b = batch.get(rnd.nextInt(batch.size()));
                        BlockState st = level.getBlockState(b);
                        if (st.isAir() || !st.getFluidState().isEmpty()) continue;
                        Vec3 from = Vec3.atCenterOf(b);
                        int id = Block.getId(st);
                        a.gathered.add(id);
                        if (a.threads.size() < 24) a.threads.add(from); else a.threads.set(rnd.nextInt(24), from);
                        ModNetwork.sendNear(level, b, new SpellFxPacket(SpellFxPacket.KIND_SPIRAL, from.x, from.y, from.z, center.x, center.y, center.z,
                                0.5F + rnd.nextFloat() * 0.6F, 20 + rnd.nextInt(20), maxHold + 40 - tt, id));
                    }
                    if (tt == rip - 1 && carve != null) carve.close();
                }
                // Pink threads from the core to the debris.
                if (tt % 2 == 0 && !a.threads.isEmpty()) {
                    for (int k = 0; k < 3; k++) {
                        Vec3 to = a.threads.get(rnd.nextInt(a.threads.size()));
                        Vec3 mid = center.add(to.subtract(center).scale(0.3 + 0.4 * rnd.nextDouble()));
                        VoidFx.send(level, center, VoidFx.strip(VoidFx.FLOW, rnd.nextInt(256), center, mid, 0.25 + core * 0.06, VoidFx.TINT_PINK, 4, VoidFx.FADE));
                    }
                }
                pull(a, tt);
                if (tt % 20 == 0) DreadSounds.spell(level, center.x, center.y, center.z, SoundEvents.PORTAL_AMBIENT, 4F, 0.4F);
                if (tt == maxHold) collapse(p);
            });
        }
    }

    /** Creatures in range are dragged towards the core and hurt a little. */
    private static void pull(Active a, int t) {
        double reach = a.r * 1.6;
        for (LivingEntity e : a.level.getEntitiesOfClass(LivingEntity.class, new AABB(a.center, a.center).inflate(reach),
                e -> e != a.caster && MagicDamage.canHit(a.caster, e))) {
            Vec3 in = a.center.subtract(e.position());
            double d = in.length();
            if (d > reach || d < 0.5) continue;
            Vec3 v = in.normalize().scale(Math.min(0.6, 0.12 + 2.0 / d));
            e.setDeltaMovement(e.getDeltaMovement().scale(0.6).add(v));
            e.hurtMarked = true;
            if (t % 10 == 0) MagicDamage.hit(a.caster, e, a.dmg * MagicRules.SINGULARITY_PULL_DAMAGE, 2, a.el, null, HitJuice.Weight.LIGHT);
        }
    }

    /** Collapses this caster's singularity; false if none is up. */
    public static boolean collapse(ServerPlayer p) {
        Active a = ACTIVE.get(p.getUUID());
        if (a == null || a.collapsed) return false;
        a.collapsed = true;
        ACTIVE.remove(p.getUUID());
        ServerLevel level = a.level;
        RandomSource rnd = level.getRandom();
        Vec3 c = a.center;
        double core = a.coreR();
        // Implode: the core shrinks to nothing, the light pulls in.
        VoidFx.send(level, c, new SpellFxPacket(SpellFxPacket.KIND_VOID, c.x, c.y, c.z, 0, 0, 0, (float) (core * 6), 0, 0, 0));
        ModNetwork.sendNear(level, BlockPos.containing(c), new SpellFxPacket(SpellFxPacket.KIND_SPIRAL, c.x, c.y, c.z, 0, 0, 0,
                (float) (a.r * 2), 0, 0, -1));
        VoidFx.send(level, c, VoidFx.orb(VoidFx.PURPLE, VoidFx.UNSTABLE + 3, c, null, core * 1.3, VoidFx.TINT_PURPLE, MagicRules.SINGULARITY_IMPLODE_TICKS,
                VoidFx.SHRINK | VoidFx.PULSE));
        VoidFx.send(level, c, VoidFx.billboard(VoidFx.RAYS, rnd.nextInt(256), c, null, core * 5, VoidFx.TINT_PINK, MagicRules.SINGULARITY_IMPLODE_TICKS,
                VoidFx.SHRINK));
        DreadSounds.spell(level, c.x, c.y, c.z, SoundEvents.BEACON_DEACTIVATE, 6F, 0.4F);
        DreadSounds.spell(level, c.x, c.y, c.z, SoundEvents.WARDEN_SONIC_CHARGE, 6F, 0.8F);
        MagicScheduler.later(MagicRules.SINGULARITY_IMPLODE_TICKS, () -> {
            if (a.caster.serverLevel() != level) return;
            double cr = a.craterR;
            VoidFx.send(level, c, VoidFx.billboard(VoidFx.RAYS, rnd.nextInt(256), c, null, cr * 1.4, VoidFx.TINT_VIOLET_WHITE, 14, VoidFx.FADE));
            VoidFx.send(level, c, VoidFx.disc(VoidFx.SHOCK, rnd.nextInt(256), c, new Vec3(0, 1, 0), cr * 2.2, VoidFx.TINT_PURPLE, 24, VoidFx.GROW | VoidFx.FADE));
            VoidFx.send(level, c, VoidFx.orb(VoidFx.PURPLE, VoidFx.BURSTING, c, null, cr * 0.6, VoidFx.TINT_PURPLE, 12, VoidFx.GROW | VoidFx.FADE));
            for (int i = 0; i < 10; i++) {
                double ang = rnd.nextDouble() * Math.PI * 2, d = cr * (0.4 + rnd.nextDouble());
                VoidFx.send(level, c, VoidFx.billboard(VoidFx.SMOKE, rnd.nextInt(256), c.add(Math.cos(ang) * d, rnd.nextDouble() * cr * 0.4, Math.sin(ang) * d),
                        null, cr * 0.6, 0xB0000000 | 0x2A0E40, 100, VoidFx.GROW | VoidFx.FADE));
            }
            ModNetwork.sendToTrackingAndSelf(a.caster, new SpellFxPacket(SpellFxPacket.KIND_RING, c.x, c.y, c.z, 0, 1, 0, (float) (cr * 2.6), VoidFx.TINT_PURPLE, 34, 100));
            for (ServerPlayer near : level.players()) {
                if (near.distanceToSqr(c) < 200 * 200) ModNetwork.sendToPlayer(near, new SpellFxPacket(SpellFxPacket.KIND_FLASH,
                        c.x, c.y, c.z, 0, 0, 0, 1.0F, 0xFFFFFF, 10, 0));
            }
            // Everything it gathered is flung out.
            int n = Math.min(a.gathered.size(), Math.max(40, ServerConfig.maxDebris() / 2));
            for (int i = 0; i < n; i++) {
                Vec3 dir = new Vec3(rnd.nextGaussian(), Math.abs(rnd.nextGaussian()) * 0.8 + 0.2, rnd.nextGaussian()).normalize();
                Vec3 from = c.add(dir.scale(core * 1.5));
                Vec3 v = dir.scale(0.9 + rnd.nextDouble() * 1.8);
                ModNetwork.sendNear(level, BlockPos.containing(c), new SpellFxPacket(SpellFxPacket.KIND_DEBRIS, from.x, from.y, from.z, v.x, v.y, v.z,
                        0.5F + rnd.nextFloat() * 0.6F, 0, 50 + rnd.nextInt(40), a.gathered.get(rnd.nextInt(a.gathered.size()))));
            }
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(cr * 1.2),
                    e -> MagicDamage.canHit(a.caster, e) && e.distanceToSqr(c) <= cr * cr * 1.44)) {
                ImpactFrames.onHit(a.caster, e, MagicDamage.hit(a.caster, e, a.dmg, 40, a.el, null, HitJuice.Weight.FINISHER));
                Vec3 out = e.position().subtract(c);
                out = out.lengthSqr() < 1.0E-3 ? new Vec3(0, 1, 0) : out.normalize();
                e.push(out.x * 2.5, 1.2, out.z * 2.5);
                e.hurtMarked = true;
            }
            ImpactFrames.trigger(a.caster, c);
            DreadSounds.release(level, c, a.el, DreadSounds.Tier.ULT);
            BlockBlast.crater(a.caster, a.spell, c, cr, a.el, MagicRules.BLAST_HARDNESS_ULTIMATE, MagicRules.BLAST_ULT_MAX_RADIUS,
                    MagicRules.BLAST_ULT_MAX_BLOCKS, false);
        });
        return true;
    }

    public static void clear(ServerPlayer p) {
        ACTIVE.remove(p.getUUID());
    }

    public static void clearAll() {
        ACTIVE.clear();
    }
}
