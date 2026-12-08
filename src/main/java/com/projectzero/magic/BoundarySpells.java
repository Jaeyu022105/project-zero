package com.projectzero.magic;

import com.projectzero.ProjectZero;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.skills.HitJuice;
import com.projectzero.skills.SkillService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static com.projectzero.magic.ArcanaKit.*;

/**
 * Batch 3, boundaries and projection (owner, 2026-12-06; our own spells at the reference mods' scale).
 * <ul>
 *   <li>Warding Bell: a ringing dome; foes are thrown out, hostile shots inside vanish.</li>
 *   <li>Siphon Ring: a ring that drinks the foes inside and pours it into your mana.</li>
 *   <li>Veil Wall: a cylinder of ward around you no foe or shot can cross.</li>
 *   <li>Heavy Ground: a zone where foes are crushed to the floor and fliers fall.</li>
 *   <li>Turnabout Ring: shots that reach you turn round and fly back at their shooter.</li>
 *   <li>Earthen Keep: a ring of stone walls rises around you, then crumbles.</li>
 *   <li>Hushed Gate: a silent zone; foes inside are weakened and slowed, enemy spells inside fizzle.</li>
 *   <li>Reinforce, Mana Forging, Armory Bow, Blink Blades, The Drowned Blade (projection): strengthen
 *       yourself, conjure an orbiting blade, fire a sword as an arrow, ring a foe with blades, drop a
 *       giant sword from the sky.</li>
 * </ul>
 */
public final class BoundarySpells {
    private BoundarySpells() {}

    static final String[] IDS = {"warding_bell", "siphon_ring", "veil_wall", "heavy_ground", "turnabout_ring",
            "earthen_keep", "hushed_gate", "reinforce", "mana_forging", "armory_bow", "blink_blades", "drowned_blade"};

    static void registerAll() {
        reg(id("warding_bell"), BoundarySpells::wardingBell);
        reg(id("siphon_ring"), BoundarySpells::siphonRing);
        reg(id("veil_wall"), BoundarySpells::veilWall);
        reg(id("heavy_ground"), BoundarySpells::heavyGround);
        reg(id("turnabout_ring"), BoundarySpells::turnaboutRing);
        reg(id("earthen_keep"), BoundarySpells::earthenKeep);
        reg(id("hushed_gate"), BoundarySpells::hushedGate);
        reg(id("reinforce"), BoundarySpells::reinforce);
        reg(id("mana_forging"), BoundarySpells::manaForging);
        reg(id("armory_bow"), BoundarySpells::armoryBow);
        reg(id("blink_blades"), BoundarySpells::blinkBlades);
        reg(id("drowned_blade"), BoundarySpells::drownedBlade);
    }

    private static ResourceLocation id(String path) {
        return ProjectZero.id(path);
    }

    // ---- boundaries ----

    private static boolean wardingBell(CastContext c) {
        ServerPlayer p = c.player();
        MagicElement el = c.spec().element();
        Vec3 center = p.position();
        double r = c.area(d(c, "radius", 7.0));
        int ticks = i(c, "duration_ticks", 240);
        fx(p, SpellFxPacket.KIND_DOME, center, Vec3.ZERO, r, el.edge, ticks, el.ordinal());
        groundCircle(p, center, r, el, ticks);
        sound(p.serverLevel(), center, SoundEvents.BELL_BLOCK, 2.0F, 0.6F);
        every(p, ticks, age -> {
            for (LivingEntity e : foes(p, center, r)) {
                Vec3 out = e.position().subtract(center).multiply(1, 0, 1);
                out = out.lengthSqr() < 1.0E-3 ? new Vec3(1, 0, 0) : out.normalize();
                push(e, out.scale(0.6).add(0, 0.2, 0));
                if (age % 10 == 0) MagicDamage.hit(p, e, c.damage(2.0), 4, el, null, HitJuice.Weight.LIGHT);
            }
            for (Projectile s : shots(p, center, r)) {
                p.serverLevel().sendParticles(ParticleTypes.END_ROD, s.getX(), s.getY(), s.getZ(), 4, 0.1, 0.1, 0.1, 0.02);
                s.discard();
            }
            if (age % 40 == 0) {
                sound(p.serverLevel(), center, SoundEvents.BELL_RESONATE, 0.8F, 1.2F);
                ring(p, center.add(0, 0.2, 0), r * 0.3, r, el, 14);
            }
        }, null);
        return true;
    }

    private static boolean siphonRing(CastContext c) {
        ServerPlayer p = c.player();
        MagicElement el = c.spec().element();
        Vec3 center = ground(p.serverLevel(), aimSpot(p, d(c, "reach", 24.0)));
        double r = c.area(d(c, "radius", 7.0));
        int ticks = i(c, "duration_ticks", 160);
        double dmg = c.damage(d(c, "tick_damage", 2.0));
        groundCircle(p, center, r, el, ticks);
        sound(p.serverLevel(), center, SoundEvents.BEACON_ACTIVATE, 1.2F, 0.6F);
        every(p, ticks, age -> {
            if (age % 20 != 10) return;
            double drunk = 0;
            for (LivingEntity e : foes(p, center, r)) {
                if (MagicDamage.hit(p, e, dmg, 2, el, null, HitJuice.Weight.LIGHT)) {
                    drunk += dmg;
                    beam(p, e.position().add(0, e.getBbHeight() * 0.5, 0), p.position().add(0, 1.2, 0), 0.12, el, 10);
                }
            }
            if (drunk > 0) {
                SkillService.setMana(p, SkillService.get(p).rawMana() + drunk * MagicRules.SIPHON_MANA_PER_DAMAGE);
                sound(p.serverLevel(), p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 1.6F);
            }
        }, null);
        return true;
    }

    private static boolean veilWall(CastContext c) {
        ServerPlayer p = c.player();
        MagicElement el = c.spec().element();
        double r = c.area(d(c, "radius", 5.5));
        int ticks = i(c, "duration_ticks", 200);
        sound(p.serverLevel(), p.position(), SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.2F, 1.4F);
        every(p, ticks, age -> {
            Vec3 center = p.position();
            if (age % 10 == 0) {
                for (int h = 0; h < 4; h++) ring(p, center.add(0, h * 1.2, 0), r - 0.05, r, el, 12);
            }
            // Nothing crosses: foes stay out, shots die on the wall.
            for (LivingEntity e : foes(p, center, r + 0.6)) {
                Vec3 out = e.position().subtract(center).multiply(1, 0, 1);
                double dist = out.length();
                out = dist < 1.0E-3 ? new Vec3(1, 0, 0) : out.scale(1 / dist);
                if (dist < r + 0.6) {
                    ArcanaKit.teleport(e, new Vec3(center.x + out.x * (r + 0.8), e.getY(), center.z + out.z * (r + 0.8)));
                    push(e, out.scale(0.4));
                }
            }
            for (Projectile s : shots(p, center, r + 1.5)) {
                if (s.distanceToSqr(center) > (r - 1) * (r - 1)) {
                    p.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, s.getX(), s.getY(), s.getZ(), 6, 0.1, 0.1, 0.1, 0.05);
                    s.discard();
                }
            }
        }, null);
        return true;
    }

    private static boolean heavyGround(CastContext c) {
        ServerPlayer p = c.player();
        MagicElement el = c.spec().element();
        Vec3 center = ground(p.serverLevel(), aimSpot(p, d(c, "reach", 32.0)));
        double r = c.area(d(c, "radius", 8.0));
        int ticks = i(c, "duration_ticks", 160);
        groundCircle(p, center, r, el, ticks);
        ring(p, center, 0.5, r, el, 16);
        sound(p.serverLevel(), center, SoundEvents.ANVIL_LAND, 1.4F, 0.5F);
        every(p, ticks, age -> {
            for (LivingEntity e : foes(p, center.add(0, 4, 0), r + 4)) {
                if (Math.abs(e.getX() - center.x) > r || Math.abs(e.getZ() - center.z) > r) continue;
                Vec3 v = e.getDeltaMovement();
                e.setDeltaMovement(v.x * 0.5, Math.min(v.y, 0) - 0.25, v.z * 0.5);
                e.hurtMarked = true;
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 3, false, false));
                if (age % 20 == 0) {
                    MagicDamage.hit(p, e, c.damage(e.onGround() ? 2.0 : 5.0), 6, el, null, HitJuice.Weight.LIGHT);
                    p.serverLevel().sendParticles(ParticleTypes.CRIT, e.getX(), e.getY(), e.getZ(), 6, 0.3, 0.05, 0.3, 0.02);
                }
            }
        }, null);
        return true;
    }

    private static boolean turnaboutRing(CastContext c) {
        ServerPlayer p = c.player();
        MagicElement el = c.spec().element();
        double r = c.area(d(c, "radius", 4.5));
        int ticks = i(c, "duration_ticks", 140);
        sound(p.serverLevel(), p.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.4F, 0.8F);
        every(p, ticks, age -> {
            Vec3 center = p.position().add(0, 1, 0);
            if (age % 8 == 0) ring(p, p.position().add(0, 1.0, 0), r - 0.1, r, el, 10);
            for (Projectile s : shots(p, center, r)) {
                Vec3 v = s.getDeltaMovement();
                if (v.dot(center.subtract(s.position())) <= 0) continue; // already leaving
                var shooter = s.getOwner();
                Vec3 back = shooter != null ? shooter.position().add(0, shooter.getBbHeight() * 0.5, 0).subtract(s.position()).normalize()
                        : v.scale(-1).normalize();
                s.setOwner(p);
                s.setDeltaMovement(back.scale(Math.max(1.4, v.length() * 1.2)));
                s.hurtMarked = true;
                p.serverLevel().sendParticles(ParticleTypes.END_ROD, s.getX(), s.getY(), s.getZ(), 6, 0.1, 0.1, 0.1, 0.05);
                sound(p.serverLevel(), s.position(), SoundEvents.AMETHYST_BLOCK_HIT, 1.0F, 1.6F);
            }
        }, null);
        return true;
    }

    private static boolean earthenKeep(CastContext c) {
        ServerPlayer p = c.player();
        MagicElement el = c.spec().element();
        ServerLevel level = p.serverLevel();
        double r = c.area(d(c, "radius", 5.0));
        int height = i(c, "height", 4);
        int life = i(c, "duration_ticks", 400);
        BlockState wall = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState top = Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        Vec3 center = p.position();
        int steps = (int) Math.ceil(2 * Math.PI * r * 1.3);
        List<BlockPos> ring = new ArrayList<>();
        for (int k = 0; k < steps; k++) {
            double a = k * 2 * Math.PI / steps;
            BlockPos base = BlockPos.containing(center.x + Math.cos(a) * r, center.y, center.z + Math.sin(a) * r);
            if (!ring.contains(base)) ring.add(base);
        }
        for (int h = 0; h < height; h++) {
            final int row = h;
            MagicScheduler.later(2 + h * 3, () -> {
                for (BlockPos b : ring) {
                    BlockPos at = ArcanaKit.groundPos(level, b).above(row);
                    if (tempBlock(p, at, row == height - 1 && (b.getX() + b.getZ()) % 2 == 0 ? top : wall, life - row * 3)) {
                        level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, wall),
                                at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.05);
                    }
                }
                sound(level, center, SoundEvents.STONE_PLACE, 1.6F, 0.5F + row * 0.1F);
            });
        }
        ring(p, center, 0.5, r, el, 14);
        sound(level, center, SoundEvents.RAVAGER_ROAR, 0.6F, 0.4F);
        return true;
    }

    private static boolean hushedGate(CastContext c) {
        ServerPlayer p = c.player();
        MagicElement el = c.spec().element();
        Vec3 center = ground(p.serverLevel(), aimSpot(p, d(c, "reach", 28.0)));
        double r = c.area(d(c, "radius", 8.0));
        int ticks = i(c, "duration_ticks", 200);
        groundCircle(p, center, r, el, ticks);
        sound(p.serverLevel(), center, SoundEvents.SCULK_SHRIEKER_SHRIEK, 0.8F, 0.6F);
        every(p, ticks, age -> {
            for (LivingEntity e : foes(p, center, r)) {
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 2, false, false));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1, false, false));
                if (e instanceof ServerPlayer other) CastService.clear(other); // no spell finishes inside
            }
            for (Projectile s : shots(p, center, r)) {
                if (s instanceof SpellProjectileEntity || age % 2 == 0) {
                    p.serverLevel().sendParticles(ParticleTypes.SMOKE, s.getX(), s.getY(), s.getZ(), 4, 0.1, 0.1, 0.1, 0.01);
                    s.discard();
                }
            }
            if (age % 30 == 0) ring(p, center.add(0, 0.1, 0), r, r * 0.2, el, 20);
        }, null);
        return true;
    }

    // ---- projection ----

    private static boolean reinforce(CastContext c) {
        ServerPlayer p = c.player();
        int ticks = i(c, "duration_ticks", 400);
        int amp = c.fullCast() ? 1 : 0;
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, ticks, 1 + amp));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, amp));
        p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, ticks, 1));
        ring(p, p.position(), 0.3, 2.5, c.spec().element(), 14);
        p.serverLevel().sendParticles(ParticleTypes.ENCHANT, p.getX(), p.getY(1.0), p.getZ(), 40, 0.4, 0.8, 0.4, 0.6);
        sound(p.serverLevel(), p.position(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1.2F, 0.7F);
        return true;
    }

    private static boolean manaForging(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        int ticks = i(c, "duration_ticks", 400);
        int count = i(c, "blades", 3);
        double dmg = c.damage(d(c, "damage", 7.0));
        List<SpellProjectileEntity> blades = new ArrayList<>();
        for (int k = 0; k < count; k++) {
            SpellProjectileEntity b = SpellProjectileEntity.create(level, p, el, 1.1F, 0F, 0F, 0, ticks + 20)
                    .kind(SpellProjectileEntity.KIND_WEAPON).model(k * 3 + 2).hold(true);
            b.setPos(p.position().add(0, 1.5, 0));
            level.addFreshEntity(b);
            blades.add(b);
        }
        long[] lastStrike = new long[count];
        sound(level, p.position(), SoundEvents.ANVIL_USE, 0.8F, 1.6F);
        every(p, ticks, age -> {
            for (int k = 0; k < blades.size(); k++) {
                SpellProjectileEntity b = blades.get(k);
                if (!b.isAlive()) continue;
                double a = age * 0.12 + k * 2 * Math.PI / blades.size();
                Vec3 orbit = p.position().add(Math.cos(a) * 1.6, 1.6 + 0.2 * Math.sin(age * 0.2 + k), Math.sin(a) * 1.6);
                b.setPos(orbit);
                b.setYRot((float) Math.toDegrees(-a));
                if (age - lastStrike[k] < 16) continue;
                for (LivingEntity e : foes(p, p.position(), 5.0)) {
                    if (MagicDamage.hit(p, e, dmg, 8, el, null, HitJuice.Weight.LIGHT)) {
                        beam(p, orbit, e.position().add(0, e.getBbHeight() * 0.5, 0), 0.15, el, 5);
                        sound(level, e.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.4F);
                        lastStrike[k] = age;
                        break;
                    }
                }
            }
        }, () -> blades.forEach(SpellProjectileEntity::discard));
        return true;
    }

    private static boolean armoryBow(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        float size = (float) (c.size(d(c, "size", 1.6)));
        double dmg = c.damage(d(c, "damage", 16.0));
        double blast = c.area(d(c, "blast_radius", 3.0));
        SpellProjectileEntity sword = SpellProjectileEntity.create(level, p, el, size, (float) dmg, 30F, 6, i(c, "life_ticks", 60))
                .kind(SpellProjectileEntity.KIND_WEAPON).model(4);
        Vec3 from = c.castOrigin();
        Vec3 dir = aimSpot(p, 120).subtract(from).normalize();
        sword.setPos(from);
        sword.launch(dir.scale(d(c, "speed", 3.4)));
        sword.onImpact(e -> {
            Vec3 at = e.position();
            for (LivingEntity f : foes(p, at, blast)) {
                ImpactFrames.onHit(p, f, MagicDamage.hit(p, f, dmg * 0.6, 20, el, null, HitJuice.Weight.HEAVY));
            }
            ring(p, at, 0.5, blast * 1.6, el, 12);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
            sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 1.6F, 0.9F);
            ElementBlast.crater(p, "armoryBow", at, ElementBlast.radius(p, ElementBlast.Tier.MID), el);
        });
        level.addFreshEntity(sword);
        fx(p, SpellFxPacket.KIND_BEAM, from, from.add(dir.scale(6)), 0.3, el.edge, 6, 3);
        sound(level, from, SoundEvents.CROSSBOW_SHOOT, 1.6F, 0.6F);
        return true;
    }

    private static boolean blinkBlades(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        LivingEntity target = lookTarget(p, d(c, "reach", 40.0));
        Vec3 at = target != null ? target.position().add(0, target.getBbHeight() * 0.5, 0) : aimSpot(p, 40);
        int n = i(c, "blades", 8);
        double dmg = c.damage(d(c, "damage", 6.0));
        RandomSource rnd = level.getRandom();
        for (int k = 0; k < n; k++) {
            double a = k * 2 * Math.PI / n;
            Vec3 spot = at.add(Math.cos(a) * 4.0, 1.0 + rnd.nextDouble() * 1.5, Math.sin(a) * 4.0);
            SpellProjectileEntity b = SpellProjectileEntity.create(level, p, el, 1.0F, (float) dmg, 10F, 1, 40)
                    .kind(SpellProjectileEntity.KIND_WEAPON).model(rnd.nextInt(64)).hold(true);
            b.setPos(spot);
            Vec3 in = at.subtract(spot).normalize();
            BladeStream.face(b, in);
            level.addFreshEntity(b);
            fx(p, SpellFxPacket.KIND_CONJURE, spot, in, 0.5, el.edge, 14, el.ordinal() | (Math.min(15, 6 + k / 2) << 4) | (p.getId() << 8));
            MagicScheduler.later(8 + k / 2, () -> {
                if (!b.isAlive()) return;
                // Tip on the target (led by its speed), one after another round the ring.
                Vec3 aimAt = target != null && target.isAlive()
                        ? target.position().add(0, target.getBbHeight() * 0.5, 0).add(target.getDeltaMovement().scale(2)) : at;
                BladeStream.face(b, aimAt.subtract(b.position()));
                b.hold(false);
                b.launch(aimAt.subtract(b.position()).normalize().scale(2.2));
            });
        }
        sound(level, at, SoundEvents.ILLUSIONER_CAST_SPELL, 1.4F, 1.2F);
        return true;
    }

    private static boolean drownedBlade(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        Vec3 at = ground(level, aimSpot(p, d(c, "reach", 64.0)));
        double r = c.area(d(c, "radius", 7.0));
        double dmg = c.damage(d(c, "damage", 40.0));
        int fall = i(c, "fall_ticks", 30);
        Vec3 top = at.add(0, 40, 0);
        SpellProjectileEntity blade = SpellProjectileEntity.create(level, p, el, (float) (d(c, "size", 7.0)), 0F, 0F, 0, fall + 30)
                .kind(SpellProjectileEntity.KIND_WEAPON).model(4).hold(true);
        blade.setPos(top);
        blade.setXRot(-90F);
        blade.xRotO = -90F;
        level.addFreshEntity(blade);
        groundCircle(p, at, r, el, fall + 20);
        fx(p, SpellFxPacket.KIND_SKY, top.add(0, 4, 0), Vec3.ZERO, r * 1.2, el.edge, fall + 20, el.ordinal());
        sound(level, at, SoundEvents.ELDER_GUARDIAN_CURSE, 1.0F, 0.5F);
        MagicScheduler.later(12, () -> {
            if (!blade.isAlive()) return;
            blade.hold(false);
            blade.launch(new Vec3(0, -40.0 / (fall - 12), 0));
        });
        MagicScheduler.later(fall, () -> {
            blade.hold(true);
            blade.setPos(at.add(0, 3.0, 0));
            for (LivingEntity e : foes(p, at, r)) {
                ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg, 40, el, null, HitJuice.Weight.FINISHER));
                push(e, e.position().subtract(at).normalize().scale(1.2).add(0, 0.8, 0));
            }
            ImpactFrames.trigger(p, at);
            ring(p, at, 1, r * 2, el, 18);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 1, at.z, 3, 2, 0.5, 2, 0);
            sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.5F);
            sound(level, at, SoundEvents.ANVIL_LAND, 2.0F, 0.4F);
            ElementBlast.crater(p, "drownedBlade", at, ElementBlast.radius(p, ElementBlast.Tier.ULT) * 0.9, el);
        });
        return true;
    }

    static Vec3 aimSpot(ServerPlayer p, double range) {
        return GrandSpells.aim(p, range);
    }
}
