package com.projectzero.jobs.legendary;

import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import com.projectzero.affinity.AilmentService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.combat.PoiseService;
import com.projectzero.leveling.LevelingService;
import com.projectzero.leveling.Stat;
import com.projectzero.skills.HitJuice;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillBehaviors;
import com.projectzero.skills.SkillFx;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Signature skills of the legendary classes and the Sword Cultivator line (owner idea 2026-12-20,
 * DESIGN-DOCUMENT §31): Edgesage / Edgesaint (our sword saint), Hallowed / Living Saint (our saintess),
 * Heavenscorn / Heavenscorn Tyrant (our heavenly demon), Sword Cultivator / Sword Ascendant (sword flight).
 * Every one changes how the class fights a boss: a delayed line cut, travelling crescents, a sanctuary that
 * holds ground, a death ward, a pinning palm, a blood frenzy, flight, and an orbiting sword array.
 */
public final class LegendarySkillBehaviors {
    private LegendarySkillBehaviors() {}

    public static final int EDGE = 0xE8F2FF;      // pale steel-white sword light
    public static final int HALLOW = 0xFFF1B8;    // warm holy gold-white
    public static final int CRIMSON = 0xC8102E;   // demon qi
    public static final int JADE = 0x8FF0C8;      // cultivator sword qi

    public static void registerAll() {
        SkillBehaviors.register(ProjectZero.id("severing_draw"), LegendarySkillBehaviors::castSeveringDraw);
        SkillBehaviors.register(ProjectZero.id("heaven_parting_arc"), LegendarySkillBehaviors::castHeavenPartingArc);
        SkillBehaviors.register(ProjectZero.id("sanctum_hymn"), LegendarySkillBehaviors::castSanctumHymn);
        SkillBehaviors.register(ProjectZero.id("vow_of_ten_lights"), LegendarySkillBehaviors::castVowOfTenLights);
        SkillBehaviors.register(ProjectZero.id("heaven_scorning_palm"), LegendarySkillBehaviors::castHeavenScorningPalm);
        SkillBehaviors.register(ProjectZero.id("blood_demon_ascension"), LegendarySkillBehaviors::castBloodDemonAscension);
        SkillBehaviors.register(ProjectZero.id("sword_flight"), SwordFlight::toggle);
        SkillBehaviors.register(ProjectZero.id("myriad_sword_array"), SwordFlight::castArray);
    }

    // ---- helpers ----

    static float scaledAttack(ServerPlayer player, double mult, Stat stat, double statRatio) {
        double base = Math.max(4.0, player.getAttributeValue(Attributes.ATTACK_DAMAGE));
        return (float) (base * mult + LevelingService.get(player).get(stat) * statRatio);
    }

    static List<LivingEntity> hostilesIn(ServerPlayer player, Vec3 c, double r) {
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r),
                e -> e != player && e.isAlive() && !e.isAlliedTo(player) && e instanceof Mob
                        && !(e instanceof OwnableEntity o && player.getUUID().equals(o.getOwnerUUID())));
    }

    static Vec3 flatForward(ServerPlayer player) {
        Vec3 look = new Vec3(player.getLookAngle().x, 0, player.getLookAngle().z);
        return look.lengthSqr() > 1.0E-4 ? look.normalize() : Vec3.directionFromRotation(0, player.getYRot());
    }

    /** Distance from point p to segment a-b. */
    static double segmentDistance(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double t = Mth.clamp(p.subtract(a).dot(ab) / Math.max(1.0E-6, ab.lengthSqr()), 0.0, 1.0);
        return p.distanceTo(a.add(ab.scale(t)));
    }

    // ---- Edgesage: Severing Draw ----

    /**
     * Iai cut. The blade stays sheathed for {@code delay_ticks} while thin cut lines mark the path (the tell, and
     * the player's window to line it up); then one draw cuts everything along {@code length} blocks ahead.
     */
    private static boolean castSeveringDraw(ServerPlayer player, Skill skill, JsonObject params) {
        double length = GsonHelper.getAsDouble(params, "length", 14.0);
        double width = GsonHelper.getAsDouble(params, "width", 1.6);
        int delay = GsonHelper.getAsInt(params, "delay_ticks", 8);
        double poise = GsonHelper.getAsDouble(params, "poise_damage", 45.0);
        float dmg = scaledAttack(player, GsonHelper.getAsDouble(params, "damage_mult", 2.1), Stat.AGILITY, 0.35);
        ServerLevel level = player.serverLevel();
        Vec3 dir = player.getLookAngle().normalize();
        Vec3 from = player.getEyePosition().subtract(0, 0.4, 0);
        Vec3 to = from.add(dir.scale(length));
        SkillFx.line(level, from, to, 0.6, SkillFx.dust(EDGE, 0.6F));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_IRON.value(),
                SoundSource.PLAYERS, 0.9F, 0.6F);
        SkillFx.later(delay, () -> {
            if (!player.isAlive()) return;
            Set<UUID> hit = new HashSet<>();
            for (LivingEntity e : hostilesIn(player, from.add(to).scale(0.5), length / 2 + width)) {
                if (segmentDistance(e.getBoundingBox().getCenter(), from, to) > width + e.getBbWidth() / 2) continue;
                if (!hit.add(e.getUUID())) continue;
                e.hurt(level.damageSources().playerAttack(player), dmg);
                PoiseService.damagePoise(e, poise, player);
                HitJuice.impact(player, e, EDGE, HitJuice.Weight.HEAVY);
            }
            SkillFx.line(level, from, to, 0.25, SkillFx.dust(EDGE, 1.3F));
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, to.x, to.y, to.z, 1, 0, 0, 0, 0);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP,
                    SoundSource.PLAYERS, 1.2F, 0.55F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_RIPTIDE_1.value(),
                    SoundSource.PLAYERS, 0.8F, 1.6F);
            if (!hit.isEmpty()) HitJuice.casterFeel(player, HitJuice.Weight.FINISHER);
        });
        return true;
    }

    // ---- Edgesaint: Heaven-Parting Arc ----

    /** Three crescents of sword light, one after another, each flying {@code range} blocks and cutting what it passes. */
    private static boolean castHeavenPartingArc(ServerPlayer player, Skill skill, JsonObject params) {
        double range = GsonHelper.getAsDouble(params, "range", 20.0);
        double halfWidth = GsonHelper.getAsDouble(params, "half_width", 3.0);
        int waves = GsonHelper.getAsInt(params, "waves", 3);
        double poise = GsonHelper.getAsDouble(params, "poise_damage", 20.0);
        float dmg = scaledAttack(player, GsonHelper.getAsDouble(params, "damage_mult", 1.4), Stat.AGILITY, 0.25);
        ServerLevel level = player.serverLevel();
        Vec3 fwd = flatForward(player);
        Vec3 side = new Vec3(-fwd.z, 0, fwd.x);
        player.setDeltaMovement(player.getDeltaMovement().add(0, 0.42, 0));
        player.hurtMarked = true;
        for (int w = 0; w < waves; w++) {
            final int wave = w;
            Vec3 start = player.position().add(0, 1.0 + w * 0.25, 0);
            Set<UUID> hit = new HashSet<>();
            int steps = (int) Math.ceil(range / 2.0);
            for (int s = 0; s <= steps; s++) {
                final double dist = 1.5 + s * 2.0;
                SkillFx.later(4 + w * 5 + s, () -> {
                    Vec3 c = start.add(fwd.scale(dist));
                    SkillFx.crescent(level, c, fwd, halfWidth, SkillFx.dust(EDGE, 1.1F));
                    for (LivingEntity e : hostilesIn(player, c, halfWidth + 1.0)) {
                        Vec3 rel = e.position().subtract(c);
                        if (Math.abs(rel.dot(fwd)) > 1.6 || Math.abs(rel.dot(side)) > halfWidth + 0.6) continue;
                        if (!hit.add(e.getUUID())) continue;
                        e.hurt(level.damageSources().playerAttack(player), dmg);
                        PoiseService.damagePoise(e, poise, player);
                        HitJuice.impact(player, e, EDGE, wave == 2 ? HitJuice.Weight.HEAVY : HitJuice.Weight.LIGHT);
                    }
                });
            }
            SkillFx.later(4 + w * 5, () -> level.playSound(null, start.x, start.y, start.z,
                    SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.1F, 0.7F + wave * 0.15F));
        }
        return true;
    }

    // ---- Hallowed: Sanctum Hymn ----

    /** A dome of light where it is cast: allies inside heal and shed a harmful effect each second; the undead
     *  and hexed burn, and every hostile is pushed back to its edge. Holds a piece of ground in a boss fight. */
    private static boolean castSanctumHymn(ServerPlayer player, Skill skill, JsonObject params) {
        double radius = GsonHelper.getAsDouble(params, "radius", 8.0);
        int duration = GsonHelper.getAsInt(params, "duration_ticks", 160);
        float heal = GsonHelper.getAsFloat(params, "heal_per_second", 2.0F);
        float holy = scaledAttack(player, GsonHelper.getAsDouble(params, "holy_mult", 0.6), Stat.SENSE, 0.2);
        ServerLevel level = player.serverLevel();
        Vec3 c = player.position();
        SkillFx.sigil(level, c, radius, HALLOW);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
        for (int t = 0; t <= duration; t += 20) {
            final boolean last = t + 20 > duration;
            SkillFx.later(t, () -> {
                SkillFx.dome(level, c, radius, 48, SkillFx.dust(HALLOW, 1.0F));
                AABB box = new AABB(c, c).inflate(radius);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
                    if (e.position().distanceTo(c) > radius) continue;
                    boolean ally = e == player || e instanceof Player || e.isAlliedTo(player)
                            || (e instanceof OwnableEntity o && o.getOwnerUUID() != null);
                    if (ally) {
                        e.heal(heal);
                        e.getActiveEffects().stream()
                                .filter(i -> i.getEffect().value().getCategory() == MobEffectCategory.HARMFUL)
                                .findFirst().ifPresent(i -> e.removeEffect(i.getEffect()));
                        level.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + 1.0, e.getZ(), 2, 0.3, 0.4, 0.3, 0.01);
                    } else if (e instanceof Mob) {
                        if (e.getType().is(EntityTypeTags.UNDEAD) || e.hasEffect(MobEffects.WITHER)) {
                            e.hurt(level.damageSources().magic(), holy);
                            AilmentService.applyElementalAilment(DamageTag.SUN, e, player);
                        }
                        Vec3 out = e.position().subtract(c);
                        out = out.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : out.normalize();
                        e.setDeltaMovement(out.x * 0.7, 0.2, out.z * 0.7);
                        e.hurtMarked = true;
                    }
                }
                if (last) level.playSound(null, c.x, c.y, c.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.8F, 1.3F);
            });
        }
        return true;
    }

    // ---- Living Saint: Vow of Ten Lights ----

    /** For {@code duration_ticks}, the caster and every player within {@code radius} carry a vow: the first blow
     *  that would kill them is refused (LegendaryEvents) and they stand back up at 30% health in a burst of light. */
    private static boolean castVowOfTenLights(ServerPlayer player, Skill skill, JsonObject params) {
        double radius = GsonHelper.getAsDouble(params, "radius", 10.0);
        int duration = GsonHelper.getAsInt(params, "duration_ticks", 600);
        ServerLevel level = player.serverLevel();
        long until = level.getGameTime() + duration;
        for (Player p : level.getEntitiesOfClass(Player.class, player.getBoundingBox().inflate(radius), Player::isAlive)) {
            p.getPersistentData().putLong(LegendaryEvents.VOW_KEY, until);
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
            SkillFx.spiral(level, p.position(), 2.4, 0.9, 3, 30, SkillFx.dust(HALLOW, 0.9F));
        }
        // ten lights circle the saint for a moment
        for (int i = 0; i < 10; i++) {
            double a = i * Mth.TWO_PI / 10;
            Vec3 at = player.position().add(Math.cos(a) * 1.6, 2.2, Math.sin(a) * 1.6);
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 3, 0.05, 0.05, 0.05, 0.0);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE,
                SoundSource.PLAYERS, 1.2F, 1.2F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT,
                SoundSource.PLAYERS, 0.9F, 1.5F);
        return true;
    }

    // ---- Heavenscorn: Heaven-Scorning Palm ----

    /** A crimson palm print opens on the ground ahead (the tell), then a giant palm of demon qi slams down on it:
     *  everything inside is dragged to its centre, pinned and staggered. */
    private static boolean castHeavenScorningPalm(ServerPlayer player, Skill skill, JsonObject params) {
        double reach = GsonHelper.getAsDouble(params, "reach", 6.0);
        double radius = GsonHelper.getAsDouble(params, "radius", 5.0);
        int delay = GsonHelper.getAsInt(params, "delay_ticks", 10);
        double poise = GsonHelper.getAsDouble(params, "poise_damage", 55.0);
        int pin = GsonHelper.getAsInt(params, "pin_ticks", 40);
        float dmg = scaledAttack(player, GsonHelper.getAsDouble(params, "damage_mult", 2.2), Stat.STRENGTH, 0.35);
        ServerLevel level = player.serverLevel();
        Vec3 c = player.position().add(flatForward(player).scale(reach));
        SkillFx.sigil(level, c.add(0, 0.05, 0), radius, CRIMSON);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.PLAYERS, 0.8F, 1.3F);
        SkillFx.later(delay, () -> {
            SkillFx.column(level, c, 6.0, radius * 0.6, 40, SkillFx.dust(CRIMSON, 1.6F));
            SkillFx.blockShockwave(level, c, 0.5, radius, 8);
            SkillFx.shockwave(level, c.add(0, 0.2, 0), 0.5, radius + 1.5, 8, SkillFx.dust(CRIMSON, 1.3F));
            boolean any = false;
            for (LivingEntity e : hostilesIn(player, c, radius)) {
                Vec3 in = c.subtract(e.position());
                e.setDeltaMovement(in.x * 0.25, -0.4, in.z * 0.25);
                e.hurtMarked = true;
                e.hurt(level.damageSources().playerAttack(player), dmg);
                PoiseService.damagePoise(e, poise, player);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, pin, 3));
                HitJuice.impact(player, e, CRIMSON, HitJuice.Weight.HEAVY);
                any = true;
            }
            if (any) HitJuice.casterFeel(player, HitJuice.Weight.FINISHER);
            HitJuice.groundImpact(player, c, radius);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 1.4F, 0.6F);
            level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.7F, 0.6F);
        });
        return true;
    }

    // ---- Heavenscorn Tyrant: Blood Demon Ascension ----

    /** Crimson frenzy for {@code duration_ticks}: melee hits heal you for part of the damage and burst on the
     *  enemies around the target, but the demon qi eats a little of your own health each second (LegendaryEvents). */
    private static boolean castBloodDemonAscension(ServerPlayer player, Skill skill, JsonObject params) {
        int duration = GsonHelper.getAsInt(params, "duration_ticks", 240);
        ServerLevel level = player.serverLevel();
        player.getPersistentData().putLong(LegendaryEvents.FRENZY_KEY, level.getGameTime() + duration);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, duration, 1));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, 0));
        SkillFx.spiral(level, player.position(), 2.6, 1.1, 4, 30, SkillFx.dust(CRIMSON, 1.2F));
        SkillFx.shockwave(level, player.position().add(0, 0.1, 0), 0.4, 4.0, 6, SkillFx.dust(CRIMSON, 1.0F));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WITHER_SPAWN,
                SoundSource.PLAYERS, 0.5F, 1.6F);
        return true;
    }
}
