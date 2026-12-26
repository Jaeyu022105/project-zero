package com.projectzero.gods;

import com.google.gson.JsonObject;
import com.projectzero.fx.Fx;
import com.projectzero.skills.HitJuice;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillBehaviors;
import com.projectzero.skills.SkillFx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The one skill each god lends (DESIGN-DOCUMENT §36q). They grow with the power the player carries. */
public final class GodSkills {
    private GodSkills() {}

    public static void registerAll() {
        SkillBehaviors.register(God.POSEIDON.skill, GodSkills::tidecall);
        SkillBehaviors.register(God.THOR.skill, GodSkills::stormfall);
        SkillBehaviors.register(God.ARES.skill, GodSkills::warcry);
        SkillBehaviors.register(God.HEL.skill, GodSkills::gravecall);
    }

    private static float strength(ServerPlayer p, God god, JsonObject params) {
        return GsonHelper.getAsFloat(params, "damage", 10F) * (0.7F + 0.15F * Oath.of(p).power(god));
    }

    /** A wave runs out ahead and carries everything in its way with it. */
    private static boolean tidecall(ServerPlayer p, Skill skill, JsonObject params) {
        ServerLevel level = p.serverLevel();
        Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize(), side = look.yRot((float) Math.PI / 2), start = p.position();
        float damage = strength(p, God.POSEIDON, params);
        int length = GsonHelper.getAsInt(params, "length", 14);
        Set<LivingEntity> struck = new HashSet<>();
        for (int i = 1; i <= length / 2; i++) {
            Vec3 at = start.add(look.scale(i * 2));
            int step = i;
            SkillFx.later(i * 2, () -> {
                for (int s = -3; s <= 3; s++) {
                    Vec3 c = at.add(side.scale(s * 0.9));
                    level.sendParticles(ParticleTypes.SPLASH, c.x, c.y + 0.9, c.z, 8, 0.3, 0.5, 0.3, 0.1);
                    level.sendParticles(ParticleTypes.FALLING_WATER, c.x, c.y + 1.9 - Math.abs(s) * 0.25, c.z, 3, 0.3, 0.2, 0.3, 0);
                    if (step % 2 == 0) level.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 2.1 - Math.abs(s) * 0.25, c.z, 1, 0.2, 0.1, 0.2, 0.02);
                }
                level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 0.7F, 0.8F);
                for (LivingEntity e : SkillBehaviors.hostilesNear(p, at.add(0, 1, 0), 3.4)) {
                    if (!struck.add(e)) continue;
                    e.hurt(p.damageSources().indirectMagic(p, p), damage);
                    e.clearFire();
                    e.push(look.x * 1.3, 0.45, look.z * 1.3);
                    e.hurtMarked = true;
                    HitJuice.impact(p, e, 0x3FC8D8, HitJuice.Weight.LIGHT);
                }
            });
        }
        p.clearFire();
        return true;
    }

    /** The sky comes down where the player looks. */
    private static boolean stormfall(ServerPlayer p, Skill skill, JsonObject params) {
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 ground = level.clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(28)), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, p)).getLocation();
        // on the first one looked at, or else where the look ends
        Vec3 at = level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, ground).inflate(1), e -> e != p && e.isAlive() && !e.isSpectator()
                        && e.getBoundingBox().inflate(0.5).clip(eye, ground).isPresent()).stream()
                .min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(p))).map(LivingEntity::position).orElse(ground);
        double radius = GsonHelper.getAsDouble(params, "radius", 4.5);
        float damage = strength(p, God.THOR, params);
        SkillFx.sigil(level, at.add(0, 0.1, 0), radius, SkillFx.STORM);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 1F, 1.4F);
        SkillFx.later(14, () -> {
            GodPowers.flash(level, at);
            SkillFx.shockwave(level, at.add(0, 0.2, 0), 0.5, radius, 5, Fx.spark(SkillFx.STORM, 1.2F));
            for (LivingEntity e : SkillBehaviors.hostilesNear(p, at, radius)) {
                GodPowers.strike(p, e, damage);
                HitJuice.impact(p, e, SkillFx.STORM, HitJuice.Weight.LIGHT);
            }
        });
        return true;
    }

    /** Friends near take heart; enemies near lose it, and come for the one who shouted. */
    private static boolean warcry(ServerPlayer p, Skill skill, JsonObject params) {
        ServerLevel level = p.serverLevel();
        double radius = GsonHelper.getAsDouble(params, "radius", 14);
        int time = GsonHelper.getAsInt(params, "duration_ticks", 200), power = Oath.of(p).power(God.ARES);
        for (ServerPlayer friend : level.getPlayers(q -> q.isAlive() && q.distanceTo(p) <= radius && (q == p || !p.canHarmPlayer(q)))) {
            friend.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, time, power >= 4 ? 1 : 0));
            friend.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, time, 0));
        }
        p.addEffect(new MobEffectInstance(GodContent.FURY.getHolder().orElseThrow(), GodRules.FURY_TICKS, GodRules.furyMax(power) - 1, false, false, true));
        for (LivingEntity e : SkillBehaviors.hostilesNear(p, p.position(), radius)) {
            e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, time, 0));
            if (e instanceof Mob m && e instanceof net.minecraft.world.entity.monster.Enemy) m.setTarget(p);
        }
        SkillFx.shockwave(level, p.position().add(0, 0.2, 0), 0.6, radius, 9, SkillFx.dust(God.ARES.color, 1.4F));
        level.playSound(null, p.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 1.2F, 0.9F);
        return true;
    }

    /** Hands out of the ground hold every enemy near and hand their warmth to the caller. */
    private static boolean gravecall(ServerPlayer p, Skill skill, JsonObject params) {
        ServerLevel level = p.serverLevel();
        List<LivingEntity> near = SkillBehaviors.hostilesNear(p, p.position(), GsonHelper.getAsDouble(params, "radius", 9));
        if (near.isEmpty()) return false;
        float damage = strength(p, God.HEL, params);
        int hold = GsonHelper.getAsInt(params, "hold_ticks", 60);
        for (LivingEntity e : near) {
            e.hurt(p.damageSources().indirectMagic(p, p), damage);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, hold, 5));
            level.sendParticles(ParticleTypes.SOUL, e.getX(), e.getY() + 0.3, e.getZ(), 10, 0.5, 0.2, 0.5, 0.03);
            SkillFx.line(level, e.position().add(0, 0.6, 0), p.position().add(0, 1, 0), 0.5, SkillFx.dust(SkillFx.SOUL, 0.8F));
            HitJuice.mark(e, 4, hold);
            p.heal(1.5F);
        }
        level.playSound(null, p.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 2F, 0.7F);
        return true;
    }
}
