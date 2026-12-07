package com.projectzero.magic;

import com.projectzero.combat.ParryableProjectile;
import com.projectzero.fx.Fx;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SpellFxPacket;
import com.projectzero.registry.ModEntities;
import com.projectzero.skills.HitJuice;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A data-driven spell projectile. Straight flight, no gravity, white core and element rim drawn by
 * {@code SpellProjectileRenderer}; the server decides every hit. Kinds (§6, §9d):
 * BOLT (Mana Bolt, Bolt Stream), LANCE (Ember Lance: bursts in an area), BALL (Ball Lightning:
 * slow, zaps what is near its path, pops at the end), MOTE (Seeker Motes: homes on a target),
 * SHARD (Rime Shards: short-lived, small).
 */
public class SpellProjectileEntity extends Projectile implements ParryableProjectile {
    public static final int KIND_BOLT = 0, KIND_LANCE = 1, KIND_BALL = 2, KIND_MOTE = 3, KIND_SHARD = 4;
    /** A real block, drawn from {@link #model()} (a block state id): Terrakinesis rocks, Spiral Drill. */
    public static final int KIND_ROCK = 5;
    /** A conjured weapon, drawn from {@link #model()} (an index into the renderer's weapon list). */
    public static final int KIND_WEAPON = 6;
    /** Weapon models from here up draw as God Wand's golden blades (client option godWandArt; else a vanilla sword). */
    public static final int GOLD_BLADE_MODEL = 1000;
    /** Drawn as a God Wand shader sphere instead: + 0 blue (Pull), + 1 red (Push), + 2 purple (VoidFx variants). */
    public static final int VOID_ORB_MODEL = 1100;
    /** A slow dark orb (Pull). */
    public static final int KIND_ORB = 7;

    private static final EntityDataAccessor<Integer> ELEMENT =
            SynchedEntityData.defineId(SpellProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE =
            SynchedEntityData.defineId(SpellProjectileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(SpellProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MODEL =
            SynchedEntityData.defineId(SpellProjectileEntity.class, EntityDataSerializers.INT);

    /** Server only, not saved: what a spell does where this lands (crater, dome, vortex...). */
    private java.util.function.Consumer<SpellProjectileEntity> onImpact;
    /** Held in place by its spell (orbiting rocks): no movement, no hits, no ageing. */
    private boolean held;
    private boolean impacted;

    private float damage = 2.0F;
    private float poise = 1.0F;
    private int pierce;
    private int maxLife = 30;
    private int life;
    /** LANCE / BALL: area of the end burst (blocks). */
    private float burstRadius;
    /** Upgrade tier of the spell that made it (rider on hit); a tier IV+ bolt splits off a twin once. */
    private int upgradeTier;
    private boolean twinPending;
    /** BALL: zaps hostiles this close every few ticks, for this damage. */
    private float zapRadius;
    private float zapDamage;
    /** MOTE: the entity it homes on (-1 = none). */
    private int homingId = -1;
    private final Set<Integer> struck = new HashSet<>();
    /** Element crater where it lands (owner 2026-12-07, every spell carves): its gamerule name and radius. */
    private String terrainSpell;
    private float terrainRadius;
    private boolean terrainDone;

    /** Set by {@link #reflect} so the hit that triggered it does not also consume the bolt. */
    private boolean reflected;

    public SpellProjectileEntity(EntityType<? extends SpellProjectileEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static SpellProjectileEntity create(Level level, Entity owner, MagicElement element, float size,
                                               float damage, float poise, int pierce, int maxLife) {
        SpellProjectileEntity p = new SpellProjectileEntity(ModEntities.SPELL_PROJECTILE.get(), level);
        p.setOwner(owner);
        p.entityData.set(ELEMENT, element.ordinal());
        p.entityData.set(SIZE, size);
        p.damage = damage;
        p.poise = poise;
        p.pierce = pierce;
        p.maxLife = maxLife;
        p.upgradeTier = MagicDamage.castTier();
        p.twinPending = owner instanceof ServerPlayer && p.upgradeTier >= MagicRules.TIER_WIDE;
        return p;
    }

    public int upgradeTier() {
        return upgradeTier;
    }

    /** Tier IV+: on its first tick the projectile splits off a weaker twin a few degrees aside (§10f). */
    private void splitTwin() {
        twinPending = false;
        if (kind() == KIND_MOTE || kind() >= KIND_ROCK) return; // motes come in swarms; rocks, weapons and orbs are one of a kind
        SpellProjectileEntity twin = new SpellProjectileEntity(ModEntities.SPELL_PROJECTILE.get(), level());
        twin.setOwner(getOwner());
        twin.entityData.set(ELEMENT, entityData.get(ELEMENT));
        twin.entityData.set(SIZE, entityData.get(SIZE) * 0.8F);
        twin.entityData.set(KIND, entityData.get(KIND));
        twin.damage = damage * MagicRules.TIER_TWIN_DAMAGE;
        twin.poise = poise * MagicRules.TIER_TWIN_DAMAGE;
        twin.pierce = pierce;
        twin.maxLife = maxLife;
        twin.burstRadius = burstRadius * 0.7F;
        twin.terrainSpell = terrainSpell;
        twin.terrainRadius = terrainRadius * 0.7F;
        twin.zapRadius = zapRadius;
        twin.zapDamage = zapDamage * MagicRules.TIER_TWIN_DAMAGE;
        twin.upgradeTier = upgradeTier;
        float side = random.nextBoolean() ? 1F : -1F;
        twin.setDeltaMovement(getDeltaMovement().yRot((float) Math.toRadians(MagicRules.TIER_TWIN_DEGREES * side)));
        twin.setPos(getX(), getY(), getZ());
        level().addFreshEntity(twin);
    }

    public SpellProjectileEntity kind(int kind) {
        entityData.set(KIND, kind);
        return this;
    }

    public SpellProjectileEntity model(int model) {
        entityData.set(MODEL, model);
        return this;
    }

    /** Changes the drawn size (a growing vortex). */
    public void setSizeVisual(float size) {
        entityData.set(SIZE, size);
    }

    public int model() {
        return entityData.get(MODEL);
    }

    /** Runs once where this projectile lands or ends (server). */
    public SpellProjectileEntity onImpact(java.util.function.Consumer<SpellProjectileEntity> hook) {
        this.onImpact = hook;
        return this;
    }

    public SpellProjectileEntity hold(boolean held) {
        this.held = held;
        return this;
    }

    public boolean held() {
        return held;
    }

    /** Clears the struck list and life: a held rock launched for real. */
    public void launch(Vec3 velocity) {
        held = false;
        life = 0;
        setDeltaMovement(velocity);
        hasImpulse = true;
    }

    /** Carves an element crater of {@code radius} where this lands, under gamerule {@code spell}. */
    public SpellProjectileEntity terrain(String spell, double radius) {
        this.terrainSpell = spell;
        this.terrainRadius = (float) radius;
        return this;
    }

    private void carve() {
        if (terrainDone || terrainSpell == null || terrainRadius <= 0 || !(getOwner() instanceof ServerPlayer caster)) return;
        terrainDone = true;
        ElementBlast.crater(caster, terrainSpell, position(), terrainRadius, element());
    }

    private void impact() {
        carve();
        if (impacted || onImpact == null) return;
        impacted = true;
        try {
            onImpact.accept(this);
        } catch (RuntimeException e) {
            com.projectzero.ProjectZero.LOGGER.warn("Spell impact failed", e);
        }
    }

    public SpellProjectileEntity burst(float radius) {
        this.burstRadius = radius;
        return this;
    }

    public SpellProjectileEntity zap(float radius, float dmg) {
        this.zapRadius = radius;
        this.zapDamage = dmg;
        return this;
    }

    public SpellProjectileEntity homing(Entity target) {
        this.homingId = target.getId();
        return this;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ELEMENT, 0);
        builder.define(SIZE, 0.25F);
        builder.define(KIND, KIND_BOLT);
        builder.define(MODEL, 0);
    }

    public MagicElement element() {
        return MagicElement.byId(entityData.get(ELEMENT));
    }

    public float size() {
        return entityData.get(SIZE);
    }

    public int kind() {
        return entityData.get(KIND);
    }

    public float damage() {
        return damage;
    }

    @Override
    public boolean isParryable() {
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        int kind = kind();
        if (held) {
            if (level().isClientSide()) trail(kind);
            return;
        }
        if (!level().isClientSide()) {
            if (twinPending) splitTwin();
            if (++life > maxLife) {
                if (kind == KIND_BALL || kind == KIND_LANCE) areaBurst();
                impact();
                fizzle();
                return;
            }
            if (kind == KIND_MOTE) steer();
            if (kind == KIND_BALL && zapRadius > 0 && life % 5 == 0) zapAround();
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != HitResult.Type.MISS) {
                this.onHit(hit);
                if (isRemoved()) return;
            }
        } else {
            trail(kind);
        }
        Vec3 vel = getDeltaMovement();
        setPos(getX() + vel.x, getY() + vel.y, getZ() + vel.z);
        ProjectileUtil.rotateTowardsMovement(this, 1.0F);
    }

    /** Client trail: short and sharp for bolts, embers for lances, crackle for balls (§9d), in the element's own particles. */
    private void trail(int kind) {
        Vec3 vel = getDeltaMovement();
        MagicElement el = element();
        if (tickCount % (kind == KIND_SHARD ? 3 : 1) == 0) {
            com.projectzero.fx.ElementParticles.burst(com.projectzero.fx.ElementParticles.client(level()), el,
                    getX() - vel.x * 0.4, getY() - vel.y * 0.4, getZ() - vel.z * 0.4, random,
                    kind == KIND_BALL || kind == KIND_LANCE ? 2 : 1, (0.1 + size()) * MagicRules.SPELL_VISUAL_SCALE, 0.01);
        }
        switch (kind) {
            case KIND_LANCE -> {
                level().addParticle(Fx.spark(el.edge, 0.7F), getX() - vel.x * 0.6, getY() - vel.y * 0.6, getZ() - vel.z * 0.6,
                        (random.nextDouble() - 0.5) * 0.05, -0.04, (random.nextDouble() - 0.5) * 0.05);
                if (tickCount % 2 == 0) level().addParticle(Fx.glow(el.core, (0.6F + size()) * MagicRules.SPELL_VISUAL_SCALE), getX(), getY(), getZ(), 0, 0, 0);
            }
            case KIND_BALL -> {
                if (tickCount % 2 == 0) level().addParticle(Fx.spark(el.edge, 0.9F),
                        getX() + (random.nextDouble() - 0.5) * size() * 2, getY() + (random.nextDouble() - 0.5) * size() * 2,
                        getZ() + (random.nextDouble() - 0.5) * size() * 2, 0, 0, 0);
            }
            case KIND_SHARD -> {
                if (tickCount % 2 == 0) level().addParticle(Fx.mote(el.edge, 0.4F), getX(), getY(), getZ(), 0, 0, 0);
            }
            default -> {
                level().addParticle(Fx.mote(el.edge, 0.6F + size()), getX(), getY(), getZ(), 0, 0, 0);
                if (tickCount % 2 == 0) {
                    level().addParticle(Fx.glow(el.core, 0.4F + size()), getX() - vel.x * 0.5, getY() - vel.y * 0.5,
                            getZ() - vel.z * 0.5, 0, 0, 0);
                }
            }
        }
    }

    /** Motes turn toward their target, up to 25° a tick. */
    private void steer() {
        if (homingId < 0) return;
        Entity t = level().getEntity(homingId);
        if (t == null || !t.isAlive()) {
            homingId = -1;
            return;
        }
        Vec3 vel = getDeltaMovement();
        double speed = Math.max(0.6, vel.length());
        Vec3 want = t.getBoundingBox().getCenter().subtract(position()).normalize();
        Vec3 cur = vel.normalize();
        double dot = Math.max(-1, Math.min(1, cur.dot(want)));
        double ang = Math.acos(dot);
        double max = Math.toRadians(25);
        Vec3 dir = ang <= max ? want : cur.scale(Math.sin(ang - max)).add(want.scale(Math.sin(max))).normalize();
        setDeltaMovement(dir.scale(speed));
        hasImpulse = true;
    }

    /** Ball Lightning: zap every hostile near the ball with a little arc. */
    private void zapAround() {
        if (!(getOwner() instanceof ServerPlayer caster) || !(level() instanceof ServerLevel sl)) return;
        List<LivingEntity> near = sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(zapRadius),
                e -> MagicDamage.canHit(caster, e) && e.distanceToSqr(this) <= zapRadius * zapRadius);
        for (LivingEntity e : near) {
            MagicDamage.hit(caster, e, zapDamage, 1.0, element(), this, HitJuice.Weight.LIGHT);
            ModNetwork.sendToTrackingEntity(this, new SpellFxPacket(SpellFxPacket.KIND_ARC, getX(), getY(), getZ(),
                    e.getX(), e.getY(0.6), e.getZ(), 0.08F, element().edge, 4, 0));
        }
        if (!near.isEmpty()) {
            // TODO(sound): our own crackle.
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 0.4F, 1.8F);
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (!super.canHitEntity(target) || struck.contains(target.getId())) return false;
        if (getOwner() instanceof ServerPlayer caster) return MagicDamage.canHit(caster, target);
        return target instanceof LivingEntity;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (level().isClientSide()) return;
        Entity target = result.getEntity();
        struck.add(target.getId());
        if (target instanceof LivingEntity living) {
            if (getOwner() instanceof ServerPlayer caster) {
                MagicDamage.hit(caster, living, damage, poise, element(), this,
                        kind() == KIND_LANCE ? HitJuice.Weight.HEAVY : HitJuice.Weight.LIGHT);
            } else {
                living.hurt(damageSources().indirectMagic(this, getOwner()), damage);
            }
        }
        // A Perfect Ward sent the bolt back during this hit: it keeps flying, owned by the warder.
        if (reflected) {
            reflected = false;
            return;
        }
        // Ball Lightning rolls on through mobs and pops at the end of its life.
        if (kind() == KIND_BALL) return;
        if (pierce-- <= 0) {
            if (kind() == KIND_LANCE) areaBurst();
            impact();
            burstFx();
            discard();
        } else {
            burstFx();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (level().isClientSide()) return;
        setPos(result.getLocation());
        if (kind() == KIND_LANCE || kind() == KIND_BALL) areaBurst();
        impact();
        burstFx();
        discard();
    }

    /** Sends this bolt back the way it came, owned by {@code reflector}, at {@code mult} damage (Perfect Ward). */
    public void reflect(Entity reflector, Vec3 dir, double mult) {
        setOwner(reflector);
        reflected = true;
        damage = (float) (damage * mult);
        struck.clear();
        life = 0;
        homingId = -1;
        double speed = Math.max(1.2, getDeltaMovement().length());
        setDeltaMovement(dir.normalize().scale(speed));
        hasImpulse = true;
    }

    /** Lance burst / ball pop: half damage to every hostile in the radius (the direct target already took its hit). */
    private void areaBurst() {
        if (burstRadius <= 0 || !(getOwner() instanceof ServerPlayer caster) || !(level() instanceof ServerLevel sl)) return;
        float r = burstRadius;
        // A big burst blows a crater (owner, 2026-12-06).
        if (r >= MagicRules.BLAST_MIN_BURST && terrainSpell == null) {
            BlockBlast.crater(caster, "spellBursts", position(), r * MagicRules.BLAST_BURST_CRATER, element(), MagicRules.BLAST_HARDNESS);
        }
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(r),
                e -> MagicDamage.canHit(caster, e) && e.distanceToSqr(this) <= r * r && !struck.contains(e.getId()))) {
            MagicDamage.hit(caster, e, damage * 0.5, poise * 0.5, element(), this, HitJuice.Weight.LIGHT);
        }
        MagicElement el = element();
        ModNetwork.sendToTrackingEntity(this, new SpellFxPacket(SpellFxPacket.KIND_RING, getX(), getY() - 0.4, getZ(), 0, 1, 0,
                r, el.edge, 10, 20));
        sl.sendParticles(Fx.spark(el.edge, 1.1F), getX(), getY(), getZ(), 14, r * 0.3, r * 0.3, r * 0.3, 0.2);
        // TODO(sound): our own element burst.
        sl.playSound(null, getX(), getY(), getZ(), el == MagicElement.SUN ? SoundEvents.FIRECHARGE_USE : SoundEvents.TRIDENT_THUNDER.value(),
                SoundSource.PLAYERS, el == MagicElement.SUN ? 0.8F : 0.35F, 1.4F);
    }

    private void burstFx() {
        if (!(level() instanceof ServerLevel sl)) return;
        MagicElement el = element();
        // Each element lands its own way: a puff of fire, a spray of ice, a crack of sparks... (owner, 2026-12-06).
        com.projectzero.fx.ElementParticles.impact(sl, el, getX(), getY(), getZ(), kind() == KIND_SHARD ? 0.1F : size());
        sl.sendParticles(Fx.glow(el.core, (1.0F + size()) * MagicRules.SPELL_VISUAL_SCALE), getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        com.projectzero.fx.ElementParticles.impactSound(sl, el, getX(), getY(), getZ(), kind() == KIND_SHARD ? 0.3F : 0.6F);
    }

    private void fizzle() {
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(Fx.mote(element().edge, 0.7F), getX(), getY(), getZ(), 4, 0.1, 0.1, 0.1, 0.02);
        }
        discard();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSqr) {
        return distSqr < 96 * 96;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Element", entityData.get(ELEMENT));
        tag.putFloat("Size", size());
        tag.putInt("Kind", kind());
        tag.putInt("Model", model());
        tag.putFloat("Damage", damage);
        tag.putFloat("Poise", poise);
        tag.putInt("Pierce", pierce);
        tag.putInt("MaxLife", maxLife);
        tag.putInt("Life", life);
        tag.putFloat("Burst", burstRadius);
        tag.putFloat("ZapRadius", zapRadius);
        tag.putFloat("ZapDamage", zapDamage);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(ELEMENT, tag.getInt("Element"));
        entityData.set(SIZE, tag.getFloat("Size"));
        entityData.set(KIND, tag.getInt("Kind"));
        entityData.set(MODEL, tag.getInt("Model"));
        damage = tag.getFloat("Damage");
        poise = tag.getFloat("Poise");
        pierce = tag.getInt("Pierce");
        maxLife = tag.getInt("MaxLife");
        life = tag.getInt("Life");
        burstRadius = tag.getFloat("Burst");
        zapRadius = tag.getFloat("ZapRadius");
        zapDamage = tag.getFloat("ZapDamage");
    }
}
