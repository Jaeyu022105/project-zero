package com.projectzero.magic;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import com.projectzero.combat.PoiseService;
import com.projectzero.fx.Fx;
import com.projectzero.network.AfterimagePacket;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.skills.HitJuice;
import com.projectzero.skills.SkillBehaviors;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Spell behaviors, keyed by the skill JSON {@code behavior} id. Each fires once at the Release
 * phase with a {@link CastContext}; return false to fizzle without spending mana.
 */
public final class MagicSpells {
    private MagicSpells() {}

    @FunctionalInterface
    public interface SpellBehavior {
        boolean fire(CastContext ctx);
    }

    /** A channel spell's tick ({@code t} counts from 0); return false to end the channel. */
    @FunctionalInterface
    public interface ChannelBehavior {
        boolean tick(CastContext ctx, int t);
    }

    private static final Map<ResourceLocation, ChannelBehavior> CHANNELS = new HashMap<>();

    public static void registerChannel(ResourceLocation id, ChannelBehavior behavior) {
        CHANNELS.put(id, behavior);
        SkillBehaviors.register(id, (player, skill, params) -> false);
    }

    public static @Nullable ChannelBehavior getChannel(ResourceLocation behavior) {
        return CHANNELS.get(behavior);
    }

    public static final ResourceLocation MANA_BOLT = ProjectZero.id("mana_bolt");
    public static final ResourceLocation PIERCING_RAY = ProjectZero.id("piercing_ray");
    public static final ResourceLocation REPULSE = ProjectZero.id("repulse");
    public static final ResourceLocation BLINK = ProjectZero.id("blink");
    public static final ResourceLocation MANA_SKIN = ProjectZero.id("mana_skin");

    private static final Map<ResourceLocation, SpellBehavior> SPELLS = new HashMap<>();

    static {
        register(MANA_BOLT, MagicSpells::manaBolt);
        register(PIERCING_RAY, MagicSpells::piercingRay);
        register(REPULSE, MagicSpells::repulse);
        register(BLINK, MagicSpells::blink);
        // Spells live in the skill registry too: the plain skill path must find a behavior.
        for (ResourceLocation id : List.of(MANA_BOLT, PIERCING_RAY, REPULSE, BLINK)) {
            SkillBehaviors.register(id, (player, skill, params) -> false);
        }
        SkillBehaviors.register(MANA_SKIN, (player, skill, params) -> false); // passive: WardService absorbs
        SchoolSpells.registerAll();
        WardingSpells.registerAll();
        SchoolSpellsTwo.registerAll();
        Ultimates.registerAll();
        GrandSpells.registerAll();
        BladeDomain.register();
        BoundarySpells.registerAll();
        PathSpells.registerAll();
        SecretArts.registerAll();
        WorldbreakerSpells.registerAll();
        WeatherZoneService.registerAll();
        ManaControl.registerAll();
    }

    public static void register(ResourceLocation id, SpellBehavior behavior) {
        SPELLS.put(id, behavior);
    }

    public static @Nullable SpellBehavior get(ResourceLocation behavior) {
        return SPELLS.get(behavior);
    }

    /** Forces the static block (and its SkillBehaviors registrations) to run at setup. */
    public static void init() {}

    // ---- Arcane ----

    /** Mana Bolt chain: bolt, backhand bolt, split shot of three (§6a). */
    private static boolean manaBolt(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        double base = GsonHelper.getAsDouble(params, "damage", 4.0);
        double speed = GsonHelper.getAsDouble(params, "speed", 1.8);
        int life = GsonHelper.getAsInt(params, "life_ticks", 24);
        float size = (float) (0.22 * c.scale());
        // Conjured around the caster, not from the catalyst (owner, 2026-12-06): see ConjuredBolts.
        if (c.chainStep() % MagicRules.BOLT_CHAIN_LENGTH < MagicRules.BOLT_CHAIN_LENGTH - 1) {
            ConjuredBolts.conjure(c, speed, size, c.damage(base), 2.0F, life);
        } else {
            double split = GsonHelper.getAsDouble(params, "split_damage_mult", 0.6);
            ConjuredBolts.conjure(c, speed, size * 0.85F, c.damage(base * split), 1.5F, life);
        }
        // TODO(sound): our own glassy flick per chain step.
        level.playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 0.8F, 1.4F + c.chainStep() * 0.15F);
        return true;
    }

    /**
     * Soft aim assist (§3d): a projectile bends up to {@link MagicRules#AIM_ASSIST_DEGREES} toward the
     * hostile mob nearest the reticle. Never toward players (off in PvP).
     */
    static Vec3 aimAssist(ServerPlayer p, Vec3 origin, Vec3 look) {
        Vec3 eye = p.getEyePosition();
        double range = MagicRules.AIM_ASSIST_RANGE;
        double best = Math.cos(Math.toRadians(MagicRules.AIM_ASSIST_DEGREES));
        net.minecraft.world.entity.LivingEntity pick = null;
        for (net.minecraft.world.entity.LivingEntity e : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                p.getBoundingBox().expandTowards(look.scale(range)).inflate(3.0),
                e -> e != p && e.isAlive() && e instanceof net.minecraft.world.entity.monster.Enemy && !(e instanceof net.minecraft.world.entity.player.Player))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double len = to.length();
            if (len < 1.0E-3 || len > range) continue;
            double dot = to.scale(1.0 / len).dot(look);
            if (dot > best && p.hasLineOfSight(e)) {
                best = dot;
                pick = e;
            }
        }
        if (pick == null) return look;
        Vec3 dir = pick.getBoundingBox().getCenter().subtract(origin).normalize();
        // Never bend more than the cap from the real look (the origin is the hand, not the eye).
        return dir.dot(look) >= Math.cos(Math.toRadians(MagicRules.AIM_ASSIST_DEGREES * 2)) ? dir : look;
    }

    static SpellProjectileEntity shoot(ServerLevel level, ServerPlayer p, Vec3 origin, Vec3 dir, double speed, float size,
                              double damage, float poise, int life, MagicElement element) {
        return shoot(level, p, origin, dir, speed, size, damage, poise, life, element, SpellProjectileEntity.KIND_BOLT);
    }

    static SpellProjectileEntity shoot(ServerLevel level, ServerPlayer p, Vec3 origin, Vec3 dir, double speed, float size,
                                       double damage, float poise, int life, MagicElement element, int kind) {
        SpellProjectileEntity bolt = SpellProjectileEntity.create(level, p, element, size, (float) damage, poise, 0, life).kind(kind);
        bolt.setPos(origin);
        bolt.setDeltaMovement(dir.normalize().scale(speed));
        level.addFreshEntity(bolt);
        return bolt;
    }

    /** Piercing Ray: a straight beam that pierces 1/3/6 mobs by charge tier (§6a). */
    private static boolean piercingRay(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        int idx = Math.max(0, c.tier() - 1);
        double base = pick(params, "damage", idx, new double[]{6, 11, 18});
        int maxHits = (int) pick(params, "pierce", idx, new double[]{1, 3, 6});
        double poise = pick(params, "poise", idx, new double[]{3, 6, 12});
        double range = GsonHelper.getAsDouble(params, "range", 32.0);
        double width = (0.12 + 0.1 * c.tier()) * c.scale();

        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();

        List<LivingEntity> hits = beamTargets(p, eye, end, width, maxHits);
        boolean full = c.fullCast();
        HitJuice.Weight weight = full ? HitJuice.Weight.HEAVY : HitJuice.Weight.LIGHT;
        int landed = 0;
        for (LivingEntity t : hits) {
            if (MagicDamage.hit(p, t, c.damage(base), poise * c.chargeMult(), c.spec().element(), null, weight)) landed++;
        }
        if (landed > 0) HitJuice.casterFeel(p, weight);

        Vec3 from = c.castOrigin();
        int rgb = c.spec().element().edge;
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BEAM, from.x, from.y, from.z,
                end.x, end.y, end.z, (float) width, rgb, 8 + 3 * c.tier(), c.tier()));
        // Scorch dot where the ray ends, and a fading line of motes in the air (§6a).
        level.sendParticles(Fx.glow(c.spec().element().core, 1.2F + c.tier() * 0.4F), end.x, end.y, end.z, 1, 0, 0, 0, 0);
        level.sendParticles(Fx.spark(rgb, 1.0F), end.x, end.y, end.z, 6 + 3 * c.tier(), 0.1, 0.1, 0.1, 0.15);
        // The ray bores a trench on from where it meets the ground: ~95 long at full charge (owner 2026-12-07,
        // Mahou Tsukai scale), shorter for lower tiers; a quick-cast leaves a bolt's crater.
        if (block.getType() != HitResult.Type.MISS) {
            if (c.tier() > 0) {
                ElementBlast.trench(c, "piercingRay", end.subtract(look.scale(0.5)), look, ElementBlast.trenchLength(c, ElementBlast.charge(c)));
                if (full) SwellBeam.linger(c, "piercingRay", c.damage(base) * 0.25, MagicRules.SWELL_GROW_AFTER - 5);
            } else {
                ElementBlast.crater(c, "piercingRay", end, ElementBlast.radius(c, ElementBlast.Tier.BOLT));
            }
        }
        if (full && !c.wand()) {
            // Staff full-cast recoil pushes the caster back a little (§9c).
            p.push(-look.x * 0.25, 0.02, -look.z * 0.25);
            p.hurtMarked = true;
        }
        // TODO(sound): our own ray release (bright lance) by tier.
        level.playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.BEACON_POWER_SELECT,
                SoundSource.PLAYERS, 0.7F + 0.1F * c.tier(), 1.9F - 0.2F * c.tier());
        level.playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.ILLUSIONER_CAST_SPELL,
                SoundSource.PLAYERS, 0.5F, 1.5F);
        return true;
    }

    /** Living things the beam passes through, nearest first. */
    public static List<LivingEntity> beamTargets(ServerPlayer p, Vec3 from, Vec3 to, double width, int max) {
        AABB box = new AABB(from, to).inflate(width + 1.0);
        List<Map.Entry<LivingEntity, Double>> found = new ArrayList<>();
        for (Entity e : p.level().getEntities(p, box, e -> MagicDamage.canHit(p, e))) {
            var clip = e.getBoundingBox().inflate(width).clip(from, to);
            if (clip.isPresent()) found.add(Map.entry((LivingEntity) e, from.distanceToSqr(clip.get())));
        }
        found.sort(Map.Entry.comparingByValue());
        List<LivingEntity> out = new ArrayList<>();
        for (var e : found) {
            if (out.size() >= max) break;
            out.add(e.getKey());
        }
        return out;
    }

    // ---- Warding ----

    /** Repulse: a short mana shove that knocks back everything within 3 blocks (§5d). */
    private static boolean repulse(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        double radius = MagicRules.REPULSE_RADIUS * (c.wand() ? 0.85 : 1.0) * MagicRules.SPELL_AREA_SCALE;
        double dmg = c.damage(GsonHelper.getAsDouble(c.skill().params(), "damage", 2.0));
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(radius),
                e -> MagicDamage.canHit(p, e) && e.distanceToSqr(p) <= radius * radius);
        targets.sort(Comparator.comparingDouble(e -> e.distanceToSqr(p)));
        for (LivingEntity t : targets) {
            MagicDamage.hit(p, t, dmg, MagicRules.REPULSE_POISE, c.spec().element(), null, HitJuice.Weight.LIGHT);
            Vec3 away = t.position().subtract(p.position());
            t.knockback(MagicRules.REPULSE_KNOCKBACK, -away.x, -away.z);
            PoiseService.damagePoise(t, MagicRules.REPULSE_POISE, p);
        }
        Vec3 at = p.position().add(0, 1.0, 0);
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_RING, at.x, at.y, at.z, 0, 1, 0,
                (float) radius, c.spec().element().edge, 10, 30));
        level.sendParticles(Fx.shard(c.spec().element().edge, 0.9F), at.x, at.y, at.z, 16, radius * 0.4, 0.3, radius * 0.4, 0.2);
        // TODO(sound): our own mana shove.
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(),
                SoundSource.PLAYERS, 0.8F, 1.3F);
        return true;
    }

    // ---- Spatial ----

    /** Blink: a 6-10 block teleport along the look with 6 i-frame ticks (§5d). */
    private static boolean blink(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        double range = Math.max(MagicRules.BLINK_MIN_RANGE, MagicRules.BLINK_MAX_RANGE * c.scale());
        Vec3 look = p.getLookAngle();
        Vec3 start = p.position().add(0, 0.6, 0);
        Vec3 end = start.add(look.scale(range));
        BlockHitResult hit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 target = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation().subtract(look.scale(0.6));
        Vec3 dest = findStanding(p, target.subtract(0, 0.6, 0));
        if (dest == null || dest.distanceToSqr(p.position()) < 4.0) {
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable("magic.projectzero.blink_blocked")
                    .withStyle(net.minecraft.ChatFormatting.GRAY), true);
            return false;
        }
        Vec3 from = p.position();
        int rgb = c.spec().element().edge;
        ModNetwork.sendToTrackingAndSelf(p, new AfterimagePacket(p.getId(), from.x, from.y, from.z, p.yBodyRot,
                p.getYHeadRot(), p.getXRot(), p.isCrouching(), com.projectzero.anim.PlayerAnim.CAST_BLINK.ordinal(),
                0.3F, 14, rgb));
        level.sendParticles(Fx.mote(rgb, 0.9F), from.x, from.y + 1, from.z, 18, 0.3, 0.6, 0.3, 0.05);
        p.teleportTo(dest.x, dest.y, dest.z);
        p.resetFallDistance();
        CastService.grantIframes(p, MagicRules.BLINK_IFRAME_TICKS);
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BLINK, from.x, from.y + 1, from.z,
                dest.x, dest.y + 1, dest.z, 0.2F, rgb, 8, 0));
        level.sendParticles(Fx.inflow(rgb, 0.9F), dest.x, dest.y + 1, dest.z, 14, 0.6, 0.8, 0.6, 0.0);
        // TODO(sound): our own blink whoosh.
        level.playSound(null, from.x, from.y, from.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.5F, 1.6F);
        level.playSound(null, dest.x, dest.y, dest.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.8F, 1.8F);
        return true;
    }

    /** A spot near {@code at} where the player's box fits with ground below, or null. */
    static @Nullable Vec3 findStanding(ServerPlayer p, Vec3 at) {
        for (int dy : new int[]{0, 1, -1, 2, -2}) {
            Vec3 c = new Vec3(at.x, Math.floor(at.y) + dy, at.z);
            AABB box = p.getDimensions(p.getPose()).makeBoundingBox(c);
            if (!p.level().noCollision(p, box)) continue;
            BlockPos below = BlockPos.containing(c.x, c.y - 0.5, c.z);
            boolean ground = !p.level().getBlockState(below).getCollisionShape(p.level(), below).isEmpty();
            if (ground || dy == 0) return c;
        }
        return null;
    }

    // ---- helpers ----

    static double pick(JsonObject params, String key, int idx, double[] fallback) {
        if (params.has(key) && params.get(key).isJsonArray()) {
            JsonArray arr = params.getAsJsonArray(key);
            if (arr.isEmpty()) return fallback[Math.min(idx, fallback.length - 1)];
            return arr.get(Math.min(idx, arr.size() - 1)).getAsDouble();
        }
        if (params.has(key)) return params.get(key).getAsDouble();
        return fallback[Math.min(idx, fallback.length - 1)];
    }
}
