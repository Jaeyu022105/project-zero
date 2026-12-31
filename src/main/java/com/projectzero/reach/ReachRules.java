package com.projectzero.reach;

import com.projectzero.ProjectZero;
import com.projectzero.den.mob.DenBossEntity;
import com.projectzero.reach.mob.FloorKeeperEntity;
import com.projectzero.reach.mob.VeilkeeperEntity;
import com.projectzero.reach.world.ReachMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * What each realm does to people (§16h). Above it judges: a blow from behind comes back out of a mirror, and whoever runs from
 * a fight is held by the ankle. Below it wears down: nothing heals by itself, the heat climbs until it burns, and some of what
 * lives there cannot see but hears very well. Below everything there is nothing, and nobody stays down there.
 */
public final class ReachRules {
    private ReachRules() {}

    /** Monsters whose backs are guarded and who hold those that flee. */
    public static final TagKey<EntityType<?>> JUDGES = TagKey.create(Registries.ENTITY_TYPE, ProjectZero.id("judges"));

    /** Share of a blow from behind that comes back, and the most of a player's health it can take. */
    private static final float MIRROR = 0.5F, MIRROR_CAP = 0.22F;
    private static final int MIRROR_DELAY = 14, FLEE_AFTER = 50;
    /** Heat runs from 0 to this; past two thirds it slows, at the top it burns. About three minutes in the open. */
    public static final int HEAT_FULL = 3600;

    private record Cut(Mob from, ServerPlayer at, Vec3 where, float damage, long when) {}
    private static final List<Cut> CUTS = new ArrayList<>();
    private static final Map<UUID, Integer> HEAT = new HashMap<>(), FLEEING = new HashMap<>();
    private static final Map<UUID, Vec3> SAFE = new HashMap<>();

    static void clear() {
        CUTS.clear();
        HEAT.clear();
        FLEEING.clear();
        SAFE.clear();
    }

    static void forget(Player p) {
        HEAT.remove(p.getUUID());
        FLEEING.remove(p.getUUID());
        SAFE.remove(p.getUUID());
    }

    public static boolean isUnder(Player p) {
        return p.level().dimension().equals(Realm.UNDER.level) || p.level().dimension().equals(Realm.FLOORS) && ReachMap.cell(p.getX(), p.getZ()) >= 4;
    }

    // ------------------------------------------------------------------ judgment

    /** A player has hurt a monster. */
    static void onHurt(ServerPlayer p, Mob m, float amount) {
        if (!m.getType().is(JUDGES) || p.isCreative()) return;
        Vec3 to = p.position().subtract(m.position()).multiply(1, 0, 1);
        if (to.lengthSqr() < 0.01) return;
        double facing = Vec3.directionFromRotation(0, m.yBodyRot).dot(to.normalize());
        if (facing > -0.45) return;
        for (Cut c : CUTS) if (c.at == p) return;
        CUTS.add(new Cut(m, p, p.position(), Math.min(amount * MIRROR, p.getMaxHealth() * MIRROR_CAP), p.level().getGameTime() + MIRROR_DELAY));
        ServerLevel l = p.serverLevel();
        l.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 1.4F, 1.8F);
        l.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.2, p.getZ(), 16, 0.7, 0.7, 0.7, 0.005);
        if (!ReachProgress.flag(p, "told_mirror")) {
            ReachProgress.flag(p, "told_mirror", true);
            p.displayClientMessage(Component.translatable("message.projectzero.reach.mirror").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC), true);
        }
    }

    static void tick(net.minecraft.server.MinecraftServer server) {
        for (var it = CUTS.iterator(); it.hasNext(); ) {
            Cut c = it.next();
            if (c.at.isRemoved() || !c.from.isAlive() || c.at.level() != c.from.level()) { it.remove(); continue; }
            if (c.at.level().getGameTime() < c.when) continue;
            it.remove();
            ServerLevel l = c.at.serverLevel();
            l.sendParticles(ParticleTypes.SWEEP_ATTACK, c.where.x, c.where.y + 1, c.where.z, 3, 0.6, 0.3, 0.6, 0);
            l.playSound(null, BlockPos.containing(c.where), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.2F, 0.7F);
            // It falls where the blow was struck, so stepping away in time is enough.
            if (c.at.position().distanceTo(c.where) < 2.2) c.at.hurt(l.damageSources().mobAttack(c.from), c.damage);
        }
    }

    // ------------------------------------------------------------------ people in the realms

    static void tickPlayer(ServerPlayer p) {
        Realm land = Realm.of(p.level());
        if (!Realm.anywhere(p.level())) {
            if (HEAT.containsKey(p.getUUID())) forget(p);
            return;
        }
        ReachTravel.tickFall(p);
        if (p.isSpectator() || p.isCreative()) return;
        edge(p, land);
        if (p.level() instanceof ServerLevel && Realm.anywhere(p.level())) {
            if (isUnder(p)) heat(p, land);
            else flee(p);
        }
    }

    /** The ways out of the lands, and the nothing under all of them. */
    private static void edge(ServerPlayer p, @Nullable Realm land) {
        if (p.onGround() && p.tickCount % 10 == 0 && !p.getPersistentData().getBoolean(ReachTravel.FALLING)) SAFE.put(p.getUUID(), p.position());
        if (land != null) {
            ReachMap.Site home = ReachMap.home(land);
            double hx = p.getX() - home.x(), hz = p.getZ() - home.z();
            if (land == Realm.UNDER && Math.hypot(hx, hz) < 14 && p.getY() > home.y() + 116) { ReachTravel.goHome(p, land); return; }
            if (land == Realm.UPPER && p.getY() < 40 && Math.hypot(hx - 22, hz - 34) < 40) { ReachTravel.goHome(p, land); return; }
        }
        int cell = land == null ? ReachMap.cell(p.getX(), p.getZ()) : 0;
        double bottom = land == Realm.UPPER ? 24 : land == Realm.UNDER ? -8 : cell < 0 ? 1000 : ReachMap.floorY(cell < 4 ? Realm.UPPER : Realm.UNDER, cell & 3) - 46;
        if (p.getY() > bottom) return;
        Vec3 back = SAFE.get(p.getUUID());
        if (land == null && cell < 0) { ReachTowers.toFoot(p, p.getX() < ReachMap.FLOOR_CELL * 4 ? Realm.UPPER : Realm.UNDER); return; }
        if (back == null) {
            BlockPos at = land == null ? ReachMap.entry(cell < 4 ? Realm.UPPER : Realm.UNDER, cell & 3, false) : new BlockPos(ReachMap.arrival(land).x(), ReachMap.arrival(land).y() + 2, ReachMap.arrival(land).z());
            back = at.getBottomCenter();
        }
        p.resetFallDistance();
        p.setDeltaMovement(Vec3.ZERO);
        p.teleportTo(p.serverLevel(), back.x, back.y + 0.1, back.z, p.getYRot(), 0);
        p.hurt(p.damageSources().magic(), p.getMaxHealth() * 0.2F);
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
        p.displayClientMessage(Component.translatable("message.projectzero.reach.caught"), true);
    }

    /** Whoever sprints away from a judge that has its eye on them is caught by the leg. */
    private static void flee(ServerPlayer p) {
        if (p.tickCount % 5 != 0) return;
        Mob judge = p.level().getEntitiesOfClass(Mob.class, new AABB(p.blockPosition()).inflate(26, 14, 26), m -> m.isAlive() && m.getTarget() == p && m.getType().is(JUDGES))
                .stream().min(java.util.Comparator.comparingDouble(m -> m.distanceToSqr(p))).orElse(null);
        int n = 0;
        if (judge != null && p.isSprinting() && p.distanceTo(judge) > 7 && p.getLookAngle().dot(judge.position().subtract(p.position()).normalize()) < -0.35) n = FLEEING.getOrDefault(p.getUUID(), 0) + 5;
        FLEEING.put(p.getUUID(), n);
        if (n < FLEE_AFTER) return;
        FLEEING.put(p.getUUID(), -60);
        Vec3 from = judge.position().add(0, judge.getBbHeight() * 0.5, 0), d = p.position().add(0, 0.5, 0).subtract(from);
        trail(p.serverLevel(), from, d.normalize(), d.length(), ParticleTypes.ENCHANTED_HIT);
        drag(judge, p, judge instanceof VeilkeeperEntity ? 2.8 : 1.4);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
        if (!ReachProgress.flag(p, "told_flee")) {
            ReachProgress.flag(p, "told_flee", true);
            p.displayClientMessage(Component.translatable("message.projectzero.reach.flee").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC), true);
        }
    }

    // ------------------------------------------------------------------ attrition

    public static int heatOf(Player p) { return HEAT.getOrDefault(p.getUUID(), 0); }

    static void cool(ServerPlayer p) {
        HEAT.put(p.getUUID(), 0);
        p.displayClientMessage(Component.translatable("message.projectzero.reach.cooled"), true);
    }

    private static void heat(ServerPlayer p, @Nullable Realm land) {
        if (p.tickCount % 20 != 0) return;
        int h = heatOf(p);
        boolean town = land == Realm.UNDER && Math.hypot(p.getX() - ReachMap.town(land).x(), p.getZ() - ReachMap.town(land).z()) < 92;
        boolean lit = p.serverLevel().getBrightness(net.minecraft.world.level.LightLayer.BLOCK, p.blockPosition()) > 11;
        boolean cold = land == null && ReachMap.cell(p.getX(), p.getZ()) == 6;                  // the black water is cold
        if (town || p.isInWaterOrRain() || cold) h = Math.max(0, h - 120);
        else if (ReachPacts.of(p) != Realm.UNDER && !p.hasEffect(MobEffects.FIRE_RESISTANCE)) h = Math.min(HEAT_FULL, h + (lit ? 34 : 20));
        HEAT.put(p.getUUID(), h);
        int bars = h * 10 / HEAT_FULL;
        if (h > HEAT_FULL / 3 && p.tickCount % 60 == 0) p.displayClientMessage(Component.translatable("message.projectzero.reach.heat", "▮".repeat(bars) + "▯".repeat(10 - bars))
                .withStyle(bars >= 7 ? ChatFormatting.RED : ChatFormatting.GOLD), true);
        if (h > HEAT_FULL * 2 / 3) p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, true, false));
        if (h >= HEAT_FULL && p.tickCount % 40 == 0) p.hurt(p.damageSources().hotFloor(), p.getMaxHealth() * 0.05F);
    }

    /** Whether something that hunts by ear knows about this person at this distance. */
    public static boolean heard(Player p, double distance) {
        if (distance < 2.5) return true;
        double loud = p.isSprinting() || p.swinging ? 26 : p.getKnownMovement().horizontalDistance() > 0.02 ? p.isCrouching() ? 3 : 13 : 2.5;
        return distance < loud;
    }

    // ------------------------------------------------------------------ helps for the monsters

    public static void trail(ServerLevel l, Vec3 from, Vec3 dir, double reach, ParticleOptions look) {
        for (double d = 0.5; d < reach; d += 0.4) {
            Vec3 at = from.add(dir.scale(d));
            if (l.getBlockState(BlockPos.containing(at)).isSolid()) return;
            l.sendParticles(look, at.x, at.y, at.z, 1, 0.03, 0.03, 0.03, 0);
        }
    }

    /** A line thrown straight ahead: everyone it touches is hurt and pulled in. */
    public static void hook(Mob by, Vec3 from, Vec3 dir, double reach, double half, float damage, double strength) {
        for (LivingEntity e : by.level().getEntitiesOfClass(LivingEntity.class, by.getBoundingBox().inflate(reach), e -> e.isAlive() && e != by && (e instanceof Player p ? !p.isCreative() && !p.isSpectator() : e == by.getTarget()) && !DenBossEntity.sameSide(by, e))) {
            Vec3 to = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(from);
            double along = to.dot(dir);
            if (along < 0.5 || along > reach || to.subtract(dir.scale(along)).length() > half + e.getBbWidth() * 0.5 || !by.hasLineOfSight(e)) continue;
            if (e.hurt(by.damageSources().mobAttack(by), damage)) drag(by, e, strength);
        }
    }

    public static void drag(Mob to, LivingEntity e, double most) {
        Vec3 d = to.position().subtract(e.position()).multiply(1, 0, 1);
        double far = d.length() - to.getBbWidth() * 0.5 - 1.2;
        if (far <= 0.5) return;
        d = d.normalize().scale(Math.min(most, far * 0.19));
        e.setDeltaMovement(d.x, 0.32, d.z);
        e.hurtMarked = true;
        e.level().playSound(null, e.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.4F, 0.6F);
    }

    /** The ground jumps: everyone in the ring but the one who struck it is hurt and thrown up. */
    public static void burst(Mob by, Vec3 at, double r, float share, ParticleOptions look) {
        if (!(by.level() instanceof ServerLevel l)) return;
        com.projectzero.fx.GroundRipple.send(l, at, r + 1.5);
        l.sendParticles(look, at.x, at.y + 0.3, at.z, 24, r * 0.4, 0.2, r * 0.4, 0.05);
        float hit = (float) by.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * share;
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r, 2, r), e -> e instanceof Player p && !p.isCreative() && !p.isSpectator())) {
            if (e.hurt(by.damageSources().mobAttack(by), hit)) e.push(0, 0.35, 0);
        }
    }

    /** Light and thunder only. */
    public static Consumer<Vec3> bolt(ServerLevel l) {
        return at -> {
            LightningBolt b = EntityType.LIGHTNING_BOLT.create(l);
            if (b == null) return;
            b.moveTo(at);
            b.setVisualOnly(true);
            l.addFreshEntity(b);
        };
    }

    static boolean isKeeper(LivingEntity e) { return e instanceof FloorKeeperEntity || e instanceof VeilkeeperEntity; }
}
