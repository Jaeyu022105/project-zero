package com.projectzero.magic;

import com.projectzero.ProjectZero;
import com.projectzero.affinity.AilmentService;
import com.projectzero.fx.Fx;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.skills.PlayerSkills;
import com.projectzero.skills.SkillBehaviors;
import com.projectzero.skills.SkillService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Warding counters (MAGIC-COMBAT-PLAN §5c, §5d): Counterseal cancels an enemy spell during its
 * Opening and Signal, Mirror Ward sends projectiles and curses back for a second, Unweave dispels
 * your ailments or strips an enemy's buff.
 */
public final class WardingSpells {
    private WardingSpells() {}

    public static final ResourceLocation COUNTERSEAL = ProjectZero.id("counterseal");
    public static final ResourceLocation MIRROR_WARD = ProjectZero.id("mirror_ward");
    public static final ResourceLocation UNWEAVE = ProjectZero.id("unweave");

    /** Mirror Ward end tick by player. */
    private static final Map<UUID, Long> MIRRORS = new ConcurrentHashMap<>();

    static void registerAll() {
        reg(COUNTERSEAL, WardingSpells::counterseal);
        reg(MIRROR_WARD, WardingSpells::mirrorWard);
        reg(UNWEAVE, WardingSpells::unweave);
    }

    private static void reg(ResourceLocation id, MagicSpells.SpellBehavior b) {
        MagicSpells.register(id, b);
        SkillBehaviors.register(id, (player, skill, params) -> false);
    }

    // ---- Counterseal (§5c) ----

    /**
     * A fast sigil traced at a casting enemy. Landed during its Opening or Signal it cancels the
     * spell, Backlashes and staggers the caster and returns half the mana. A miss wastes the mana.
     */
    private static boolean counterseal(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        double range = GsonHelper.getAsDouble(c.skill().params(), "range", MagicRules.COUNTER_RANGE);
        Mob target = EnemyCasting.castingTarget(p, range);
        Vec3 from = c.castOrigin();
        Vec3 to = target != null ? target.getBoundingBox().getCenter() : from.add(p.getLookAngle().scale(4.0));
        int rgb = MagicElement.ARCANE.edge;
        // The sigil line hangs a moment, then flies (§9e).
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BEAM, from.x, from.y, from.z,
                to.x, to.y, to.z, 0.08F, rgb, 6, 0));
        if (target == null) {
            level.sendParticles(Fx.rune(rgb, 0.8F), to.x, to.y, to.z, 6, 0.2, 0.2, 0.2, 0.02);
            level.playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.4F, 1.6F);
            p.displayClientMessage(Component.translatable("magic.projectzero.counter.miss").withStyle(ChatFormatting.GRAY), true);
            return true;
        }
        boolean cancelled = EnemyCasting.counter(target, p);
        level.sendParticles(Fx.shard(rgb, 1.1F), to.x, to.y, to.z, cancelled ? 18 : 8, 0.4, 0.4, 0.4, 0.15);
        // TODO(sound): our own counter snap.
        level.playSound(null, to.x, to.y, to.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.0F, cancelled ? 1.5F : 1.1F);
        if (cancelled) {
            int refund = (int) Math.round(c.skill().manaCost() * MagicRules.COUNTER_REFUND);
            // After the cast's own cost is taken (next tick), so the refund is not lost to the cap.
            MagicScheduler.later(1, () -> {
                if (!p.isAlive()) return;
                PlayerSkills data = SkillService.get(p);
                data.setMana(data.rawMana() + refund, SkillService.maxMana(p));
                SkillService.set(p, data);
            });
            p.displayClientMessage(Component.translatable("magic.projectzero.counter.landed").withStyle(ChatFormatting.AQUA), true);
        } else {
            p.displayClientMessage(Component.translatable("magic.projectzero.counter.partial").withStyle(ChatFormatting.YELLOW), true);
        }
        return true;
    }

    // ---- Mirror Ward (§5d) ----

    /** A flat mirror pane for 1 s: projectiles and curses from the front go back to their caster. Melee passes. */
    private static boolean mirrorWard(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        int ticks = GsonHelper.getAsInt(c.skill().params(), "ticks", MagicRules.MIRROR_TICKS);
        MIRRORS.put(p.getUUID(), level.getGameTime() + ticks);
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 at = p.getEyePosition().add(flat.scale(1.0)).add(0, -0.35, 0);
        float half = (float) c.size(GsonHelper.getAsDouble(c.skill().params(), "size", 1.0));
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_MIRROR, at.x, at.y, at.z,
                flat.x, 0, flat.z, half, 0xDDEEFF, ticks, 0));
        // TODO(sound): our own mirror chime.
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.6F);
        return true;
    }

    public static boolean mirrorActive(LivingEntity e) {
        Long until = MIRRORS.get(e.getUUID());
        if (until == null) return false;
        if (e.level().getGameTime() > until) {
            MIRRORS.remove(e.getUUID(), until);
            return false;
        }
        return true;
    }

    private static boolean inFront(LivingEntity e, Vec3 source) {
        Vec3 look = e.getLookAngle();
        Vec3 a = new Vec3(look.x, 0, look.z), b = new Vec3(source.x - e.getX(), 0, source.z - e.getZ());
        if (a.lengthSqr() < 1.0E-5 || b.lengthSqr() < 1.0E-5) return true;
        return a.normalize().dot(b.normalize()) >= MagicRules.MIRROR_FRONT_DOT;
    }

    /** Called before the Lattice Ward: a mirrored projectile goes back where it came from. */
    static boolean mirror(ServerPlayer p, LivingAttackEvent event) {
        if (!mirrorActive(p)) return false;
        Entity direct = event.getSource().getDirectEntity();
        if (!(direct instanceof Projectile)) return false; // melee passes the mirror
        if (!inFront(p, direct.position())) return false;
        Entity attacker = event.getSource().getEntity();
        Vec3 back = attacker != null ? attacker.getEyePosition().subtract(p.getEyePosition()) : p.getLookAngle();
        if (!WardService.returnProjectile(p, direct, attacker, back, event.getAmount(), MagicRules.MIRROR_REFLECT)) return false;
        mirrorFlash(p);
        return true;
    }

    /**
     * Enemy curses and ailment spells check this before landing: true if {@code target}'s mirror
     * faces {@code caster}, in which case the caster should take its own spell.
     */
    public static boolean reflectsSpell(LivingEntity target, LivingEntity caster) {
        if (!(target instanceof ServerPlayer p) || !mirrorActive(p) || !inFront(p, caster.position())) return false;
        mirrorFlash(p);
        return true;
    }

    private static void mirrorFlash(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 at = p.getEyePosition().add(p.getLookAngle().scale(1.0));
        level.sendParticles(Fx.glow(0xFFFFFF, 1.8F), at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 2.0F);
    }

    // ---- Unweave (§5d) ----

    /** Strips one buff from the enemy you aim at; with no enemy in the aim cone, clears your own ailments. */
    private static boolean unweave(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        int rgb = MagicElement.ARCANE.edge;
        LivingEntity target = aimed(p, GsonHelper.getAsDouble(c.skill().params(), "range", MagicRules.UNWEAVE_RANGE));
        if (target != null) {
            MobEffectInstance strip = null;
            for (MobEffectInstance inst : target.getActiveEffects()) {
                if (inst.getEffect().value().isBeneficial()) {
                    strip = inst;
                    break;
                }
            }
            Vec3 at = target.getBoundingBox().getCenter();
            level.sendParticles(Fx.rune(rgb, 0.9F), at.x, at.y, at.z, 12, 0.4, 0.5, 0.4, 0.05);
            if (strip != null) {
                target.removeEffect(strip.getEffect());
                p.displayClientMessage(Component.translatable("magic.projectzero.unweave.stripped",
                        strip.getEffect().value().getDisplayName()).withStyle(ChatFormatting.AQUA), true);
            } else {
                p.displayClientMessage(Component.translatable("magic.projectzero.unweave.nothing").withStyle(ChatFormatting.GRAY), true);
            }
            // TODO(M6+): strip one ward layer once enemy wards exist (Duskborn Spellblade).
        } else {
            List<Holder<MobEffect>> bad = new ArrayList<>();
            for (MobEffectInstance inst : p.getActiveEffects()) {
                if (!inst.getEffect().value().isBeneficial()) bad.add(inst.getEffect());
            }
            bad.forEach(p::removeEffect);
            AilmentService.clearEntity(p.getUUID());
            p.clearFire();
            p.setTicksFrozen(0);
            level.sendParticles(Fx.rune(rgb, 1.0F), p.getX(), p.getY() + 1.0, p.getZ(), 16, 0.4, 0.7, 0.4, 0.06);
            p.displayClientMessage(Component.translatable("magic.projectzero.unweave.self").withStyle(ChatFormatting.AQUA), true);
        }
        // TODO(sound): our own unravel.
        level.playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 0.7F, 1.4F);
        return true;
    }

    private static @Nullable LivingEntity aimed(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        LivingEntity best = null;
        double bestDot = MagicRules.COUNTER_AIM_COS;
        AABB box = p.getBoundingBox().inflate(range);
        for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, box, e -> MagicDamage.canHit(p, e))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double dist = to.length();
            if (dist > range || dist < 1.0E-3) continue;
            double dot = to.scale(1.0 / dist).dot(look);
            if (dot > bestDot && p.hasLineOfSight(e)) {
                bestDot = dot;
                best = e;
            }
        }
        return best;
    }

    public static void clearAll() {
        MIRRORS.clear();
    }
}
