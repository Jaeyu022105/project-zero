package com.projectzero.magic;

import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import com.projectzero.combat.PoiseService;
import com.projectzero.fx.Fx;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.skills.HitJuice;
import com.projectzero.skills.SkillBehaviors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * School pack 1 (MAGIC-COMBAT-PLAN §6a, §6c-6e, tiers I-III): Arcane, Sun, Frost and Storm spells.
 * Numbers come from each skill's JSON {@code params}, with fallbacks here; sizes scale with the
 * catalyst (wand ×0.65). Every hit goes through {@link MagicDamage}, so affinity, ailments and
 * reactions (§7) apply.
 */
public final class SchoolSpells {
    private SchoolSpells() {}

    // Arcane
    public static final ResourceLocation BOLT_STREAM = ProjectZero.id("bolt_stream");
    public static final ResourceLocation SEEKER_MOTES = ProjectZero.id("seeker_motes");
    public static final ResourceLocation MANA_CLEAVE = ProjectZero.id("mana_cleave");
    public static final ResourceLocation ARCANE_DETONATION = ProjectZero.id("arcane_detonation");
    public static final ResourceLocation PRISM_LANCE = ProjectZero.id("prism_lance");
    // Sun
    public static final ResourceLocation EMBER_LANCE = ProjectZero.id("ember_lance");
    public static final ResourceLocation FLASHPOINT = ProjectZero.id("flashpoint");
    public static final ResourceLocation SEARING_BEAM = ProjectZero.id("searing_beam");
    // Frost
    public static final ResourceLocation RIME_SHARDS = ProjectZero.id("rime_shards");
    public static final ResourceLocation GLACIAL_SPIRE = ProjectZero.id("glacial_spire");
    // Storm
    public static final ResourceLocation ARC_LASH = ProjectZero.id("arc_lash");
    public static final ResourceLocation THUNDERSTEP = ProjectZero.id("thunderstep");
    public static final ResourceLocation STATIC_SNARE = ProjectZero.id("static_snare");
    public static final ResourceLocation BALL_LIGHTNING = ProjectZero.id("ball_lightning");

    static void registerAll() {
        reg(SEEKER_MOTES, SchoolSpells::seekerMotes);
        reg(MANA_CLEAVE, SchoolSpells::manaCleave);
        reg(ARCANE_DETONATION, SchoolSpells::arcaneDetonation);
        reg(PRISM_LANCE, SchoolSpells::prismLance);
        reg(EMBER_LANCE, SchoolSpells::emberLance);
        reg(FLASHPOINT, SchoolSpells::flashpoint);
        reg(RIME_SHARDS, SchoolSpells::rimeShards);
        reg(GLACIAL_SPIRE, SchoolSpells::glacialSpire);
        reg(StanceService.FROSTWALK, StanceService::toggle);
        reg(StanceService.HAILGUARD, StanceService::toggle);
        reg(ARC_LASH, SchoolSpells::arcLash);
        reg(THUNDERSTEP, SchoolSpells::thunderstep);
        reg(STATIC_SNARE, SchoolSpells::staticSnare);
        reg(BALL_LIGHTNING, SchoolSpells::ballLightning);
        MagicSpells.registerChannel(BOLT_STREAM, SchoolSpells::boltStream);
        MagicSpells.registerChannel(SEARING_BEAM, SchoolSpells::searingBeam);
    }

    private static void reg(ResourceLocation id, MagicSpells.SpellBehavior b) {
        MagicSpells.register(id, b);
        SkillBehaviors.register(id, (player, skill, params) -> false);
    }

    private static double d(JsonObject params, String key, double fallback) {
        return GsonHelper.getAsDouble(params, key, fallback);
    }

    private static void sound(ServerPlayer p, net.minecraft.sounds.SoundEvent s, float vol, float pitch) {
        p.serverLevel().playSound(null, p.getX(), p.getEyeY(), p.getZ(), s, SoundSource.PLAYERS, vol, pitch);
    }

    // ================= Arcane (§6a) =================

    /**
     * Prism Lance (charged, tier IV, the Arcanist's signature): the ray splits through a crystal
     * prism into 3 / 4 / 5 rays that fan out (quick-cast: 3 short rays).
     */
    private static boolean prismLance(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        int idx = Math.max(0, c.tier() - 1);
        int rays = c.quick() ? 3 : (int) MagicSpells.pick(params, "rays", idx, new double[]{3, 4, 5});
        double base = MagicSpells.pick(params, "damage", idx, new double[]{7, 10, 14});
        int pierce = (int) MagicSpells.pick(params, "pierce", idx, new double[]{1, 2, 3});
        double poise = MagicSpells.pick(params, "poise", idx, new double[]{3, 5, 8});
        double range = d(params, "range", 28.0) * (c.quick() ? 0.6 : 1.0);
        double spread = d(params, "spread_degrees", 7.0);
        double width = (0.12 + 0.06 * c.tier()) * c.scale();
        Vec3 eye = p.getEyePosition();
        Vec3 from = c.castOrigin();
        // The prism: a bright point a little in front of the catalyst where the rays split.
        Vec3 prism = from.add(p.getLookAngle().scale(0.8));
        int rgb = c.spec().element().edge;
        HitJuice.Weight weight = c.fullCast() ? HitJuice.Weight.HEAVY : HitJuice.Weight.LIGHT;
        // A full charge leaves the central ray on your gaze, swelling like the Ruin Beam.
        if (c.fullCast()) SwellBeam.linger(c, "prismLance", c.damage(base) * 0.25, MagicRules.SWELL_GROW_AFTER - 5);
        Set<UUID> struck = new HashSet<>();
        int landed = 0;
        for (int i = 0; i < rays; i++) {
            double yawOff = (i - (rays - 1) / 2.0) * spread;
            Vec3 dir = Vec3.directionFromRotation(p.getXRot(), p.getYRot() + (float) yawOff);
            Vec3 end = eye.add(dir.scale(range));
            BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (block.getType() != HitResult.Type.MISS) {
                end = block.getLocation();
                // Each ray cuts its own trench (a quick-cast pocks the ground).
                if (c.tier() > 0) {
                    ElementBlast.trench(p, "prismLance", end.subtract(dir.scale(0.5)), dir, ElementBlast.trenchLength(c, ElementBlast.charge(c)),
                            ElementBlast.trenchRadius(c) * 0.7, c.spec().element());
                } else {
                    ElementBlast.crater(c, "prismLance", end, ElementBlast.radius(c, ElementBlast.Tier.BOLT));
                }
            }
            for (LivingEntity t : MagicSpells.beamTargets(p, eye, end, width, pierce)) {
                // A target crossed by two rays takes the second at half damage.
                double dmg = c.damage(base) * (struck.add(t.getUUID()) ? 1.0 : 0.5);
                if (MagicDamage.hit(p, t, dmg, poise * c.chargeMult(), c.spec().element(), null, weight)) landed++;
            }
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BEAM, prism.x, prism.y, prism.z,
                    end.x, end.y, end.z, (float) width, rgb, 8 + 2 * c.tier(), c.tier()));
            level.sendParticles(Fx.spark(rgb, 0.9F), end.x, end.y, end.z, 4, 0.1, 0.1, 0.1, 0.1);
        }
        if (landed > 0) HitJuice.casterFeel(p, weight);
        level.sendParticles(Fx.glow(0xFFFFFF, 1.4F + 0.3F * c.tier()), prism.x, prism.y, prism.z, 1, 0, 0, 0, 0);
        level.sendParticles(Fx.shard(c.spec().element().core, 0.8F), prism.x, prism.y, prism.z, 6, 0.1, 0.1, 0.1, 0.05);
        // TODO(sound): our own prism split.
        sound(p, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.8F, 1.6F);
        sound(p, SoundEvents.BEACON_POWER_SELECT, 0.6F, 1.8F);
        return true;
    }

    /** Bolt Stream (channel): rapid small bolts, about 6 a second, slight spread. */
    private static boolean boltStream(CastContext c, int t) {
        JsonObject params = c.skill().params();
        int every = GsonHelper.getAsInt(params, "interval_ticks", 3);
        if (t % every != 0) return true;
        ServerPlayer p = c.player();
        Vec3 origin = c.castOrigin();
        double spread = d(params, "spread_degrees", 3.0);
        Vec3 look = MagicSpells.aimAssist(p, origin, p.getLookAngle());
        Vec3 dir = look.yRot((float) Math.toRadians((p.getRandom().nextDouble() - 0.5) * 2 * spread))
                .xRot((float) Math.toRadians((p.getRandom().nextDouble() - 0.5) * spread));
        MagicSpells.shoot(p.serverLevel(), p, origin, dir, d(params, "speed", 2.0), (float) (0.13 * c.scale()),
                c.damage(d(params, "damage", 1.8)), 0.8F, GsonHelper.getAsInt(params, "life_ticks", 18), c.spec().element())
                .terrain("boltStream", ElementBlast.radius(c, ElementBlast.Tier.BOLT) * 0.6);
        // TODO(sound): our own stream ticks.
        if (t % (every * 2) == 0) sound(p, SoundEvents.AMETHYST_BLOCK_HIT, 0.5F, 1.8F);
        return true;
    }

    /** Seeker Motes: motes orbit you and fire one at a time at whatever you hit. */
    private static boolean seekerMotes(CastContext c) {
        JsonObject params = c.skill().params();
        MoteService.summon(c, GsonHelper.getAsInt(params, "motes", MagicRules.MOTE_COUNT),
                c.damage(d(params, "damage", 3.0)), d(params, "poise", 1.5));
        ServerPlayer p = c.player();
        p.serverLevel().sendParticles(Fx.inflow(c.spec().element().edge, 0.9F), p.getX(), p.getY() + 1.4, p.getZ(), 12, 0.8, 0.4, 0.8, 0);
        sound(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8F, 1.6F);
        return true;
    }

    /** Mana Cleave: a crescent of raw mana swept in front of you (2.5 blocks). */
    private static boolean manaCleave(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        double r = Math.max(2.0, d(params, "radius", 2.5) * (c.wand() ? 0.85 : 1.0) * MagicRules.SPELL_AREA_SCALE);
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        double dmg = c.damage(d(params, "damage", 6.0));
        int hits = 0;
        for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r),
                e -> MagicDamage.canHit(p, e))) {
            Vec3 to = e.position().subtract(p.position());
            Vec3 toFlat = new Vec3(to.x, 0, to.z);
            if (toFlat.length() > r + e.getBbWidth() / 2 || (toFlat.lengthSqr() > 0.01 && toFlat.normalize().dot(flat) < 0.35)) continue;
            if (MagicDamage.hit(p, e, dmg, d(params, "poise", 6.0), c.spec().element(), null, HitJuice.Weight.HEAVY)) {
                e.knockback(0.5, -flat.x, -flat.z);
                hits++;
            }
        }
        HitJuice.slash(p, c.spec().element().edge, 8);
        if (hits > 0) HitJuice.casterFeel(p, HitJuice.Weight.HEAVY);
        // TODO(sound): our own mana swish.
        sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9F, 1.4F);
        return true;
    }

    /** Arcane Detonation: sets off your motes and sigils, and Ruptures every ailment nearby (§7). */
    private static boolean arcaneDetonation(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        double r = c.area(d(params, "radius", 12.0));
        int motes = MoteService.detonate(p, Math.max(3.0, c.area(4.0)));
        int sigils = SigilService.detonateAll(p);
        double scale = c.damage(d(params, "rupture_mult", 1.0));
        int ruptured = 0;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r),
                e -> MagicDamage.canHit(p, e) && e.distanceToSqr(p) <= r * r)) {
            if (MagicReactions.rupture(p, e, scale) > 0) {
                ruptured++;
                level.sendParticles(Fx.rune(c.spec().element().edge, 1.1F), e.getX(), e.getY(0.6), e.getZ(), 6, 0.3, 0.3, 0.3, 0.1);
            }
        }
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_RING, p.getX(), p.getY() + 0.5, p.getZ(),
                0, 1, 0, (float) Math.min(r, 8.0), c.spec().element().edge, 12, 50));
        if (ruptured > 0) p.displayClientMessage(net.minecraft.network.chat.Component.translatable("magic.projectzero.reaction.rupture")
                .withStyle(net.minecraft.ChatFormatting.GOLD, net.minecraft.ChatFormatting.BOLD), true);
        // TODO(sound): our own detonation.
        sound(p, SoundEvents.FIREWORK_ROCKET_BLAST, 0.9F, 0.8F + 0.1F * Math.min(4, motes + sigils));
        return true;
    }

    // ================= Sun (§6c) =================

    /** Ember Lance (charged): a spinning fire spear that bursts and sets Burn. */
    private static boolean emberLance(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        int i = c.tier();
        Vec3 origin = c.castOrigin();
        Vec3 dir = MagicSpells.aimAssist(p, origin, p.getLookAngle());
        double dmg = c.damage(MagicSpells.pick(params, "damage", i, new double[]{5, 9, 14}));
        double burst = MagicSpells.pick(params, "burst_radius", i, new double[]{1.0, 1.8, 2.6}) * c.areaScale();
        MagicSpells.shoot(p.serverLevel(), p, origin, dir, 1.5 + 0.25 * i, (float) ((0.2 + 0.06 * i) * c.scale()),
                dmg, (float) (3 + 2 * i), 30, c.spec().element(), SpellProjectileEntity.KIND_LANCE).burst((float) burst)
                .terrain("emberLance", ElementBlast.charged(c));
        // TODO(sound): our own fire spear launch.
        sound(p, SoundEvents.BLAZE_SHOOT, 0.7F, 1.2F - 0.1F * i);
        return true;
    }

    /** Flashpoint: a blinding flash in a cone. Mobs lose track of you for 2 s; undead flinch. */
    private static boolean flashpoint(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        double range = c.area(d(params, "range", 8.0));
        int blind = GsonHelper.getAsInt(params, "blind_ticks", 40);
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range),
                e -> MagicDamage.canHit(p, e))) {
            Vec3 to = e.getEyePosition().subtract(eye);
            if (to.length() > range || to.normalize().dot(look) < 0.55 || !p.hasLineOfSight(e)) continue;
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, blind, 0));
            if (e instanceof Mob mob) {
                if (mob.getTarget() == p) mob.setTarget(null);
                mob.getNavigation().stop();
            }
            if (e.getType().is(EntityTypeTags.UNDEAD)) {
                PoiseService.damagePoise(e, d(params, "undead_poise", 10.0), p);
                MagicDamage.hit(p, e, c.damage(d(params, "undead_damage", 3.0)), 2.0, c.spec().element(), null, HitJuice.Weight.LIGHT);
            }
        }
        Vec3 at = eye.add(look.scale(1.2));
        level.sendParticles(Fx.glow(0xFFFFFF, 3.0F), at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(Fx.spark(c.spec().element().edge, 1.0F), at.x, at.y, at.z, 20, 0.6, 0.6, 0.6, 0.35);
        // A white frame on nearby screens that face the flash (accessibility toggle client-side).
        for (ServerPlayer other : level.players()) {
            if (other == p || other.distanceToSqr(at) > range * range * 4) continue;
            Vec3 toFlash = at.subtract(other.getEyePosition()).normalize();
            if (other.getLookAngle().dot(toFlash) < 0.3) continue;
            ModNetwork.sendToPlayer(other, new SpellFxPacket(SpellFxPacket.KIND_FLASH, 0, 0, 0, 0, 0, 0, 0.8F, 0xFFFFFF, 10, 0));
        }
        // TODO(sound): our own flash crack.
        sound(p, SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.0F, 1.6F);
        return true;
    }

    /** Searing Beam's heat: how long the beam has stayed on the same target. */
    private record Heat(int targetId, int streak) {}

    private static final Map<UUID, Heat> HEAT = new ConcurrentHashMap<>();

    /** Searing Beam (channel): a thick beam that heats up the longer it stays on one target. */
    private static boolean searingBeam(CastContext c, int t) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        int every = GsonHelper.getAsInt(params, "interval_ticks", 4);
        if (t == 0) HEAT.remove(p.getUUID());
        // The beam melts a glassy trench ahead of where it touches (sweep it to cut a line ~95 long).
        // Held on, it swells like the Ruin Beam (thin for 35 ticks, then up to radius 35) and bores to full range.
        double swell = SwellBeam.radius(c.level(), c.wand(), t, MagicRules.SWELL_START_RADIUS);
        boolean grown = t >= MagicRules.SWELL_GROW_AFTER;
        SwellBeam.tick(p, "searingBeam", t, c.castOrigin(), p.getLookAngle(), swell, c.spec().element(), c.spec().element().edge,
                grown ? c.damage(d(params, "damage", 2.0)) : 0, grown);
        if (t % every != 0) return true;
        double range = d(params, "range", 16.0);
        double width = 0.25 * c.scale();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
        List<LivingEntity> hits = MagicSpells.beamTargets(p, eye, end, width, 1);
        Heat heat = HEAT.get(p.getUUID());
        if (!hits.isEmpty()) {
            LivingEntity target = hits.get(0);
            int streak = heat != null && heat.targetId() == target.getId() ? heat.streak() + 1 : 0;
            HEAT.put(p.getUUID(), new Heat(target.getId(), streak));
            double ramp = 1.0 + d(params, "ramp_per_hit", 0.15) * Math.min(streak, GsonHelper.getAsInt(params, "ramp_max", 10));
            MagicDamage.hit(p, target, c.damage(d(params, "damage", 2.0)) * ramp, 1.0, c.spec().element(), null, HitJuice.Weight.LIGHT);
            end = target.getBoundingBox().getCenter();
        } else {
            HEAT.remove(p.getUUID());
        }
        Vec3 from = c.castOrigin();
        int streak = HEAT.containsKey(p.getUUID()) ? HEAT.get(p.getUUID()).streak() : 0;
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BEAM, from.x, from.y, from.z, end.x, end.y, end.z,
                (float) (width * (1 + 0.05 * Math.min(streak, 10))), c.spec().element().edge, every + 2, Math.min(3, streak / 3)));
        level.sendParticles(Fx.spark(c.spec().element().edge, 0.8F), end.x, end.y, end.z, 3, 0.1, 0.1, 0.1, 0.1);
        // TODO(sound): our own beam roar.
        if (t % (every * 3) == 0) sound(p, SoundEvents.FIRE_AMBIENT, 1.0F, 1.4F);
        return true;
    }

    // ================= Frost (§6d) =================

    /** Rime Shards: a shotgun of ice shards at short range. */
    private static boolean rimeShards(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        int n = GsonHelper.getAsInt(params, "shards", 7);
        double spread = d(params, "spread_degrees", 12.0);
        Vec3 origin = c.castOrigin();
        Vec3 look = p.getLookAngle();
        double dmg = c.damage(d(params, "damage", 2.2));
        for (int i = 0; i < n; i++) {
            Vec3 dir = look.yRot((float) Math.toRadians((p.getRandom().nextDouble() - 0.5) * 2 * spread))
                    .xRot((float) Math.toRadians((p.getRandom().nextDouble() - 0.5) * spread * 0.6));
            MagicSpells.shoot(p.serverLevel(), p, origin, dir, 1.6 + p.getRandom().nextDouble() * 0.3, (float) (0.1 * c.scale()),
                    dmg, 1.0F, GsonHelper.getAsInt(params, "life_ticks", 7), c.spec().element(), SpellProjectileEntity.KIND_SHARD)
                    .terrain("rimeShards", ElementBlast.radius(c, ElementBlast.Tier.BOLT) * 0.5);
        }
        // TODO(sound): our own ice burst.
        sound(p, SoundEvents.GLASS_BREAK, 0.6F, 1.8F);
        return true;
    }

    /** Glacial Spire (charged): a line of ice spikes erupts along the ground toward the aim, one after another. */
    private static boolean glacialSpire(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        int i = c.tier();
        int length = (int) Math.round(MagicSpells.pick(params, "length", i, new double[]{6, 9, 12}) * c.areaScale());
        double dmg = c.damage(MagicSpells.pick(params, "damage", i, new double[]{5, 8, 12}));
        double height = 1.1 + 0.35 * i;
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1.0E-4) flat = new Vec3(0, 0, 1);
        flat = flat.normalize();
        Vec3 start = p.position();
        Set<Integer> struck = new HashSet<>();
        MagicElement el = c.spec().element();
        // An iced trench rips open along the line of spires, far past them at full charge.
        ElementBlast.trench(c, "glacialSpire", start.add(flat.scale(2.5)).add(0, -0.5, 0), flat,
                ElementBlast.trenchLength(c, ElementBlast.charge(c)));
        for (int k = 1; k <= length; k++) {
            Vec3 at = start.add(flat.scale(k + 0.5));
            int step = k;
            MagicScheduler.later(step * 2, () -> {
                if (!p.isAlive() || p.serverLevel() != level) return;
                Vec3 ground = groundAt(level, at);
                if (ground == null) return;
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(ground, ground)
                        .inflate(0.9, 0, 0.9).expandTowards(0, height, 0), e -> MagicDamage.canHit(p, e) && !struck.contains(e.getId()))) {
                    struck.add(e.getId());
                    if (MagicDamage.hit(p, e, dmg, 6.0 + 2 * c.tier(), el, null, HitJuice.Weight.HEAVY)) {
                        e.setDeltaMovement(e.getDeltaMovement().add(0, 0.35 + 0.05 * c.tier(), 0));
                        e.hurtMarked = true;
                    }
                }
                ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_SPIKE, ground.x, ground.y, ground.z,
                        ground.x, ground.y + height, ground.z, 0.32F, el.edge, 18, 0));
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()),
                        ground.x, ground.y + 0.2, ground.z, 8, 0.25, 0.1, 0.25, 0.1);
                // TODO(sound): our own ice eruption.
                level.playSound(null, ground.x, ground.y, ground.z, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 0.7F, 0.7F + 0.05F * step);
            });
        }
        sound(p, SoundEvents.AMETHYST_BLOCK_BREAK, 0.8F, 0.6F);
        return true;
    }

    /** The top of solid ground near {@code at} (within 2 up / 3 down), or null over a gap. */
    static @Nullable Vec3 groundAt(ServerLevel level, Vec3 at) {
        BlockPos base = BlockPos.containing(at);
        for (int dy = 2; dy >= -3; dy--) {
            BlockPos pos = base.offset(0, dy, 0);
            BlockPos below = pos.below();
            boolean solidBelow = !level.getBlockState(below).getCollisionShape(level, below).isEmpty();
            boolean free = level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
            if (solidBelow && free) return new Vec3(at.x, pos.getY(), at.z);
        }
        return null;
    }

    // ================= Storm (§6e) =================

    /** Arc Lash: a whip of lightning that jumps to 2 more targets (3 if they are wet). */
    private static boolean arcLash(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        double range = d(params, "range", 10.0);
        double jump = d(params, "jump_radius", 5.0) * (c.wand() ? 0.85 : 1.0) * MagicRules.SPELL_AREA_SCALE;
        double dmg = c.damage(d(params, "damage", 5.0));
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
        List<LivingEntity> first = MagicSpells.beamTargets(p, eye, end, 0.6, 1);
        Vec3 from = c.castOrigin();
        int rgb = c.spec().element().edge;
        if (first.isEmpty()) {
            if (block.getType() != HitResult.Type.MISS) ElementBlast.crater(c, "arcLash", end, ElementBlast.radius(c, ElementBlast.Tier.BOLT));
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_ARC, from.x, from.y, from.z, end.x, end.y, end.z,
                    0.12F, rgb, 6, 0));
            sound(p, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.6F, 1.8F);
            return true;
        }
        List<LivingEntity> chain = new ArrayList<>(first);
        int jumps = GsonHelper.getAsInt(params, "jumps", 2);
        LivingEntity cur = first.get(0);
        if (MagicRules.isWet(cur)) jumps++;
        for (int j = 0; j < jumps; j++) {
            LivingEntity last = cur;
            LivingEntity next = level.getEntitiesOfClass(LivingEntity.class, last.getBoundingBox().inflate(jump),
                            e -> MagicDamage.canHit(p, e) && !chain.contains(e))
                    .stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(last))).orElse(null);
            if (next == null) break;
            chain.add(next);
            cur = next;
        }
        Vec3 prev = from;
        double falloff = d(params, "falloff", 0.8);
        double k = 1.0;
        for (LivingEntity e : chain) {
            Vec3 at = e.getBoundingBox().getCenter();
            MagicDamage.hit(p, e, dmg * k, 3.0, c.spec().element(), null, HitJuice.Weight.LIGHT);
            ElementBlast.crater(c, "arcLash", e.position(), ElementBlast.radius(c, ElementBlast.Tier.BOLT) * (0.6 + 0.4 * k));
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_ARC, prev.x, prev.y, prev.z, at.x, at.y, at.z,
                    0.12F, rgb, 6, 0));
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 8, 0.2, 0.3, 0.2, 0.1);
            prev = at;
            k *= falloff;
        }
        HitJuice.casterFeel(p, HitJuice.Weight.LIGHT);
        // TODO(sound): our own whip crack.
        sound(p, SoundEvents.TRIDENT_THUNDER.value(), 0.35F, 1.9F);
        return true;
    }

    /** Thunderstep: a blink that leaves a lightning trail and shocks what you pass through. */
    private static boolean thunderstep(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        double range = Math.max(5.0, d(params, "range", 8.0) * (c.wand() ? 0.85 : 1.0));
        Vec3 look = p.getLookAngle();
        Vec3 start = p.position().add(0, 0.6, 0);
        Vec3 end = start.add(look.scale(range));
        BlockHitResult hit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 target = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation().subtract(look.scale(0.6));
        Vec3 dest = MagicSpells.findStanding(p, target.subtract(0, 0.6, 0));
        if (dest == null || dest.distanceToSqr(p.position()) < 4.0) {
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable("magic.projectzero.blink_blocked")
                    .withStyle(net.minecraft.ChatFormatting.GRAY), true);
            return false;
        }
        Vec3 from = p.position();
        int rgb = c.spec().element().edge;
        List<LivingEntity> path = MagicSpells.beamTargets(p, from.add(0, 1, 0), dest.add(0, 1, 0), 0.9, 8);
        p.teleportTo(dest.x, dest.y, dest.z);
        p.resetFallDistance();
        CastService.grantIframes(p, MagicRules.BLINK_IFRAME_TICKS);
        double dmg = c.damage(d(params, "damage", 4.0));
        for (LivingEntity e : path) MagicDamage.hit(p, e, dmg, 3.0, c.spec().element(), null, HitJuice.Weight.LIGHT);
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_ARC, from.x, from.y + 1, from.z,
                dest.x, dest.y + 1, dest.z, 0.18F, rgb, 10, 0));
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, dest.x, dest.y + 1, dest.z, 16, 0.4, 0.6, 0.4, 0.15);
        // TODO(sound): our own thunder step.
        level.playSound(null, from.x, from.y, from.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.4F, 1.7F);
        return true;
    }

    /** Static Snare (sigil): a rune that shocks and roots the first mob over it. */
    private static boolean staticSnare(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 end = eye.add(p.getLookAngle().scale(MagicRules.SIGIL_PLACE_RANGE));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (hit.getType() == HitResult.Type.MISS) {
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable("magic.projectzero.sigil_no_surface")
                    .withStyle(net.minecraft.ChatFormatting.GRAY), true);
            return false;
        }
        Vec3 at = hit.getDirection() == net.minecraft.core.Direction.UP ? hit.getLocation()
                : Vec3.atBottomCenterOf(hit.getBlockPos().relative(hit.getDirection()));
        double radius = c.area(d(params, "radius", 1.5)) + 0.4;
        double dmg = c.damage(d(params, "damage", 6.0));
        int root = GsonHelper.getAsInt(params, "root_ticks", 40);
        SigilService.place(c, at, radius, GsonHelper.getAsInt(params, "arm_ticks", MagicRules.SIGIL_ARM_TICKS),
                GsonHelper.getAsInt(params, "life_ticks", MagicRules.SIGIL_LIFE_TICKS), (owner, sigil) -> {
                    ServerLevel lv = owner.serverLevel();
                    Vec3 pos = sigil.pos();
                    for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(pos, pos)
                            .inflate(sigil.radius(), 1.5, sigil.radius()), e -> MagicDamage.canHit(owner, e))) {
                        MagicDamage.hit(owner, e, dmg, 5.0, MagicElement.STORM, null, HitJuice.Weight.HEAVY);
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, root, 9, false, true));
                        e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
                        e.hurtMarked = true;
                        ModNetwork.sendToTrackingEntity(e, new SpellFxPacket(SpellFxPacket.KIND_ARC, pos.x, pos.y + 0.1, pos.z,
                                e.getX(), e.getY(0.6), e.getZ(), 0.1F, MagicElement.STORM.edge, 6, 0));
                    }
                    ModNetwork.sendToTrackingAndSelf(owner, new SpellFxPacket(SpellFxPacket.KIND_RING, pos.x, pos.y, pos.z, 0, 1, 0,
                            (float) sigil.radius() + 0.5F, MagicElement.STORM.edge, 8, 10));
                    ElementBlast.crater(owner, "staticSnare", pos, ElementBlast.radius(c, ElementBlast.Tier.MID) * 0.6, MagicElement.STORM);
                    lv.playSound(null, pos.x, pos.y, pos.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.4F, 1.6F);
                });
        level.sendParticles(Fx.rune(c.spec().element().edge, 0.8F), at.x, at.y + 0.05, at.z, 4, 0.3, 0.02, 0.3, 0.01);
        sound(p, SoundEvents.AMETHYST_BLOCK_PLACE, 0.6F, 1.3F);
        return true;
    }

    /** Ball Lightning (charged): a slow, crackling orb that zaps everything near its path, then pops. */
    private static boolean ballLightning(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        int i = c.tier();
        Vec3 origin = c.castOrigin();
        Vec3 dir = p.getLookAngle();
        double dmg = c.damage(MagicSpells.pick(params, "damage", i, new double[]{4, 6, 9}));
        double zap = c.damage(MagicSpells.pick(params, "zap_damage", i, new double[]{1.5, 2.5, 3.5}));
        double zapR = c.area(2.0 + 0.5 * i);
        MagicSpells.shoot(p.serverLevel(), p, origin, dir, 0.32 + 0.05 * i, (float) ((0.3 + 0.1 * i) * c.scale()), dmg, 4.0F,
                GsonHelper.getAsInt(params, "life_ticks", 60), c.spec().element(), SpellProjectileEntity.KIND_BALL)
                .zap((float) zapR, (float) zap).burst((float) c.area(2.5)).terrain("ballLightning", ElementBlast.charged(c));
        // TODO(sound): our own ball hum.
        sound(p, SoundEvents.BEACON_ACTIVATE, 0.6F, 1.8F);
        return true;
    }
}
