package com.projectzero.magic;

import com.projectzero.ProjectZero;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.skills.HitJuice;
import com.projectzero.skills.PlayerSkills;
import com.projectzero.skills.SkillService;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.projectzero.magic.ArcanaKit.*;

/**
 * Batch 3, displacement and exchange (owner, 2026-12-06; our own spells).
 * <ul>
 *   <li>Skyward Step: a launch straight up and a slow, steerable fall.</li>
 *   <li>Circle Gates: two linked circles, at your feet and where you aim; step in one, out the other.</li>
 *   <li>Swap Circle: trade places with the foe you look at.</li>
 *   <li>Arrow Step: a long straight dash that cuts everything on the line.</li>
 *   <li>Evasive Blink: the next blow within a few seconds misses; you blink away from it.</li>
 *   <li>Astral Walk: step half out of the world: unseen, fast, foes lose you.</li>
 *   <li>Far Sight: every living thing for 96 blocks glows for you.</li>
 *   <li>Exchange: every foe around you trades places with another; they reel.</li>
 *   <li>Pathweaver: a road of light to where you aim; speed on it, slow for foes.</li>
 *   <li>Mana Exchange: health into mana (sneak: mana into health).</li>
 *   <li>Adaptive Ward: each kind of harm hurts you less after the first time, for a while.</li>
 *   <li>Transmute: foes in the area turn to stone for a few seconds.</li>
 *   <li>Borrowed Hours: every spell is ready again now; the debt comes due later.</li>
 *   <li>Binding Pact: bind a foe to its spot; its blows on you hurt it too.</li>
 * </ul>
 */
public final class PathSpells {
    private PathSpells() {}

    static final String[] IDS = {"skyward_step", "circle_gates", "swap_circle", "arrow_step", "evasive_blink", "astral_walk",
            "far_sight", "exchange", "pathweaver", "mana_exchange", "adaptive_ward", "transmute", "borrowed_hours", "binding_pact"};

    /** Live Circle Gates per caster: a pair of ends. */
    private static final Map<UUID, Vec3[]> GATES = new HashMap<>();

    static void registerAll() {
        reg(id("skyward_step"), PathSpells::skywardStep);
        reg(id("circle_gates"), PathSpells::circleGates);
        reg(id("swap_circle"), PathSpells::swapCircle);
        reg(id("arrow_step"), PathSpells::arrowStep);
        reg(id("evasive_blink"), PathSpells::evasiveBlink);
        reg(id("astral_walk"), PathSpells::astralWalk);
        reg(id("far_sight"), PathSpells::farSight);
        reg(id("exchange"), PathSpells::exchange);
        reg(id("pathweaver"), PathSpells::pathweaver);
        reg(id("mana_exchange"), PathSpells::manaExchange);
        reg(id("adaptive_ward"), PathSpells::adaptiveWard);
        reg(id("transmute"), PathSpells::transmute);
        reg(id("borrowed_hours"), PathSpells::borrowedHours);
        reg(id("binding_pact"), PathSpells::bindingPact);
    }

    private static ResourceLocation id(String path) {
        return ProjectZero.id(path);
    }

    static void clear(ServerPlayer p) {
        GATES.remove(p.getUUID());
    }

    // ---- displacement ----

    private static boolean skywardStep(CastContext c) {
        ServerPlayer p = c.player();
        MagicElement el = c.spec().element();
        double lift = d(c, "lift", 1.9);
        ring(p, p.position(), 0.4, 3.0, el, 12);
        groundCircle(p, p.position(), 1.6, el, 20);
        p.setDeltaMovement(p.getDeltaMovement().x * 1.4, lift, p.getDeltaMovement().z * 1.4);
        p.hurtMarked = true;
        p.resetFallDistance();
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, i(c, "glide_ticks", 120), 0, false, false));
        p.serverLevel().sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY(), p.getZ(), 20, 0.6, 0.1, 0.6, 0.08);
        sound(p.serverLevel(), p.position(), SoundEvents.BREEZE_JUMP, 1.4F, 0.8F);
        return true;
    }

    private static boolean circleGates(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        Vec3 a = p.position();
        Vec3 aim = BoundarySpells.aimSpot(p, d(c, "reach", 48.0));
        Vec3 b = standable(level, ground(level, aim.subtract(p.getLookAngle().scale(0.6))));
        if (b == null) return false;
        int ticks = i(c, "duration_ticks", 300);
        Vec3[] ends = {a, b};
        GATES.put(p.getUUID(), ends);
        groundCircle(p, a, 1.4, el, ticks);
        groundCircle(p, b, 1.4, el, ticks);
        beam(p, a.add(0, 0.2, 0), b.add(0, 0.2, 0), 0.08, el, 20);
        sound(level, a, SoundEvents.END_PORTAL_FRAME_FILL, 1.2F, 1.2F);
        Map<UUID, Long> cooldown = new HashMap<>();
        every(p, ticks, age -> {
            if (GATES.get(p.getUUID()) != ends) return;
            for (int k = 0; k < 2; k++) {
                Vec3 from = ends[k], to = ends[1 - k];
                for (Entity e : level.getEntitiesOfClass(Entity.class, new AABB(from, from).inflate(1.2, 1.5, 1.2),
                        e -> e instanceof LivingEntity || e instanceof net.minecraft.world.entity.projectile.Projectile)) {
                    Long until = cooldown.get(e.getUUID());
                    if (until != null && until > age) continue;
                    if (e instanceof LivingEntity && e != p && !(e instanceof Player) && !MagicDamage.canHit(p, e)) continue;
                    Vec3 off = e.position().subtract(from);
                    Vec3 v = e.getDeltaMovement();
                    ArcanaKit.teleport(e, to.add(off.x, Math.max(0, off.y), off.z));
                    e.setDeltaMovement(v);
                    e.hurtMarked = true;
                    cooldown.put(e.getUUID(), (long) age + 30);
                    fx(p, SpellFxPacket.KIND_BLINK, from.add(0, 1, 0), to.add(0, 1, 0), 0.4, el.edge, 6, 0);
                    sound(level, to, SoundEvents.ENDERMAN_TELEPORT, 0.6F, 1.4F);
                }
            }
            if (age % 30 == 0) {
                ring(p, ends[0], 0.2, 1.4, el, 14);
                ring(p, ends[1], 0.2, 1.4, el, 14);
            }
        }, () -> GATES.remove(p.getUUID(), ends));
        return true;
    }

    private static boolean swapCircle(CastContext c) {
        ServerPlayer p = c.player();
        MagicElement el = c.spec().element();
        LivingEntity t = lookTarget(p, d(c, "reach", 40.0));
        if (t == null) return false;
        Vec3 mine = p.position(), theirs = t.position();
        groundCircle(p, mine, 1.3, el, 20);
        groundCircle(p, theirs, 1.3, el, 20);
        ArcanaKit.teleport(p, theirs);
        ArcanaKit.teleport(t, mine);
        fx(p, SpellFxPacket.KIND_BLINK, mine.add(0, 1, 0), theirs.add(0, 1, 0), 0.6, el.edge, 10, 0);
        if (t instanceof Mob m) m.setTarget(null);
        t.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0));
        sound(p.serverLevel(), mine, SoundEvents.ENDERMAN_TELEPORT, 1.0F, 0.8F);
        sound(p.serverLevel(), theirs, SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.2F);
        return true;
    }

    private static boolean arrowStep(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        double len = c.area(d(c, "distance", 14.0));
        Vec3 dir = p.getLookAngle().multiply(1, 0.3, 1).normalize();
        Vec3 from = p.position();
        Vec3 end = from;
        for (double s = 1; s <= len; s += 0.5) {
            Vec3 at = from.add(dir.scale(s));
            Vec3 ok = standable(level, at);
            if (ok == null || Math.abs(ok.y - at.y) > 1.5) break;
            end = ok;
        }
        double dmg = c.damage(d(c, "damage", 10.0));
        for (LivingEntity e : Legendary_line(p, from.add(0, 1, 0), end.add(0, 1, 0))) {
            ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg, 16, el, null, HitJuice.Weight.HEAVY));
        }
        ArcanaKit.teleport(p, end);
        p.setDeltaMovement(dir.scale(0.6));
        p.hurtMarked = true;
        fx(p, SpellFxPacket.KIND_BEAM, from.add(0, 1, 0), end.add(0, 1, 0), 0.6, el.edge, 10, 3);
        ring(p, end, 0.3, 2.5, el, 10);
        sound(level, end, SoundEvents.TRIDENT_RIPTIDE_3.value(), 1.2F, 1.4F);
        return true;
    }

    private static List<LivingEntity> Legendary_line(ServerPlayer p, Vec3 a, Vec3 b) {
        return com.projectzero.magic.legendary.Legendary.line(p, a, b, 1.2, 24);
    }

    private static boolean evasiveBlink(CastContext c) {
        ServerPlayer p = c.player();
        ArcanaEvents.EVASIVE.put(p.getUUID(), ArcanaEvents.now(p) + i(c, "window_ticks", 80));
        ring(p, p.position().add(0, 1, 0), 1.2, 0.4, c.spec().element(), 10);
        sound(p.serverLevel(), p.position(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1.0F, 1.6F);
        return true;
    }

    private static boolean astralWalk(CastContext c) {
        ServerPlayer p = c.player();
        MagicElement el = c.spec().element();
        int ticks = i(c, "duration_ticks", 120);
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, ticks, 0, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 2, false, false));
        Vec3 start = p.position();
        groundCircle(p, start, 1.8, el, 30);
        sound(p.serverLevel(), start, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.2F, 0.7F);
        every(p, ticks, age -> {
            if (age % 5 == 0) {
                for (Mob m : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32), m -> m.getTarget() == p)) {
                    m.setTarget(null);
                }
                p.serverLevel().sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY(0.5), p.getZ(), 3, 0.2, 0.4, 0.2, 0.01);
            }
        }, () -> {
            ring(p, p.position(), 0.2, 2.0, el, 10);
            sound(p.serverLevel(), p.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.0F, 1.4F);
        });
        return true;
    }

    private static boolean farSight(CastContext c) {
        ServerPlayer p = c.player();
        int ticks = i(c, "duration_ticks", 200);
        double r = d(c, "radius", 96.0);
        p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, ticks + 40, 0, false, false));
        int found = 0;
        for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r), e -> e != p)) {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks, 0, false, false));
            found++;
        }
        ring(p, p.position(), 1, 24, c.spec().element(), 24);
        p.displayClientMessage(Component.translatable("magic.projectzero.far_sight", found), true);
        sound(p.serverLevel(), p.position(), SoundEvents.ENDER_EYE_DEATH, 1.0F, 0.6F);
        return true;
    }

    private static boolean exchange(CastContext c) {
        ServerPlayer p = c.player();
        MagicElement el = c.spec().element();
        List<LivingEntity> fs = foes(p, p.position(), c.area(d(c, "radius", 12.0)));
        if (fs.size() < 2) return false;
        List<Vec3> spots = new ArrayList<>();
        for (LivingEntity e : fs) spots.add(e.position());
        Collections.rotate(spots, 1 + p.getRandom().nextInt(fs.size() - 1));
        for (int k = 0; k < fs.size(); k++) {
            LivingEntity e = fs.get(k);
            fx(p, SpellFxPacket.KIND_BLINK, e.position().add(0, 1, 0), spots.get(k).add(0, 1, 0), 0.3, el.edge, 8, 0);
            ArcanaKit.teleport(e, spots.get(k));
            e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
            if (e instanceof Mob m) m.setTarget(null);
        }
        ring(p, p.position(), 1, c.area(12.0), el, 16);
        sound(p.serverLevel(), p.position(), SoundEvents.ENDERMAN_TELEPORT, 1.4F, 0.6F);
        return true;
    }

    private static boolean pathweaver(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        Vec3 a = p.position();
        Vec3 b = ground(level, BoundarySpells.aimSpot(p, d(c, "reach", 48.0)));
        int ticks = i(c, "duration_ticks", 240);
        double len = a.distanceTo(b);
        if (len < 2) return false;
        for (double s = 0; s <= len; s += 2.5) groundCircle(p, ground(level, a.add(b.subtract(a).scale(s / len)).add(0, 1, 0)), 1.2, el, ticks);
        sound(level, a, SoundEvents.BEACON_POWER_SELECT, 1.2F, 1.6F);
        every(p, ticks, age -> {
            if (age % 10 != 0) return;
            AABB box = new AABB(a, b).inflate(2.0, 2.0, 2.0);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
                if (distToSegment(e.position(), a, b) > 1.8) continue;
                if (e == p || (e instanceof Player && !MagicDamage.canHit(p, e))) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 25, 3, false, false));
                    e.addEffect(new MobEffectInstance(MobEffects.JUMP, 25, 1, false, false));
                } else if (MagicDamage.canHit(p, e)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 2, false, false));
                }
            }
        }, null);
        return true;
    }

    private static double distToSegment(Vec3 q, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a).multiply(1, 0, 1);
        Vec3 aq = q.subtract(a).multiply(1, 0, 1);
        double t = Math.max(0, Math.min(1, aq.dot(ab) / Math.max(1.0E-6, ab.lengthSqr())));
        return aq.subtract(ab.scale(t)).length();
    }

    // ---- exchange ----

    private static boolean manaExchange(CastContext c) {
        ServerPlayer p = c.player();
        MagicElement el = c.spec().element();
        PlayerSkills data = SkillService.get(p);
        int max = SkillService.maxMana(p);
        if (p.isShiftKeyDown()) {
            double mana = Math.min(data.rawMana(), max * MagicRules.MANA_EXCHANGE_FRACTION);
            if (mana < 1) return false;
            SkillService.setMana(p, data.rawMana() - mana);
            p.heal((float) (mana * MagicRules.MANA_EXCHANGE_HEAL_PER_MANA));
            p.serverLevel().sendParticles(ParticleTypes.HEART, p.getX(), p.getY(1.1), p.getZ(), 5, 0.4, 0.3, 0.4, 0);
        } else {
            float hp = p.getMaxHealth() * MagicRules.MANA_EXCHANGE_HEALTH;
            if (p.getHealth() <= hp + 1) return false;
            p.setHealth(p.getHealth() - hp);
            SkillService.setMana(p, data.rawMana() + hp * MagicRules.MANA_EXCHANGE_MANA_PER_HEALTH);
            p.serverLevel().sendParticles(ParticleTypes.DAMAGE_INDICATOR, p.getX(), p.getY(1.0), p.getZ(), 6, 0.3, 0.3, 0.3, 0.1);
        }
        ring(p, p.position().add(0, 1, 0), 1.6, 0.3, el, 12);
        sound(p.serverLevel(), p.position(), SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F, 0.6F);
        return true;
    }

    private static boolean adaptiveWard(CastContext c) {
        ServerPlayer p = c.player();
        int ticks = i(c, "duration_ticks", 400);
        ArcanaEvents.ADAPTIVE.put(p.getUUID(), ArcanaEvents.now(p) + ticks);
        ArcanaEvents.ADAPTED.remove(p.getUUID());
        MagicElement el = c.spec().element();
        every(p, ticks, age -> {
            if (age % 20 == 0) ring(p, p.position().add(0, 0.1, 0), 1.0, 1.3, el, 16);
        }, null);
        sound(p.serverLevel(), p.position(), SoundEvents.ARMOR_EQUIP_DIAMOND.value(), 1.2F, 0.6F);
        return true;
    }

    private static boolean transmute(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        MagicElement el = c.spec().element();
        Vec3 at = ground(level, BoundarySpells.aimSpot(p, d(c, "reach", 32.0)));
        double r = c.area(d(c, "radius", 5.0));
        int ticks = i(c, "stone_ticks", 80);
        groundCircle(p, at, r, el, ticks);
        int n = 0;
        for (LivingEntity e : foes(p, at, r)) {
            if (e instanceof Mob m) ArcanaEvents.freeze(m, ticks);
            else e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 6, false, true));
            e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 1, false, false));
            e.setDeltaMovement(Vec3.ZERO);
            level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK,
                    net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()), e.getX(), e.getY(0.5), e.getZ(), 30, 0.3, 0.5, 0.3, 0.1);
            n++;
        }
        if (n == 0) return false;
        ring(p, at, 0.5, r, el, 14);
        sound(level, at, SoundEvents.STONE_BREAK, 1.6F, 0.5F);
        return true;
    }

    private static boolean borrowedHours(CastContext c) {
        ServerPlayer p = c.player();
        PlayerSkills data = SkillService.get(p);
        Set<ResourceLocation> ids = new HashSet<>(data.cooldownsView().keySet());
        ids.remove(c.skill().id());
        if (ids.isEmpty()) return false;
        for (ResourceLocation id : ids) data.setCooldown(id, 0);
        SkillService.set(p, data);
        int due = i(c, "debt_after_ticks", 300);
        int debt = i(c, "debt_ticks", 200);
        ring(p, p.position().add(0, 1, 0), 3.0, 0.3, c.spec().element(), 16);
        sound(p.serverLevel(), p.position(), SoundEvents.BELL_BLOCK, 1.2F, 1.8F);
        MagicScheduler.later(due, () -> {
            if (!p.isAlive()) return;
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, debt, 1));
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, debt, 1));
            p.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, debt, 1));
            p.displayClientMessage(Component.translatable("magic.projectzero.borrowed_hours.due"), true);
            sound(p.serverLevel(), p.position(), SoundEvents.BELL_RESONATE, 1.0F, 0.5F);
        });
        return true;
    }

    private static boolean bindingPact(CastContext c) {
        ServerPlayer p = c.player();
        MagicElement el = c.spec().element();
        LivingEntity t = lookTarget(p, d(c, "reach", 32.0));
        if (t == null) return false;
        int ticks = i(c, "duration_ticks", 300);
        double leash = d(c, "leash", 5.0);
        Vec3 anchor = t.position();
        ArcanaEvents.PACTS.put(t.getUUID(), p);
        groundCircle(p, anchor, leash, el, ticks);
        sound(p.serverLevel(), anchor, SoundEvents.CHAIN_PLACE, 1.6F, 0.6F);
        every(p, ticks, age -> {
            if (!t.isAlive()) return;
            Vec3 off = t.position().subtract(anchor).multiply(1, 0, 1);
            if (off.length() > leash) {
                push(t, off.normalize().scale(-0.6));
                if (age % 10 == 0) fx(p, SpellFxPacket.KIND_ARC, anchor.add(0, 0.3, 0), t.position().add(0, t.getBbHeight() * 0.5, 0), 0.08, el.edge, 6, 0);
            }
            if (off.length() > leash * 3) ArcanaKit.teleport(t, anchor);
        }, () -> ArcanaEvents.PACTS.remove(t.getUUID(), p));
        return true;
    }
}
