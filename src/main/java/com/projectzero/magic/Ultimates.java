package com.projectzero.magic;

import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import com.projectzero.affinity.AilmentService;
import com.projectzero.affinity.DamageTag;
import com.projectzero.fx.Fx;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.skills.HitJuice;
import com.projectzero.skills.SkillBehaviors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Ultimates (MAGIC-COMBAT-PLAN §6n, §9g): Ritual spells of tier VI-VII, nearly a chunk wide at
 * unlock and growing with the caster's level. Damage comes in a few pulses (one per meteor, ray,
 * strike or toll), never every tick; only hostiles (and players where PvP is on) are hit; terrain
 * scars heal on their own ({@link TerrainScars}). No time slowdown (owner, 2026-12-06).
 */
public final class Ultimates {
    private Ultimates() {}

    public static final ResourceLocation SKYFALL = ProjectZero.id("skyfall");
    public static final ResourceLocation STARFALL_LATTICE = ProjectZero.id("starfall_lattice");
    public static final ResourceLocation STORMCALL = ProjectZero.id("stormcall");
    public static final ResourceLocation REQUIEM_BELL = ProjectZero.id("requiem_bell");
    public static final ResourceLocation WINTERS_VERDICT = ProjectZero.id("winters_verdict");
    public static final ResourceLocation DAWNBREAK = ProjectZero.id("dawnbreak");
    public static final ResourceLocation AEGIS_OF_PANELS = ProjectZero.id("aegis_of_panels");

    /** Aegis of Panels: the lattice pool each ally holds, and when it fades. */
    private record Aegis(UUID caster, double[] hp, long until, ResourceKey<Level> dim) {}

    private static final Map<UUID, Aegis> AEGIS = new ConcurrentHashMap<>();

    static void registerAll() {
        reg(SKYFALL, Ultimates::skyfall);
        reg(STARFALL_LATTICE, Ultimates::starfallLattice);
        reg(STORMCALL, Ultimates::stormcall);
        reg(REQUIEM_BELL, Ultimates::requiemBell);
        reg(WINTERS_VERDICT, Ultimates::wintersVerdict);
        reg(DAWNBREAK, Ultimates::dawnbreak);
        reg(AEGIS_OF_PANELS, Ultimates::aegisOfPanels);
    }

    private static void reg(ResourceLocation id, MagicSpells.SpellBehavior b) {
        MagicSpells.register(id, b);
        SkillBehaviors.register(id, (player, skill, params) -> false);
    }

    private static double d(JsonObject params, String key, double fallback) {
        return GsonHelper.getAsDouble(params, key, fallback);
    }

    private static int i(JsonObject params, String key, int fallback) {
        return GsonHelper.getAsInt(params, key, fallback);
    }

    /** ultRadius = min(max, base + growth × (level − unlock)) × catalyst scale (wand ×0.75). */
    static double radius(CastContext c) {
        JsonObject params = c.skill().params();
        // World scale (owner 2026-12-07): the effect area grows with the crater tiers, ~96 at level 200.
        return MagicRules.ultRadius(d(params, "base_radius", 8.0), d(params, "growth", 0.2), d(params, "max_radius", 16.0),
                c.level(), c.skill().unlockLevel(), c.wand()) * MagicRules.ULT_EFFECT_SCALE * MagicRules.terrainLevelFactor(c.level());
    }

    /** Only hostiles, or players where PvP allows it (§6n). */
    static boolean victim(ServerPlayer p, LivingEntity e) {
        return MagicDamage.canHit(p, e) && (e instanceof Enemy || e instanceof Player);
    }

    static List<LivingEntity> victims(ServerPlayer p, Vec3 center, double radius, double height) {
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius, height, radius),
                e -> victim(p, e) && e.distanceToSqr(center.x, e.getY(), center.z) <= radius * radius);
    }

    /** Where the ultimate lands: the aimed ground within 48 blocks, or the ground 16 ahead. */
    static Vec3 target(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        // Virtually unlimited range (owner 2026-12-07): wherever the aim lands, out to the server's maxRange.
        Vec3 hit = ElementBlast.farHit(p, MagicRules.aimRange());
        Vec3 at = hit == null ? p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(16)) : hit;
        return surface(level, at.x, at.z, at.y);
    }

    static Vec3 surfaceNear(ServerLevel level, Vec3 at) {
        return surface(level, at.x, at.z, at.y);
    }

    static Vec3 surface(ServerLevel level, double x, double z, double nearY) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
        // Under a roof, stay near the aimed height instead of jumping to the top.
        if (y > nearY + 8) y = (int) Math.floor(nearY);
        return new Vec3(x, y, z);
    }

    /** A random point in the disc (uniform). */
    static Vec3 inDisc(RandomSource rnd, Vec3 c, double r) {
        double a = rnd.nextDouble() * Math.PI * 2, d = Math.sqrt(rnd.nextDouble()) * r;
        return new Vec3(c.x + Math.cos(a) * d, c.y, c.z + Math.sin(a) * d);
    }

    static void sky(ServerPlayer p, Vec3 center, double radius, MagicElement el, int ticks) {
        sky(p, center, radius, el, ticks, true);
    }

    /** The sky circle; {@code cinematic} also pulls the caster's camera out to frame it (§9g, ultimates only). */
    static void sky(ServerPlayer p, Vec3 center, double radius, MagicElement el, int ticks, boolean cinematic) {
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_SKY, center.x, center.y + MagicRules.ULT_SKY_HEIGHT,
                center.z, 0, 0, 0, (float) radius, el.edge, ticks, el.ordinal()));
        if (cinematic) {
            DreadSounds.windup(p.serverLevel(), center, radius);
            UltimateSequence.start(p, center, radius, el, ticks);
            ModNetwork.sendToPlayer(p, new SpellFxPacket(SpellFxPacket.KIND_CINEMATIC, center.x, center.y, center.z,
                    0, 0, 0, (float) radius, el.edge, MagicRules.cinematicTicks(radius), el.ordinal()));
        }
    }

    // ---- Skyfall (Sun VI, §6c, §6n) ----

    /**
     * The sky splits into a ring of burning rifts and meteors rain down over 5 s. Radius and meteor
     * count grow with level; each meteor keeps the same damage, so a bigger shower covers more ground.
     */
    private static boolean skyfall(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        JsonObject params = c.skill().params();
        Vec3 center = target(p);
        double r = radius(c);
        int count = MagicRules.meteorCount(c.level());
        int span = i(params, "duration_ticks", 100);
        int flight = MagicRules.METEOR_FLIGHT_TICKS;
        double dmg = c.damage(d(params, "damage", 12.0));
        double blast = d(params, "blast_radius", 2.5);
        MagicElement el = c.spec().element();
        sky(p, center, r, el, span + flight + 20);
        level.playSound(null, center.x, center.y + 20, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 4.0F, 0.5F);
        RandomSource rnd = p.getRandom();
        int[] scarBudget = {MagicRules.SCAR_CAP};
        // Spaced so no more than METEOR_MAX_IN_FLIGHT are in the air at once.
        int every = MagicRules.carveEvery(count);
        int gap = Math.max((int) Math.ceil(flight / (double) (MagicRules.METEOR_MAX_IN_FLIGHT * every)), span / Math.max(1, count));
        int perGap = gap <= 1 && count > span ? (int) Math.ceil(count / (double) Math.max(1, span)) : 1;
        for (int k = 0; k < count; k++) {
            int start = 10 + (k / perGap) * gap;
            boolean carves = k % every == 0;
            // The last meteor is the great one: it falls on the centre and blows an ultimate's crater.
            boolean great = k == count - 1;
            Vec3 ground = great ? center : inDisc(rnd, center, r);
            Vec3 land = surface(level, ground.x, ground.z, center.y);
            double crater = great ? ElementBlast.radius(c, ElementBlast.Tier.ULT) : ElementBlast.radius(c, ElementBlast.Tier.MID) * 1.25;
            Vec3 from = land.add((rnd.nextDouble() - 0.5) * 10, MagicRules.ULT_SKY_HEIGHT, (rnd.nextDouble() - 0.5) * 10);
            MagicScheduler.later(start, () -> ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_METEOR,
                    from.x, from.y, from.z, land.x, land.y, land.z, (float) ((great ? 2.4 : 0.6) * c.scale()), el.edge, flight, 0)));
            MagicScheduler.later(start + flight, () -> {
                if (p.serverLevel() != level) return;
                for (LivingEntity e : victims(p, land, blast, 3)) {
                    ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg, 8.0, el, null, HitJuice.Weight.HEAVY));
                }
                ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_RING, land.x, land.y, land.z, 0, 0, 0,
                        (float) (blast + 1.0), el.edge, 12, 40));
                level.sendParticles(ParticleTypes.EXPLOSION, land.x, land.y + 0.5, land.z, 1, 0, 0, 0, 0);
                level.sendParticles(ParticleTypes.LAVA, land.x, land.y + 0.3, land.z, 6, 0.6, 0.2, 0.6, 0.1);
                level.sendParticles(ParticleTypes.LARGE_SMOKE, land.x, land.y + 0.5, land.z, 8, 0.8, 0.4, 0.8, 0.02);
                level.playSound(null, land.x, land.y, land.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.6F, 0.7F);
                // Each meteor blows a real crater (owner, 2026-12-06); the rim takes the element.
                if (carves || great) ElementBlast.crater(p, "skyfall", land, crater, el);
                if (scarBudget[0] > 0 && !BlockBlast.enabled(level, "skyfall")) {
                    BlockPos c0 = BlockPos.containing(land.x, land.y - 1, land.z);
                    scarBudget[0] -= TerrainScars.scar(level, p, TerrainScars.surfaceDisc(level, c0, 1.6),
                            st -> st.getFluidState().isEmpty() && st.isCollisionShapeFullBlock(level, c0)
                                    ? (level.getRandom().nextInt(4) == 0 ? Blocks.MAGMA_BLOCK : Blocks.BLACKSTONE).defaultBlockState() : null, Math.min(scarBudget[0], 12));
                }
            });
        }
        return true;
    }

    // ---- Starfall Lattice (Arcane VI, §6a) ----

    /** A huge circle opens in the sky and fires piercing rays down over 3 s. */
    private static boolean starfallLattice(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        JsonObject params = c.skill().params();
        Vec3 center = target(p);
        double r = radius(c);
        int rays = MagicRules.barrage((int) Math.min(i(params, "max_rays", 60), i(params, "rays", 24) + r * 1.5), c.level());
        int every = MagicRules.carveEvery(rays);
        int span = i(params, "duration_ticks", 60);
        double dmg = c.damage(d(params, "damage", 7.0));
        MagicElement el = c.spec().element();
        sky(p, center, r, el, span + 30);
        level.playSound(null, center.x, center.y + 20, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 4.0F, 0.6F);
        RandomSource rnd = p.getRandom();
        for (int k = 0; k < rays; k++) {
            final int kk = k;
            int at = 15 + k * span / rays;
            Vec3 ground = inDisc(rnd, center, r);
            Vec3 land = surface(level, ground.x, ground.z, center.y);
            Vec3 top = new Vec3(land.x * 0.4 + center.x * 0.6, center.y + MagicRules.ULT_SKY_HEIGHT, land.z * 0.4 + center.z * 0.6);
            MagicScheduler.later(at, () -> {
                if (p.serverLevel() != level) return;
                ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BEAM, top.x, top.y, top.z,
                        land.x, land.y, land.z, (float) (0.35 * c.scale()), el.edge, 10, 2));
                for (LivingEntity e : victims(p, land, 1.4, 3)) MagicDamage.hit(p, e, dmg, 4.0, el, null, HitJuice.Weight.LIGHT);
                if (kk % every == 0) ElementBlast.crater(p, "starfallLattice", land, ElementBlast.radius(c, ElementBlast.Tier.BOLT) * 1.3, el);
                level.sendParticles(Fx.spark(el.edge, 1.0F), land.x, land.y + 0.2, land.z, 5, 0.2, 0.1, 0.2, 0.15);
                if (rnd.nextInt(4) == 0) level.playSound(null, land.x, land.y, land.z, SoundEvents.BEACON_POWER_SELECT,
                        SoundSource.PLAYERS, 0.8F, 1.8F);
            });
        }
        // Every ray of the lattice converges on the centre at the end: one great lance, an ultimate's crater.
        MagicScheduler.later(20 + span, () -> {
            if (p.serverLevel() != level) return;
            Vec3 top = center.add(0, MagicRules.ULT_SKY_HEIGHT, 0);
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BEAM, top.x, top.y, top.z,
                    center.x, center.y, center.z, (float) (2.5 * c.scale()), el.edge, 16, 3));
            for (LivingEntity e : victims(p, center, r * 0.5, 6)) {
                ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg * 3, 10.0, el, null, HitJuice.Weight.FINISHER));
            }
            level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 4.0F, 0.6F);
            ElementBlast.crater(p, "starfallLattice", center, ElementBlast.radius(c, ElementBlast.Tier.ULT), el);
        });
        return true;
    }

    // ---- Stormcall (Storm VI) ----

    /** The sky darkens over the area and lightning strikes down in waves, chaining through wet targets. */
    private static boolean stormcall(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        JsonObject params = c.skill().params();
        Vec3 center = target(p);
        double r = radius(c);
        int strikes = MagicRules.barrage((int) Math.min(i(params, "max_strikes", 40), i(params, "strikes", 12) + r), c.level());
        int every = MagicRules.carveEvery(strikes);
        int span = i(params, "duration_ticks", 80);
        double dmg = c.damage(d(params, "damage", 10.0));
        MagicElement el = c.spec().element();
        sky(p, center, r, el, span + 30);
        RandomSource rnd = p.getRandom();
        List<LivingEntity> foes = victims(p, center, r, 8);
        for (int k = 0; k < strikes; k++) {
            final int kk = k;
            int at = 15 + k * span / strikes;
            // Half the bolts seek a foe in the area, the rest fall at random.
            LivingEntity seek = !foes.isEmpty() && k % 2 == 0 ? foes.get(rnd.nextInt(foes.size())) : null;
            Vec3 randomPoint = inDisc(rnd, center, r);
            MagicScheduler.later(at, () -> {
                if (p.serverLevel() != level) return;
                Vec3 land = seek != null && seek.isAlive() ? seek.position() : surface(level, randomPoint.x, randomPoint.z, center.y);
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                if (bolt != null) {
                    bolt.moveTo(land.x, land.y, land.z);
                    bolt.setVisualOnly(true); // our damage, no fires
                    level.addFreshEntity(bolt);
                }
                for (LivingEntity e : victims(p, land, 2.2, 4)) {
                    ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg * (MagicRules.isWet(e) ? 1.25 : 1.0), 6.0, el, null, HitJuice.Weight.HEAVY));
                }
                // Each bolt blasts a scorched pit lined with fulgurite glass.
                if (kk % every == 0) ElementBlast.crater(p, "stormcall", land, ElementBlast.radius(c, ElementBlast.Tier.MID) * 0.8, el);
            });
        }
        // The storm ends with one great bolt on the centre: an ultimate's crater.
        MagicScheduler.later(25 + span, () -> {
            if (p.serverLevel() != level) return;
            for (int b = 0; b < 4; b++) {
                Vec3 at = inDisc(rnd, center, 2.0);
                ElementBlast.bolt(level, at);
            }
            for (LivingEntity e : victims(p, center, r * 0.5, 8)) {
                ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg * 2.5, 12.0, el, null, HitJuice.Weight.FINISHER));
            }
            level.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 6.0F, 0.5F);
            ElementBlast.crater(p, "stormcall", center, ElementBlast.radius(c, ElementBlast.Tier.ULT), el);
        });
        return true;
    }

    // ---- Requiem Bell (Soul VI) ----

    /** A huge spectral bell tolls three times; each toll drains every enemy in range and mends the caster a little. */
    private static boolean requiemBell(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        JsonObject params = c.skill().params();
        Vec3 center = p.position();
        // The last toll erases the ground where you look (an ultimate's crater; never under your own feet unless you look there).
        Vec3 erase = target(p);
        double r = radius(c);
        int tolls = i(params, "tolls", 3);
        int gap = i(params, "toll_gap_ticks", 30);
        double dmg = c.damage(d(params, "damage", 9.0));
        double heal = d(params, "heal_fraction", 0.15);
        MagicElement el = c.spec().element();
        sky(p, center.add(0, -MagicRules.ULT_SKY_HEIGHT + 10, 0), r * 0.5, el, tolls * gap + 30);
        for (int t = 0; t < tolls; t++) {
            int at = 10 + t * gap;
            MagicScheduler.later(at, () -> {
                if (p.serverLevel() != level) return;
                level.playSound(null, center.x, center.y + 8, center.z, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 4.0F, 0.5F);
                ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_RING, center.x, center.y + 0.1, center.z,
                        0, 0, 0, (float) r, el.edge, 24, 100));
                float drained = 0;
                for (LivingEntity e : victims(p, center, r, 6)) {
                    float before = e.getHealth();
                    ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg, 5.0, el, null, HitJuice.Weight.HEAVY));
                    drained += Math.max(0, before - e.getHealth());
                    level.sendParticles(ParticleTypes.SOUL, e.getX(), e.getY() + 1, e.getZ(), 4, 0.2, 0.3, 0.2, 0.03);
                }
                if (drained > 0) p.heal((float) (drained * heal));
            });
        }
        MagicScheduler.later(10 + (tolls - 1) * gap, () -> {
            if (p.serverLevel() != level) return;
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_RING, erase.x, erase.y + 0.1, erase.z,
                    0, 0, 0, (float) ElementBlast.radius(c, ElementBlast.Tier.ULT), el.edge, 30, 100));
            ElementBlast.crater(p, "requiemBell", erase, ElementBlast.radius(c, ElementBlast.Tier.ULT), el);
        });
        return true;
    }

    // ---- Winter's Verdict (Frost VII) ----

    /**
     * The sky dims, the ground freezes in a ring and every enemy in it is frozen, then shattered.
     * The ice melts back over 30-60 s.
     */
    private static boolean wintersVerdict(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        JsonObject params = c.skill().params();
        Vec3 center = target(p);
        double r = radius(c);
        int freeze = i(params, "freeze_ticks", 50);
        double dmg = c.damage(d(params, "damage", 22.0));
        MagicElement el = c.spec().element();
        sky(p, center, r, el, freeze + 40);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.POWDER_SNOW_PLACE, SoundSource.PLAYERS, 4.0F, 0.5F);
        level.sendParticles(ParticleTypes.SNOWFLAKE, center.x, center.y + 4, center.z, (int) Math.min(400, r * r * 2), r * 0.6, 3, r * 0.6, 0.05);
        // The ground freezes: snow over the ground, ice over still water.
        BlockPos c0 = BlockPos.containing(center.x, center.y - 1, center.z);
        TerrainScars.scar(level, p, TerrainScars.surfaceDisc(level, c0, r), Ultimates::frozen, MagicRules.SCAR_CAP);
        Set<Integer> frozen = new HashSet<>();
        List<LivingEntity> caught = new ArrayList<>(victims(p, center, r, 6));
        for (LivingEntity e : caught) {
            frozen.add(e.getId());
            SchoolSpellsTwo.root(e, freeze);
            e.setTicksFrozen(Math.max(e.getTicksFrozen(), e.getTicksRequiredToFreeze() + freeze));
            AilmentService.applyElementalAilment(DamageTag.FROST, e, p);
        }
        MagicScheduler.later(freeze, () -> {
            if (p.serverLevel() != level) return;
            for (LivingEntity e : caught) {
                if (!e.isAlive() || !frozen.contains(e.getId())) continue;
                ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg, 20.0, el, null, HitJuice.Weight.FINISHER));
                ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_SPIKE, e.getX(), e.getY(), e.getZ(),
                        e.getX(), e.getY() + e.getBbHeight() + 0.6, e.getZ(), 0.45F, el.edge, 16, 0));
                level.sendParticles(Fx.shard(el.edge, 1.4F), e.getX(), e.getY() + 1, e.getZ(), 14, 0.4, 0.6, 0.4, 0.25);
            }
            level.playSound(null, center.x, center.y, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 3.0F, 0.6F);
            // The verdict shatters the frozen ground itself: an ultimate's crater walled in ice, water frozen round it.
            ElementBlast.crater(p, "wintersVerdict", center, ElementBlast.radius(c, ElementBlast.Tier.ULT), el);
        });
        return true;
    }

    // ---- Dawnbreak (Sun VII, §6c) ----

    /**
     * A second sun rises over the battlefield for a few seconds, scorching every enemy under it with
     * heat rays, then collapses into the target. The blast is strongest at the centre; the scorched
     * ground heals later.
     */
    private static boolean dawnbreak(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        JsonObject params = c.skill().params();
        Vec3 center = target(p);
        double r = radius(c);
        int rise = i(params, "rise_ticks", 60);
        int rays = i(params, "rays", 6);
        double rayDmg = c.damage(d(params, "ray_damage", 6.0));
        double dmg = c.damage(d(params, "damage", 30.0));
        MagicElement el = c.spec().element();
        Vec3 sun = center.add(0, MagicRules.ULT_SKY_HEIGHT, 0);
        sky(p, center, r, el, rise + 50);
        level.playSound(null, center.x, center.y + 10, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 4.0F, 0.4F);
        // The sun swells: a growing ball of light high over the target.
        for (int t = 0; t < rise; t += 4) {
            float grow = (t + 4) / (float) rise;
            MagicScheduler.later(t, () -> {
                if (p.serverLevel() != level) return;
                level.sendParticles(Fx.glow(el.core, 2.0F + 4.0F * grow), sun.x, sun.y, sun.z, 6, 1.5 * grow, 1.5 * grow, 1.5 * grow, 0.0);
                level.sendParticles(Fx.glow(el.edge, 1.5F + 3.0F * grow), sun.x, sun.y, sun.z, 4, 2.5 * grow, 2.5 * grow, 2.5 * grow, 0.0);
                level.sendParticles(ParticleTypes.FLAME, sun.x, sun.y, sun.z, 6, 2.0 * grow, 2.0 * grow, 2.0 * grow, 0.02);
            });
        }
        // Heat rays while it rises, each at a foe in the area.
        for (int k = 0; k < rays; k++) {
            MagicScheduler.later(15 + k * Math.max(1, (rise - 15) / rays), () -> {
                if (p.serverLevel() != level) return;
                List<LivingEntity> foes = victims(p, center, r, 8);
                if (foes.isEmpty()) return;
                LivingEntity e = foes.get(p.getRandom().nextInt(foes.size()));
                ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BEAM, sun.x, sun.y, sun.z,
                        e.getX(), e.getY(0.5), e.getZ(), (float) (0.3 * c.scale()), el.edge, 8, 2));
                MagicDamage.hit(p, e, rayDmg, 3.0, el, null, HitJuice.Weight.LIGHT);
            });
        }
        // The collapse: the sun falls into the target.
        int fall = MagicRules.METEOR_FLIGHT_TICKS;
        MagicScheduler.later(rise, () -> {
            if (p.serverLevel() != level) return;
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_METEOR, sun.x, sun.y, sun.z,
                    center.x, center.y, center.z, (float) (2.0 * c.scale()), el.edge, fall, 0));
            level.playSound(null, center.x, center.y + 10, center.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 4.0F, 0.4F);
        });
        MagicScheduler.later(rise + fall, () -> {
            if (p.serverLevel() != level) return;
            for (LivingEntity e : victims(p, center, r, 8)) {
                double near = 1.0 - Math.min(1.0, Math.sqrt(e.distanceToSqr(center.x, e.getY(), center.z)) / r);
                ImpactFrames.onHit(p, e, MagicDamage.hit(p, e, dmg * (0.5 + 0.5 * near), 20.0, el, null, HitJuice.Weight.FINISHER));
            }
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_RING, center.x, center.y + 0.1, center.z,
                    0, 0, 0, (float) r, el.edge, 20, 100));
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_FLASH, center.x, center.y + 1, center.z,
                    0, 0, 0, (float) r, el.core, 10, 0));
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 1, center.z, 2, 1.0, 0.5, 1.0, 0);
            level.sendParticles(ParticleTypes.FLAME, center.x, center.y + 1, center.z, (int) Math.min(300, r * 12), r * 0.5, 1.0, r * 0.5, 0.15);
            level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 5.0F, 0.5F);
            // The sun strikes a crater at the heart (owner, 2026-12-06), and the ground around it scorches.
            ElementBlast.crater(p, "dawnbreak", center, ElementBlast.radius(c, ElementBlast.Tier.ULT), el);
            BlockPos c0 = BlockPos.containing(center.x, center.y - 1, center.z);
            // After the crater has opened, so the scorch never shields the blocks it should break.
            MagicScheduler.later(30, () -> TerrainScars.scar(level, p, TerrainScars.surfaceDisc(level, c0, r * 0.5),
                    st -> scorched(st, level.getRandom()), MagicRules.SCAR_CAP));
        });
        return true;
    }

    private static @org.jetbrains.annotations.Nullable BlockState scorched(BlockState st, RandomSource rnd) {
        if (!st.getFluidState().isEmpty()) return null;
        if (st.is(Blocks.GRASS_BLOCK) || st.is(Blocks.DIRT) || st.is(Blocks.PODZOL) || st.is(Blocks.SAND) || st.is(Blocks.MYCELIUM)) {
            return rnd.nextInt(6) == 0 ? Blocks.MAGMA_BLOCK.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState();
        }
        if (st.is(Blocks.STONE) || st.is(Blocks.GRAVEL)) return Blocks.BLACKSTONE.defaultBlockState();
        return null;
    }

    // ---- Aegis of Panels (Warding VI, §5) ----

    /** Every ally within the radius (the caster too) gets a full lattice for 8 s that soaks hits from any side. */
    private static boolean aegisOfPanels(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        double r = radius(c);
        double panel = MagicRules.panelHp(com.projectzero.skills.SkillService.maxMana(p)) * MagicRules.AEGIS_POOL_MULT;
        long until = level.getGameTime() + MagicRules.AEGIS_TICKS;
        MagicElement el = c.spec().element();
        List<LivingEntity> allies = level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r, 6, r),
                e -> e.isAlive() && e.distanceToSqr(p) <= r * r && ally(p, e));
        for (LivingEntity e : allies) {
            double[] hp = new double[MagicRules.STAFF_PANELS];
            java.util.Arrays.fill(hp, panel);
            AEGIS.put(e.getUUID(), new Aegis(p.getUUID(), hp, until, level.dimension()));
            ModNetwork.sendToTrackingEntity(e, new SpellFxPacket(SpellFxPacket.KIND_RING, e.getX(), e.getY() + 0.1, e.getZ(),
                    0, 0, 0, 1.4F, el.edge, 14, 0));
            level.sendParticles(Fx.rune(el.edge, 1.0F), e.getX(), e.getY(1.0), e.getZ(), 10, 0.5, 0.6, 0.5, 0.02);
        }
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_RING, p.getX(), p.getY() + 0.1, p.getZ(),
                0, 0, 0, (float) r, el.edge, 24, 100));
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 2.0F, 0.8F);
        // TODO(sound): our own lattice chord.
        return true;
    }

    /** The caster, their pets, and players the caster cannot harm (party, or PvP off). */
    private static boolean ally(ServerPlayer p, LivingEntity e) {
        if (e == p) return true;
        if (e instanceof net.minecraft.world.entity.TamableAnimal pet && p.getUUID().equals(pet.getOwnerUUID())) return true;
        if (e instanceof Player other) return !p.canHarmPlayer(other) || p.isAlliedTo(other);
        return p.isAlliedTo(e);
    }

    /** Called first on every hit: an Aegis lattice soaks it on the panel that faces the attacker. */
    public static boolean aegisAbsorb(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        if (AEGIS.isEmpty()) return false;
        LivingEntity e = event.getEntity();
        Aegis a = AEGIS.get(e.getUUID());
        if (a == null) return false;
        if (e.level().getGameTime() >= a.until || e.level().dimension() != a.dim) {
            AEGIS.remove(e.getUUID());
            return false;
        }
        if (event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        Vec3 from = event.getSource().getSourcePosition();
        int panel = 0;
        if (from != null) {
            double ang = Math.atan2(from.z - e.getZ(), from.x - e.getX());
            panel = Math.floorMod((int) Math.floor((ang + Math.PI) / (Math.PI * 2) * a.hp.length), a.hp.length);
        }
        if (a.hp[panel] <= 0) return false; // that side is open
        double soak = event.getAmount() * WardService.typeMult(event.getSource());
        a.hp[panel] -= soak;
        ServerLevel level = (ServerLevel) e.level();
        Vec3 at = from == null ? e.position().add(0, 1, 0)
                : e.position().add(0, 1, 0).add(from.subtract(e.position()).multiply(1, 0, 1).normalize().scale(0.9));
        MagicElement el = MagicElement.ARCANE;
        if (a.hp[panel] <= 0) {
            level.sendParticles(Fx.shard(el.edge, 1.0F), at.x, at.y, at.z, 6, 0.3, 0.3, 0.3, 0.12);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.8F, 1.3F);
            boolean all = true;
            for (double h : a.hp) all &= h <= 0;
            if (all) AEGIS.remove(e.getUUID());
        } else {
            level.sendParticles(Fx.glow(el.edge, 1.2F), at.x, at.y, at.z, 3, 0.2, 0.3, 0.2, 0.0);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.9F, 1.2F);
        }
        return true;
    }

    /** A faint shimmer on every ally holding an Aegis lattice; expired ones fade. */
    public static void tickAegis(net.minecraft.server.MinecraftServer server) {
        if (AEGIS.isEmpty()) return;
        for (var it = AEGIS.entrySet().iterator(); it.hasNext(); ) {
            var en = it.next();
            ServerLevel level = server.getLevel(en.getValue().dim);
            net.minecraft.world.entity.Entity ent = level == null ? null : level.getEntity(en.getKey());
            if (!(ent instanceof LivingEntity e) || !e.isAlive() || level.getGameTime() >= en.getValue().until) {
                it.remove();
                continue;
            }
            if (level.getGameTime() % 6 == 0) {
                level.sendParticles(Fx.rune(MagicElement.ARCANE.edge, 0.6F), e.getX(), e.getY(0.6), e.getZ(), 2, 0.6, 0.6, 0.6, 0.0);
            }
        }
    }

    public static void clearAll() {
        AEGIS.clear();
    }

    private static BlockState frozen(BlockState st) {
        if (st.is(Blocks.WATER) && st.getFluidState().isSource()) return Blocks.ICE.defaultBlockState();
        if (st.is(Blocks.GRASS_BLOCK) || st.is(Blocks.DIRT) || st.is(Blocks.PODZOL) || st.is(Blocks.COARSE_DIRT)
                || st.is(Blocks.SAND) || st.is(Blocks.STONE) || st.is(Blocks.GRAVEL)) {
            return Blocks.SNOW_BLOCK.defaultBlockState();
        }
        return null;
    }
}
