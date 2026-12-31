package com.projectzero.den.shade;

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
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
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
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The powers of the four Monarch classes beside the Umbral one (DESIGN-DOCUMENT §8, §24c). Each has a domain, a piece of
 * ground where its own rule holds for a while, and one strike of its own. Numbers come from the skill files.
 */
public final class CrownPowers {
    private CrownPowers() {}

    public static final ResourceLocation MERIDIAN = ProjectZero.id("meridian_monarch"), SEVERANCE = ProjectZero.id("severance_monarch"),
            VESPER = ProjectZero.id("vesper_monarch"), SANGUINE = ProjectZero.id("sanguine_monarch");
    private static final int NOON = 0xFFC850, EDGE = 0xE8F2FF, DUSK = 0xC9B4FF, BLOOD = 0xC8102E;

    private static final class Domain {
        final ResourceLocation crown;
        final ServerLevel level;
        final Vec3 at;
        final double radius, power;
        final int color;
        int left;
        /** Those the Vesper Monarch's domain has already kept alive once. */
        final Set<UUID> spared = new HashSet<>();

        Domain(ResourceLocation crown, ServerLevel level, Vec3 at, double radius, double power, int color, int left) {
            this.crown = crown;
            this.level = level;
            this.at = at;
            this.radius = radius;
            this.power = power;
            this.color = color;
            this.left = left;
        }

        boolean covers(LivingEntity e) {
            return e.level() == level && Math.abs(e.getY() - at.y) < radius && Math.hypot(e.getX() - at.x, e.getZ() - at.z) <= radius;
        }
    }

    /** One domain to a Monarch; opening another closes the first. */
    private static final Map<UUID, Domain> OPEN = new HashMap<>();
    /** True while an echo of the Severance Monarch's domain lands, so that an echo has no echo. */
    private static boolean echoing;

    public static void registerAll() {
        domain("high_noon", MERIDIAN, NOON, SoundEvents.BEACON_ACTIVATE);
        domain("still_edge", SEVERANCE, EDGE, SoundEvents.TRIDENT_RETURN);
        domain("evensong", VESPER, DUSK, SoundEvents.BELL_RESONATE);
        domain("red_tithe", SANGUINE, BLOOD, SoundEvents.WARDEN_SONIC_CHARGE);
        SkillBehaviors.register(ProjectZero.id("sunlance"), CrownPowers::castSunlance);
        SkillBehaviors.register(ProjectZero.id("ten_paces"), CrownPowers::castTenPaces);
        SkillBehaviors.register(ProjectZero.id("kindly_light"), CrownPowers::castKindlyLight);
        SkillBehaviors.register(ProjectZero.id("blood_price"), CrownPowers::castBloodPrice);
    }

    private static void domain(String skill, ResourceLocation crown, int color, SoundEvent sound) {
        SkillBehaviors.register(ProjectZero.id(skill), (player, s, params) -> {
            if (!holds(player, crown)) return false;
            double radius = GsonHelper.getAsDouble(params, "radius", 13);
            Domain d = new Domain(crown, player.serverLevel(), player.position(), radius, GsonHelper.getAsDouble(params, "power", 0.5), color, GsonHelper.getAsInt(params, "duration_ticks", 240));
            OPEN.put(player.getUUID(), d);
            SkillFx.sigil(d.level, d.at, radius * 0.55, color);
            SkillFx.sigil(d.level, d.at.add(0, 0.03, 0), radius, color);
            SkillFx.shockwave(d.level, d.at.add(0, 0.2, 0), 0.5, radius, 12, SkillFx.dust(color, 1.6F));
            SkillFx.column(d.level, d.at, 9, 1.2, 70, SkillFx.dust(color, 1.5F));
            d.level.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 1.6F, 0.7F);
            d.level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2F, 0.6F);
            return true;
        });
    }

    private static boolean holds(ServerPlayer player, ResourceLocation crown) {
        if (MonarchAuthority.holds(player, crown)) return true;
        player.displayClientMessage(Component.translatable("message.projectzero.monarch.not_yours", com.projectzero.jobs.Job.displayName(crown)).withStyle(ChatFormatting.GRAY), true);
        return false;
    }

    private static float attack(ServerPlayer p, double mult, Stat stat) {
        return (float) ((Math.max(4, p.getAttributeValue(Attributes.ATTACK_DAMAGE)) + LevelingService.get(p).get(stat) * 0.2) * mult);
    }

    private static List<LivingEntity> foes(ServerPlayer player, Vec3 at, double r) {
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r), e -> isFoe(player, e));
    }

    private static boolean isFoe(ServerPlayer player, LivingEntity e) {
        if (e == player || !e.isAlive() || e.isAlliedTo(player) || Shades.is(e)) return false;
        if (e instanceof ServerPlayer p) return !p.isCreative() && !p.isSpectator() && com.projectzero.combat.pvp.PvpService.areDueling(player.getUUID(), p.getUUID());
        return e instanceof Mob && !(e instanceof OwnableEntity o && o.getOwnerUUID() != null) && (e instanceof net.minecraft.world.entity.monster.Enemy || ((Mob) e).getTarget() == player);
    }

    // ---------------------------------------------------------------- the domains

    static void tick(net.minecraft.server.MinecraftServer server) {
        for (Iterator<Map.Entry<UUID, Domain>> it = OPEN.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            Domain d = entry.getValue();
            ServerPlayer owner = server.getPlayerList().getPlayer(entry.getKey());
            if (--d.left <= 0 || owner == null || !owner.isAlive() || owner.level() != d.level) {
                d.level.playSound(null, d.at.x, d.at.y, d.at.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.2F, 0.8F);
                it.remove();
                continue;
            }
            if (d.left % 8 == 0) SkillFx.ring(d.level, d.at.add(0, 0.15, 0), d.radius, SkillFx.dust(d.color, 1.3F));
            if (d.left % 40 == 0) {
                SkillFx.dome(d.level, d.at, d.radius, 70, SkillFx.dust(d.color, 1.1F));
                SkillFx.sigil(d.level, d.at, d.radius * 0.55, d.color);
            }
            if (d.left % 20 == 0) beat(owner, d);
        }
    }

    /** Once a second. */
    private static void beat(ServerPlayer owner, Domain d) {
        List<LivingEntity> foes = foes(owner, d.at, d.radius);
        foes.removeIf(e -> !d.covers(e));
        if (d.crown.equals(MERIDIAN)) {
            for (LivingEntity e : foes) {
                e.hurt(d.level.damageSources().playerAttack(owner), attack(owner, d.power * 0.35, Stat.STRENGTH));
                AilmentService.applyElementalAilment(DamageTag.SUN, e, owner);
                e.igniteForSeconds(3);
            }
            for (Player p : allies(d)) p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 45, 0, true, false));
            if (d.left % 40 == 0) foes.stream().filter(LivingEntity::isAlive).max((a, b) -> Float.compare(a.getHealth(), b.getHealth())).ifPresent(e -> {
                e.invulnerableTime = 0;
                e.hurt(d.level.damageSources().playerAttack(owner), attack(owner, d.power * 2, Stat.STRENGTH));
                PoiseService.damagePoise(e, 24, owner);
                SkillFx.column(d.level, e.position(), 12, 0.4, 60, ParticleTypes.FLAME);
                SkillFx.shockwave(d.level, e.position().add(0, 0.2, 0), 0.4, 3, 6, ParticleTypes.FLAME);
                d.level.playSound(null, e.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.4F, 0.6F);
            });
        } else if (d.crown.equals(VESPER)) {
            for (Player p : allies(d)) {
                p.heal((float) (d.power * 4 + LevelingService.get(owner).get(Stat.SENSE) * 0.03));
                p.getActiveEffects().stream().filter(i -> i.getEffect().value().getCategory() == MobEffectCategory.HARMFUL).findFirst().ifPresent(i -> p.removeEffect(i.getEffect()));
                d.level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 3, 0.3, 0.5, 0.3, 0.01);
            }
            for (LivingEntity e : foes) e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 45, 0));
        } else if (d.crown.equals(SANGUINE)) {
            float drunk = 0;
            for (LivingEntity e : foes) {
                float due = Math.min(e.getMaxHealth() * 0.02F, attack(owner, d.power, Stat.VITALITY));
                e.invulnerableTime = 0;
                if (!e.hurt(d.level.damageSources().indirectMagic(owner, owner), due)) continue;
                drunk += due;
                SkillFx.line(d.level, e.getBoundingBox().getCenter(), owner.getBoundingBox().getCenter(), 0.7, SkillFx.dust(BLOOD, 0.9F));
            }
            if (drunk > 0) owner.heal(Math.min(drunk * 0.5F, owner.getMaxHealth() * 0.06F));
        }
    }

    private static List<Player> allies(Domain d) {
        return d.level.getEntitiesOfClass(Player.class, new AABB(d.at, d.at).inflate(d.radius), p -> p.isAlive() && !p.isSpectator() && d.covers(p));
    }

    /** The Severance Monarch's domain: whatever is cut in it is cut again a moment later. */
    static void onHurt(LivingEntity hit, @Nullable net.minecraft.world.entity.Entity by, float amount) {
        if (echoing || !(by instanceof ServerPlayer p) || amount <= 0) return;
        Domain d = OPEN.get(p.getUUID());
        if (d == null || !d.crown.equals(SEVERANCE) || !d.covers(hit)) return;
        float again = (float) (amount * d.power);
        SkillFx.later(10, () -> {
            if (!hit.isAlive() || !p.isAlive() || hit.level() != d.level) return;
            Vec3 c = hit.getBoundingBox().getCenter();
            double a = d.level.random.nextDouble() * Math.PI;
            Vec3 half = new Vec3(Math.cos(a), 0.5, Math.sin(a)).scale(1.2 + hit.getBbWidth());
            SkillFx.line(d.level, c.subtract(half), c.add(half), 0.15, SkillFx.dust(EDGE, 1F));
            d.level.playSound(null, hit.blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 0.8F, 1.7F);
            echoing = true;
            try {
                hit.invulnerableTime = 0;
                hit.hurt(d.level.damageSources().playerAttack(p), again);
            } finally {
                echoing = false;
            }
        });
    }

    /** The Vesper Monarch's domain: nobody on its side dies in it the first time. */
    static boolean spares(ServerPlayer dying) {
        for (var e : OPEN.entrySet()) {
            Domain d = e.getValue();
            if (!d.crown.equals(VESPER) || !d.covers(dying) || com.projectzero.combat.pvp.PvpService.areDueling(e.getKey(), dying.getUUID()) || !d.spared.add(dying.getUUID())) continue;
            dying.setHealth(1F);
            dying.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 4));
            SkillFx.column(d.level, dying.position(), 5, 0.7, 50, SkillFx.dust(DUSK, 1.4F));
            d.level.playSound(null, dying.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 2F, 0.6F);
            return true;
        }
        return false;
    }

    static void end(ServerPlayer player, ResourceLocation crown) {
        Domain d = OPEN.get(player.getUUID());
        if (d != null && d.crown.equals(crown)) OPEN.remove(player.getUUID());
    }

    static void clear() { OPEN.clear(); }

    // ---------------------------------------------------------------- the strikes

    /** A lance of noon: a short aim, then everything on the line is run through. */
    private static boolean castSunlance(ServerPlayer player, Skill skill, JsonObject params) {
        if (!holds(player, MERIDIAN)) return false;
        double range = GsonHelper.getAsDouble(params, "range", 26);
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 1F, 1.5F);
        SkillFx.later(8, () -> {
            if (!player.isAlive() || player.level() != level) return;
            Vec3 from = player.getEyePosition().subtract(0, 0.3, 0), to = from.add(player.getLookAngle().scale(range));
            var wall = level.clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, player));
            to = wall.getLocation();
            for (LivingEntity e : foes(player, from.add(to).scale(0.5), range * 0.5 + 2)) {
                if (e.getBoundingBox().inflate(0.8).clip(from, to).isEmpty()) continue;
                e.hurt(level.damageSources().playerAttack(player), attack(player, GsonHelper.getAsDouble(params, "damage_mult", 2.2), Stat.STRENGTH));
                e.igniteForSeconds(5);
                PoiseService.damagePoise(e, GsonHelper.getAsDouble(params, "poise_damage", 40), player);
                HitJuice.impact(player, e, NOON, HitJuice.Weight.HEAVY);
            }
            SkillFx.line(level, from, to, 0.25, SkillFx.dust(NOON, 1.8F));
            SkillFx.line(level, from, to, 0.6, ParticleTypes.FLAME);
            SkillFx.shockwave(level, to, 0.3, 2.5, 6, SkillFx.dust(NOON, 1.4F));
            level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.4F, 0.5F);
        });
        return true;
    }

    /** One step ten paces long; the cuts open behind it. */
    private static boolean castTenPaces(ServerPlayer player, Skill skill, JsonObject params) {
        if (!holds(player, SEVERANCE)) return false;
        double range = GsonHelper.getAsDouble(params, "range", 10);
        ServerLevel level = player.serverLevel();
        Vec3 dir = player.getLookAngle().multiply(1, 0, 1);
        if (dir.lengthSqr() < 1e-4) return false;
        dir = dir.normalize();
        Vec3 from = player.position(), to = from;
        for (double d = 0.5; d <= range; d += 0.5) {
            Vec3 next = from.add(dir.scale(d));
            if (level.noCollision(player, player.getBoundingBox().move(next.subtract(from)))) to = next;
            else if (level.noCollision(player, player.getBoundingBox().move(next.subtract(from).add(0, 1, 0)))) to = next.add(0, 1, 0);
            else break;
        }
        if (to.distanceToSqr(from) < 1) return false;
        player.teleportTo(to.x, to.y, to.z);
        player.fallDistance = 0;
        player.invulnerableTime = Math.max(player.invulnerableTime, 10);
        Vec3 a = from.add(0, 1, 0), b = to.add(0, 1, 0);
        List<LivingEntity> passed = foes(player, a.add(b).scale(0.5), range * 0.5 + 2);
        passed.removeIf(e -> e.getBoundingBox().inflate(1.3).clip(a, b).isEmpty() && !e.getBoundingBox().inflate(1.3).contains(a));
        SkillFx.line(level, a, b, 0.2, SkillFx.dust(EDGE, 1.2F));
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.3F, 0.5F);
        SkillFx.later(7, () -> {
            for (LivingEntity e : passed) {
                if (!e.isAlive() || !player.isAlive()) continue;
                e.hurt(level.damageSources().playerAttack(player), attack(player, GsonHelper.getAsDouble(params, "damage_mult", 1.9), Stat.AGILITY));
                PoiseService.damagePoise(e, GsonHelper.getAsDouble(params, "poise_damage", 30), player);
                HitJuice.impact(player, e, EDGE, HitJuice.Weight.HEAVY);
                Vec3 c = e.getBoundingBox().getCenter();
                SkillFx.crescent(level, c, b.subtract(a).normalize(), 1.6, SkillFx.dust(EDGE, 1.1F));
            }
            if (!passed.isEmpty()) level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.2F, 1.4F);
        });
        return true;
    }

    /** Mends whoever is looked at, or the Monarch when nobody is. */
    private static boolean castKindlyLight(ServerPlayer player, Skill skill, JsonObject params) {
        if (!holds(player, VESPER)) return false;
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition(), end = eye.add(player.getLookAngle().scale(GsonHelper.getAsDouble(params, "range", 24)));
        LivingEntity who = player;
        double best = Double.MAX_VALUE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(2), e -> e != player && e.isAlive()
                && (e instanceof Player || e.isAlliedTo(player) || e instanceof OwnableEntity o && o.getOwnerUUID() != null))) {
            if (e.getBoundingBox().inflate(0.7).clip(eye, end).isPresent() && e.distanceToSqr(player) < best) {
                best = e.distanceToSqr(player);
                who = e;
            }
        }
        who.heal((float) (who.getMaxHealth() * GsonHelper.getAsDouble(params, "heal_share", 0.4)));
        who.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
        LivingEntity w = who;
        List.copyOf(w.getActiveEffects()).stream().filter(i -> i.getEffect().value().getCategory() == MobEffectCategory.HARMFUL).forEach(i -> w.removeEffect(i.getEffect()));
        if (who != player) SkillFx.line(level, eye.subtract(0, 0.4, 0), who.getBoundingBox().getCenter(), 0.4, SkillFx.dust(DUSK, 1F));
        SkillFx.spiral(level, who.position(), 2.4, 0.8, 3, 20, SkillFx.dust(DUSK, 1.1F));
        level.playSound(null, who.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.4F, 1.1F);
        return true;
    }

    /** Pays with blood, and collects with interest. */
    private static boolean castBloodPrice(ServerPlayer player, Skill skill, JsonObject params) {
        if (!holds(player, SANGUINE)) return false;
        float price = (float) (player.getMaxHealth() * GsonHelper.getAsDouble(params, "price", 0.2));
        if (player.getHealth() <= price + 1) {
            player.displayClientMessage(Component.translatable("message.projectzero.monarch.no_blood").withStyle(ChatFormatting.RED), true);
            return false;
        }
        player.setHealth(player.getHealth() - price);
        ServerLevel level = player.serverLevel();
        Vec3 fwd = player.getLookAngle().multiply(1, 0, 1).normalize();
        double range = GsonHelper.getAsDouble(params, "range", 9);
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.PLAYERS, 1.2F, 0.7F);
        SkillFx.later(6, () -> {
            if (!player.isAlive()) return;
            for (int i = 1; i <= 4; i++) SkillFx.crescent(level, player.position().add(0, 1, 0).add(fwd.scale(range * i / 4)), fwd, range * i / 6, SkillFx.dust(BLOOD, 1.8F));
            boolean any = false;
            for (LivingEntity e : foes(player, player.position(), range)) {
                Vec3 to = e.position().subtract(player.position()).multiply(1, 0, 1);
                if (to.length() > 2 && to.normalize().dot(fwd) < 0.45) continue;
                e.hurt(level.damageSources().playerAttack(player), attack(player, GsonHelper.getAsDouble(params, "damage_mult", 3), Stat.VITALITY));
                PoiseService.damagePoise(e, GsonHelper.getAsDouble(params, "poise_damage", 60), player);
                HitJuice.impact(player, e, BLOOD, HitJuice.Weight.FINISHER);
                any = true;
            }
            if (any) HitJuice.casterFeel(player, HitJuice.Weight.FINISHER);
            level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9F, 0.6F);
        });
        return true;
    }
}
