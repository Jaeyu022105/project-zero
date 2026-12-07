package com.projectzero.magic;

import com.projectzero.ProjectZero;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.skills.HitJuice;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.projectzero.magic.ArcanaKit.*;

/**
 * Batch 4 (owner, 2026-12-06: "do the same for God Wand too"): our own spells at the scale and feel
 * of the owner's second reference mod, with our own names, mechanics and art.
 * <ul>
 *   <li>Starheart Nova (Sun ultimate): the ground around the target tears loose and rises into a
 *       ring of stone around a growing sun, then everything detonates.</li>
 *   <li>Watcher's Gate (Arcane ultimate): a great circle opens in the sky over you and fires lances of
 *       light wherever you look, until it closes or you sneak.</li>
 *   <li>Stone Crown (Geomancy): rip the ground up into a crown of orbiting blocks, then cast again:
 *       volley them at the crosshair, sneak to cage a foe in monoliths, or cast in the air to dive
 *       like a meteor. In the air the crown spreads into wings you glide on.</li>
 *   <li>Skywalk (Spatial): for a while a road of light forms under your feet wherever you walk, air
 *       included. Sneak to drop through.</li>
 *   <li>Hanging Armory (Conjuration ultimate): dozens of swords fill the sky behind you and fall on what
 *       you look at in waves; sneak to drop them all at once.</li>
 * </ul>
 */
public final class WorldbreakerSpells {
    private WorldbreakerSpells() {}

    static final String[] IDS = {"starheart_nova", "watchers_gate", "stone_crown", "skywalk", "hanging_armory"};

    static void registerAll() {
        reg(id("starheart_nova"), WorldbreakerSpells::starheartNova);
        reg(id("watchers_gate"), WorldbreakerSpells::watchersGate);
        reg(id("stone_crown"), WorldbreakerSpells::stoneCrown);
        reg(id("skywalk"), WorldbreakerSpells::skywalk);
        reg(id("hanging_armory"), WorldbreakerSpells::hangingArmory);
    }

    private static ResourceLocation id(String path) {
        return ProjectZero.id(path);
    }

    static void clear(ServerPlayer p) {
        Crown crown = CROWNS.remove(p.getUUID());
        if (crown != null) crown.rocks.forEach(SpellProjectileEntity::discard);
    }

    static void clearAll() {
        CROWNS.values().forEach(c -> c.rocks.forEach(SpellProjectileEntity::discard));
        CROWNS.clear();
    }

    // ================= Starheart Nova =================

    private static boolean starheartNova(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        Vec3 center = Ultimates.target(p);
        double r = Ultimates.radius(c) * d(c, "radius_mult", 1.3);
        double dmg = c.damage(d(c, "damage", 60.0));
        int gather = i(c, "gather_ticks", 70);
        int maxLift = i(c, "lift_blocks", 48);
        RandomSource rnd = level.getRandom();
        Ultimates.sky(p, center, r, el, gather + 40, true);
        sound(level, center, SoundEvents.BEACON_ACTIVATE, 6.0F, 0.4F);
        sound(level, center, SoundEvents.WARDEN_EMERGE, 3.0F, 0.6F);

        // The ground tears loose and rises around the forming sun.
        List<SpellProjectileEntity> lifted = new ArrayList<>();
        List<Vec3> homes = new ArrayList<>();
        for (int k = 0; k < maxLift * 3 && lifted.size() < maxLift; k++) {
            Vec3 spot = Ultimates.inDisc(rnd, center, r * 0.9);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(spot.x), (int) Math.floor(spot.z)) - 1;
            if (Math.abs(y - center.y) > 10) continue;
            BlockPos pos = BlockPos.containing(spot.x, y, spot.z);
            BlockState st = BlockBlast.take(p, "starheartNova", pos);
            if (st == null) continue;
            SpellProjectileEntity rock = SpellProjectileEntity.create(level, p, MagicElement.GEOMANCY, 0.7F + rnd.nextFloat() * 0.5F,
                    0F, 0F, 0, gather + 60).kind(SpellProjectileEntity.KIND_ROCK).model(Block.getId(st)).hold(true);
            rock.setPos(Vec3.atCenterOf(pos));
            level.addFreshEntity(rock);
            lifted.add(rock);
            homes.add(Vec3.atCenterOf(pos));
        }
        Vec3 sun = center.add(0, d(c, "sun_height", 12.0), 0);
        SpellProjectileEntity core = SpellProjectileEntity.create(level, p, el, 0.5F, 0F, 0F, 0, gather + 20).hold(true);
        core.setPos(sun);
        level.addFreshEntity(core);
        every(p, gather, age -> {
            float g = age / (float) gather;
            core.setSizeVisual(0.5F + 4.5F * g);
            for (int k = 0; k < lifted.size(); k++) {
                SpellProjectileEntity rock = lifted.get(k);
                if (!rock.isAlive()) continue;
                Vec3 home = homes.get(k);
                double a = Math.atan2(home.z - center.z, home.x - center.x) + age * 0.02 * (1 + k % 3);
                double rr = Math.min(r * 0.8, home.distanceTo(center)) * (1 - 0.35 * g) + 3;
                double h = Math.min(1, age / 25.0) * (sun.y - center.y) * (0.5 + 0.5 * ((k * 37) % 10) / 10.0);
                rock.setPos(new Vec3(center.x + Math.cos(a) * rr, home.y + h, center.z + Math.sin(a) * rr));
            }
            if (age % 4 == 0) {
                level.sendParticles(com.projectzero.fx.Fx.glow(el.core, 2F + 8F * g), sun.x, sun.y, sun.z, 4, 0.4, 0.4, 0.4, 0);
                level.sendParticles(ParticleTypes.FLAME, sun.x, sun.y, sun.z, 12, 1.5 * g + 0.3, 1.5 * g + 0.3, 1.5 * g + 0.3, 0.02);
            }
            if (age % 20 == 0) sound(level, sun, SoundEvents.BLAZE_AMBIENT, 4.0F, 0.4F + g);
        }, () -> {
            core.discard();
            for (ServerPlayer near : level.players()) {
                if (near.distanceToSqr(center) < 200 * 200) ModNetwork.sendToPlayer(near, new SpellFxPacket(SpellFxPacket.KIND_FLASH,
                        center.x, center.y, center.z, 0, 0, 0, 1.0F, 0xFFF0C0, 18, 0));
            }
            for (SpellProjectileEntity rock : lifted) {
                if (!rock.isAlive()) continue;
                Vec3 out = rock.position().subtract(sun).normalize();
                rock.launch(out.scale(1.6 + rnd.nextDouble()).add(0, 0.3, 0));
            }
            for (LivingEntity e : Ultimates.victims(p, center, r * 1.3, 16)) {
                double hit = e.getMaxHealth() <= MagicRules.NOVA_ERASE_HEALTH ? Math.max(dmg, e.getHealth() * 4) : dmg;
                ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, hit, 40, el, null, HitJuice.Weight.FINISHER));
                e.igniteForSeconds(8);
                push(e, e.position().subtract(center).normalize().scale(2.0).add(0, 1.0, 0));
            }
            fx(p, SpellFxPacket.KIND_DOME, center, Vec3.ZERO, r, 0xFFD27A, 40, el.ordinal());
            ring(p, center.add(0, 0.3, 0), 2, r * 2.4, el, 34);
            ring(p, sun, 1, r * 1.6, el, 26);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 2, center.z, 8, r * 0.3, 2, r * 0.3, 0);
            ImpactFrames.trigger(p, center);
            ElementBlast.crater(p, "starheartNova", center, ElementBlast.radius(c, ElementBlast.Tier.ULT) * 1.1, el);
            // A pillar of erasure through the heart of it (God Wand's supernova).
            GodWandStrikes.pillar(p, "starheartNova", center, ElementBlast.radius(c, ElementBlast.Tier.FULL) * 0.8, el, dmg * 0.5, VoidFx.TINT_PURPLE);
            sound(level, center, SoundEvents.GENERIC_EXPLODE.value(), 8.0F, 0.4F);
            sound(level, center, SoundEvents.WARDEN_SONIC_BOOM, 8.0F, 0.5F);
        });
        return true;
    }

    // ================= Watcher's Gate =================

    private static boolean watchersGate(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        int ticks = i(c, "duration_ticks", 300);
        int every = i(c, "fire_every_ticks", 8);
        double height = d(c, "height", 22.0);
        double radius = c.area(d(c, "gate_radius", 10.0));
        double dmg = c.damage(d(c, "damage", 14.0));
        double blast = c.area(d(c, "blast_radius", 2.6));
        Vec3 open = p.position().add(0, height, 0);
        fx(p, SpellFxPacket.KIND_SKY, open, Vec3.ZERO, radius, el.edge, ticks + 10, el.ordinal());
        ModNetwork.sendToPlayer(p, new SpellFxPacket(SpellFxPacket.KIND_CINEMATIC, p.getX(), p.getY(), p.getZ(), 0, 0, 0,
                (float) radius, el.edge, 40, el.ordinal()));
        p.displayClientMessage(Component.translatable("magic.projectzero.watchers_gate.hint"), true);
        sound(level, open, SoundEvents.END_PORTAL_SPAWN, 4.0F, 0.6F);
        RandomSource rnd = level.getRandom();
        // The angelic gate (God Wand): a halo of light rings and rays round the sky circle.
        VoidFx.send(level, open, VoidFx.disc(VoidFx.RING, rnd.nextInt(256), open, new Vec3(0, 1, 0), radius * 1.15, 0xFFF2C0, ticks + 10,
                VoidFx.GROW | VoidFx.SPIN | VoidFx.FADE));
        VoidFx.send(level, open, VoidFx.disc(VoidFx.SHOCK, rnd.nextInt(256), open.add(0, 0.3, 0), new Vec3(0, 1, 0), radius * 1.5, 0xFFE08A, ticks + 10,
                VoidFx.GROW | VoidFx.SPIN | VoidFx.FADE));
        VoidFx.send(level, open, VoidFx.disc(VoidFx.RAYS, rnd.nextInt(256), open.add(0, 0.6, 0), new Vec3(0, 1, 0), radius * 2.0, 0xFFF6D8, ticks + 10,
                VoidFx.GROW | VoidFx.SPIN | VoidFx.FADE));
        Vec3[] last = {null};
        every(p, ticks, age -> {
            if (age > 20 && p.isShiftKeyDown()) throw end(); // sneak closes the gate
            if (age < 30 || age % every != 0) return;
            Vec3 gate = p.position().add(0, height, 0);
            Vec3 aim = BoundarySpells.aimSpot(p, Math.max(d(c, "reach", 120.0), com.projectzero.config.ServerConfig.maxRange()));
            last[0] = aim;
            double a = rnd.nextDouble() * Math.PI * 2;
            Vec3 from = gate.add(Math.cos(a) * radius * 0.7, 0, Math.sin(a) * radius * 0.7);
            fx(p, SpellFxPacket.KIND_BEAM, from, aim, 0.9, el.edge, 10, 3);
            for (LivingEntity e : foes(p, aim, blast)) {
                ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg, 16, el, null, HitJuice.Weight.HEAVY));
            }
            ring(p, aim, 0.3, blast * 1.5, el, 10);
            level.sendParticles(ParticleTypes.END_ROD, aim.x, aim.y + 0.5, aim.z, 12, 0.4, 0.4, 0.4, 0.15);
            ElementBlast.crater(p, "watchersGate", aim, ElementBlast.radius(p, ElementBlast.Tier.MID) * MagicRules.WATCHER_LANCE_CRATER, el);
            sound(level, aim, SoundEvents.BEACON_DEACTIVATE, 2.0F, 1.8F);
            sound(level, aim, SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 1.4F);
        }, () -> {
            sound(level, p.position().add(0, height, 0), SoundEvents.BEACON_DEACTIVATE, 4.0F, 0.5F);
            // The finale: the whole gate fires one lance that blasts a wide area.
            Vec3 at = last[0];
            if (at == null || p.serverLevel() != level) return;
            Vec3 gate = p.position().add(0, height, 0);
            double big = ElementBlast.radius(p, ElementBlast.Tier.FULL) * MagicRules.WATCHER_FINALE_CRATER;
            VoidFx.send(level, at, VoidFx.strip(VoidFx.FLOW, rnd.nextInt(256), gate, at, radius * 0.6, 0xFFF2C0, 24, VoidFx.FADE));
            VoidFx.send(level, at, VoidFx.billboard(VoidFx.RAYS, rnd.nextInt(256), at, null, big * 1.2, 0xFFF6D8, 16, VoidFx.FADE));
            VoidFx.send(level, at, VoidFx.disc(VoidFx.SHOCK, rnd.nextInt(256), at.add(0, 0.5, 0), new Vec3(0, 1, 0), big * 2, 0xFFE08A, 26, VoidFx.GROW | VoidFx.FADE));
            for (ServerPlayer near : level.players()) {
                if (near.distanceToSqr(at) < 160 * 160) ModNetwork.sendToPlayer(near, new SpellFxPacket(SpellFxPacket.KIND_FLASH,
                        at.x, at.y, at.z, 0, 0, 0, 1.0F, 0xFFF6D8, 10, 0));
            }
            for (LivingEntity e : foes(p, at, big)) {
                ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg * 4, 40, el, null, HitJuice.Weight.FINISHER));
            }
            ImpactFrames.trigger(p, at);
            ElementBlast.crater(p, "watchersGate", at, big, el);
        });
        return true;
    }

    // ================= Stone Crown =================

    private static final class Crown {
        final List<SpellProjectileEntity> rocks = new ArrayList<>();
        long until;
        int age;
    }

    private static final Map<UUID, Crown> CROWNS = new HashMap<>();

    private static boolean stoneCrown(CastContext c) {
        ServerPlayer p = c.player();
        Crown crown = CROWNS.get(p.getUUID());
        if (crown != null) crown.rocks.removeIf(r -> !r.isAlive());
        if (crown == null || crown.rocks.isEmpty() || (p.isShiftKeyDown() && p.getXRot() > 60)) return surge(c, crown);
        if (p.isShiftKeyDown()) return cage(c, crown);
        if (!p.onGround() && p.getDeltaMovement().y < 0.2 && p.level().getBlockState(p.blockPosition().below(2)).isAir()) return dive(c, crown);
        return volley(c, crown);
    }

    /** Earthen Surge: the ground around you tears up into the crown. */
    private static boolean surge(CastContext c, Crown crown) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        int cap = i(c, "capacity", 24);
        double r = c.area(d(c, "gather_radius", 5.0));
        if (crown == null) {
            crown = new Crown();
            CROWNS.put(p.getUUID(), crown);
            final Crown cr = crown;
            every(p, i(c, "crown_ticks", 1200), age -> tickCrown(p, cr, age), () -> {
                if (CROWNS.get(p.getUUID()) == cr) clear(p);
            });
        }
        crown.until = level.getGameTime() + i(c, "crown_ticks", 1200);
        RandomSource rnd = level.getRandom();
        int got = 0;
        for (int k = 0; k < cap * 4 && crown.rocks.size() < cap; k++) {
            Vec3 spot = Ultimates.inDisc(rnd, p.position(), r);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(spot.x), (int) Math.floor(spot.z)) - 1;
            if (Math.abs(y - p.getY()) > 4) continue;
            BlockPos pos = BlockPos.containing(spot.x, y, spot.z);
            if (pos.equals(p.blockPosition().below())) continue;
            BlockState st = BlockBlast.take(p, "stoneCrown", pos);
            if (st == null) continue;
            SpellProjectileEntity rock = SpellProjectileEntity.create(level, p, MagicElement.GEOMANCY, 0.6F, 0F, 0F, 0, 24000)
                    .kind(SpellProjectileEntity.KIND_ROCK).model(Block.getId(st)).hold(true);
            rock.setPos(Vec3.atCenterOf(pos));
            level.addFreshEntity(rock);
            crown.rocks.add(rock);
            got++;
        }
        if (got == 0 && crown.rocks.isEmpty()) {
            p.displayClientMessage(Component.translatable("magic.projectzero.stone_crown.no_blocks"), true);
            return false;
        }
        ring(p, p.position(), 0.5, r, MagicElement.GEOMANCY, 14);
        p.displayClientMessage(Component.translatable("magic.projectzero.stone_crown.count", crown.rocks.size(), cap), true);
        sound(level, p.position(), SoundEvents.RAVAGER_STEP, 2.0F, 0.5F);
        sound(level, p.position(), SoundEvents.GRAVEL_BREAK, 2.0F, 0.6F);
        return true;
    }

    private static void tickCrown(ServerPlayer p, Crown crown, int age) {
        crown.age = age;
        crown.rocks.removeIf(r -> !r.isAlive());
        int n = crown.rocks.size();
        if (n == 0) return;
        boolean air = !p.onGround() && !p.isInWater();
        Vec3 base = p.position();
        double yaw = Math.toRadians(p.getYRot());
        Vec3 back = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw));
        Vec3 right = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        int slot = 0;
        for (SpellProjectileEntity rock : crown.rocks) {
            if (!rock.held()) continue;
            Vec3 target;
            if (air && n >= MagicRules.CROWN_WING_MIN) {
                // Wings: two swept rows behind the shoulders.
                int side = slot % 2 == 0 ? 1 : -1;
                int k = slot / 2;
                double flap = Math.sin(age * 0.25) * 0.25 * k;
                target = base.add(0, 1.4 + flap + k * 0.12, 0).add(back.scale(0.6 + k * 0.25)).add(right.scale(side * (0.8 + k * 0.55)));
            } else {
                double a = age * 0.08 + slot * 2 * Math.PI / n;
                double rr = 2.0 + (slot % 3) * 0.35;
                target = base.add(Math.cos(a) * rr, 1.0 + 0.6 * Math.sin(age * 0.1 + slot) + (slot % 2) * 0.8, Math.sin(a) * rr);
            }
            Vec3 now = rock.position();
            rock.setPos(now.add(target.subtract(now).scale(0.35)));
            slot++;
        }
        if (air && n >= MagicRules.CROWN_WING_MIN) {
            // Glide: fall slowly; sprinting drives you forward.
            Vec3 v = p.getDeltaMovement();
            double fall = Math.max(v.y, -0.12);
            Vec3 push = p.isSprinting() ? p.getLookAngle().scale(0.08) : Vec3.ZERO;
            p.setDeltaMovement(v.x + push.x, fall + Math.max(0, push.y), v.z + push.z);
            p.hurtMarked = true;
            p.resetFallDistance();
        }
    }

    /** Myriad Volley: every block in the crown flies at the crosshair. */
    private static boolean volley(CastContext c, Crown crown) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        double dmg = c.damage(d(c, "block_damage", 7.0));
        double blast = d(c, "block_blast", 1.4);
        List<SpellProjectileEntity> go = new ArrayList<>(crown.rocks);
        crown.rocks.clear();
        for (int k = 0; k < go.size(); k++) {
            SpellProjectileEntity rock = go.get(k);
            MagicScheduler.later(k, () -> {
                if (!rock.isAlive()) return;
                Vec3 aim = BoundarySpells.aimSpot(p, 96);
                LivingEntity t = lookTarget(p, 96);
                if (t != null) aim = t.position().add(0, t.getBbHeight() * 0.5, 0);
                rock.onImpact(e -> {
                    for (LivingEntity f : foes(p, e.position(), blast + 0.6)) {
                        MagicDamage.hit(p, f, dmg, 8, MagicElement.GEOMANCY, null, HitJuice.Weight.LIGHT);
                    }
                    ElementBlast.crater(p, "stoneCrown", e.position(), ElementBlast.radius(p, ElementBlast.Tier.BOLT), MagicElement.GEOMANCY);
                });
                rock.launch(aim.subtract(rock.position()).normalize().scale(2.4));
                MagicScheduler.later(80, rock::discard);
                sound(level, rock.position(), SoundEvents.SHULKER_SHOOT, 0.8F, 0.6F);
            });
        }
        p.displayClientMessage(Component.translatable("magic.projectzero.stone_crown.volley", go.size()), true);
        return true;
    }

    /** Monolith Cage: blocks ring the foe you look at, pin it, then drive in as lances. */
    private static boolean cage(CastContext c, Crown crown) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        LivingEntity t = lookTarget(p, d(c, "cage_reach", 40.0));
        int need = i(c, "cage_blocks", 8);
        if (t == null || crown.rocks.size() < need) {
            p.displayClientMessage(Component.translatable("magic.projectzero.stone_crown.cage_need", need), true);
            return false;
        }
        List<SpellProjectileEntity> used = new ArrayList<>(crown.rocks.subList(0, need));
        crown.rocks.removeAll(used);
        Vec3 at = t.position();
        double rr = Math.max(1.2, t.getBbWidth() + 0.8);
        for (int k = 0; k < used.size(); k++) {
            double a = k * 2 * Math.PI / used.size();
            used.get(k).setSizeVisual(1.2F);
            used.get(k).setPos(at.add(Math.cos(a) * rr, 0.6 + (k % 2) * 1.2, Math.sin(a) * rr));
        }
        int hold = i(c, "cage_ticks", 60);
        if (t instanceof Mob m) ArcanaEvents.freeze(m, hold);
        double dmg = c.damage(d(c, "cage_damage", 24.0));
        // God Wand's singularity at the caged foe: the ground rips in, and it collapses when the lances drive home.
        Singularity.deploy(p, "stoneCrown", at.add(0, t.getBbHeight() * 0.5, 0), ElementBlast.radius(p, ElementBlast.Tier.MID) * MagicRules.CROWN_CAGE_HOLLOW,
                ElementBlast.radius(p, ElementBlast.Tier.FULL) * MagicRules.CROWN_CAGE_CRATER, dmg * 0.5, MagicElement.GEOMANCY, hold);
        sound(level, at, SoundEvents.ANVIL_PLACE, 1.6F, 0.5F);
        every(p, hold, age -> {
            if (t.isAlive() && t.position().distanceTo(at) > 0.5) ArcanaKit.teleport(t, at);
            t.setDeltaMovement(Vec3.ZERO);
        }, () -> {
            for (SpellProjectileEntity rock : used) {
                if (!rock.isAlive()) continue;
                rock.launch(at.add(0, t.getBbHeight() * 0.5, 0).subtract(rock.position()).normalize().scale(1.5));
                MagicScheduler.later(40, rock::discard);
            }
            if (t.isAlive()) {
                ImpactFrames.onHit(p, t, MagicDamage.hit(p, t, dmg, 40, MagicElement.GEOMANCY, null, HitJuice.Weight.FINISHER));
                p.displayClientMessage(Component.translatable("magic.projectzero.stone_crown.impale"), true);
            }
            sound(level, at, SoundEvents.ANVIL_LAND, 1.8F, 0.6F);
        });
        return true;
    }

    /** Meteor Dive: from the air, slam down on the crosshair with the whole crown. */
    private static boolean dive(CastContext c, Crown crown) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        Vec3 aim = BoundarySpells.aimSpot(p, 64);
        int n = crown.rocks.size();
        double r = Math.min(MagicRules.BLAST_ULT_MAX_RADIUS * 0.6, 2.0 + n * 0.25);
        double dmg = c.damage(d(c, "dive_damage", 10.0)) * (1 + n / 8.0);
        Vec3 dir = aim.subtract(p.position()).normalize();
        p.setDeltaMovement(dir.scale(2.6));
        p.hurtMarked = true;
        for (SpellProjectileEntity rock : crown.rocks) rock.setSizeVisual(0.9F);
        p.displayClientMessage(Component.translatable(n >= 20 ? "magic.projectzero.stone_crown.dive3"
                : n >= 12 ? "magic.projectzero.stone_crown.dive2" : "magic.projectzero.stone_crown.dive1"), true);
        sound(level, p.position(), SoundEvents.ENDER_DRAGON_FLAP, 2.0F, 0.6F);
        List<SpellProjectileEntity> used = new ArrayList<>(crown.rocks);
        crown.rocks.clear();
        every(p, 60, age -> {
            p.resetFallDistance();
            for (SpellProjectileEntity rock : used) if (rock.isAlive()) rock.setPos(p.position().add(0, 0.5, 0).add(
                    rock.position().subtract(p.position()).normalize().scale(1.2)));
            level.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY(), p.getZ(), 6, 0.4, 0.4, 0.4, 0.02);
            if (age > 2 && (p.onGround() || p.isInWater() || p.horizontalCollision)) throw end();
        }, () -> {
            Vec3 at = p.position();
            used.forEach(SpellProjectileEntity::discard);
            for (LivingEntity e : foes(p, at, r)) {
                ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg, 30, MagicElement.GEOMANCY, null, HitJuice.Weight.FINISHER));
                push(e, e.position().subtract(at).normalize().scale(1.4).add(0, 0.8, 0));
            }
            ImpactFrames.trigger(p, at);
            ring(p, at, 1, r * 2, MagicElement.SUN, 18);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 2, r * 0.3, 0.3, r * 0.3, 0);
            sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.5F);
            ElementBlast.crater(p, "stoneCrown", at, ElementBlast.radius(p, ElementBlast.Tier.FULL), MagicElement.GEOMANCY);
            p.resetFallDistance();
        });
        return true;
    }

    // ================= Skywalk =================

    private static boolean skywalk(CastContext c) {
        ServerPlayer p = c.player();
        MagicElement el = c.spec().element();
        int ticks = i(c, "duration_ticks", 600);
        int stay = i(c, "tile_ticks", 40);
        BlockState tile = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
        p.displayClientMessage(Component.translatable("magic.projectzero.skywalk.on"), true);
        sound(p.serverLevel(), p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F, 1.2F);
        every(p, ticks, age -> {
            if (p.isShiftKeyDown() || p.isFallFlying()) return;
            if (!p.onGround() && p.getDeltaMovement().y > 0.05) return; // let jumps rise
            BlockPos feet = BlockPos.containing(p.getX(), Math.floor(p.getY() - 0.01), p.getZ()).below();
            Vec3 ahead = p.getDeltaMovement().multiply(1, 0, 1);
            for (BlockPos b : new BlockPos[] {feet, BlockPos.containing(p.getX() + ahead.x * 3, feet.getY(), p.getZ() + ahead.z * 3)}) {
                BlockState st = p.serverLevel().getBlockState(b);
                if ((st.isAir() || st == tile) && tempBlock(p, b, tile, stay) && age % 2 == 0) {
                    p.serverLevel().sendParticles(ParticleTypes.END_ROD, b.getX() + 0.5, b.getY() + 1.02, b.getZ() + 0.5, 2, 0.3, 0, 0.3, 0.01);
                }
            }
        }, () -> p.displayClientMessage(Component.translatable("magic.projectzero.skywalk.off"), true));
        return true;
    }

    // ================= Hanging Armory =================

    private static boolean hangingArmory(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        int count = MagicRules.barrage(i(c, "swords", 48), c.level());
        int ticks = i(c, "duration_ticks", 400);
        double dmg = c.damage(d(c, "damage", 9.0));
        RandomSource rnd = level.getRandom();
        // The armory hangs in an arc in the sky behind you and fires like a minigun (owner 2026-12-07): the rate
        // spins up, the slots fire in turn, each blade turns its tip on the target first. Sneak to stop: what
        // is left of the stream comes down at once on your mark.
        int slotN = 24;
        List<Vec3> offsets = new ArrayList<>();
        for (int k = 0; k < slotN; k++) {
            double side = (k / (double) (slotN - 1)) * 2 - 1;
            offsets.add(new Vec3(side * 11, 9 + 6 * (1 - side * side) + (k % 2) * 2, -4 - 4 * Math.abs(side)));
        }
        ModNetwork.sendToPlayer(p, new SpellFxPacket(SpellFxPacket.KIND_CINEMATIC, p.getX(), p.getY() + 6, p.getZ(), 0, 0, 0,
                14F, el.edge, 40, el.ordinal()));
        p.displayClientMessage(Component.translatable("magic.projectzero.hanging_armory.hint"), true);
        sound(level, p.position(), SoundEvents.ILLUSIONER_CAST_SPELL, 3.0F, 0.5F);
        // The array shows as a row of circles while it fires.
        boolean[] done = {false};
        for (int t = 0; t < ticks; t += 10) {
            MagicScheduler.later(t, () -> {
                if (done[0] || !p.isAlive()) return;
                for (int k = 0; k < slotN; k += 2) {
                    Vec3 at = place(p, offsets.get(k));
                    fx(p, SpellFxPacket.KIND_CONJURE, at, new Vec3(0, -1, 0), 0.6, el.edge, 12, el.ordinal() | (6 << 4) | (p.getId() << 8));
                }
            });
        }
        int[] fired = {0};
        BladeStream.run(new BladeStream.Spec(p, el, "hangingArmory", ticks, count, dmg, 1.3F, true,
                i -> {
                    fired[0] = i + 1;
                    return place(p, offsets.get((i * 7) % slotN));
                }, () -> aimAt(p), () -> p.isShiftKeyDown(), () -> {
                    done[0] = true;
                    int left = count - fired[0];
                    if (left <= 0 || !p.isAlive()) return;
                    // The rest of the armory comes down at once.
                    Vec3 aim = aimAt(p);
                    double r = Math.min(MagicRules.BLAST_ULT_MAX_RADIUS * 0.5, 2.0 + left * 0.15);
                    MagicScheduler.later(6, () -> {
                        for (LivingEntity e : foes(p, aim, r)) {
                            ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg * 2, 30, el, null, HitJuice.Weight.FINISHER));
                        }
                        ImpactFrames.trigger(p, aim);
                        ring(p, aim, 1, r * 2, el, 16);
                        ElementBlast.crater(p, "hangingArmory", aim, ElementBlast.radius(p, ElementBlast.Tier.FULL) * 0.6, el);
                        sound(level, aim, SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.6F);
                    });
                }));
        return true;
    }

    private static Vec3 place(ServerPlayer p, Vec3 off) {
        double yaw = Math.toRadians(p.getYRot());
        Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 right = new Vec3(-fwd.z, 0, fwd.x);
        return p.position().add(right.scale(off.x)).add(0, off.y, 0).add(fwd.scale(off.z));
    }

    private static Vec3 aimAt(ServerPlayer p) {
        LivingEntity t = lookTarget(p, 120);
        return t != null ? t.position().add(0, t.getBbHeight() * 0.5, 0) : BoundarySpells.aimSpot(p, 120);
    }

    private static void fire(SpellProjectileEntity s, Vec3 aim, ServerLevel level) {
        Vec3 dir = aim.subtract(s.position()).normalize();
        s.setYRot((float) Math.toDegrees(Math.atan2(dir.x, dir.z)));
        s.setXRot((float) Math.toDegrees(Math.asin(dir.y)));
        s.launch(dir.scale(2.8));
        level.playSound(null, s.getX(), s.getY(), s.getZ(), SoundEvents.TRIDENT_THROW.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.2F);
    }
}
