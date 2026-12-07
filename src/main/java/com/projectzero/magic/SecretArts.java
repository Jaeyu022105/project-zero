package com.projectzero.magic;

import com.projectzero.ProjectZero;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.skills.HitJuice;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.projectzero.magic.ArcanaKit.*;

/**
 * Batch 3, mystic arts, eyes and secret arts (owner, 2026-12-06; our own spells).
 * <ul>
 *   <li>Titan's Fist: a fist of stone the size of a house forms over the target and slams down.</li>
 *   <li>Gravity Toss: foes at the spot are hurled into the sky, then slammed back down.</li>
 *   <li>Polygon Seal: a six-sided ward cage locks a foe in place.</li>
 *   <li>Pain Link: up to five foes share their wounds.</li>
 *   <li>Foresight: you see blows coming; the next few melee hits miss.</li>
 *   <li>Ashen Gaze: what you look at burns and withers.</li>
 *   <li>Soul Ledger: reads the foes around you; the weakest is marked for a heavy blow.</li>
 *   <li>Undoing Eyes: what you look at loses its blessings, its ward and every spell in flight near it.</li>
 *   <li>Hex Shot: a fast curse bullet; three on one foe and the curse bursts.</li>
 *   <li>Grave Fall: the foe is thrown high and driven into the ground.</li>
 *   <li>Reversal: for a few seconds harm heals you.</li>
 *   <li>Fate Bender: the next blow that would kill you does not.</li>
 * </ul>
 */
public final class SecretArts {
    private SecretArts() {}

    static final String[] IDS = {"titans_fist", "gravity_toss", "polygon_seal", "pain_link", "foresight", "ashen_gaze",
            "soul_ledger", "undoing_eyes", "hex_shot", "grave_fall", "reversal", "fate_bender"};

    /** Hex Shot stacks: target -> {stacks, last hit tick}. */
    private static final Map<UUID, long[]> HEX = new HashMap<>();

    static void registerAll() {
        reg(id("titans_fist"), SecretArts::titansFist);
        reg(id("condensed_ruin"), CondensedRuinStaffItem::summon);
        reg(id("gravity_toss"), SecretArts::gravityToss);
        reg(id("polygon_seal"), SecretArts::polygonSeal);
        reg(id("pain_link"), SecretArts::painLink);
        reg(id("foresight"), SecretArts::foresight);
        reg(id("ashen_gaze"), SecretArts::ashenGaze);
        reg(id("soul_ledger"), SecretArts::soulLedger);
        reg(id("undoing_eyes"), SecretArts::undoingEyes);
        reg(id("hex_shot"), SecretArts::hexShot);
        reg(id("grave_fall"), SecretArts::graveFall);
        reg(id("reversal"), SecretArts::reversal);
        reg(id("fate_bender"), SecretArts::fateBender);
    }

    private static ResourceLocation id(String path) {
        return ProjectZero.id(path);
    }

    static void clearAll() {
        HEX.clear();
    }

    // ---- mystic arts ----

    private static boolean titansFist(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        LivingEntity t = lookTarget(p, d(c, "reach", 48.0));
        Vec3 at = ground(level, t != null ? t.position() : BoundarySpells.aimSpot(p, 48));
        double r = c.area(d(c, "radius", 6.0));
        double dmg = c.damage(d(c, "damage", 30.0));
        int drop = i(c, "drop_ticks", 26);
        Vec3 top = at.add(0, 22, 0);
        SpellProjectileEntity fist = SpellProjectileEntity.create(level, p, el, (float) d(c, "size", 4.5), 0F, 0F, 0, drop + 40)
                .kind(SpellProjectileEntity.KIND_ROCK).model(net.minecraft.world.level.block.Block.getId(Blocks.POLISHED_DEEPSLATE.defaultBlockState()))
                .hold(true);
        fist.setPos(top);
        level.addFreshEntity(fist);
        groundCircle(p, at, r, el, drop + 10);
        sound(level, top, SoundEvents.RAVAGER_ROAR, 1.6F, 0.4F);
        MagicScheduler.later(10, () -> {
            if (fist.isAlive()) fist.launch(new Vec3(0, -22.0 / (drop - 10), 0));
        });
        MagicScheduler.later(drop, () -> {
            fist.discard();
            for (LivingEntity e : foes(p, at, r)) {
                ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg, 40, el, null, HitJuice.Weight.FINISHER));
                push(e, new Vec3(0, 1.1, 0));
            }
            ImpactFrames.trigger(p, at);
            ring(p, at, 1, r * 2.2, el, 18);
            fx(p, SpellFxPacket.KIND_CRACK, at, Vec3.ZERO, 0.6, el.edge, 20, 0);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 1, at.z, 2, 1.5, 0.3, 1.5, 0);
            sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.6F);
            // Geomancy's greatest blow: an ultimate's crater ringed with spikes.
            ElementBlast.crater(p, "titansFist", at, ElementBlast.radius(c, ElementBlast.Tier.ULT), el);
        });
        return true;
    }

    private static boolean gravityToss(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        Vec3 at = ground(level, BoundarySpells.aimSpot(p, d(c, "reach", 40.0)));
        double r = c.area(d(c, "radius", 6.0));
        double dmg = c.damage(d(c, "damage", 14.0));
        List<LivingEntity> caught = foes(p, at.add(0, 1, 0), r);
        if (caught.isEmpty()) return false;
        groundCircle(p, at, r, el, 40);
        for (LivingEntity e : caught) {
            e.setDeltaMovement(0, d(c, "lift", 1.7), 0);
            e.hurtMarked = true;
        }
        sound(level, at, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.6F, 0.6F);
        MagicScheduler.later(i(c, "slam_after_ticks", 22), () -> {
            for (LivingEntity e : caught) {
                if (!e.isAlive()) continue;
                e.setDeltaMovement(0, -3.0, 0);
                e.hurtMarked = true;
                MagicScheduler.later(4, () -> {
                    if (!e.isAlive()) return;
                    ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg, 24, el, null, HitJuice.Weight.HEAVY));
                    ring(p, ground(level, e.position()), 0.3, 3, el, 10);
                    level.sendParticles(ParticleTypes.EXPLOSION, e.getX(), e.getY(), e.getZ(), 1, 0, 0, 0, 0);
                });
            }
            sound(level, at, SoundEvents.ANVIL_LAND, 1.6F, 0.5F);
        });
        return true;
    }

    private static boolean polygonSeal(CastContext c) {
        ServerPlayer p = c.player();
        MagicElement el = c.spec().element();
        LivingEntity t = lookTarget(p, d(c, "reach", 36.0));
        if (t == null) return false;
        int ticks = i(c, "duration_ticks", 120);
        Vec3 center = t.position();
        double rr = Math.max(1.4, t.getBbWidth() * 1.2 + 0.8);
        double hh = Math.max(1.4, t.getBbHeight() * 0.6 + 0.4);
        for (int k = 0; k < 6; k++) {
            double a = k * Math.PI / 3;
            Vec3 n = new Vec3(Math.cos(a), 0, Math.sin(a));
            Vec3 panel = center.add(n.scale(rr * 0.866)).add(0, hh, 0);
            fx(p, SpellFxPacket.KIND_LATTICE, panel, n, rr * 0.5, el.edge, ticks, (int) (hh * 100));
        }
        if (t instanceof Mob m) ArcanaEvents.freeze(m, ticks);
        sound(p.serverLevel(), center, SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, 1.4F, 1.4F);
        every(p, ticks, age -> {
            if (!t.isAlive()) return;
            if (t.position().distanceTo(center) > 0.4) ArcanaKit.teleport(t, center);
            t.setDeltaMovement(Vec3.ZERO);
            if (age % 20 == 0) MagicDamage.hit(p, t, c.damage(2.0), 6, el, null, HitJuice.Weight.LIGHT);
        }, () -> {
            ring(p, center, 0.3, rr * 2, el, 12);
            sound(p.serverLevel(), center, SoundEvents.GLASS_BREAK, 1.2F, 0.8F);
        });
        return true;
    }

    private static boolean painLink(CastContext c) {
        ServerPlayer p = c.player();
        MagicElement el = c.spec().element();
        Vec3 at = BoundarySpells.aimSpot(p, d(c, "reach", 32.0));
        List<LivingEntity> fs = foes(p, at, c.area(d(c, "radius", 7.0)));
        int max = i(c, "max_links", 5);
        if (fs.size() < 2) return false;
        Set<UUID> ids = new HashSet<>();
        LivingEntity prev = null;
        for (LivingEntity e : fs) {
            if (ids.size() >= max) break;
            ids.add(e.getUUID());
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, i(c, "duration_ticks", 240), 0, false, false));
            if (prev != null) fx(p, SpellFxPacket.KIND_ARC, prev.position().add(0, 1, 0), e.position().add(0, 1, 0), 0.08, el.edge, 14, 0);
            prev = e;
        }
        ArcanaEvents.LINKS.add(new ArcanaEvents.Link(p, ids, ArcanaEvents.now(p) + i(c, "duration_ticks", 240)));
        sound(p.serverLevel(), at, SoundEvents.CHAIN_PLACE, 1.4F, 0.5F);
        return true;
    }

    // ---- eyes ----

    private static boolean foresight(CastContext c) {
        ServerPlayer p = c.player();
        int ticks = i(c, "duration_ticks", 200);
        ArcanaEvents.FORESIGHT.put(p.getUUID(), new int[] {i(c, "dodges", 3)});
        ArcanaEvents.FORESIGHT_UNTIL.put(p.getUUID(), ArcanaEvents.now(p) + ticks);
        fx(p, SpellFxPacket.KIND_FLASH, p.position(), Vec3.ZERO, 0.25, c.spec().element().edge, 6, 0);
        sound(p.serverLevel(), p.position(), SoundEvents.ENDER_EYE_DEATH, 1.0F, 1.6F);
        return true;
    }

    private static boolean ashenGaze(CastContext c) {
        ServerPlayer p = c.player();
        MagicElement el = c.spec().element();
        LivingEntity t = lookTarget(p, d(c, "reach", 48.0));
        if (t == null) return false;
        double dmg = c.damage(d(c, "damage", 12.0));
        int ticks = i(c, "burn_ticks", 100);
        Vec3 eye = p.getEyePosition();
        beam(p, eye.add(0, -0.1, 0), t.position().add(0, t.getBbHeight() * 0.6, 0), 0.25, el, 10);
        ImpactFrames.onHit(p, t, MagicDamage.hit(p, t, dmg, 12, el, null, HitJuice.Weight.HEAVY));
        t.igniteForSeconds(ticks / 20F);
        t.addEffect(new MobEffectInstance(MobEffects.WITHER, ticks, 1));
        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1));
        p.serverLevel().sendParticles(ParticleTypes.ASH, t.getX(), t.getY(0.5), t.getZ(), 60, 0.4, 0.6, 0.4, 0.02);
        p.serverLevel().sendParticles(ParticleTypes.SMOKE, t.getX(), t.getY(0.5), t.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
        sound(p.serverLevel(), t.position(), SoundEvents.BLAZE_SHOOT, 1.2F, 0.5F);
        return true;
    }

    private static boolean soulLedger(CastContext c) {
        ServerPlayer p = c.player();
        double r = c.area(d(c, "radius", 48.0));
        List<LivingEntity> fs = foes(p, p.position(), r);
        if (fs.isEmpty()) return false;
        LivingEntity weakest = null;
        for (LivingEntity e : fs) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, i(c, "duration_ticks", 200), 0, false, false));
            if (weakest == null || e.getHealth() < weakest.getHealth()) weakest = e;
        }
        ArcanaEvents.LEDGER.put(weakest.getUUID(), p);
        fx(p, SpellFxPacket.KIND_RING, weakest.position().add(0, 0.1, 0), Vec3.ZERO, 1.6, c.spec().element().edge, 30, 20);
        p.displayClientMessage(Component.translatable("magic.projectzero.soul_ledger", fs.size(),
                weakest.getDisplayName(), Math.round(weakest.getHealth()), Math.round(weakest.getMaxHealth())), true);
        ring(p, p.position(), 1, 16, c.spec().element(), 24);
        sound(p.serverLevel(), p.position(), SoundEvents.BOOK_PAGE_TURN, 1.6F, 0.6F);
        return true;
    }

    private static boolean undoingEyes(CastContext c) {
        ServerPlayer p = c.player();
        MagicElement el = c.spec().element();
        LivingEntity t = lookTarget(p, d(c, "reach", 40.0));
        Vec3 at = t != null ? t.position() : BoundarySpells.aimSpot(p, 40);
        int undone = 0;
        if (t != null) {
            List<MobEffectInstance> good = new ArrayList<>();
            for (MobEffectInstance m : t.getActiveEffects()) {
                if (m.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) good.add(m);
            }
            for (MobEffectInstance m : good) t.removeEffect(m.getEffect());
            undone += good.size();
            t.setAbsorptionAmount(0);
            if (t instanceof ServerPlayer other) WardService.clear(other);
            MagicDamage.hit(p, t, c.damage(4.0), 20, el, null, HitJuice.Weight.HEAVY);
        }
        for (Projectile s : shots(p, at, c.area(d(c, "radius", 10.0)))) {
            p.serverLevel().sendParticles(ParticleTypes.SMOKE, s.getX(), s.getY(), s.getZ(), 6, 0.1, 0.1, 0.1, 0.02);
            s.discard();
            undone++;
        }
        beam(p, p.getEyePosition().add(0, -0.1, 0), at.add(0, 1, 0), 0.12, el, 8);
        ring(p, at, c.area(10.0), 0.4, el, 14);
        sound(p.serverLevel(), at, SoundEvents.ZOMBIE_VILLAGER_CURE, 0.8F, 1.6F);
        return t != null || undone > 0;
    }

    // ---- secret arts ----

    private static boolean hexShot(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        double dmg = c.damage(d(c, "damage", 6.0));
        double burst = c.damage(d(c, "burst_damage", 24.0));
        SpellProjectileEntity shot = SpellProjectileEntity.create(level, p, el, (float) (0.28 * c.scale()), (float) dmg, 6F, 0, 40);
        Vec3 from = c.castOrigin();
        shot.setPos(from);
        shot.setDeltaMovement(BoundarySpells.aimSpot(p, 96).subtract(from).normalize().scale(d(c, "speed", 3.2)));
        shot.onImpact(e -> {
            for (LivingEntity t : foes(p, e.position(), 1.8)) {
                long now = level.getGameTime();
                long[] s = HEX.computeIfAbsent(t.getUUID(), k -> new long[2]);
                if (now - s[1] > MagicRules.HEX_STACK_TICKS) s[0] = 0;
                s[0]++;
                s[1] = now;
                t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, (int) s[0] - 1));
                t.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, false));
                if (s[0] >= 3) {
                    HEX.remove(t.getUUID());
                    ImpactFrames.onHit(p, t, MagicDamage.hit(p, t, burst, 30, el, null, HitJuice.Weight.FINISHER));
                    ring(p, t.position(), 0.3, 4, el, 14);
                    level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, t.getX(), t.getY(0.5), t.getZ(), 40, 0.4, 0.6, 0.4, 0.15);
                    sound(level, t.position(), SoundEvents.WITHER_BREAK_BLOCK, 1.0F, 1.4F);
                }
                break;
            }
        });
        level.addFreshEntity(shot);
        sound(level, from, SoundEvents.FIRECHARGE_USE, 0.8F, 1.8F);
        return true;
    }

    private static boolean graveFall(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        LivingEntity t = lookTarget(p, d(c, "reach", 36.0));
        if (t == null) return false;
        double dmg = c.damage(d(c, "damage", 26.0));
        Vec3 base = t.position();
        groundCircle(p, ground(level, base), 2.5, el, 40);
        t.setDeltaMovement(0, d(c, "lift", 2.4), 0);
        t.hurtMarked = true;
        fx(p, SpellFxPacket.KIND_BEAM, base, base.add(0, 20, 0), 0.6, el.edge, 10, 3);
        sound(level, base, SoundEvents.WARDEN_SONIC_BOOM, 0.8F, 0.6F);
        MagicScheduler.later(i(c, "slam_after_ticks", 18), () -> {
            if (!t.isAlive()) return;
            t.setDeltaMovement(0, -4.0, 0);
            t.hurtMarked = true;
            MagicScheduler.later(5, () -> {
                if (!t.isAlive()) return;
                Vec3 at = ground(level, t.position());
                ImpactFrames.onHit(p, t, MagicDamage.hit(p, t, dmg, 40, el, null, HitJuice.Weight.FINISHER));
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 4));
                ring(p, at, 0.5, 5, el, 16);
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 2.0F, 0.6F);
                ElementBlast.crater(p, "graveFall", at, ElementBlast.radius(c, ElementBlast.Tier.FULL), el);
            });
        });
        return true;
    }

    private static boolean reversal(CastContext c) {
        ServerPlayer p = c.player();
        int ticks = i(c, "duration_ticks", 80);
        ArcanaEvents.REVERSAL.put(p.getUUID(), ArcanaEvents.now(p) + ticks);
        MagicElement el = c.spec().element();
        every(p, ticks, age -> {
            if (age % 6 == 0) p.serverLevel().sendParticles(ParticleTypes.SOUL, p.getX(), p.getY(0.6), p.getZ(), 2, 0.4, 0.5, 0.4, 0.02);
        }, null);
        ring(p, p.position().add(0, 1, 0), 2.0, 0.3, el, 12);
        sound(p.serverLevel(), p.position(), SoundEvents.TOTEM_USE, 0.6F, 1.6F);
        return true;
    }

    private static boolean fateBender(CastContext c) {
        ServerPlayer p = c.player();
        ArcanaEvents.FATE.put(p.getUUID(), ArcanaEvents.now(p) + i(c, "duration_ticks", 600));
        ring(p, p.position(), 0.3, 3.0, c.spec().element(), 16);
        sound(p.serverLevel(), p.position(), SoundEvents.ENCHANTMENT_TABLE_USE, 1.2F, 0.5F);
        return true;
    }
}
