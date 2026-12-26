package com.projectzero.gods;

import com.projectzero.ProjectZero;
import com.projectzero.fx.Fx;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.leveling.KillCredit;
import com.projectzero.registry.ModEntities;
import com.projectzero.skills.SkillBehaviors;
import com.projectzero.skills.SkillEffects;
import com.projectzero.skills.SkillFx;
import com.projectzero.ui.NoticeType;
import com.projectzero.worldgen.civ.SettlementPlanner;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What the gods give and what they take (DESIGN-DOCUMENT §36q): the powers and prices of an oath, and what earns favour. */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID)
public final class GodPowers {
    private GodPowers() {}

    private static final ResourceLocation SWIM = ProjectZero.id("oath_swim"), HEALTH = ProjectZero.id("oath_price");

    /** Things that need not outlive the server: blows since the last bolt, the next bolt meant for a player, the last foe struck. */
    private static final class Moment {
        int blows;
        long boltAt;
        LivingEntity foe;
        long foeSince;
    }

    private static final Map<UUID, Moment> MOMENTS = new HashMap<>();
    /** Set while a god's own lightning is dealing its damage, so that it does not call more. */
    private static boolean bolting;

    private static Moment moment(ServerPlayer p) { return MOMENTS.computeIfAbsent(p.getUUID(), k -> new Moment()); }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) { MOMENTS.clear(); }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) { MOMENTS.remove(event.getEntity().getUUID()); }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) { Oath.copy(event.getOriginal(), event.getEntity()); }

    // ---------------------------------------------------------------- once a second

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player instanceof ServerPlayer p) || p.tickCount % 20 != 0 || !p.isAlive()) return;
        Oath o = Oath.of(p);
        refresh(p, o);
        if (p.isCreative() || p.isSpectator()) return;
        if (o.pays(God.THOR)) storm(p);
        if (o.pays(God.ARES)) flight(p, o);
        beasts(p, o);
    }

    public static void refresh(ServerPlayer p) { refresh(p, Oath.of(p)); }

    private static void refresh(ServerPlayer p, Oath o) {
        for (God g : God.values()) show(p, GodContent.oath(g).getHolder().orElseThrow(), o.god == g ? o.rank() : 0);
        show(p, GodContent.STOLEN_SPARK.getHolder().orElseThrow(), Integer.bitCount(o.sparks));
        show(p, GodContent.OATHBREAKER.getHolder().orElseThrow(), o.cursed(OathService.now(p)) ? 1 : 0);
        OathService.matchSkills(p, o);
        int sea = o.power(God.POSEIDON);
        if (sea > 0 && p.isUnderWater()) p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 260, 0, true, false, false));
        set(p, Attributes.WATER_MOVEMENT_EFFICIENCY, SWIM, sea * GodRules.SEA_SPEED, AttributeModifier.Operation.ADD_VALUE);
        set(p, Attributes.MAX_HEALTH, HEALTH, o.pays(God.HEL) ? GodRules.HEALTH_PRICE : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    /** Keeps a lasting effect at {@code level} (1 up), or takes it away at 0. */
    private static void show(ServerPlayer p, Holder<MobEffect> effect, int level) {
        MobEffectInstance now = p.getEffect(effect);
        if (level <= 0) {
            if (now != null) p.removeEffect(effect);
        } else if (now == null || now.getAmplifier() != level - 1) {
            if (now != null) p.removeEffect(effect);
            p.addEffect(new MobEffectInstance(effect, MobEffectInstance.INFINITE_DURATION, level - 1, true, false, true));
        }
    }

    private static void set(ServerPlayer p, Holder<Attribute> what, ResourceLocation id, double amount, AttributeModifier.Operation op) {
        AttributeInstance a = p.getAttribute(what);
        if (a == null) return;
        AttributeModifier now = a.getModifier(id);
        if (now != null && now.amount() == amount) return;
        a.removeModifier(id);
        if (amount != 0) a.addTransientModifier(new AttributeModifier(id, amount, op));
    }

    // ---------------------------------------------------------------- prices

    /** Thor's: in the rain, lightning looks for the one who carries it. It says so first. */
    private static void storm(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Moment m = moment(p);
        long now = level.getGameTime();
        RandomSource r = level.random;
        if (!level.isRaining() || !level.canSeeSky(p.blockPosition())) {
            m.boltAt = 0;
            return;
        }
        if (m.boltAt == 0) m.boltAt = now + GodRules.STORM_MIN + r.nextInt(GodRules.STORM_MAX - GodRules.STORM_MIN);
        if (now < m.boltAt) return;
        m.boltAt = 0;
        Vec3 at = p.position();
        for (int i = 0; i < GodRules.STORM_WARNING; i += 4) {
            double left = 2.6 * (1 - i / (double) GodRules.STORM_WARNING);
            SkillFx.later(i, () -> SkillFx.ring(level, at.add(0, 0.1, 0), 0.3 + left, ParticleTypes.ELECTRIC_SPARK));
        }
        level.playSound(null, p.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.WEATHER, 0.8F, 1.7F);
        SkillFx.later(GodRules.STORM_WARNING, () -> {
            flash(level, at);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(2.6))) {
                e.hurt(level.damageSources().lightningBolt(), GodRules.STORM_DAMAGE);
            }
        });
    }

    /** Ares': whoever walks away from a fight that is not over loses face. */
    private static void flight(ServerPlayer p, Oath o) {
        Moment m = moment(p);
        if (m.foe == null) return;
        long now = p.serverLevel().getGameTime();
        boolean over = !m.foe.isAlive() || m.foe.level() != p.level() || now - m.foeSince > GodRules.FIGHT_MEMORY
                || !(m.foe instanceof Mob mob) || mob.getTarget() != p;
        if (!over && m.foe.distanceTo(p) < GodRules.FLIGHT) return;
        m.foe = null;
        if (over) return;
        OathService.favour(p, -GodRules.FLIGHT_LOSS);
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, GodRules.SHAME_TICKS, 0));
        OathService.tell(p, NoticeType.WARNING, God.ARES, "message.projectzero.gods.fled", GodRules.FLIGHT_LOSS);
    }

    /** The rival of the god one serves, or any god one has refused, sends something now and then. */
    private static void beasts(ServerPlayer p, Oath o) {
        God from = null;
        RandomSource r = p.getRandom();
        if (o.god != null && o.favour >= GodRules.BEASTS_FAVOUR && !o.has(o.god.rival())) from = o.god.rival();
        else if (o.defiant || o.wrath != 0) {
            List<God> angry = java.util.Arrays.stream(God.values()).filter(o::hatedBy).toList();
            if (!angry.isEmpty()) from = angry.get(r.nextInt(angry.size()));
        }
        if (from == null) return;
        long now = OathService.now(p);
        if (o.beastsAt == 0) {
            int wait = GodRules.BEASTS_MIN + r.nextInt(GodRules.BEASTS_MAX - GodRules.BEASTS_MIN);
            o.beastsAt = now + (o.defiant ? wait / 2 : wait);
            o.save(p);
            return;
        }
        if (now < o.beastsAt) return;
        ServerLevel level = p.serverLevel();
        Continent land = Continent.of(level);
        boolean room = land != null && level.getDifficulty() != Difficulty.PEACEFUL && level.canSeeSky(p.blockPosition()) && p.onGround() && !p.isPassenger()
                && SettlementPlanner.findCachedPlanCovering(land, p.getBlockX(), p.getBlockZ()) == null && OathService.sendBeasts(p, from);
        o.beastsAt = room ? 0 : now + 1200;
        o.save(p);
    }

    // ---------------------------------------------------------------- blows

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim instanceof ServerPlayer p) {
            Oath o = Oath.of(p);
            if (o.pays(God.POSEIDON) && event.getSource().is(DamageTypeTags.IS_FIRE)) event.setAmount(event.getAmount() * (1 + GodRules.FIRE_PRICE));
            if (o.cursed(OathService.now(p))) event.setAmount(event.getAmount() * 1.15F);
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || victim == p || bolting) return;
        Oath o = Oath.of(p);
        float mult = o.cursed(OathService.now(p)) ? 0.85F : 1F;
        int sea = o.power(God.POSEIDON), war = o.power(God.ARES), thunder = o.power(God.THOR);
        if (sea > 0 && p.isInWaterOrRain()) mult += GodRules.SEA_DAMAGE * sea;
        if (war > 0) {
            mult += GodRules.WAR_DAMAGE * war;
            MobEffectInstance fury = p.getEffect(GodContent.FURY.getHolder().orElseThrow());
            if (fury != null) mult += GodRules.FURY_DAMAGE * (fury.getAmplifier() + 1);
        }
        event.setAmount(event.getAmount() * mult);
        Moment m = moment(p);
        if (victim instanceof Enemy) {
            m.foe = victim;
            m.foeSince = p.serverLevel().getGameTime();
        }
        if (thunder > 0 && event.getSource().getDirectEntity() == p && ++m.blows >= GodRules.hitsPerBolt(thunder)) {
            m.blows = 0;
            SkillFx.later(1, () -> chain(p, victim, thunder));
        }
    }

    /** Lightning from the struck enemy to the next, once per rank. */
    private static void chain(ServerPlayer p, LivingEntity first, int rank) {
        ServerLevel level = p.serverLevel();
        if (first.level() != level) return;
        Vec3 from = first.position().add(0, first.getBbHeight() * 0.6, 0);
        SkillFx.line(level, from.add(0, 7, 0), from, 0.3, Fx.spark(SkillFx.STORM, 1.1F));
        level.playSound(null, first.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.5F, 1.8F);
        LivingEntity at = first;
        java.util.Set<LivingEntity> done = new java.util.HashSet<>();
        for (int i = 0; i <= rank && at != null; i++) {
            done.add(at);
            Vec3 to = at.position().add(0, at.getBbHeight() * 0.6, 0);
            if (i > 0) SkillFx.line(level, from, to, 0.25, Fx.spark(SkillFx.STORM, 0.9F));
            strike(p, at, GodRules.boltDamage(rank) * (i == 0 ? 1 : 0.6F));
            from = to;
            LivingEntity last = at;
            at = SkillBehaviors.hostilesNear(p, last.position(), 6).stream().filter(e -> !done.contains(e) && e instanceof Enemy)
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(last))).orElse(null);
        }
    }

    /** Lightning damage in the player's name, past the moment of grace after the blow that called it. */
    static void strike(ServerPlayer p, LivingEntity e, float damage) {
        if (!e.isAlive()) return;
        bolting = true;
        try {
            e.invulnerableTime = 0;
            e.hurt(new net.minecraft.world.damagesource.DamageSource(p.level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(net.minecraft.world.damagesource.DamageTypes.LIGHTNING_BOLT), p), damage);
        } finally {
            bolting = false;
        }
    }

    /** A bolt that is only light and noise. */
    public static void flash(ServerLevel level, Vec3 at) { SkillBehaviors.spawnVisualBolt(level, at); }

    // ---------------------------------------------------------------- deaths

    /** Hel turns the dying back at the door, once in a while. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDying(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Oath o = Oath.of(p);
        int grave = o.power(God.HEL);
        long now = OathService.now(p);
        if (grave <= 0 || now < o.deathAt) return;
        o.deathAt = now + GodRules.deathCooldown(grave);
        o.save(p);
        event.setCanceled(true);
        p.setHealth(Math.max(1F, p.getMaxHealth() * (0.2F + 0.06F * grave)));
        p.clearFire();
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 3, false, false));
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
        ServerLevel level = p.serverLevel();
        level.sendParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 1, p.getZ(), 60, 0.5, 0.9, 0.5, 0.08);
        level.playSound(null, p.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 2F, 0.6F);
        OathService.tell(p, NoticeType.SKILL, God.HEL, "message.projectzero.gods.refused_death", GodRules.deathCooldown(grave) / 1200);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onKill(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level) || event.isCanceled()) return;
        if (dead.getType() == ModEntities.JORMUNGAND.get()) deed(level, dead, God.THOR, null);
        if (dead.getType() == ModEntities.CHARYBDIS.get()) deed(level, dead, God.ARES, God.POSEIDON);
        if (dead instanceof GodEntity || !(dead instanceof Enemy) || dead.getPersistentData().getBoolean(SkillEffects.SUMMON_TAG)) return;
        ServerPlayer p = KillCredit.of(event);
        if (p == null) return;
        Oath o = Oath.of(p);
        int war = o.power(God.ARES), grave = o.power(God.HEL);
        MobEffectInstance fury = p.getEffect(GodContent.FURY.getHolder().orElseThrow());
        if (war > 0) {
            int stack = fury == null ? 0 : Math.min(GodRules.furyMax(war) - 1, fury.getAmplifier() + 1);
            p.addEffect(new MobEffectInstance(GodContent.FURY.getHolder().orElseThrow(), GodRules.FURY_TICKS, stack, false, false, true));
        }
        if (grave > 0) {
            p.heal(p.getMaxHealth() * GodRules.GRAVE_HEAL * grave);
            level.sendParticles(ParticleTypes.SCULK_SOUL, dead.getX(), dead.getY() + 0.8, dead.getZ(), 6, 0.3, 0.4, 0.3, 0.03);
        }
        if (o.god == null) return;
        GateRank rank = MobScaling.getRank(dead);
        int worth = dead.getMaxHealth() >= 400 ? GodRules.BOSS_FAVOUR : rank == null ? 1 : switch (rank) {
            case E, D -> 1;
            case C -> 2;
            case B -> 4;
            case A -> 8;
            default -> 14;
        };
        // each god looks harder at its own kind of kill
        boolean liked = switch (o.god) {
            case POSEIDON -> p.isInWaterOrRain() || p.getVehicle() != null && p.getVehicle().isInWater() || dead.isInWater();
            case THOR -> level.isThundering() || dead.getBbHeight() >= 3;
            case ARES -> fury != null;
            case HEL -> level.isNight();
        };
        OathService.favour(p, liked ? worth * 2 : worth);
    }

    /** One of the sea's great ones is dead: one god is pleased with everybody who was there, another is not. */
    private static void deed(ServerLevel level, LivingEntity dead, God pleased, God hurt) {
        for (ServerPlayer p : level.getPlayers(q -> q.isAlive() && !q.isSpectator() && q.distanceToSqr(dead) < 96 * 96)) {
            Oath o = Oath.of(p);
            if (o.god == pleased) OathService.favour(p, GodRules.BOSS_FAVOUR * 2);
            else if (hurt != null && o.god == hurt) {
                OathService.favour(p, -GodRules.BOSS_FAVOUR);
                OathService.tell(p, NoticeType.WARNING, hurt, "message.projectzero.gods.deed_hurt");
            } else if (o.god == null && !o.defiant) OathService.notice(p, pleased, "deed");
        }
    }
}
