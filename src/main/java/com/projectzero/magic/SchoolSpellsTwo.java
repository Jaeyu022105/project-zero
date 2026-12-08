package com.projectzero.magic;

import com.google.gson.JsonObject;
import com.projectzero.ProjectZero;
import com.projectzero.affinity.AilmentService;
import com.projectzero.combat.BossAffinity;
import com.projectzero.fx.Fx;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.skills.HitJuice;
import com.projectzero.skills.PlayerSkills;
import com.projectzero.skills.SkillBehaviors;
import com.projectzero.skills.SkillService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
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
 * School pack 2 (MAGIC-COMBAT-PLAN §6f-§6k, tiers I-III): Hex, Soul, Blight, Geomancy, Spatial and
 * Conjuration. Same rules as {@link SchoolSpells}: numbers from each skill's JSON {@code params}
 * with fallbacks here, sizes scale with the catalyst, every hit goes through {@link MagicDamage}.
 */
public final class SchoolSpellsTwo {
    private SchoolSpellsTwo() {}

    // Hex
    public static final ResourceLocation CURSE_BRAND = ProjectZero.id("curse_brand");
    public static final ResourceLocation BINDING_GAZE = ProjectZero.id("binding_gaze");
    public static final ResourceLocation HEX_CHAINS = ProjectZero.id("hex_chains");
    // Soul
    public static final ResourceLocation SOUL_SIPHON = ProjectZero.id("soul_siphon");
    public static final ResourceLocation WISP_LANTERNS = ProjectZero.id("wisp_lanterns");
    public static final ResourceLocation SPIRIT_HAND = ProjectZero.id("spirit_hand");
    // Blight
    public static final ResourceLocation THORNBIND = ProjectZero.id("thornbind");
    public static final ResourceLocation SPORE_BURST = ProjectZero.id("spore_burst");
    public static final ResourceLocation BLOOMFIELD = ProjectZero.id("bloomfield");
    public static final ResourceLocation ROOTWALL = ProjectZero.id("rootwall");
    // Geomancy
    public static final ResourceLocation STONE_BULLET = ProjectZero.id("stone_bullet");
    public static final ResourceLocation STONE_CANNON = ProjectZero.id("stone_cannon");
    // Spatial
    public static final ResourceLocation RECALL_ANCHOR = ProjectZero.id("recall_anchor");
    public static final ResourceLocation DISPLACE = ProjectZero.id("displace");
    // Conjuration
    public static final ResourceLocation SPECTRAL_BLADE = ProjectZero.id("spectral_blade");

    static void registerAll() {
        reg(CURSE_BRAND, SchoolSpellsTwo::curseBrand);
        reg(HEX_CHAINS, SchoolSpellsTwo::hexChains);
        reg(WISP_LANTERNS, SchoolSpellsTwo::wispLanterns);
        reg(SPIRIT_HAND, SchoolSpellsTwo::spiritHand);
        reg(THORNBIND, SchoolSpellsTwo::thornbind);
        reg(SPORE_BURST, SchoolSpellsTwo::sporeBurst);
        reg(BLOOMFIELD, SchoolSpellsTwo::bloomfield);
        reg(ROOTWALL, SchoolSpellsTwo::rootwall);
        reg(STONE_BULLET, SchoolSpellsTwo::stoneBullet);
        reg(STONE_CANNON, SchoolSpellsTwo::stoneCannon);
        reg(RECALL_ANCHOR, SchoolSpellsTwo::recallAnchor);
        reg(DISPLACE, SchoolSpellsTwo::displace);
        reg(SPECTRAL_BLADE, SchoolSpellsTwo::spectralBlade);
        MagicSpells.registerChannel(BINDING_GAZE, SchoolSpellsTwo::bindingGaze);
        MagicSpells.registerChannel(SOUL_SIPHON, SchoolSpellsTwo::soulSiphon);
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

    private static void sound(ServerPlayer p, SoundEvent s, float vol, float pitch) {
        DreadSounds.spell(p.serverLevel(), p.getX(), p.getEyeY(), p.getZ(), s, vol, pitch);
    }

    private static void noTarget(ServerPlayer p) {
        p.displayClientMessage(Component.translatable("magic.projectzero.no_target").withStyle(ChatFormatting.GRAY), true);
    }

    /** Holds a creature in place: heavy slowness, and a mob stops walking. Players are held at most 1 s (§17 PvP). */
    static void root(LivingEntity e, int ticks) {
        if (e instanceof Player) ticks = Math.min(ticks, MagicRules.PVP_ROOT_MAX_TICKS);
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 9, false, false));
        if (e instanceof Mob mob) mob.getNavigation().stop();
        e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
        e.hurtMarked = true;
    }

    /** Where the player aims: the block hit, or the point at {@code range} in the air. */
    private static Vec3 aimPoint(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        Vec3 end = eye.add(p.getLookAngle().scale(range));
        BlockHitResult hit = p.serverLevel().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
    }

    // ================= Hex (§6f) =================

    private record Brand(UUID caster, long until) {}

    /** Curse Brand marks by target. */
    private static final Map<UUID, Brand> BRANDS = new ConcurrentHashMap<>();

    /** True while {@code target} carries {@code caster}'s Curse Brand. */
    public static boolean brandedBy(LivingEntity target, @Nullable LivingEntity caster) {
        if (caster == null) return false;
        Brand b = BRANDS.get(target.getUUID());
        if (b == null) return false;
        if (target.level().getGameTime() > b.until) {
            BRANDS.remove(target.getUUID(), b);
            return false;
        }
        return b.caster.equals(caster.getUUID());
    }

    /** Curse Brand: a sigil burns onto the target: Curse, and +10% damage taken from you. */
    private static boolean curseBrand(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        LivingEntity t = WardingSpells.aimed(p, d(c.skill().params(), "range", 20.0));
        if (t == null) {
            noTarget(p);
            return false;
        }
        int ticks = i(c.skill().params(), "ticks", 200);
        BRANDS.put(t.getUUID(), new Brand(p.getUUID(), level.getGameTime() + ticks));
        AilmentService.applyCurse(t, ticks);
        MagicDamage.hit(p, t, c.damage(d(c.skill().params(), "damage", 2.0)), 1.0, c.spec().element(), null, HitJuice.Weight.LIGHT);
        ElementBlast.crater(c, "curseBrand", t.position(), ElementBlast.radius(c, ElementBlast.Tier.BOLT));
        Vec3 at = t.getBoundingBox().getCenter();
        int rgb = c.spec().element().edge;
        Vec3 from = c.castOrigin();
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BEAM, from.x, from.y, from.z, at.x, at.y, at.z,
                0.05F, rgb, 5, 0));
        level.sendParticles(Fx.rune(rgb, 1.2F), at.x, at.y, at.z, 10, 0.3, 0.4, 0.3, 0.02);
        level.sendParticles(ParticleTypes.WITCH, at.x, at.y, at.z, 8, 0.3, 0.4, 0.3, 0.02);
        // TODO(sound): our own brand hiss.
        sound(p, SoundEvents.FIRECHARGE_USE, 0.5F, 0.6F);
        return true;
    }

    /** Binding Gaze holds by caster. */
    private static final Map<UUID, Integer> GAZE = new ConcurrentHashMap<>();

    /**
     * Binding Gaze (channel): holds a target in place as long as you keep it in view and keep
     * channeling. Losing sight ends it; bosses break free after 1 s.
     */
    private static boolean bindingGaze(CastContext c, int t) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        double range = d(c.skill().params(), "range", 16.0);
        LivingEntity target;
        if (t == 0) {
            target = WardingSpells.aimed(p, range);
            if (target == null) {
                noTarget(p);
                return false;
            }
            GAZE.put(p.getUUID(), target.getId());
        } else {
            Integer id = GAZE.get(p.getUUID());
            target = id != null && level.getEntity(id) instanceof LivingEntity le ? le : null;
        }
        if (target == null || !target.isAlive() || !p.hasLineOfSight(target)) return endGaze(p);
        Vec3 to = target.getBoundingBox().getCenter().subtract(p.getEyePosition());
        if (to.length() > range + 2 || to.normalize().dot(p.getLookAngle()) < MagicRules.GAZE_VIEW_COS) return endGaze(p);
        int maxHold = BossAffinity.isBoss(target) ? MagicRules.GAZE_BOSS_TICKS
                : target instanceof Player ? MagicRules.PVP_ROOT_MAX_TICKS : Integer.MAX_VALUE;
        if (t > maxHold) return endGaze(p);
        root(target, 4);
        if (t % 4 == 0) {
            Vec3 from = p.getEyePosition().add(p.getLookAngle().scale(0.5));
            Vec3 at = target.getEyePosition();
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BEAM, from.x, from.y, from.z, at.x, at.y, at.z,
                    0.03F, c.spec().element().edge, 6, 0));
            level.sendParticles(Fx.rune(c.spec().element().edge, 0.8F), target.getX(), target.getY() + 0.1, target.getZ(),
                    3, 0.4, 0.05, 0.4, 0.0);
        }
        if (t % 20 == 0) sound(p, SoundEvents.SCULK_CLICKING, 0.6F, 0.6F);
        return true;
    }

    private static boolean endGaze(ServerPlayer p) {
        GAZE.remove(p.getUUID());
        return false;
    }

    /** Hex Chains (charged): violet glyph chains erupt around the target and drag it down. */
    private static boolean hexChains(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        LivingEntity t = WardingSpells.aimed(p, d(params, "range", 18.0));
        if (t == null) {
            noTarget(p);
            return false;
        }
        int idx = Math.max(0, c.tier() - 1);
        double dmg = c.damage(MagicSpells.pick(params, "damage", idx, new double[]{5, 8, 12}));
        int hold = (int) MagicSpells.pick(params, "root_ticks", idx, new double[]{30, 45, 60});
        int chains = c.quick() ? 2 : 3 + c.tier();
        int rgb = c.spec().element().edge;
        for (int k = 0; k < chains; k++) {
            double a = k * Math.PI * 2 / chains;
            Vec3 base = t.position().add(Math.cos(a) * 1.1, 0, Math.sin(a) * 1.1);
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_SPIKE, base.x, base.y, base.z,
                    t.getX(), t.getY() + t.getBbHeight() * 0.6, t.getZ(), 0.12F, rgb, 20 + 2 * hold / 10, 0));
        }
        if (MagicDamage.hit(p, t, dmg, 4.0 + 2 * c.tier(), c.spec().element(), null, HitJuice.Weight.HEAVY)) {
            if (!BossAffinity.isBoss(t)) {
                t.setDeltaMovement(0, -0.8, 0);
                t.hurtMarked = true;
            }
            root(t, BossAffinity.isBoss(t) ? hold / 3 : hold);
            AilmentService.applyCurse(t, hold * 2);
        }
        // The chains drag the ground under it into a dark pit (a full charge: a full-cast's crater).
        ElementBlast.crater(c, "hexChains", t.position(), ElementBlast.charged(c));
        level.sendParticles(ParticleTypes.WITCH, t.getX(), t.getY() + 0.2, t.getZ(), 16, 0.6, 0.1, 0.6, 0.05);
        // TODO(sound): our own chain rattle.
        sound(p, SoundEvents.CHAIN_PLACE, 1.0F, 0.6F);
        return true;
    }

    // ================= Soul (§6g) =================

    private static final Map<UUID, Integer> SIPHON = new ConcurrentHashMap<>();

    /** Soul Siphon (channel): a teal tether that drains health and mana from the target. */
    private static boolean soulSiphon(CastContext c, int t) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        double range = d(params, "range", 12.0);
        LivingEntity target;
        if (t == 0) {
            target = WardingSpells.aimed(p, range);
            if (target == null) {
                noTarget(p);
                return false;
            }
            SIPHON.put(p.getUUID(), target.getId());
        } else {
            Integer id = SIPHON.get(p.getUUID());
            target = id != null && level.getEntity(id) instanceof LivingEntity le ? le : null;
        }
        if (target == null || !target.isAlive() || !p.hasLineOfSight(target) || target.distanceTo(p) > range + 2) {
            SIPHON.remove(p.getUUID());
            return false;
        }
        int every = i(params, "interval_ticks", 5);
        // Held on, the siphon's line swells (thin for 35 ticks, then up to radius 35) and bores past the target.
        SwellBeam.tick(p, "soulSiphon", t, p.getEyePosition(), target.getBoundingBox().getCenter().subtract(p.getEyePosition()),
                SwellBeam.radius(c.level(), c.wand(), t, MagicRules.SWELL_START_RADIUS), c.spec().element(), c.spec().element().edge,
                0, t >= MagicRules.SWELL_GROW_AFTER);
        if (t % every == 0) {
            float before = target.getHealth();
            MagicDamage.hit(p, target, c.damage(d(params, "damage", 1.5)), 0.5, c.spec().element(), null, HitJuice.Weight.LIGHT);
            float dealt = Math.max(0F, before - target.getHealth());
            if (dealt > 0) {
                p.heal(dealt * (float) d(params, "heal_fraction", 0.5));
                PlayerSkills data = SkillService.get(p);
                data.setMana(data.rawMana() + d(params, "mana_per_hit", 1.0), SkillService.maxMana(p));
                SkillService.set(p, data);
            }
            Vec3 from = c.castOrigin(), at = target.getBoundingBox().getCenter();
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BEAM, at.x, at.y, at.z, from.x, from.y, from.z,
                    0.09F, c.spec().element().edge, every + 2, 0));
            level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 2, 0.2, 0.2, 0.2, 0.02);
        }
        // TODO(sound): our own siphon hum.
        if (t % 20 == 0) sound(p, SoundEvents.SOUL_ESCAPE.value(), 0.8F, 0.8F);
        return true;
    }

    /** Wisp Lanterns: three spirit wisps drift to separate enemies and burst. */
    private static boolean wispLanterns(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        double range = d(params, "range", 16.0);
        List<LivingEntity> foes = level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range),
                e -> MagicDamage.canHit(p, e) && e instanceof net.minecraft.world.entity.monster.Enemy && p.hasLineOfSight(e));
        foes.sort((a, b) -> Double.compare(a.distanceToSqr(p), b.distanceToSqr(p)));
        int n = i(params, "wisps", 3);
        double dmg = c.damage(d(params, "damage", 4.0));
        Vec3 origin = p.getEyePosition();
        for (int k = 0; k < n; k++) {
            double a = k * Math.PI * 2 / n + p.getYRot() * Math.PI / 180;
            Vec3 start = origin.add(Math.cos(a) * 0.8, 0.3, Math.sin(a) * 0.8);
            SpellProjectileEntity w = SpellProjectileEntity.create(level, p, c.spec().element(), (float) (0.2 * c.scale()),
                    (float) dmg, 2.0F, 0, 120).kind(SpellProjectileEntity.KIND_MOTE).burst((float) c.area(1.5))
                    .terrain("wispLanterns", ElementBlast.radius(c, ElementBlast.Tier.BOLT));
            if (!foes.isEmpty()) w.homing(foes.get(k % foes.size()));
            w.setPos(start);
            w.setDeltaMovement(p.getLookAngle().add(0, 0.15, 0).normalize().scale(0.45));
            level.addFreshEntity(w);
        }
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, origin.x, origin.y, origin.z, 8, 0.4, 0.3, 0.4, 0.01);
        sound(p, SoundEvents.SOUL_ESCAPE.value(), 1.0F, 1.2F);
        return true;
    }

    /** Spirit Hand: a ghostly hand grabs a target and pulls it to you (bosses only take the hit). */
    private static boolean spiritHand(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        LivingEntity t = WardingSpells.aimed(p, d(params, "range", 16.0));
        if (t == null) {
            noTarget(p);
            return false;
        }
        Vec3 at = t.getBoundingBox().getCenter();
        Vec3 from = c.castOrigin();
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BEAM, from.x, from.y, from.z, at.x, at.y, at.z,
                (float) (0.35 * c.scale()), c.spec().element().edge, 10, 1));
        if (MagicDamage.hit(p, t, c.damage(d(params, "damage", 5.0)), 6.0, c.spec().element(), null, HitJuice.Weight.HEAVY)
                && !BossAffinity.isBoss(t)) {
            Vec3 pull = p.position().subtract(t.position());
            double dist = pull.length();
            if (dist > 2.0) {
                Vec3 v = pull.normalize().scale(Math.min(1.6, 0.35 + dist * 0.12));
                t.setDeltaMovement(v.x, 0.3, v.z);
                t.hurtMarked = true;
            }
        }
        level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, 6, 0.3, 0.3, 0.3, 0.03);
        ElementBlast.crater(c, "spiritHand", t.position(), ElementBlast.radius(c, ElementBlast.Tier.BOLT));
        sound(p, SoundEvents.SCULK_SHRIEKER_SHRIEK, 0.4F, 1.6F);
        return true;
    }

    // ================= Blight (§6h) =================

    /** Thornbind: thorny vines grab the target's legs (root and Poison). */
    private static boolean thornbind(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        LivingEntity t = WardingSpells.aimed(p, d(params, "range", 16.0));
        if (t == null) {
            noTarget(p);
            return false;
        }
        int hold = i(params, "root_ticks", 40);
        if (MagicDamage.hit(p, t, c.damage(d(params, "damage", 3.0)), 2.0, c.spec().element(), null, HitJuice.Weight.LIGHT)) {
            root(t, BossAffinity.isBoss(t) ? hold / 3 : hold);
        }
        ElementBlast.crater(c, "thornbind", t.position(), ElementBlast.radius(c, ElementBlast.Tier.BOLT));
        int rgb = c.spec().element().edge;
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2 + 0.4;
            Vec3 base = t.position().add(Math.cos(a) * 0.7, 0, Math.sin(a) * 0.7);
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_SPIKE, base.x, base.y, base.z,
                    t.getX(), t.getY() + 0.7, t.getZ(), 0.1F, rgb, hold, 0));
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MANGROVE_ROOTS.defaultBlockState()),
                t.getX(), t.getY() + 0.3, t.getZ(), 12, 0.4, 0.2, 0.4, 0.1);
        // TODO(sound): our own vine snap.
        sound(p, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, 1.0F, 0.6F);
        return true;
    }

    /** Spore Burst: a puff of spores that poisons everything in an area. */
    private static boolean sporeBurst(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        Vec3 at = aimPoint(p, d(params, "range", 12.0));
        double r = c.area(d(params, "radius", 3.0));
        double dmg = c.damage(d(params, "damage", 3.0));
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r),
                e -> MagicDamage.canHit(p, e) && e.distanceToSqr(at) <= r * r)) {
            MagicDamage.hit(p, e, dmg, 1.0, c.spec().element(), null, HitJuice.Weight.LIGHT);
        }
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_RING, at.x, at.y, at.z, 0, 0, 0,
                (float) r, c.spec().element().edge, 14, 30));
        level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, at.x, at.y + 0.5, at.z, 40, r * 0.5, 0.6, r * 0.5, 0.01);
        level.sendParticles(Fx.mote(c.spec().element().edge, 1.0F), at.x, at.y + 0.5, at.z, 16, r * 0.5, 0.5, r * 0.5, 0.02);
        DreadSounds.spell(level, at.x, at.y, at.z, SoundEvents.MOSS_BREAK, 1.0F, 0.5F);
        ElementBlast.crater(c, "sporeBurst", at, ElementBlast.radius(c, ElementBlast.Tier.MID));
        return true;
    }

    /** Bloomfield: glowing flowers spread around you; allies in the field regenerate slowly. */
    private static boolean bloomfield(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        Vec3 center = p.position();
        double r = c.area(d(params, "radius", 4.0)) + 0.5;
        int seconds = i(params, "seconds", 10);
        int rgb = c.spec().element().edge;
        for (int s = 0; s < seconds; s++) {
            MagicScheduler.later(s * 20, () -> {
                if (p.serverLevel() != level) return;
                level.sendParticles(Fx.firefly(rgb, 1.0F), center.x, center.y + 0.3, center.z, 10, r * 0.5, 0.2, r * 0.5, 0.0);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, center.x, center.y + 0.2, center.z, 6, r * 0.5, 0.1, r * 0.5, 0.0);
                for (Player ally : level.getEntitiesOfClass(Player.class, new AABB(center, center).inflate(r, 2, r),
                        a -> a.distanceToSqr(center) <= r * r && (a == p || a.isAlliedTo(p) || !p.canHarmPlayer(a)))) {
                    ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 30, 0, false, true));
                }
            });
        }
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_RING, center.x, center.y, center.z, 0, 0, 0,
                (float) r, rgb, 20, 20));
        // TODO(corruption): un-corrupt soil in the field once CorruptionService exposes a cleanse.
        sound(p, SoundEvents.AZALEA_LEAVES_PLACE, 1.0F, 1.2F);
        return true;
    }

    /** Rootwall: roots burst up as a wall that blocks physical attacks; they wither back after a few seconds. */
    private static boolean rootwall(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 side = new Vec3(-flat.z, 0, flat.x);
        Vec3 mid = p.position().add(flat.scale(d(params, "distance", 3.0)));
        int half = (int) Math.round(c.area(d(params, "half_width", 2.0)));
        int height = i(params, "height", 3);
        int life = i(params, "life_ticks", 160);
        BlockState root = Blocks.MANGROVE_ROOTS.defaultBlockState();
        List<BlockPos> placed = new ArrayList<>();
        for (int w = -half; w <= half; w++) {
            Vec3 col = mid.add(side.scale(w));
            Vec3 ground = SchoolSpells.groundAt(level, col);
            if (ground == null) continue;
            BlockPos base = BlockPos.containing(ground);
            for (int h = 0; h < height; h++) {
                BlockPos pos = base.above(h);
                // Only fills air, never inside protected zones, and never on a creature.
                if (!level.getBlockState(pos).isAir()) break;
                if (com.projectzero.gates.SealedZoneService.isProtected(level, pos, 0)) break;
                if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty()) break;
                level.setBlockAndUpdate(pos, root);
                placed.add(pos.immutable());
            }
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()),
                    ground.x, ground.y + 0.2, ground.z, 6, 0.3, 0.1, 0.3, 0.1);
        }
        if (placed.isEmpty()) return false;
        MagicScheduler.later(life, () -> {
            for (BlockPos pos : placed) {
                if (level.getBlockState(pos).is(Blocks.MANGROVE_ROOTS)) level.removeBlock(pos, false);
            }
            level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 0.8F, 0.7F);
        });
        DreadSounds.spell(level, mid.x, mid.y, mid.z, SoundEvents.ROOTS_PLACE, 1.2F, 0.6F);
        return true;
    }

    // ================= Geomancy (§6i, deals Blunt) =================

    /** Solid ground within 4 blocks below the player; Stone Bullet tears its rock from it. */
    private static @Nullable BlockState groundBelow(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        for (int dy = 1; dy <= 4; dy++) {
            BlockPos pos = p.blockPosition().below(dy);
            BlockState st = level.getBlockState(pos);
            if (!st.getCollisionShape(level, pos).isEmpty()) return st;
        }
        return null;
    }

    /** Stone Bullet: a fist-sized rock torn from the ground and thrown. */
    private static boolean stoneBullet(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        BlockState ground = groundBelow(p);
        if (ground == null) {
            p.displayClientMessage(Component.translatable("magic.projectzero.no_ground").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        Vec3 origin = c.castOrigin();
        Vec3 dir = MagicSpells.aimAssist(p, origin, p.getLookAngle());
        MagicSpells.shoot(level, p, origin, dir, d(params, "speed", 1.8), (float) (0.22 * c.scale()),
                c.damage(d(params, "damage", 6.0)), (float) d(params, "poise", 6.0), i(params, "life_ticks", 30),
                c.spec().element(), SpellProjectileEntity.KIND_SHARD).terrain("stoneBullet", ElementBlast.radius(c, ElementBlast.Tier.BOLT));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), p.getX(), p.getY() + 0.1, p.getZ(),
                10, 0.3, 0.05, 0.3, 0.1);
        // TODO(claude-art): a real rock model for the bullet; it uses the shard glow for now.
        sound(p, SoundEvents.STONE_BREAK, 1.0F, 0.8F);
        return true;
    }

    /** Stone Cannon (charged, 4 tiers): a drill-shaped boulder spins up and fires, piercing mobs. */
    private static boolean stoneCannon(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        BlockState ground = groundBelow(p);
        if (ground == null) {
            p.displayClientMessage(Component.translatable("magic.projectzero.no_ground").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        int idx = Math.max(0, c.tier() - 1);
        double dmg = c.damage(MagicSpells.pick(params, "damage", idx, new double[]{8, 12, 17, 24}));
        int pierce = (int) MagicSpells.pick(params, "pierce", idx, new double[]{1, 2, 3, 5});
        double poise = MagicSpells.pick(params, "poise", idx, new double[]{8, 12, 16, 24});
        float size = (float) ((0.3 + 0.08 * c.tier()) * c.scale());
        Vec3 origin = c.castOrigin();
        Vec3 dir = MagicSpells.aimAssist(p, origin, p.getLookAngle());
        boolean meteor = c.tier() >= 2 || c.fullCast();
        SpellProjectileEntity rock = SpellProjectileEntity.create(level, p, c.spec().element(), meteor ? size * 2.2F : size, (float) dmg,
                (float) poise, pierce, i(params, "life_ticks", 40)).kind(meteor ? SpellProjectileEntity.KIND_ROCK : SpellProjectileEntity.KIND_LANCE);
        if (meteor) {
            // The charged boulder lands as a meteor strike (God Wand's 6.5-18.5 crater, scaled up per our tiers).
            double crater = net.minecraft.util.Mth.lerp(ElementBlast.charge(c), MagicRules.CANNON_METEOR_MIN, MagicRules.CANNON_METEOR_MAX)
                    * MagicRules.CANNON_METEOR_TIER_SCALE * MagicRules.terrainLevelFactor(c.level()) * (c.wand() ? MagicRules.WAND_SPELL_SCALE : 1.0);
            int groundId = net.minecraft.world.level.block.Block.getId(ground);
            rock.model(groundId).onImpact(e -> GodWandStrikes.meteor(p, e.position(), crater, c.spec().element(), dmg * 1.5, groundId));
        } else {
            rock.burst((float) (c.fullCast() ? c.area(1.5) : 0)).terrain("stoneCannon", ElementBlast.charged(c));
        }
        rock.setPos(origin);
        rock.setDeltaMovement(dir.normalize().scale(1.4 + 0.15 * c.tier()));
        level.addFreshEntity(rock);
        // Chunks of the ground lift to form it.
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), p.getX(), p.getY() + 0.2, p.getZ(),
                14 + 4 * c.tier(), 0.6, 0.2, 0.6, 0.15);
        if (c.fullCast() && !c.wand()) {
            p.push(-dir.x * 0.3, 0.02, -dir.z * 0.3);
            p.hurtMarked = true;
        }
        sound(p, SoundEvents.DRIPSTONE_BLOCK_BREAK, 1.2F, 0.6F);
        sound(p, SoundEvents.GENERIC_EXPLODE.value(), 0.4F, 1.4F);
        return true;
    }

    // ================= Spatial (§6j) =================

    private record Anchor(ResourceKey<Level> dim, Vec3 pos, long until) {}

    private static final Map<UUID, Anchor> ANCHORS = new ConcurrentHashMap<>();

    /** Recall Anchor: the first cast marks the spot; casting again within 10 s returns you to it. */
    private static boolean recallAnchor(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        Anchor a = ANCHORS.get(p.getUUID());
        int rgb = c.spec().element().edge;
        if (a != null && a.until >= now && a.dim == level.dimension()) {
            ANCHORS.remove(p.getUUID());
            Vec3 from = p.position();
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BLINK, from.x, from.y + 1, from.z,
                    a.pos.x, a.pos.y + 1, a.pos.z, 0.3F, rgb, 8, 0));
            ModNetwork.sendToPlayer(p, new SpellFxPacket(SpellFxPacket.KIND_SIGIL, a.pos.x, a.pos.y, a.pos.z, 0, 0, 0,
                    1.0F, rgb, 0, 0));
            p.teleportTo(a.pos.x, a.pos.y, a.pos.z);
            p.resetFallDistance();
            CastService.grantIframes(p, MagicRules.BLINK_IFRAME_TICKS);
            level.sendParticles(Fx.rune(rgb, 1.0F), a.pos.x, a.pos.y + 1, a.pos.z, 16, 0.4, 0.6, 0.4, 0.05);
            sound(p, SoundEvents.ENDERMAN_TELEPORT, 0.7F, 1.5F);
            return true;
        }
        int ticks = i(c.skill().params(), "anchor_ticks", 200);
        Vec3 here = p.position();
        ANCHORS.put(p.getUUID(), new Anchor(level.dimension(), here, now + ticks));
        ModNetwork.sendToPlayer(p, new SpellFxPacket(SpellFxPacket.KIND_SIGIL, here.x, here.y, here.z, 0, 0, 0,
                1.0F, rgb, ticks, 0));
        p.displayClientMessage(Component.translatable("magic.projectzero.anchor_set").withStyle(ChatFormatting.AQUA), true);
        sound(p, SoundEvents.AMETHYST_BLOCK_PLACE, 1.0F, 1.2F);
        return true;
    }

    /** Displace: swap places with a target (not bosses). */
    private static boolean displace(CastContext c) {
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        LivingEntity t = WardingSpells.aimed(p, d(c.skill().params(), "range", 16.0));
        if (t == null || BossAffinity.isBoss(t)) {
            noTarget(p);
            return false;
        }
        Vec3 mine = p.position(), theirs = t.position();
        int rgb = c.spec().element().edge;
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_BLINK, mine.x, mine.y + 1, mine.z,
                theirs.x, theirs.y + 1, theirs.z, 0.25F, rgb, 8, 0));
        t.teleportTo(mine.x, mine.y, mine.z);
        p.teleportTo(theirs.x, theirs.y, theirs.z);
        p.resetFallDistance();
        if (t instanceof Mob mob) mob.getNavigation().stop();
        CastService.grantIframes(p, MagicRules.BLINK_IFRAME_TICKS);
        level.sendParticles(Fx.rune(rgb, 1.0F), mine.x, mine.y + 1, mine.z, 10, 0.3, 0.5, 0.3, 0.05);
        level.sendParticles(Fx.rune(rgb, 1.0F), theirs.x, theirs.y + 1, theirs.z, 10, 0.3, 0.5, 0.3, 0.05);
        sound(p, SoundEvents.ENDERMAN_TELEPORT, 0.6F, 1.8F);
        return true;
    }

    // ================= Conjuration (§6k) =================

    /** Spectral Blade: a translucent blade appears above the aim and slams down with your gesture. */
    private static boolean spectralBlade(CastContext c) {
        JsonObject params = c.skill().params();
        ServerPlayer p = c.player();
        ServerLevel level = p.serverLevel();
        LivingEntity t = WardingSpells.aimed(p, d(params, "range", 16.0));
        Vec3 at = t != null ? t.position() : aimPoint(p, d(params, "range", 16.0));
        Vec3 ground = SchoolSpells.groundAt(level, at);
        Vec3 hit = ground != null ? ground : at;
        double r = c.area(d(params, "radius", 1.6));
        double dmg = c.damage(d(params, "damage", 8.0));
        int rgb = c.spec().element().edge;
        int delay = i(params, "delay_ticks", 6);
        ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_SPIKE, hit.x, hit.y + 3.2, hit.z,
                hit.x, hit.y + 0.2, hit.z, (float) (0.28 * c.scale()), rgb, delay + 8, 0));
        Set<Integer> struck = new HashSet<>();
        MagicScheduler.later(delay, () -> {
            if (p.serverLevel() != level) return;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(hit, hit).inflate(r, 2, r),
                    e -> MagicDamage.canHit(p, e) && e.distanceToSqr(hit.x, e.getY(), hit.z) <= r * r)) {
                if (struck.add(e.getId())) MagicDamage.hit(p, e, dmg, 10.0, c.spec().element(), null, HitJuice.Weight.HEAVY);
            }
            ModNetwork.sendToTrackingAndSelf(p, new SpellFxPacket(SpellFxPacket.KIND_RING, hit.x, hit.y, hit.z, 0, 0, 0,
                    (float) (r + 0.6), rgb, 10, 20));
            level.sendParticles(Fx.shard(rgb, 1.0F), hit.x, hit.y + 0.3, hit.z, 12, r * 0.4, 0.2, r * 0.4, 0.15);
            DreadSounds.spell(level, hit.x, hit.y, hit.z, SoundEvents.ANVIL_LAND, 0.6F, 1.6F);
            ElementBlast.crater(c, "spectralBlade", hit, ElementBlast.radius(c, ElementBlast.Tier.MID));
        });
        sound(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.8F, 1.3F);
        return true;
    }

    // ---- cleanup ----

    public static void clear(ServerPlayer p) {
        GAZE.remove(p.getUUID());
        SIPHON.remove(p.getUUID());
        ANCHORS.remove(p.getUUID());
    }

    public static void clearAll() {
        BRANDS.clear();
        GAZE.clear();
        SIPHON.clear();
        ANCHORS.clear();
    }

    /** Curse Brand's +10% from its caster, for every damage type (hooked from {@code LivingHurtEvent}). */
    public static float brandMult(LivingEntity target, @Nullable net.minecraft.world.entity.Entity attacker) {
        return attacker instanceof LivingEntity le && brandedBy(target, le) ? (float) MagicRules.BRAND_DAMAGE_TAKEN : 1F;
    }
}
