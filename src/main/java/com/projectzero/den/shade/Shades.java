package com.projectzero.den.shade;

import com.projectzero.combat.enemy.EnemyAttackMob;
import com.projectzero.den.mob.DenBossEntity;
import com.projectzero.gates.MobScaling;
import com.projectzero.lairs.LairLord;
import com.projectzero.mobs.drake.AbstractWyrmEntity;
import com.projectzero.mobs.elder.AncientDragonEntity;
import com.projectzero.mobs.elder.AncientDragonRules;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.ShadeLookPacket;
import com.projectzero.skills.SkillEffects;
import com.projectzero.skills.SkillFx;
import com.projectzero.wave.base.WaveSwimmer;
import com.projectzero.towers.boss.FloorBossBehavior;
import com.projectzero.ProjectZero;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What every raised monster shares, whatever its class. Den bosses know themselves that they are shades
 * ({@link DenBossEntity#isShade}); every other monster carries a bond that is kept here and never saved, because a shade
 * goes back into its Monarch's shadow instead of staying in the world.
 */
public final class Shades {
    private Shades() {}

    /** Bosses outside the dens that leave a body for the Umbral Monarch. */
    public static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, ProjectZero.id("shade_bosses"));
    /** Monsters that never answer: rooted plants, story enemies and bosses with a stage of their own. Sea life and
     * the wild wyverns and drakes are left out as well; only the four ancient dragons answer (§22k). */
    public static final TagKey<EntityType<?>> NEVER = TagKey.create(Registries.ENTITY_TYPE, ProjectZero.id("cannot_be_raised"));

    private static final class Bond {
        final UUID owner, id;
        int grade, goingBack = -1;

        Bond(UUID owner, UUID id) {
            this.owner = owner;
            this.id = id;
        }
    }

    /** Server side, by the monster's own id. */
    private static final Map<UUID, Bond> BONDS = new HashMap<>();
    /** Client side, by entity id: the grade plus one. */
    private static final Map<Integer, Integer> SEEN = new ConcurrentHashMap<>();

    // ---------------------------------------------------------------- who is one

    public static boolean is(@Nullable Entity e) {
        if (e instanceof DenBossEntity b) return b.isShade();
        if (!(e instanceof Mob)) return false;
        return e.level().isClientSide ? SEEN.containsKey(e.getId()) : BONDS.containsKey(e.getUUID());
    }

    public static @Nullable UUID entryId(Entity e) {
        if (e instanceof DenBossEntity b) return b.isShade() ? b.shadeId() : null;
        Bond b = BONDS.get(e.getUUID());
        return b == null ? null : b.id;
    }

    public static @Nullable ServerPlayer owner(Entity e) {
        UUID who = e instanceof DenBossEntity b ? b.getOwnerUUID() : BONDS.containsKey(e.getUUID()) ? BONDS.get(e.getUUID()).owner : null;
        return who == null || e.getServer() == null ? null : e.getServer().getPlayerList().getPlayer(who);
    }

    /** True when {@code mob} leaves a body that can be called. */
    public static boolean leavesBody(LivingEntity mob) {
        if (!(mob instanceof Mob) || !(mob instanceof Enemy) || is(mob) || mob.getPersistentData().getBoolean(SkillEffects.SUMMON_TAG)) return false;
        return canBeRaised(mob);
    }

    public static boolean canBeRaised(LivingEntity mob) {
        if (isBoss(mob.getType(), mob)) return true;
        return mob instanceof EnemyAttackMob && !(mob instanceof LairLord) && !(mob instanceof FloorBossBehavior)
                && !(mob instanceof OwnableEntity) && !(mob instanceof WaveSwimmer) && !(mob instanceof AbstractWyrmEntity) && !mob.getType().is(NEVER);
    }

    public static boolean isBoss(EntityType<?> type, Entity sample) { return sample instanceof DenBossEntity || type.is(BOSSES); }

    /** True for two creatures that do not hurt each other. */
    public static boolean sameSide(LivingEntity a, Entity b) {
        if (a == b) return true;
        if (b instanceof PartEntity<?> p) return sameSide(a, p.getParent());
        boolean raised = is(a);
        if (raised || is(b)) {
            Entity other = raised ? b : a;
            if (is(other)) return true;
            return !(other instanceof Enemy) && !(raised && ((Mob) a).getTarget() == b);
        }
        return b instanceof Enemy && (!(a instanceof Mob m) || m.getTarget() != b);
    }

    // ---------------------------------------------------------------- making and unmaking

    /** Turns a freshly made monster into the shade of one. Call before it joins the world. */
    static void raise(Mob mob, ServerPlayer owner, UUID id, ShadeRules.Grade grade, Component name, boolean boss, double health, double attack, float whole) {
        if (mob instanceof DenBossEntity b) {
            b.becomeShade(owner, id, grade, name, health, attack, whole);
            return;
        }
        BONDS.put(mob.getUUID(), new Bond(owner.getUUID(), id));
        mob.targetSelector.removeAllGoals(g -> true);
        mob.getPersistentData().putBoolean(SkillEffects.SUMMON_TAG, true);          // no XP, no loot, no milestones
        mob.getPersistentData().putLong(SkillEffects.SUMMON_EXPIRE_TAG, Long.MAX_VALUE);
        mob.setPersistenceRequired();
        if (mob instanceof AncientDragonEntity d) d.becomeRaised(owner);
        setGrade(mob, grade, name, boss, health, attack);
        mob.setHealth(Math.max(1F, mob.getMaxHealth() * whole));
    }

    static void setGrade(Mob mob, ShadeRules.Grade grade, Component name, boolean boss, double health, double attack) {
        if (mob instanceof DenBossEntity b) {
            b.setGrade(grade, name, health, attack);
            return;
        }
        Bond bond = BONDS.get(mob.getUUID());
        if (bond == null) return;
        bond.grade = grade.ordinal();
        float share = mob.getHealth() / mob.getMaxHealth();
        base(mob, Attributes.MAX_HEALTH, health);
        base(mob, Attributes.ATTACK_DAMAGE, attack);
        base(mob, Attributes.SCALE, mob instanceof AncientDragonEntity ? AncientDragonRules.raisedSize(grade) : boss ? grade.size : ShadeRules.SOLDIER_SIZE);
        mob.setHealth(mob.getMaxHealth() * share);
        mob.setCustomName(name);
        mob.setCustomNameVisible(boss);
        if (mob.isAddedToWorld()) ModNetwork.sendToTrackingEntity(mob, new ShadeLookPacket(mob.getId(), bond.grade + 1));
    }

    private static void base(Mob mob, Holder<Attribute> what, double value) {
        var a = mob.getAttribute(what);
        if (a != null) a.setBaseValue(value);
    }

    /** Sinks back into the shadow of its Monarch, slowly enough to be seen. */
    static void sendBack(Mob mob) {
        if (mob instanceof DenBossEntity b) {
            b.sendBack();
            return;
        }
        Bond bond = BONDS.get(mob.getUUID());
        if (bond == null || bond.goingBack >= 0) return;
        bond.goingBack = mob instanceof AncientDragonEntity ? AncientDragonRules.SINK_TICKS : 14;
        if (mob instanceof AncientDragonEntity d) d.sink();
        if (mob instanceof EnemyAttackMob m) m.attackController().cancelCurrentAttack();
        mob.getNavigation().stop();
    }

    static void goBackNow(Mob mob) {
        if (mob instanceof DenBossEntity b) {
            b.goBackNow();
            return;
        }
        Bond bond = BONDS.get(mob.getUUID());
        if (bond == null || mob.isRemoved() || !mob.isAlive()) return;
        ShadeService.onSentBack(owner(mob), bond.id, mob.getHealth() / mob.getMaxHealth());
        mob.discard();
        BONDS.remove(mob.getUUID());
    }

    static void forget(Entity e) { BONDS.remove(e.getUUID()); }

    static void clear() { BONDS.clear(); }

    // ---------------------------------------------------------------- the client's side

    static @Nullable ShadeLookPacket look(Entity e) {
        Bond b = BONDS.get(e.getUUID());
        return b == null ? null : new ShadeLookPacket(e.getId(), b.grade + 1);
    }

    public static void seen(int entity, int grade) { SEEN.put(entity, grade); }
    public static void unseen(int entity) { SEEN.remove(entity); }
    /** True for a raised monster whose look is not its own business: everything but the den bosses. */
    public static boolean wearsShadow(int entity) { return SEEN.containsKey(entity); }

    // ---------------------------------------------------------------- how it behaves

    /** Every tick of a bonded monster, server side. */
    static void tick(Mob mob, ServerLevel level) {
        Bond bond = BONDS.get(mob.getUUID());
        if (bond == null || !mob.isAlive()) return;
        if (mob.tickCount % 5 == 0) wisps(mob, level, 1);
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(bond.owner);
        if (bond.goingBack >= 0 || owner == null || !owner.isAlive() || owner.level() != level) {
            if (bond.goingBack % 3 == 0) wisps(mob, level, 6);
            if (bond.goingBack-- <= 0) {
                level.sendParticles(ParticleTypes.SQUID_INK, mob.getX(), mob.getY() + mob.getBbHeight() * 0.4, mob.getZ(), 14, 0.3, 0.4, 0.3, 0.04);
                goBackNow(mob);
            }
            return;
        }
        if (!(mob instanceof AncientDragonEntity d) || !d.isBusy()) think(mob, owner, level);
    }

    private static void wisps(Mob mob, ServerLevel level, int count) {
        level.sendParticles(mob.tickCount % 2 == 0 ? SkillFx.dust(0x4A2CC8, 1.1F) : ParticleTypes.SMOKE, mob.getX(), mob.getY() + mob.getBbHeight() * 0.35, mob.getZ(),
                count, mob.getBbWidth() * 0.35, mob.getBbHeight() * 0.3, mob.getBbWidth() * 0.35, 0.01);
    }

    /** Hunts what its Monarch hunts, otherwise stays at their heels. */
    public static void think(Mob mob, ServerPlayer owner, ServerLevel level) {
        if (mob.tickCount % 8 == 0) mob.setTarget(prey(mob, owner));
        double d = mob.distanceTo(owner);
        boolean fighting = mob instanceof EnemyAttackMob m && !m.attackController().isIdle();
        if (d > ShadeRules.FOLLOW_TELEPORT || mob.getTarget() == null && mob.tickCount % 40 == 0 && d > 14 && mob.getNavigation().isDone()) stepOutOfShadow(mob, level, owner);
        else if (mob.getTarget() == null && !fighting && mob.tickCount % 10 == 0) {
            if (d > ShadeRules.FOLLOW_START) mob.getNavigation().moveTo(owner, 1.2);
            else mob.getNavigation().stop();
        }
    }

    /** What the Monarch fights, then what fights the Monarch, then whatever is close and hostile to either of them. */
    private static @Nullable LivingEntity prey(Mob self, ServerPlayer owner) {
        LivingEntity hit = owner.getLastHurtMob();
        if (hit != null && owner.tickCount - owner.getLastHurtMobTimestamp() < 160 && fair(self, hit, owner)) return hit;
        LivingEntity by = owner.getLastHurtByMob();
        if (by != null && fair(self, by, owner)) return by;
        if (self.getTarget() != null && fair(self, self.getTarget(), owner)) return self.getTarget();
        LivingEntity best = null;
        for (Mob m : self.level().getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(ShadeRules.SEEK_RANGE, 8, ShadeRules.SEEK_RANGE), m -> m instanceof Enemy && fair(self, m, owner)
                && (m.getTarget() == owner || is(m.getTarget()) || m.getPersistentData().getBoolean(MobScaling.GATE_MONSTER_KEY)))) {
            if ((best == null || self.distanceToSqr(m) < self.distanceToSqr(best)) && self.hasLineOfSight(m)) best = m;
        }
        return best;
    }

    private static boolean fair(Mob self, LivingEntity e, ServerPlayer owner) {
        return e.isAlive() && !e.isRemoved() && e.level() == self.level() && !is(e) && e.distanceToSqr(owner) < 28 * 28
                && (e instanceof Enemy || e instanceof Mob m && m.getTarget() == owner) && !(e instanceof OwnableEntity o && o.getOwnerUUID() != null);
    }

    private static void stepOutOfShadow(Mob mob, ServerLevel level, ServerPlayer owner) {
        if (mob instanceof EnemyAttackMob m) m.attackController().cancelCurrentAttack();
        Vec3 at = owner.position();
        for (int i = 0; i < 12; i++) {
            Vec3 spot = floorNear(level, owner.position(), mob.getRandom().nextDouble() * Math.PI * 2, 2.5 + mob.getRandom().nextDouble() * 2.5);
            if (!level.noCollision(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(spot))) continue;
            at = spot;
            break;
        }
        level.sendParticles(ParticleTypes.SQUID_INK, mob.getX(), mob.getY() + 1, mob.getZ(), 12, 0.4, 0.6, 0.4, 0.05);
        mob.teleportTo(at.x, at.y, at.z);
        mob.getNavigation().stop();
        level.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y + 1, at.z, 12, 0.4, 0.6, 0.4, 0.05);
    }

    /** A place on the floor beside {@code from}: down to 4 blocks lower or 3 higher. */
    static Vec3 floorNear(ServerLevel level, Vec3 from, double angle, double distance) {
        double x = from.x + Math.cos(angle) * distance, z = from.z + Math.sin(angle) * distance;
        var p = net.minecraft.core.BlockPos.containing(x, from.y + 3, z).mutable();
        for (int i = 0; i < 7 && level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty(); i++) p.move(0, -1, 0);
        return new Vec3(x, p.getY(), z);
    }
}
